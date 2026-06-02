package app;

import java.util.List;

/** Payload do evento "nova_pergunta" empurrado pelo servidor. */
public class PerguntaEvent {
    public int numero;
    public int total;
    public String enunciado;
    public List<Opcao> opcoes;
    public int segundos;
}
