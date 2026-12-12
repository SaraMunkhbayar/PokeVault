-- indexes.sql: performance indexes (Part E). Owner: queries/indexing lead.
-- Add each index here only after its EXPLAIN ANALYZE before/after results are saved in sql/perf/results/.

SET client_encoding = 'UTF8';

-- Report 1: the partial index reduced the median execution time from 6.734 ms to 0.226 ms.
CREATE INDEX test_inventory_trade ON UserInventory (card_id) WHERE is_for_trade;

-- Report 5: the planner used this experimental index, but timings overlapped.
CREATE INDEX test_price_source_card_date ON PriceHistory (price_source, card_id, recorded_at DESC);
