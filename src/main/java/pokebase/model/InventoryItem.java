package pokebase.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InventoryItem(Integer id, int collectorId, int cardId, String condition,
        BigDecimal purchasePrice, LocalDate acquisitionDate, boolean forTrade,
        String ownerUsername, String cardName, String setName, String cardNumber) {

    public InventoryItem withId(int newId) {
        return new InventoryItem(newId, collectorId, cardId, condition, purchasePrice, acquisitionDate,
                forTrade, ownerUsername, cardName, setName, cardNumber);
    }

    /** e.g. "ash_demo's Pikachu (Near Mint)" */
    public String describe() {
        return ownerUsername + "'s " + cardName + (condition != null ? " (" + condition + ")" : "");
    }
}
