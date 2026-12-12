package pokebase.model;

import java.time.LocalDate;

public record CardSet(String setId, String setName, String series, LocalDate releaseDate,
        Integer printedTotal, int cardCount) {

    /** For inserts and updates, where the count doesn't matter. */
    public CardSet(String setId, String setName, String series, LocalDate releaseDate, Integer printedTotal) {
        this(setId, setName, series, releaseDate, printedTotal, 0);
    }
}
