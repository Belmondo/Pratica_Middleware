package middleware.Servicos;

/**
 * CAMADA: Serviços Comuns
 *
 * Hook genérico em torno de cada chamada remota. É o equivalente didático
 * dos Portable Interceptors do CORBA, dos Filters da JEE, ou dos Interceptors
 * do Spring.
 *
 * Permite implementar "concerns" transversais (log, auth, métricas, cache)
 * SEM tocar no código de domínio.
 */
public interface Interceptor {
    /** Executado antes da invocação. Pode lançar exceção para barrar a chamada. */
    void before(InvocationContext ctx);

    /** Executado depois da invocação bem-sucedida. */
    default void after(InvocationContext ctx) {}
}
