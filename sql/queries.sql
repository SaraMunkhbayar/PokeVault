-- Report 1: Cards available for trade with owner and set details
-- Joining multiple relations
SELECT U.inventory_id, C.username, P.card_name, S.set_name, U.condition
FROM UserInventory U
JOIN Collector C
    ON U.collector_id = C.collector_id
JOIN Card P
    ON U.card_id = P.card_id
JOIN CardSet S
    ON P.set_id = S.set_id
WHERE U.is_for_trade = TRUE
ORDER BY P.card_name, C.username, U.inventory_id;

-- Report 2: Physical card count and recorded purchase cost per collector
-- Using function COUNT, SUM
SELECT C.collector_id, C.username,
       COUNT(U.inventory_id) AS total_cards,
       SUM(U.purchase_price) AS total_purchase_cost
FROM Collector C
LEFT JOIN UserInventory U
    ON C.collector_id = U.collector_id
GROUP BY C.collector_id, C.username
ORDER BY total_purchase_cost DESC NULLS LAST, C.collector_id;

-- Report 3: Cards missing from a selected collector's collection
-- Involving subquery
SELECT P.card_id, P.card_name, S.set_name, P.card_number
FROM Card P
JOIN CardSet S
    ON P.set_id = S.set_id
WHERE NOT EXISTS (
    SELECT *
    FROM UserInventory U
    JOIN Collector C
        ON U.collector_id = C.collector_id
    WHERE C.username = 'ash_demo'
      AND U.card_id = P.card_id
)
ORDER BY S.set_name, P.card_number;

-- Report 4: Collectors who own at least one card from every set
-- Involving complex condition across all related records
SELECT C.collector_id, C.username
FROM Collector C
WHERE EXISTS (
    SELECT *
    FROM CardSet
)
AND NOT EXISTS (
    SELECT *
    FROM CardSet S
    WHERE NOT EXISTS (
        SELECT *
        FROM UserInventory U
        JOIN Card P
            ON U.card_id = P.card_id
        WHERE U.collector_id = C.collector_id
          AND P.set_id = S.set_id
    )
)
ORDER BY C.username;

-- Report 5: Top 10 cards by latest price from the demo source
-- Ordering cards by highest latest price
SELECT C.card_name, S.set_name, P.price_usd
FROM Card C
JOIN CardSet S
    ON C.set_id = S.set_id
JOIN PriceHistory P
    ON C.card_id = P.card_id
WHERE P.price_source = 'Synthetic demo feed'
  AND P.price_usd IS NOT NULL
  AND P.recorded_at = (
      SELECT MAX(P2.recorded_at)
      FROM PriceHistory P2
      WHERE P2.card_id = P.card_id
        AND P2.price_source = P.price_source
  )
ORDER BY P.price_usd DESC, C.card_id
LIMIT 10;

-- Report 6: Set completion for a selected collector
-- Percentage of each printed set owned
SELECT S.set_id, S.set_name,
       COUNT(DISTINCT U.card_id) AS distinct_cards_owned,
       S.printed_total,
       ROUND( 100.0 * COUNT(DISTINCT U.card_id) / S.printed_total, 2) AS completion_percentage
FROM CardSet S
LEFT JOIN Card P
    ON P.set_id = S.set_id
LEFT JOIN UserInventory U
    ON U.card_id = P.card_id
   AND U.collector_id = (
       SELECT C.collector_id
       FROM Collector C
       WHERE C.username = 'ash_demo'
   )
GROUP BY S.set_id, S.set_name, S.printed_total
ORDER BY S.set_name;