package middleware.Servicos;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import middleware.Infra.*;

/**
 * CAMADA: Serviços Comuns
 *
 * Mantém o conjunto de sessões ativas.
 * Análogo ao "Naming Service" no que diz respeito a clientes, ou ao
 * SessionContext da JEE.
 */
public class SessionRegistry {
    private final Map<String, Session> byNickname = new ConcurrentHashMap<>();

    public Session create(String nickname, ClientConnection conn) {
        Session s = new Session(nickname, conn);
        byNickname.put(nickname, s);
        System.out.println("[sessions] conectado: " + nickname
                + " (total: " + byNickname.size() + ")");
        return s;
    }

    public void remove(Session s) {
        byNickname.remove(s.getNickname());
        System.out.println("[sessions] desconectado: " + s.getNickname()
                + " (total: " + byNickname.size() + ")");
    }

    public Collection<Session> all() {
        return byNickname.values();
    }
}
