package middleware.Distribuicao;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

/**
 * CAMADA: Distribuição
 *
 * Envelope serializável em JSON. É a "carta" que trafega pela rede.
 *
 * Quatro tipos:
 *  - HELLO    : handshake inicial (cliente → servidor)
 *  - REQUEST  : chamada de método remoto (cliente → servidor)
 *  - RESPONSE : resposta a uma chamada (servidor → cliente)
 *  - EVENT    : notificação push (servidor → cliente, sem requisição)
 */
public class Message {
    public String type;         // HELLO | REQUEST | RESPONSE | EVENT
    public String id;           // correlação REQUEST/RESPONSE
    public String nickname;     // usado no HELLO
    public String service;      // serviço alvo (REQUEST)
    public String method;       // método chamado (REQUEST)
    public JsonArray args;      // argumentos da chamada (REQUEST)
    public JsonElement result;  // retorno (RESPONSE)
    public String error;        // mensagem de erro, se houver (RESPONSE)
    public String topic;        // tópico do evento (EVENT)
    public JsonElement data;    // payload do evento (EVENT)

    public static Message hello(String nickname, String id) {
        Message m = new Message();
        m.type = "HELLO";
        m.nickname = nickname;
        m.id = id;
        return m;
    }

    public static Message request(String id, String service, String method, JsonArray args) {
        Message m = new Message();
        m.type = "REQUEST";
        m.id = id;
        m.service = service;
        m.method = method;
        m.args = args;
        return m;
    }

    public static Message response(String id, JsonElement result, String error) {
        Message m = new Message();
        m.type = "RESPONSE";
        m.id = id;
        m.result = result;
        m.error = error;
        return m;
    }

    public static Message event(String topic, JsonElement data) {
        Message m = new Message();
        m.type = "EVENT";
        m.topic = topic;
        m.data = data;
        return m;
    }
}
