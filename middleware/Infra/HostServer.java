package middleware.Infra;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import middleware.Distribuicao.Broker;
import middleware.Servicos.*;


/**
 * CAMADA: Infraestrutura de Host
 *
 * Encapsula o sistema operacional (sockets + threads).
 * Não conhece o protocolo, nem o que está sendo trocado — só aceita
 * conexões TCP e entrega cada uma para uma thread.
 *
 * Equivalente didático ao "ACE" do C++ ou ao listener de qualquer ORB.
 */
public class HostServer {
    private final int port;
    private final Broker broker;
    private final SessionRegistry sessions;
    private final ExecutorService pool;
    private ServerSocket serverSocket;

    public HostServer(int port, Broker broker, SessionRegistry sessions) {
        this.port = port;
        this.broker = broker;
        this.sessions = sessions;
        // Pool de threads — uma por cliente conectado
        this.pool = Executors.newCachedThreadPool();
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("[host] escutando na porta " + port);
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                System.out.println("[host] nova conexão de " + socket.getRemoteSocketAddress());
                ClientConnection conn = new ClientConnection(socket, broker, sessions);
                pool.submit(conn);
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    System.err.println("[host] erro no accept: " + e.getMessage());
                }
            }
        }
    }
}
