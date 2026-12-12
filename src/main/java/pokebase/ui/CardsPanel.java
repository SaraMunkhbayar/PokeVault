package pokebase.ui;

import static pokebase.ui.ListTableModel.column;

import java.util.ArrayList;
import java.util.List;

import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextField;

import pokebase.dao.CardDao;
import pokebase.dao.CardSetDao;
import pokebase.model.Card;
import pokebase.model.CardSet;
import pokebase.model.Choices;

// Add, search, edit and delete cards in the catalog. Search can be narrowed by set and supertype. 
public class CardsPanel extends CrudPanel<Card> {

    private final CardDao dao = new CardDao();
    private final CardSetDao setDao = new CardSetDao();
    private final JComboBox<Option<String>> setFilter = new JComboBox<>();
    private final JComboBox<Option<String>> typeFilter = new JComboBox<>();
    private List<CardSet> sets = new ArrayList<>();
    private boolean reloadingFilters;

    public CardsPanel(StatusBar status) {
        super("Cards", "The card catalog: every card that collectors can own or put in decks.",
                "card", "cards", "Name, number or rarity", status, List.of(
                        column("Set", String.class, Card::setName),
                        column("#", String.class, Card::cardNumber),
                        column("Name", String.class, Card::cardName),
                        column("Supertype", String.class, Card::supertype),
                        column("Rarity", String.class, Card::rarity),
                        column("HP", Integer.class, Card::hp)));

        typeFilter.addItem(new Option<>(null, "All supertypes"));
        for (String type : Choices.SUPERTYPES) {
            typeFilter.addItem(new Option<>(type, type));
        }
        setFilter.addActionListener(e -> filterChanged());
        typeFilter.addActionListener(e -> filterChanged());
        addFilter("Set", setFilter);
        addFilter(null, typeFilter);
    }

    /** Each time the screen opens, reload the set list (someone may have added a set), then search. */
    @Override
    public void onShown() {
        Async.run(this, () -> setDao.search(""), loaded -> {
            sets = loaded;
            reloadSetFilter();
            refresh();
        });
    }

    private void reloadSetFilter() {
        String previous = selectedValue(setFilter);
        reloadingFilters = true;
        setFilter.removeAllItems();
        setFilter.addItem(new Option<>(null, "All sets"));
        for (CardSet set : sets) {
            setFilter.addItem(new Option<>(set.setId(), set.setName()));
        }
        if (previous != null) {
            Option.select(setFilter, id -> id.equals(previous)); // keep the user's choice
        }
        reloadingFilters = false;
    }

    private void filterChanged() {
        if (!reloadingFilters) {
            refresh();
        }
    }

    @Override
    protected Async.DbCall<List<Card>> prepareSearch() {
        String text = searchField.getText();
        String setId = selectedValue(setFilter);
        String supertype = selectedValue(typeFilter);
        return () -> dao.search(text, setId, supertype);
    }

    @Override
    protected Card showEditor(Card existing) {
        if (sets.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add a card set first, on the Card Sets screen.",
                    "No sets yet", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        boolean adding = existing == null;

        JComboBox<Option<CardSet>> set = new JComboBox<>();
        for (CardSet s : sets) {
            set.addItem(new Option<>(s, s.setName() + "  (" + s.setId() + ")"));
        }
        JTextField number = new JTextField(adding ? "" : existing.cardNumber(), 26);
        JTextField name = new JTextField(adding ? "" : existing.cardName(), 26);
        JComboBox<String> supertype = new JComboBox<>(Choices.SUPERTYPES.toArray(new String[0]));
        JComboBox<String> rarity = new JComboBox<>(Choices.RARITIES.toArray(new String[0]));
        rarity.setEditable(true); // suggestions, but any text is allowed
        JTextField hp = new JTextField(adding || existing.hp() == null ? "" : existing.hp().toString(), 26);

        if (adding) {
            String filteredSet = selectedValue(setFilter);
            if (filteredSet != null) {
                Option.select(set, s -> s.setId().equals(filteredSet)); // start in the set being browsed
            }
            rarity.setSelectedItem("");
        } else {
            Option.select(set, s -> s.setId().equals(existing.setId()));
            supertype.setSelectedItem(existing.supertype());
            rarity.setSelectedItem(existing.rarity() == null ? "" : existing.rarity());
        }

        FormDialog<Card> dialog = new FormDialog<>(this, adding ? "Add card" : "Edit card");
        dialog.addField("Set", set);
        dialog.addField("Number", number, "Required. Number printed on the card, like 025. Unique within the set.");
        dialog.addField("Name", name, "Required. Up to 100 characters.");
        dialog.addField("Supertype", supertype);
        dialog.addField("Rarity", rarity, "Optional. Pick one or type your own.");
        dialog.addField("HP", hp, "Pokémon only. Leave empty for Trainer and Energy cards.");

        return dialog.open(
                () -> {
                    CardSet chosenSet = Validate.selected(set, "set");
                    String type = Validate.chosen(supertype, "supertype");
                    Integer hitPoints = Validate.optionalPositiveInt(hp, "HP");
                    if (hitPoints != null && !type.equals(Choices.SUPERTYPES.get(0))) {
                        throw new Validate.Invalid("Only Pokémon cards have HP. Leave HP empty for "
                                + type + " cards.", hp);
                    }
                    return new Card(adding ? null : existing.id(), chosenSet.setId(),
                            Validate.required(number, "Number", 20),
                            Validate.required(name, "Name", 100),
                            type,
                            Validate.optionalTyped(rarity, "Rarity", 50),
                            hitPoints,
                            chosenSet.setName());
                },
                card -> {
                    if (adding) {
                        return dao.insert(card);
                    }
                    dao.update(card);
                    return card;
                });
    }

    @Override
    protected void deleteRecord(Card row) throws Exception {
        dao.delete(row.id());
    }

    @Override
    protected String describe(Card row) {
        return "card " + row.label();
    }

    private static String selectedValue(JComboBox<Option<String>> box) {
        Object item = box.getSelectedItem();
        return item instanceof Option<?> option ? (String) option.value() : null;
    }
}
