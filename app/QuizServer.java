package app;

import middleware.Distribuicao.Broker;
import middleware.Servicos.Broadcaster;
import middleware.Servicos.SessionRegistry;
import middleware.Servicos.Logging;
import middleware.Servicos.Interceptor;
import middleware.Infra.HostServer;




/**
 * CAMADA: Aplicação (servidor)
 *
 * Aqui as camadas aparecem TODAS, montadas em sequência.
 * Observe quão pouco código é necessário para "criar uma aplicação":
 * a plataforma faz o trabalho pesado.
 */
public class QuizServer {

    private static final int PORTA = 8080;
    private static final int SEGUNDOS_DE_ESPERA = 20;

    public static void main(String[] args) throws Exception {
        // [1] Camada de Serviços Comuns (registro de sessões + broadcast)
        SessionRegistry sessions = new SessionRegistry();
        Broadcaster broadcaster = new Broadcaster(sessions);

        // [2] Camada de Distribuição (broker)
        Broker broker = new Broker();

        // [3] Interceptors (mais serviços comuns: log + autenticação)
        broker.use(new Logging());

        // [4] Camada de Serviços de Domínio: aqui entra o que é específico do quiz
        QuizServiceImpl quiz = new QuizServiceImpl(broadcaster);
        broker.register("quiz", QuizService.class, quiz);

        // [5] Camada de Infraestrutura de Host: liga o socket TCP
        HostServer host = new HostServer(PORTA, broker, sessions);

        // Agenda o início do jogo para daqui a alguns segundos
        new Thread(() -> {
            try {
                Thread.sleep(SEGUNDOS_DE_ESPERA * 1000L);
                System.out.println("\n========== INICIANDO QUIZ ==========\n");
                quiz.iniciar();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        System.out.println("╔════════════════════════════════════════════╗");
        System.out.println("║   MidQuiz Server                           ║");
        System.out.println("║   Porta: " + PORTA + "                              ║");
        System.out.println("║   Quiz começa em " + SEGUNDOS_DE_ESPERA + "s. Conectem-se!         ║");
        System.out.println("╚════════════════════════════════════════════╝\n");

        host.start();
    }
}
