package middleware.Servicos;

import middleware.Distribuicao.Message;

/**
 * CAMADA: Serviços Comuns
 *
 * Contexto de uma invocação em curso. Disponibilizado aos interceptors
 * para que eles inspecionem (e modifiquem) a chamada.
 */
public class InvocationContext {
    public final Message request;
    public final Session session;
    private Object result;

    public InvocationContext(Message request, Session session) {
        this.request = request;
        this.session = session;
    }

    public Object getResult() { return result; }
    public void setResult(Object result) { this.result = result; }
}
