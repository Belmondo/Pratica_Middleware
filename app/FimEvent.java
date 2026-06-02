package app;

import java.util.List;

/** Payload do evento "fim_do_quiz". */
public class FimEvent {
    public List<RankingEntry> ranking;
}
