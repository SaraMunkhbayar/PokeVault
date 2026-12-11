package pokebase.model;

/**
 * One row of the Collector table.
 * id is null for a collector that hasn't been inserted yet (the database assigns it).
 * cardsOwned and deckCount come from related tables; searches fill them in for display.
 */
public record Collector(Integer id, String username, String email, int cardsOwned, int deckCount) {

    /** For inserts and updates, where the counts don't matter. */
    public Collector(Integer id, String username, String email) {
        this(id, username, email, 0, 0);
    }
}
