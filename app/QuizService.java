package app;

import java.util.List;

/**
 * CAMADA: Serviço de Domínio (parte pública)
 *
 * Interface compartilhada entre cliente e servidor.
 * É a única coisa que o cliente precisa conhecer sobre o servidor.
 */
public interface QuizService {

    /** Confirma a entrada no quiz após o handshake. */
    String entrar();

    /** Envia uma resposta para a pergunta atual. Retorna pontos ganhos (0 se errou ou atrasou). */
    int responder(String letra);

    /** Devolve o ranking atual, ordenado por pontos. */
    List<RankingEntry> ranking();
}
