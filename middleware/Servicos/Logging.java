package middleware.Servicos;

/**
 * CAMADA: Serviços Comuns
 *
 * Serviço transversal de log: registra TODAS as chamadas remotas.
 * Note como é totalmente agnóstico ao domínio.
 */
public class Logging implements Interceptor {
    @Override
    public void before(InvocationContext ctx) {
        String user = (ctx.session != null) ? ctx.session.getNickname() : "anon";
        System.out.println("[log] " + user + " → "
                + ctx.request.service + "." + ctx.request.method
                + " " + ctx.request.args);
    }

    @Override
    public void after(InvocationContext ctx) {
        System.out.println("[log]   ↳ retorno: " + ctx.getResult());
    }
}
