package pokebase.model;

public record Collector(Integer id, String username, String email, int cardsOwned, int deckCount) {
    
    public Collector(Integer id, String username, String email) {
        this(id, username, email, 0, 0);
    }
}
