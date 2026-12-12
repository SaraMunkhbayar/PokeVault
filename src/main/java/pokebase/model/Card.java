package pokebase.model;

public record Card(Integer id, String setId, String cardNumber, String cardName, String supertype,
        String rarity, Integer hp, String setName) {

    /** For inserts and updates, where the set name doesn't matter. */
    public Card(Integer id, String setId, String cardNumber, String cardName, String supertype,
            String rarity, Integer hp) {
        this(id, setId, cardNumber, cardName, supertype, rarity, hp, null);
    }

    public Card withId(int newId) {
        return new Card(newId, setId, cardNumber, cardName, supertype, rarity, hp, setName);
    }

    /** How a card appears in dropdowns, e.g. "Pikachu (Field Studies #001)". */
    public String label() {
        return cardName + " (" + (setName != null ? setName : setId) + " #" + cardNumber + ")";
    }
}
