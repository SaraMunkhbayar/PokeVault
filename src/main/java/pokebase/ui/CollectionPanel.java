package pokebase.ui;

import static pokebase.ui.ListTableModel.column;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import pokebase.dao.CardDao;
import pokebase.dao.CollectorDao;
import pokebase.dao.InventoryDao;
import pokebase.model.Card;
import pokebase.model.Choices;
import pokebase.model.Collector;
import pokebase.model.InventoryItem;

// The copies each collector owns. Searches across four tables (copy, owner, card, set),

public class CollectionPanel extends CrudPanel<InventoryItem> {

    private final InventoryDao dao = new InventoryDao();
    private final CollectorDao collectorDao = new CollectorDao();
    private final CardDao cardDao = new CardDao();
    private final JComboBox<Option<Collector>> ownerFilter = new JComboBox<>();
    private final JCheckBox forTradeOnly = new JCheckBox("For trade only");
    private List<Collector> collectors = new ArrayList<>();
    private List<Card> cards = new ArrayList<>();
    private boolean reloadingFilters;

    public CollectionPanel(StatusBar status) {
        super("Collection", "Every physical copy a collector owns, with its condition and what they paid.",
                "copy", "copies", "Card or set name", status, List.of(
                        column("Owner", String.class, InventoryItem::ownerUsername),
                        column("Card", String.class, InventoryItem::cardName),
                        column("Set", String.class, InventoryItem::setName),
                        column("#", String.class, InventoryItem::cardNumber),
                        column("Condition", String.class, InventoryItem::condition),
                        column("Paid", BigDecimal.class, InventoryItem::purchasePrice),
                        column("Acquired", LocalDate.class, InventoryItem::acquisitionDate),
                        column("For trade", Boolean.class, InventoryItem::forTrade)));

        ownerFilter.addActionListener(e -> {
            if (!reloadingFilters) {
                refresh();
            }
        });
        forTradeOnly.addActionListener(e -> refresh());
        addFilter("Owner", ownerFilter);
        addFilter(null, forTradeOnly);
    }

    /** Reload the collectors and cards for the dropdowns, then search. */
    @Override
    public void onShown() {
        record Lookups(List<Collector> collectors, List<Card> cards) {
        }
        Async.run(this, () -> new Lookups(collectorDao.search(""), cardDao.listAll()), loaded -> {
            collectors = loaded.collectors();
            cards = loaded.cards();
            reloadOwnerFilter();
            refresh();
        });
    }

    private void reloadOwnerFilter() {
        Collector previous = selectedOwner();
        reloadingFilters = true;
        ownerFilter.removeAllItems();
        ownerFilter.addItem(new Option<>(null, "All collectors"));
        for (Collector collector : collectors) {
            ownerFilter.addItem(new Option<>(collector, collector.username()));
        }
        if (previous != null) {
            Option.select(ownerFilter, c -> c.id().equals(previous.id())); // keep the user's choice
        }
        reloadingFilters = false;
    }

    private Collector selectedOwner() {
        Object item = ownerFilter.getSelectedItem();
        return item instanceof Option<?> option ? (Collector) option.value() : null;
    }

    @Override
    protected Async.DbCall<List<InventoryItem>> prepareSearch() {
        Collector owner = selectedOwner();
        Integer ownerId = owner == null ? null : owner.id();
        String text = searchField.getText();
        boolean tradeOnly = forTradeOnly.isSelected();
        return () -> dao.search(ownerId, text, tradeOnly);
    }

    @Override
    protected InventoryItem showEditor(InventoryItem existing) {
        if (collectors.isEmpty() || cards.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "You need at least one collector and one card in the catalog before adding copies.",
                    "Nothing to add yet", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        boolean adding = existing == null;

        JComboBox<Option<Collector>> owner = new JComboBox<>();
        for (Collector collector : collectors) {
            owner.addItem(new Option<>(collector, collector.username()));
        }
        JComboBox<Option<Card>> card = new JComboBox<>();
        for (Card c : cards) {
            card.addItem(new Option<>(c, c.label()));
        }
        JComboBox<String> condition = new JComboBox<>(Choices.CONDITIONS.toArray(new String[0]));
        JTextField paid = new JTextField(adding || existing.purchasePrice() == null
                ? "" : existing.purchasePrice().toPlainString(), 26);
        JTextField acquired = new JTextField(adding ? LocalDate.now().toString()
                : existing.acquisitionDate() == null ? "" : existing.acquisitionDate().toString(), 26);
        JCheckBox forTrade = new JCheckBox("Offer this copy to other collectors");

        if (adding) {
            Collector filtered = selectedOwner();
            if (filtered != null) {
                Option.select(owner, c -> c.id().equals(filtered.id())); // start with the owner being browsed
            }
            condition.setSelectedItem("Near Mint");
        } else {
            Option.select(owner, c -> c.id() == existing.collectorId());
            Option.select(card, c -> c.id() == existing.cardId());
            condition.setSelectedItem(existing.condition());
            forTrade.setSelected(existing.forTrade());
            // Ownership only changes through trades, and a copy is always the same card.
            owner.setEnabled(false);
            card.setEnabled(false);
        }

        FormDialog<InventoryItem> dialog = new FormDialog<>(this, adding ? "Add copy to a collection" : "Edit copy");
        dialog.addField("Owner", owner, adding ? null : "Changes only through trades.");
        dialog.addField("Card", card);
        dialog.addField("Condition", condition);
        dialog.addField("Paid ($)", paid, "Optional, like 2.50.");
        dialog.addField("Acquired", acquired, "Optional, as YYYY-MM-DD. Can't be in the future.");
        dialog.addField("", forTrade);

        return dialog.open(
                () -> {
                    Collector chosenOwner = Validate.selected(owner, "collector");
                    Card chosenCard = Validate.selected(card, "card");
                    LocalDate date = Validate.optionalDate(acquired, "Acquired");
                    if (date != null && date.isAfter(LocalDate.now())) {
                        throw new Validate.Invalid("The acquired date can't be in the future.", acquired);
                    }
                    return new InventoryItem(adding ? null : existing.id(),
                            chosenOwner.id(), chosenCard.id(),
                            Validate.chosen(condition, "condition"),
                            Validate.optionalMoney(paid, "Paid"),
                            date,
                            forTrade.isSelected(),
                            chosenOwner.username(), chosenCard.cardName(), chosenCard.setName(),
                            chosenCard.cardNumber());
                },
                item -> {
                    if (adding) {
                        return dao.insert(item);
                    }
                    dao.update(item);
                    return item;
                });
    }

    @Override
    protected void deleteRecord(InventoryItem row) throws Exception {
        dao.delete(row.id());
    }

    @Override
    protected String describe(InventoryItem row) {
        return row.describe();
    }
}
