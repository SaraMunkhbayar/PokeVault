package pokebase.model;

import java.util.List;

public final class Choices {

    /** "é" is the accented e in "Pokémon", written as an escape so file encoding can't break it. */
    public static final List<String> SUPERTYPES = List.of("Pokémon", "Trainer", "Energy");

    public static final List<String> CONDITIONS = List.of(
            "Mint", "Near Mint", "Lightly Played", "Moderately Played", "Heavily Played", "Damaged");

    /** Suggestions only: rarity is free text in the schema, so the dropdown also accepts typing. */
    public static final List<String> RARITIES = List.of(
            "Common", "Uncommon", "Rare", "Rare Holo", "Double Rare", "Ultra Rare",
            "Illustration Rare", "Special Illustration Rare", "Hyper Rare", "Promo");

    private Choices() {
    }
}
