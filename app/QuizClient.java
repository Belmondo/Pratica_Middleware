package app;

import middleware.Distribuicao.MidQuizClient;
import java.util.Random;
import java.util.Scanner;

/**
 * CAMADA: Aplicação (cliente)
 *
 * Cliente terminal. Conecta no servidor, inscreve-se em eventos,
 * obtém o proxy do serviço remoto e lê comandos do usuário.
 *
 * Repare: o cliente chama "quiz.responder(letra)" como se fosse local —
 * essa é a magia do proxy dinâmico na camada de Distribuição.
 */
public class QuizClient {

    public static void main(String[] args) throws Exception {
        String nick = (args.length > 0)
                ? args[0]
                : "jogador" + new Random().nextInt(1000);

        System.out.println("Conectando como: " + nick);
        MidQuizClient client = new MidQuizClient("localhost", 8080, nick);

        // ─── Assinaturas de eventos PUSH ──────────────────────────────────
        client.on("nova_pergunta", PerguntaEvent.class, p -> {
            System.out.println();
            System.out.println("┌─────────────────────────────────────────────");
            System.out.println("│ Pergunta " + p.numero + "/" + p.total
                    + "   ⏱  " + p.segundos + "s");
            System.out.println("│");
            System.out.println("│ " + p.enunciado);
            System.out.println("│");
            for (Opcao o : p.opcoes) {
                System.out.println("│   " + o.letra + ") " + o.texto);
            }
            System.out.println("└─────────────────────────────────────────────");
            System.out.print("Sua resposta (A/B/C/D): ");
        });

        client.on("pergunta_encerrada", ResultadoEvent.class, r -> {
            System.out.println();
            System.out.println("Resposta correta: " + r.letraCorreta);
            System.out.println("Ranking parcial:");
            for (int i = 0; i < r.ranking.size(); i++) {
                RankingEntry e = r.ranking.get(i);
                System.out.println("   " + (i + 1) + ". " + e.nickname + " — " + e.pontos + " pts");
            }
            System.out.println();
        });

        client.on("fim_do_quiz", FimEvent.class, f -> {
            System.out.println();
            System.out.println(" ======== FIM DO QUIZ ========");
            for (int i = 0; i < f.ranking.size(); i++) {
                RankingEntry e = f.ranking.get(i);
                String medalha = i == 0 ? " 🥇" : i == 1 ? " 🥈" : i == 2 ? " 🥉" : "";
                System.out.println("   " + (i + 1) + ". " + e.nickname + " — " + e.pontos + " pts" + medalha);
            }
            System.exit(0);
        });

        // ─── Proxy remoto do serviço de domínio ──────────────────────────
        QuizService quiz = client.lookup("quiz", QuizService.class);

        System.out.println(quiz.entrar());
        System.out.println("Aguardando início do quiz...\n");

        // ─── Loop de leitura do teclado ──────────────────────────────────
        Scanner sc = new Scanner(System.in);
        while (sc.hasNextLine()) {
            String linha = sc.nextLine().trim().toUpperCase();
            if (linha.isEmpty()) continue;
            try {
                int pts = quiz.responder(linha);
                if (pts > 0) {
                    System.out.println("⚡ +" + pts + " pontos!");
                } else {
                    System.out.println(" Errou, tarde demais, ou sem pergunta no ar.");
                }
            } catch (Exception e) {
                System.out.println("Erro: " + e.getMessage());
            }
        }
    }
}
