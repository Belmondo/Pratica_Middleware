package middleware.Servicos;

import com.google.gson.Gson;
import middleware.Distribuicao.*;

/**
 * CAMADA: Serviços Comuns
 *
 * Serviço de notificação push (publish/subscribe simplificado).
 * Envia EVENTs a TODOS os clientes conectados.
 *
 * Habilita o padrão "servidor empurra dados aos clientes" — fundamental
 * para chat, leilão ao vivo, quiz, dashboards, etc.
 */
public class Broadcaster {
    private final SessionRegistry sessions;
    private final Gson gson = new Gson();

    public Broadcaster(SessionRegistry sessions) {
        this.sessions = sessions;
    }

    /** Envia um EVENT a todos os clientes conectados. */
    public void broadcast(String topic, Object data) {
        Message event = Message.event(topic, gson.toJsonTree(data));
        int n = 0;
        for (Session s : sessions.all()) {
            s.getConnection().send(event);
            n++;
        }
        System.out.println("[broadcast] " + topic + " → " + n + " cliente(s)");
    }
}
