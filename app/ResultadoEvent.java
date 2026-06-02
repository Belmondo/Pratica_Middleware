package app;

import java.util.List;

/** Payload do evento "pergunta_encerrada". */
public class ResultadoEvent {
    public String letraCorreta;
    public List<RankingEntry> ranking;
}
