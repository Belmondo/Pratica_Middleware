package middleware.Servicos;

import middleware.Infra.*;


/**
 * CAMADA: Serviços Comuns
 *
 * Representa um cliente conectado e identificado.
 * Combina identidade (nickname) com o canal de comunicação (ClientConnection).
 */
public class Session {
    private final String nickname;
    private final ClientConnection connection;

    public Session(String nickname, ClientConnection connection) {
        this.nickname = nickname;
        this.connection = connection;
    }

    public String getNickname() { return nickname; }
    public ClientConnection getConnection() { return connection; }
}
