package pokebase.ui;

import static pokebase.ui.ListTableModel.column;

import java.util.List;

import javax.swing.JTextField;

import pokebase.dao.CollectorDao;
import pokebase.model.Collector;

/** Add, search, edit and delete collectors. The simplest screen: copy this pattern for new ones. */
public class CollectorsPanel extends CrudPanel<Collector> {

    private final CollectorDao dao = new CollectorDao();

    public CollectorsPanel(StatusBar status) {
        super("Collectors", "People who own cards, build decks and trade with each other.",
                "collector", "collectors", "Username or email", status, List.of(
                        column("ID", Integer.class, Collector::id),
                        column("Username", String.class, Collector::username),
                        column("Email", String.class, Collector::email),
                        column("Cards owned", Integer.class, Collector::cardsOwned),
                        column("Decks", Integer.class, Collector::deckCount)));
    }

    @Override
    protected Async.DbCall<List<Collector>> prepareSearch() {
        String text = searchField.getText();
        return () -> dao.search(text);
    }

    @Override
    protected Collector showEditor(Collector existing) {
        boolean adding = existing == null;
        JTextField username = new JTextField(adding ? "" : existing.username(), 26);
        JTextField email = new JTextField(adding ? "" : existing.email(), 26);

        FormDialog<Collector> dialog = new FormDialog<>(this, adding ? "Add collector" : "Edit collector");
        dialog.addField("Username", username, "Required. Up to 50 characters, and no one else can have it.");
        dialog.addField("Email", email, "Required, like name@example.com. Must also be unique.");

        return dialog.open(
                () -> new Collector(adding ? null : existing.id(),
                        Validate.required(username, "Username", 50),
                        Validate.email(email, 255)),
                collector -> {
                    if (adding) {
                        return dao.insert(collector);
                    }
                    dao.update(collector);
                    return collector;
                });
    }

    @Override
    protected void deleteRecord(Collector row) throws Exception {
        dao.delete(row.id());
    }

    @Override
    protected String describe(Collector row) {
        return "collector " + row.username();
    }

    @Override
    protected String deleteWarning(Collector row) {
        int decks = row.deckCount();
        return decks == 0 ? null : "Their " + decks + (decks == 1 ? " deck" : " decks") + " will be deleted too.";
    }
}
