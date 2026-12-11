package pokebase.db;

import java.sql.SQLException;
import java.util.Map;

import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;

/**
 * Turns database errors into messages a user can act on.
 * Every error dialog in the GUI should show friendlyMessage(e), never the raw exception.
 * Owner: database/data-layer lead. Add a message here whenever a new constraint shows up in testing.
 */
public final class DbErrors {

    /** Unique and check constraints, by the name PostgreSQL gave them. */
    private static final Map<String, String> CONSTRAINT_MESSAGES = Map.ofEntries(
            Map.entry("collector_username_key", "That username is already taken."),
            Map.entry("collector_email_key", "That email address is already used by another collector."),
            Map.entry("collector_email_check", "Enter a valid email address, like name@example.com."),
            Map.entry("cardset_series_set_name_key", "A set with that name already exists in this series."),
            Map.entry("cardset_printed_total_check", "The printed total must be greater than 0."),
            Map.entry("card_set_id_card_number_key", "That card number already exists in this set."),
            Map.entry("card_hp_check", "HP must be greater than 0, or left empty."),
            Map.entry("card_supertype_check", "Supertype must be Pokémon, Trainer or Energy."),
            Map.entry("userinventory_condition_check", "Pick a condition from the list."),
            Map.entry("userinventory_purchase_price_check", "Purchase price can't be negative."),
            Map.entry("deck_collector_id_deck_name_key", "This collector already has a deck with that name."),
            Map.entry("deck_deck_name_check", "Deck name can't be blank."),
            Map.entry("deckcard_quantity_check", "Card quantity must be at least 1."),
            Map.entry("pricehistory_card_id_price_source_recorded_at_key",
                    "A price from that source at that time is already recorded for this card."),
            Map.entry("pricehistory_price_usd_check", "Price can't be negative."));

    /** Foreign keys that block a DELETE, explained from the user's side. */
    private static final Map<String, String> DELETE_BLOCKED_MESSAGES = Map.ofEntries(
            Map.entry("userinventory_collector_id_fkey",
                    "This collector still owns cards. Remove them from their collection before deleting the collector."),
            Map.entry("tradetransaction_sender_id_fkey", "This collector is part of a trade, so they can't be deleted."),
            Map.entry("tradetransaction_receiver_id_fkey", "This collector is part of a trade, so they can't be deleted."),
            Map.entry("card_set_id_fkey", "This set still has cards. Delete its cards first."),
            Map.entry("userinventory_card_id_fkey", "Collectors still own copies of this card, so it can't be deleted."),
            Map.entry("deckcard_card_id_fkey", "This card is used in a deck. Remove it from the deck first."),
            Map.entry("pricehistory_card_id_fkey", "This card has price history, so it can't be deleted."),
            Map.entry("tradeitem_inventory_id_fkey", "This copy is part of a trade, so it can't be removed."));

    private DbErrors() {
    }

    public static String friendlyMessage(SQLException e) {
        String state = e.getSQLState();
        if (state == null) {
            return e.getMessage(); // Our own errors, e.g. a missing db.properties
        }

        String constraint = constraintName(e);
        boolean deleteBlocked = String.valueOf(e.getMessage()).contains("is still referenced");
        if (constraint != null) {
            if (deleteBlocked && DELETE_BLOCKED_MESSAGES.containsKey(constraint)) {
                return DELETE_BLOCKED_MESSAGES.get(constraint);
            }
            if (CONSTRAINT_MESSAGES.containsKey(constraint)) {
                return CONSTRAINT_MESSAGES.get(constraint);
            }
        }

        switch (state) {
            case "23505":
                return "That value already exists, and it has to be unique.";
            case "23503":
                return deleteBlocked
                        ? "This record can't be deleted because other records still use it."
                        : "That refers to a record that no longer exists. Refresh and try again.";
            case "23514":
                return "One of the values isn't allowed. Check what you entered.";
            case "23502":
                return "A required field is empty.";
            case "22001":
                return "One of the values is too long.";
            case "22P02":
            case "22003":
            case "22007":
            case "22008":
                return "One of the values isn't in the right format.";
            case "28P01":
            case "28000":
                return "PostgreSQL rejected the login. Check db.user and db.password in db.properties.";
            case "3D000":
                return "The database named in db.url doesn't exist. Create it and run sql/setup.sql (see README).";
            case "42P01":
                return "A table is missing. Run sql/setup.sql to rebuild the database.";
            default:
                if (state.startsWith("08")) {
                    return "Can't reach the database. Is PostgreSQL running, and is db.url in db.properties correct?";
                }
                return "The database reported an error: " + firstLine(e.getMessage());
        }
    }

    private static String constraintName(SQLException e) {
        if (e instanceof PSQLException pgError) {
            ServerErrorMessage details = pgError.getServerErrorMessage();
            if (details != null) {
                return details.getConstraint();
            }
        }
        return null;
    }

    private static String firstLine(String text) {
        if (text == null) {
            return "(no details)";
        }
        int newline = text.indexOf('\n');
        return newline < 0 ? text : text.substring(0, newline);
    }
}
