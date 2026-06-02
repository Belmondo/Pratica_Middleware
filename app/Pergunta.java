package app;

import java.util.List;

/**
 * CAMADA: Serviço de Domínio (DTOs)
 *
 * Estruturas de dados do domínio do quiz.
 * Todas precisam de construtor sem argumentos para o Gson conseguir desserializar.
 */
public class Pergunta {
    public String enunciado;
    public List<Opcao> opcoes;
    public String letraCorreta;

    public Pergunta() {}
    public Pergunta(String enunciado, List<Opcao> opcoes, String letraCorreta) {
        this.enunciado = enunciado;
        this.opcoes = opcoes;
        this.letraCorreta = letraCorreta;
    }
}
