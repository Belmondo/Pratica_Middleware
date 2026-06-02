package middleware.Distribuicao;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.reflect.Proxy;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.Map;

/**
 * CAMADA: Distribuição (lado cliente)
 *
 * Fachada do middleware no cliente. Faz três coisas:
 *
 *   1. Mantém a conexão TCP com o servidor + uma thread "listener" lendo
 *      mensagens continuamente.
 *   2. Expõe lookup(name, Interface.class) que devolve um PROXY DINÂMICO:
 *      o cliente chama métodos como se fossem locais; por baixo dos panos,
 *      cada chamada vira uma Message REQUEST enviada pela rede.
 *   3. Expõe on(topic, dataType, handler) para inscrever-se em EVENTs
 *      empurrados pelo servidor.
 */
public class MidQuizClient {
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private final Gson gson = new Gson();
    private final Object writeLock = new Object();

    private final Map<String, CompletableFuture<Message>> pending = new ConcurrentHashMap<>();
    private final Map<String, Consumer<JsonElement>> eventHandlers = new ConcurrentHashMap<>();

    public MidQuizClient(String host, int port, String nickname) throws IOException {
        this.socket = new Socket(host, port);
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()));

        // Thread que lê continuamente mensagens do servidor (responses + events)
        Thread listener = new Thread(this::listen, "midquiz-listener");
        listener.setDaemon(true);
        listener.start();

        // Handshake HELLO: envia e espera ack
        String helloId = UUID.randomUUID().toString();
        CompletableFuture<Message> ack = new CompletableFuture<>();
        pending.put(helloId, ack);
        sendRaw(Message.hello(nickname, helloId));
        try {
            ack.get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new IOException("Falha no handshake HELLO: " + e.getMessage());
        }
    }

    private void listen() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                Message msg = gson.fromJson(line, Message.class);
                if ("RESPONSE".equals(msg.type) && msg.id != null) {
                    CompletableFuture<Message> f = pending.remove(msg.id);
                    if (f != null) f.complete(msg);
                } else if ("EVENT".equals(msg.type)) {
                    Consumer<JsonElement> handler = eventHandlers.get(msg.topic);
                    if (handler != null) handler.accept(msg.data);
                }
            }
        } catch (IOException e) {
            System.out.println("[client] conexão encerrada");
        }
    }

    private void sendRaw(Message msg) {
        String json = gson.toJson(msg);
        synchronized (writeLock) {
            out.println(json);
            out.flush();
        }
    }

    /** Inscreve-se em um tópico de evento, tipando o payload. */
    public <T> void on(String topic, Class<T> dataType, Consumer<T> handler) {
        eventHandlers.put(topic, jsonElem -> {
            T typed = gson.fromJson(jsonElem, dataType);
            handler.accept(typed);
        });
    }

    /**
     * Devolve um PROXY DINÂMICO da interface.
     * Cada chamada de método no proxy é convertida em uma Message REQUEST
     * enviada ao servidor; a thread atual bloqueia até a RESPONSE chegar.
     */
    @SuppressWarnings("unchecked")
    public <T> T lookup(String serviceName, Class<T> iface) {
        return (T) Proxy.newProxyInstance(
            iface.getClassLoader(),
            new Class[]{iface},
            (proxy, method, args) -> {
                String id = UUID.randomUUID().toString();

                JsonArray argsArr = new JsonArray();
                if (args != null) {
                    for (Object a : args) argsArr.add(gson.toJsonTree(a));
                }
                Message req = Message.request(id, serviceName, method.getName(), argsArr);

                CompletableFuture<Message> future = new CompletableFuture<>();
                pending.put(id, future);
                sendRaw(req);

                Message resp = future.get(10, TimeUnit.SECONDS);
                if (resp.error != null) {
                    throw new RuntimeException(resp.error);
                }
                if (method.getReturnType() == void.class || resp.result == null) {
                    return null;
                }
                return gson.fromJson(resp.result, method.getGenericReturnType());
            }
        );
    }

    public void close() throws IOException {
        socket.close();
    }
}
