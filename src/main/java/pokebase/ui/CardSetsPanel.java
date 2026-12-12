package pokebase.ui;

import static pokebase.ui.ListTableModel.column;

import java.time.LocalDate;
import java.util.List;

import javax.swing.JTextField;

import pokebase.dao.CardSetDao;
import pokebase.model.CardSet;

// Add, search, edit and delete card sets
public class CardSetsPanel extends CrudPanel<CardSet> {

    private final CardSetDao dao = new CardSetDao();

    public CardSetsPanel(StatusBar status) {
        super("Card Sets", "Expansions that cards are printed in.",
                "set", "sets", "Set ID, name or series", status, List.of(
                        column("Set ID", String.class, CardSet::setId),
                        column("Name", String.class, CardSet::setName),
                        column("Series", String.class, CardSet::series),
                        column("Released", LocalDate.class, CardSet::releaseDate),
                        column("Printed total", Integer.class, CardSet::printedTotal),
                        column("Cards in catalog", Integer.class, CardSet::cardCount)));
    }

    @Override
    protected Async.DbCall<List<CardSet>> prepareSearch() {
        String text = searchField.getText();
        return () -> dao.search(text);
    }

    @Override
    protected CardSet showEditor(CardSet existing) {
        boolean adding = existing == null;
        JTextField setId = new JTextField(adding ? "" : existing.setId(), 26);
        JTextField name = new JTextField(adding ? "" : existing.setName(), 26);
        JTextField series = new JTextField(adding || existing.series() == null ? "" : existing.series(), 26);
        JTextField released = new JTextField(
                adding || existing.releaseDate() == null ? "" : existing.releaseDate().toString(), 26);
        JTextField printedTotal = new JTextField(
                adding || existing.printedTotal() == null ? "" : existing.printedTotal().toString(), 26);

        // Cards refer to sets by set ID, so the ID can't change once the set exists.
        setId.setEnabled(adding);

        FormDialog<CardSet> dialog = new FormDialog<>(this, adding ? "Add set" : "Edit set");
        dialog.addField("Set ID", setId, adding
                ? "Required. Short code like sv8: letters, numbers, - . _ only."
                : "Can't be changed because cards refer to it.");
        dialog.addField("Name", name, "Required. Up to 100 characters.");
        dialog.addField("Series", series, "Optional, like Scarlet & Violet.");
        dialog.addField("Release date", released, "Optional, as YYYY-MM-DD.");
        dialog.addField("Printed total", printedTotal, "Optional. Number of cards printed in the set.");

        return dialog.open(
                () -> {
                    String id = Validate.required(setId, "Set ID", 30);
                    if (!id.matches("[A-Za-z0-9._-]+")) {
                        throw new Validate.Invalid(
                                "Set ID can only use letters, numbers, dashes, dots and underscores (no spaces).",
                                setId);
                    }
                    return new CardSet(id,
                            Validate.required(name, "Name", 100),
                            Validate.optional(series, "Series", 100),
                            Validate.optionalDate(released, "Release date"),
                            Validate.optionalPositiveInt(printedTotal, "Printed total"));
                },
                set -> {
                    if (adding) {
                        dao.insert(set);
                    } else {
                        dao.update(set);
                    }
                    return set;
                });
    }

    @Override
    protected void deleteRecord(CardSet row) throws Exception {
        dao.delete(row.setId());
    }

    @Override
    protected String describe(CardSet row) {
        return "set " + row.setName();
    }
}
