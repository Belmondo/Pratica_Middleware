package middleware.Distribuicao;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import middleware.Servicos.*;


/**
 * CAMADA: Distribuição
 *
 * Coração do middleware no lado servidor.
 *
 *   1. Mantém um registro de serviços (nome lógico -> instância + interface).
 *   2. Recebe Messages do tipo REQUEST e invoca o método correspondente
 *      via reflection.
 *   3. Aplica a cadeia de Interceptors (camada de Serviços Comuns) antes e
 *      depois da invocação.
 *
 * Análogo didático ao ORB do CORBA ou ao RemoteServer do RMI.
 */
public class Broker {
    private final Map<String, ServiceEntry> services = new HashMap<>();
    private final List<Interceptor> interceptors = new ArrayList<>();
    private final Gson gson = new Gson();

    // Sessão da chamada em curso, acessível ao serviço via Broker.currentSession()
    private static final ThreadLocal<Session> CURRENT = new ThreadLocal<>();
    public static Session currentSession() { return CURRENT.get(); }

    /**
     * Registra um serviço.
     * Recebe a INTERFACE para garantir que só métodos da API pública sejam expostos
     * (impede que o cliente chame métodos internos do impl).
     */
    public void register(String name, Class<?> iface, Object instance) {
        services.put(name, new ServiceEntry(iface, instance));
        System.out.println("[broker] serviço registrado: " + name + " (" + iface.getSimpleName() + ")");
    }

    /** Adiciona um interceptor à cadeia (serviço comum). */
    public void use(Interceptor interceptor) {
        interceptors.add(interceptor);
        System.out.println("[broker] interceptor: " + interceptor.getClass().getSimpleName());
    }

    /** Despacha uma chamada remota. Chamado pela ClientConnection. */
    public Message dispatch(Message req, Session session) {
        InvocationContext ctx = new InvocationContext(req, session);
        CURRENT.set(session);
        try {
            // before-hooks dos interceptors
            for (Interceptor i : interceptors) i.before(ctx);

            ServiceEntry entry = services.get(req.service);
            if (entry == null) {
                throw new RuntimeException("Serviço não encontrado: " + req.service);
            }

            int argCount = (req.args == null) ? 0 : req.args.size();
            Method method = findMethod(entry.iface, req.method, argCount);
            Object[] args = coerceArgs(req.args, method.getParameterTypes());

            Object result = method.invoke(entry.instance, args);
            ctx.setResult(result);

            // after-hooks
            for (Interceptor i : interceptors) i.after(ctx);

            JsonElement resultJson = (result == null) ? null : gson.toJsonTree(result);
            return Message.response(req.id, resultJson, null);

        } catch (Exception e) {
            Throwable cause = (e.getCause() != null) ? e.getCause() : e;
            System.err.println("[broker] erro: " + cause.getMessage());
            return Message.response(req.id, null, cause.getMessage());
        } finally {
            CURRENT.remove();
        }
    }

    private Method findMethod(Class<?> iface, String name, int argCount) {
        for (Method m : iface.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == argCount) {
                return m;
            }
        }
        throw new RuntimeException("Método não encontrado: " + iface.getSimpleName() + "." + name);
    }

    /** Converte cada arg JSON para o tipo esperado pelo parâmetro do método. */
    private Object[] coerceArgs(JsonArray rawArgs, Class<?>[] paramTypes) {
        if (rawArgs == null) return new Object[0];
        Object[] coerced = new Object[rawArgs.size()];
        for (int i = 0; i < rawArgs.size(); i++) {
            coerced[i] = gson.fromJson(rawArgs.get(i), paramTypes[i]);
        }
        return coerced;
    }

    private static class ServiceEntry {
        final Class<?> iface;
        final Object instance;
        ServiceEntry(Class<?> iface, Object instance) {
            this.iface = iface;
            this.instance = instance;
        }
    }
}
