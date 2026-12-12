-- verify_sample_data.sql: checks the sample data and key constraints, then rolls everything back.
SET client_encoding = 'UTF8';

-- Run after loading the schema and sample data into an empty database.
BEGIN;

CREATE TEMP VIEW fixture_counts AS
SELECT 'Collector' AS relation, count(*) AS actual, 3 AS expected FROM Collector
UNION ALL SELECT 'CardSet', count(*), 2 FROM CardSet
UNION ALL SELECT 'Card', count(*), 6 FROM Card
UNION ALL SELECT 'UserInventory', count(*), 8 FROM UserInventory
UNION ALL SELECT 'Deck', count(*), 2 FROM Deck
UNION ALL SELECT 'DeckCard', count(*), 5 FROM DeckCard
UNION ALL SELECT 'TradeTransaction', count(*), 2 FROM TradeTransaction
UNION ALL SELECT 'TradeItem', count(*), 4 FROM TradeItem
UNION ALL SELECT 'PriceHistory', count(*), 4 FROM PriceHistory;

SELECT * FROM fixture_counts ORDER BY relation;

DO $verify$
BEGIN
    IF EXISTS (SELECT 1 FROM fixture_counts WHERE actual <> expected) THEN
        RAISE EXCEPTION 'Unexpected fixture counts';
    END IF;

    IF EXISTS (
        SELECT 1 FROM TradeTransaction trade
        LEFT JOIN TradeItem item USING (trade_id)
        GROUP BY trade.trade_id
        HAVING count(*) FILTER (WHERE item.providing_collector_id = trade.sender_id) = 0
            OR count(*) FILTER (WHERE item.providing_collector_id = trade.receiver_id) = 0
            OR bool_or(item.providing_collector_id NOT IN (trade.sender_id, trade.receiver_id))
    ) THEN
        RAISE EXCEPTION 'Trade items do not cover exactly the two parties';
    END IF;

    IF EXISTS (
        SELECT inventory_id
        FROM TradeItem JOIN TradeTransaction USING (trade_id)
        WHERE status = 'pending'
        GROUP BY inventory_id HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'A copy appears in multiple pending trades';
    END IF;

    IF EXISTS (
        SELECT 1 FROM TradeItem item
        JOIN TradeTransaction trade USING (trade_id)
        JOIN UserInventory inventory USING (inventory_id)
        WHERE (trade.status = 'pending' AND inventory.collector_id <> item.providing_collector_id)
           OR (trade.status = 'accepted' AND inventory.collector_id <>
               CASE WHEN item.providing_collector_id = trade.sender_id
                    THEN trade.receiver_id ELSE trade.sender_id END)
    ) THEN
        RAISE EXCEPTION 'Trade ownership does not match the fixture state';
    END IF;
END
$verify$;

SELECT owner.username, card.card_name, inventory.condition
FROM UserInventory inventory
JOIN Collector owner USING (collector_id)
JOIN Card card USING (card_id)
WHERE inventory.is_for_trade
ORDER BY owner.username, card.card_name;

SELECT deck.deck_name, card.card_name, entry.quantity AS required, count(copy.inventory_id) AS owned
FROM DeckCard entry
JOIN Deck deck USING (deck_id)
JOIN Card card USING (card_id)
LEFT JOIN UserInventory copy ON copy.card_id = entry.card_id AND copy.collector_id = deck.collector_id
GROUP BY deck.deck_name, card.card_name, entry.quantity
ORDER BY deck.deck_name, card.card_name;

SELECT recorded_at::date AS observed_on, price_usd
FROM PriceHistory JOIN Card USING (card_id)
WHERE set_id = 'demo-field' AND card_number = '001'
ORDER BY recorded_at;

DO $constraints$
BEGIN
    BEGIN
        INSERT INTO Card (set_id, card_number, card_name) VALUES ('demo-field', '001', 'Duplicate');
        RAISE EXCEPTION 'Duplicate card number was accepted';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'PASS 23505 duplicate card number within set';
    END;

    BEGIN
        INSERT INTO UserInventory (collector_id, card_id)
        SELECT collector_id, -1 FROM Collector WHERE username = 'ash_demo';
        RAISE EXCEPTION 'Missing card foreign key was accepted';
    EXCEPTION WHEN foreign_key_violation THEN
        RAISE NOTICE 'PASS 23503 non-existent inventory card';
    END;

    BEGIN
        UPDATE DeckCard SET quantity = 0;
        RAISE EXCEPTION 'Zero deck quantity was accepted';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS 23514 zero deck quantity';
    END;

    BEGIN
        UPDATE TradeTransaction SET completed_at = NULL WHERE status = 'accepted';
        RAISE EXCEPTION 'Accepted trade without completion timestamp was accepted';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'PASS 23514 accepted trade without completion timestamp';
    END;
END
$constraints$;

ROLLBACK;
