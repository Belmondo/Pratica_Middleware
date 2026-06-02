package app;

import middleware.Servicos.Broadcaster;
import middleware.Distribuicao.Broker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * CAMADA: Serviço de Domínio (implementação)
 *
 * Esta é a ÚNICA classe específica do quiz. Tudo abaixo dela é genérico.
 * Substitua esta classe por outra (LeilaoServiceImpl, ChatServiceImpl, etc.)
 * e a mesma plataforma de middleware hospeda outra aplicação.
 */
public class QuizServiceImpl implements QuizService {

    private static final int SEGUNDOS_POR_PERGUNTA = 12;
    private static final int SEGUNDOS_ENTRE_PERGUNTAS = 4;

    private final Broadcaster broadcaster;
    private final List<Pergunta> banco;
    private final Map<String, Integer> pontos = new ConcurrentHashMap<>();
    private final Map<String, String> respostasRodada = new ConcurrentHashMap<>();
    private volatile Pergunta perguntaAtiva;
    private volatile long tempoInicioPergunta;

    public QuizServiceImpl(Broadcaster broadcaster) {
        this.broadcaster = broadcaster;
        this.banco = construirBanco();
    }

    // ─── API remota (chamada pelos clientes via middleware) ────────────────

    @Override
    public String entrar() {
        String nick = Broker.currentSession().getNickname();
        pontos.putIfAbsent(nick, 0);
        return "Bem-vindo ao quiz, " + nick + "!";
    }

    @Override
    public int responder(String letra) {
        String nick = Broker.currentSession().getNickname();

        if (perguntaAtiva == null) return 0;                 // sem pergunta no ar
        if (respostasRodada.containsKey(nick)) return 0;     // já respondeu
        respostasRodada.put(nick, letra);

        if (!letra.equalsIgnoreCase(perguntaAtiva.letraCorreta)) return 0;

        // Pontuação proporcional ao tempo de resposta
        long elapsed = System.currentTimeMillis() - tempoInicioPergunta;
        int pts = Math.max(10, 100 - (int) (elapsed / 120));
        pontos.merge(nick, pts, Integer::sum);
        return pts;
    }

    @Override
    public List<RankingEntry> ranking() {
        return calcularRanking();
    }

    // ─── Loop do jogo (não exposto remotamente; chamado por QuizServer) ──

    /** Inicia o loop do jogo em uma thread separada. */
    public void iniciar() {
        new Thread(this::loop, "quiz-game-loop").start();
    }

    private void loop() {
        try {
            for (int i = 0; i < banco.size(); i++) {
                Pergunta p = banco.get(i);
                respostasRodada.clear();
                perguntaAtiva = p;
                tempoInicioPergunta = System.currentTimeMillis();

                PerguntaEvent ev = new PerguntaEvent();
                ev.numero = i + 1;
                ev.total = banco.size();
                ev.enunciado = p.enunciado;
                ev.opcoes = p.opcoes;
                ev.segundos = SEGUNDOS_POR_PERGUNTA;
                broadcaster.broadcast("nova_pergunta", ev);

                Thread.sleep(SEGUNDOS_POR_PERGUNTA * 1000L);

                perguntaAtiva = null;
                ResultadoEvent res = new ResultadoEvent();
                res.letraCorreta = p.letraCorreta;
                res.ranking = calcularRanking();
                broadcaster.broadcast("pergunta_encerrada", res);

                Thread.sleep(SEGUNDOS_ENTRE_PERGUNTAS * 1000L);
            }

            FimEvent fim = new FimEvent();
            fim.ranking = calcularRanking();
            broadcaster.broadcast("fim_do_quiz", fim);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private List<RankingEntry> calcularRanking() {
        return pontos.entrySet().stream()
                .map(e -> new RankingEntry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt((RankingEntry r) -> r.pontos).reversed())
                .collect(Collectors.toList());
    }

    // ─── Banco de perguntas (didático: temas da própria aula!) ────────────

    private List<Pergunta> construirBanco() {
        List<Pergunta> b = new ArrayList<>();

        b.add(new Pergunta(
                "Qual camada do middleware lida com sockets e threads?",
                Arrays.asList(
                        new Opcao("A", "Serviços de Domínio"),
                        new Opcao("B", "Distribuição"),
                        new Opcao("C", "Infraestrutura de Host"),
                        new Opcao("D", "Aplicação")),
                "C"));

        b.add(new Pergunta(
                "Qual classe Java implementa proxy dinâmico nativamente?",
                Arrays.asList(
                        new Opcao("A", "java.lang.Object"),
                        new Opcao("B", "java.net.Socket"),
                        new Opcao("C", "java.lang.reflect.Proxy"),
                        new Opcao("D", "java.util.Map")),
                "C"));

        b.add(new Pergunta(
                "Quem propôs a taxonomia clássica de middleware adaptativo (2003)?",
                Arrays.asList(
                        new Opcao("A", "Schmidt e Stevens"),
                        new Opcao("B", "Sadjadi e McKinley"),
                        new Opcao("C", "Tanenbaum e Steen"),
                        new Opcao("D", "Booch e Rumbaugh")),
                "B"));

        b.add(new Pergunta(
                "Em qual camada vivem Log, Auth e Transações?",
                Arrays.asList(
                        new Opcao("A", "Infraestrutura de Host"),
                        new Opcao("B", "Distribuição"),
                        new Opcao("C", "Serviços Comuns"),
                        new Opcao("D", "Hardware")),
                "C"));

        Collections.shuffle(b);
        return b;
    }
}
