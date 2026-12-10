-- reset.sql: WIPES ALL POKEBASE TABLES AND DATA so the database can be rebuilt from scratch.
-- Only ever run this against your own local development database.
SET client_encoding = 'UTF8';

DROP TABLE IF EXISTS
    TradeItem,
    DeckCard,
    PriceHistory,
    TradeTransaction,
    Deck,
    UserInventory,
    Card,
    CardSet,
    Collector
CASCADE;
