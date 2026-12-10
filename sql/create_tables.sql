SET client_encoding = 'UTF8';

CREATE TABLE Collector (
    collector_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE,
    CHECK (email ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$')
);

CREATE TABLE CardSet (
    set_id VARCHAR(30) PRIMARY KEY,
    set_name VARCHAR(100) NOT NULL,
    series VARCHAR(100),
    release_date DATE,
    printed_total INTEGER CHECK (printed_total > 0),
    UNIQUE (series, set_name)
);

CREATE TABLE Card (
    card_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_name VARCHAR(100) NOT NULL,
    card_number VARCHAR(20) NOT NULL,
    rarity VARCHAR(50),
    hp INTEGER,
    supertype VARCHAR(50),
    set_id VARCHAR(30) NOT NULL,
    FOREIGN KEY (set_id) REFERENCES CardSet(set_id),
    UNIQUE (set_id, card_number),
    CHECK (hp IS NULL OR hp > 0),
    CHECK (supertype IN ('Pokémon', 'Trainer', 'Energy'))
);

CREATE TABLE UserInventory (
    inventory_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    collector_id INTEGER NOT NULL,
    card_id INTEGER NOT NULL,
    condition VARCHAR(30),
    CHECK (condition IN (
        'Mint',
        'Near Mint',
        'Lightly Played',
        'Moderately Played',
        'Heavily Played',
        'Damaged'
    )),
    purchase_price NUMERIC(10,2) CHECK (purchase_price >= 0),
    acquisition_date DATE,
    is_for_trade BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (collector_id) REFERENCES Collector(collector_id),
    FOREIGN KEY (card_id) REFERENCES Card(card_id)
);

CREATE TABLE Deck (
    deck_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    collector_id INTEGER NOT NULL,
    deck_name VARCHAR(100) NOT NULL,
    created_date DATE,
    FOREIGN KEY (collector_id) REFERENCES Collector(collector_id) ON DELETE CASCADE,
    UNIQUE (collector_id, deck_name),
    CHECK (LENGTH(TRIM(deck_name)) > 0)
);

CREATE TABLE TradeTransaction (
    trade_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sender_id INTEGER NOT NULL,
    receiver_id INTEGER NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    CHECK (sender_id <> receiver_id),
    FOREIGN KEY (sender_id) REFERENCES Collector(collector_id),
    FOREIGN KEY (receiver_id) REFERENCES Collector(collector_id),
    CHECK (status IN ('pending', 'accepted', 'rejected', 'cancelled')),
    CHECK (
        (status = 'accepted' AND completed_at IS NOT NULL)
        OR
        (status <> 'accepted' AND completed_at IS NULL)
    ),
    CHECK (completed_at IS NULL OR completed_at >= created_at)
);

CREATE TABLE PriceHistory (
    price_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    card_id INTEGER NOT NULL,
    recorded_at TIMESTAMP NOT NULL,
    price_source VARCHAR(100),
    price_usd NUMERIC(10,2) CHECK (price_usd >= 0),
    FOREIGN KEY (card_id) REFERENCES Card(card_id),
    UNIQUE (card_id, price_source, recorded_at),
    CHECK (price_source IS NOT NULL AND LENGTH(TRIM(price_source)) > 0)
);

CREATE TABLE DeckCard (
    deck_id INTEGER NOT NULL,
    card_id INTEGER NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (deck_id, card_id),
    FOREIGN KEY (deck_id) REFERENCES Deck(deck_id) ON DELETE CASCADE,
    FOREIGN KEY (card_id) REFERENCES Card(card_id)
);

CREATE TABLE TradeItem (
    trade_id INTEGER NOT NULL,
    inventory_id INTEGER NOT NULL,
    providing_collector_id INTEGER NOT NULL,
    PRIMARY KEY (trade_id, inventory_id),
    FOREIGN KEY (trade_id) REFERENCES TradeTransaction(trade_id),
    FOREIGN KEY (inventory_id) REFERENCES UserInventory(inventory_id),
    FOREIGN KEY (providing_collector_id) REFERENCES Collector(collector_id)
);