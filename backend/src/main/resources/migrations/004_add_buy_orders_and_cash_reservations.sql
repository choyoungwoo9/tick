CREATE TABLE IF NOT EXISTS orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    account_id BIGINT NOT NULL,
    symbol VARCHAR(6) NOT NULL,
    limit_price LONGTEXT NOT NULL,
    quantity LONGTEXT NOT NULL,
    estimated_fee LONGTEXT NOT NULL,
    reserved_cash LONGTEXT NOT NULL,
    status VARCHAR(24) NOT NULL,
    time_in_force VARCHAR(8) NOT NULL,
    accepted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY ix_orders_account_id (account_id, id),
    CONSTRAINT fk_orders_account FOREIGN KEY (account_id) REFERENCES accounts (id)
);

ALTER TABLE accounts
    ADD COLUMN reserved_cash LONGTEXT NOT NULL DEFAULT ('0');
