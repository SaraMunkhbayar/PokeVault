-- 03_sample_data.sql
SET client_encoding = 'UTF8';

-- Hand-authored synthetic data for a freshly created Pokébase schema.
INSERT INTO Collector (username, email) VALUES
    ('ash_demo', 'ash@example.com'),
    ('misty_demo', 'misty@example.com'),
    ('brock_demo', 'brock@example.com');

INSERT INTO CardSet (set_id, set_name, series, release_date, printed_total) VALUES
    ('demo-field', 'Field Studies', 'Pokebase Demo', '2025-01-10', 6),
    ('demo-coast', 'Coastal Trails', 'Pokebase Demo', '2025-06-12', 6);

INSERT INTO Card (set_id, card_number, card_name, rarity, supertype, hp) VALUES
    ('demo-field', '001', 'Pikachu', 'Common', 'Pokémon', 60),
    ('demo-field', '002', 'Bulbasaur', 'Common', 'Pokémon', 70),
    ('demo-field', '003', 'Trail Map', 'Uncommon', 'Trainer', NULL),
    ('demo-coast', '001', 'Squirtle', 'Common', 'Pokémon', 60),
    ('demo-coast', '002', 'Water Energy', 'Common', 'Energy', NULL),
    ('demo-coast', '003', 'Lapras', 'Rare', 'Pokémon', 120);

INSERT INTO UserInventory
    (collector_id, card_id, condition, purchase_price, acquisition_date, is_for_trade)
SELECT owner.collector_id, card.card_id, seed.grade, seed.cost,
       seed.acquired::date, seed.for_trade
FROM (VALUES
    ('ash_demo',   'demo-field', '001', 'Near Mint',      2.50, '2025-07-01', true),
    ('ash_demo',   'demo-field', '001', 'Lightly Played', 1.10, '2025-07-02', false),
    ('ash_demo',   'demo-coast', '003', 'Near Mint',      5.40, '2025-07-03', false),
    ('misty_demo', 'demo-coast', '001', 'Mint',           3.00, '2025-07-01', true),
    ('misty_demo', 'demo-coast', '002', 'Near Mint',      0.25, '2025-07-02', false),
    ('misty_demo', 'demo-field', '003', 'Lightly Played', 0.75, '2025-07-04', false),
    ('brock_demo', 'demo-field', '002', 'Damaged',        0.20, '2025-07-05', false),
    ('brock_demo', 'demo-coast', '002', 'Near Mint',      0.25, '2025-07-06', true)
) AS seed (username, set_id, card_number, grade, cost, acquired, for_trade)
JOIN Collector owner ON owner.username = seed.username
JOIN Card card ON (card.set_id, card.card_number) = (seed.set_id, seed.card_number);

INSERT INTO Deck (collector_id, deck_name, created_date)
SELECT owner.collector_id, seed.deck_name, DATE '2025-07-10'
FROM (VALUES ('ash_demo', 'Field Practice'), ('misty_demo', 'Coast Practice'))
    AS seed (username, deck_name)
JOIN Collector owner ON owner.username = seed.username;

INSERT INTO DeckCard (deck_id, card_id, quantity)
SELECT deck.deck_id, card.card_id, seed.quantity
FROM (VALUES
    ('ash_demo', 'Field Practice', 'demo-field', '001', 2),
    ('ash_demo', 'Field Practice', 'demo-field', '003', 1),
    ('misty_demo', 'Coast Practice', 'demo-field', '003', 1),
    ('misty_demo', 'Coast Practice', 'demo-coast', '001', 1),
    ('misty_demo', 'Coast Practice', 'demo-coast', '002', 2)
) AS seed (username, deck_name, set_id, card_number, quantity)
JOIN Collector owner ON owner.username = seed.username
JOIN Deck deck ON (deck.collector_id, deck.deck_name) = (owner.collector_id, seed.deck_name)
JOIN Card card ON (card.set_id, card.card_number) = (seed.set_id, seed.card_number);

INSERT INTO PriceHistory (card_id, recorded_at, price_usd, price_source)
SELECT card.card_id, seed.observed::timestamp, seed.price, 'Synthetic demo feed'
FROM (VALUES
    ('demo-field', '001', '2025-07-01', 2.20),
    ('demo-field', '001', '2025-07-08', 2.50),
    ('demo-field', '001', '2025-07-15', 2.40),
    ('demo-coast', '003', '2025-07-15', 5.75)
) AS seed (set_id, card_number, observed, price)
JOIN Card card ON (card.set_id, card.card_number) = (seed.set_id, seed.card_number);

INSERT INTO TradeTransaction (sender_id, receiver_id, status, created_at, completed_at)
SELECT sender.collector_id, receiver.collector_id, seed.status,
       seed.created::timestamp, seed.completed::timestamp
FROM (VALUES
    ('ash_demo', 'misty_demo', 'pending',  '2025-07-15 10:00', NULL),
    ('ash_demo', 'brock_demo', 'accepted', '2025-07-11 09:00', '2025-07-12 14:00')
) AS seed (sender, receiver, status, created, completed)
JOIN Collector sender ON sender.username = seed.sender
JOIN Collector receiver ON receiver.username = seed.receiver;

-- The accepted trade retains each original provider and shows the new owners.
INSERT INTO TradeItem (trade_id, inventory_id, providing_collector_id)
SELECT trade.trade_id, inventory.inventory_id, provider.collector_id
FROM (VALUES
    ('2025-07-15 10:00', 'ash_demo',   'ash_demo',   'demo-field', '001', '2025-07-01'),
    ('2025-07-15 10:00', 'misty_demo', 'misty_demo', 'demo-coast', '001', '2025-07-01'),
    ('2025-07-11 09:00', 'ash_demo',   'brock_demo', 'demo-field', '002', '2025-07-05'),
    ('2025-07-11 09:00', 'brock_demo', 'ash_demo',   'demo-coast', '003', '2025-07-03')
) AS seed (created, provider, current_owner, set_id, card_number, acquired)
JOIN Collector provider ON provider.username = seed.provider
JOIN Collector owner ON owner.username = seed.current_owner
JOIN Card card ON (card.set_id, card.card_number) = (seed.set_id, seed.card_number)
JOIN UserInventory inventory ON inventory.collector_id = owner.collector_id
    AND inventory.card_id = card.card_id AND inventory.acquisition_date = seed.acquired::date
JOIN TradeTransaction trade ON trade.created_at = seed.created::timestamp
    AND trade.sender_id = (SELECT collector_id FROM Collector WHERE username = 'ash_demo');
