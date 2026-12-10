package pokebase.model;

/**
 * One row of the Collector table.
 * id is null for a collector that hasn't been inserted yet (the database assigns it).
 */
public record Collector(Integer id, String username, String email) {
}
