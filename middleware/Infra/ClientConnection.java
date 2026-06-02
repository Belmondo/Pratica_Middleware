package middleware.Infra;

import com.google.gson.Gson;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import middleware.Distribuicao.Broker;
import middleware.Distribuicao.Message;
import middleware.Servicos.*;

/**
 * CAMADA: Infraestrutura de Host
 *
 * Gerencia UMA conexão de cliente:
 *  - Lê mensagens linha-a-linha (cada linha é um JSON)
 *  - Despacha REQUEST/HELLO para o Broker
 *  - Permite envio de mensagens de volta (RESPONSE/EVENT)
 *
 * Cada instância roda em sua própria thread (executada pelo pool do HostServer).
 */
public class ClientConnection implements Runnable {
    private final Socket socket;
    private final Broker broker;
    private final SessionRegistry sessions;
    private final Gson gson = new Gson();
    private final Object writeLock = new Object();
    private BufferedReader in;
    private PrintWriter out;
    private Session session;

    public ClientConnection(Socket socket, Broker broker, SessionRegistry sessions) {
        this.socket = socket;
        this.broker = broker;
        this.sessions = sessions;
    }

    /** Envia uma mensagem para o cliente desta conexão. Thread-safe. */
    public void send(Message msg) {
        String json = gson.toJson(msg);
        synchronized (writeLock) {
            if (out != null) {
                out.println(json);
                out.flush();
            }
        }
    }

    public Session getSession() {
        return session;
    }

    @Override
    public void run() {
        try {
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()));

            String line;
            while ((line = in.readLine()) != null) {
                Message msg = gson.fromJson(line, Message.class);
                handleMessage(msg);
            }
        } catch (IOException e) {
            System.out.println("[host] conexão encerrada: " + e.getMessage());
        } finally {
            if (session != null) {
                sessions.remove(session);
            }
            try { socket.close(); } catch (IOException ignored) {}
        }
    }

    private void handleMessage(Message msg) {
        if ("HELLO".equals(msg.type)) {
            // Handshake inicial: cria a sessão
            session = sessions.create(msg.nickname, this);
            send(Message.response(msg.id, null, null));
            return;
        }
        if ("REQUEST".equals(msg.type)) {
            // Delega para o Broker (camada de Distribuição)
            Message response = broker.dispatch(msg, session);
            send(response);
        }
    }
}
