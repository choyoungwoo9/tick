CREATE TABLE accounts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    owner_id BIGINT NOT NULL,
    name VARCHAR(24) NOT NULL,
    account_number VARCHAR(48) NOT NULL,
    opened_at DATETIME(6) NOT NULL,
    balance LONGTEXT NOT NULL,
    reserved_cash LONGTEXT NOT NULL DEFAULT ('0'),
    PRIMARY KEY (id),
    CONSTRAINT uk_accounts_account_number UNIQUE (account_number)
);

CREATE TABLE account_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    account_id BIGINT NOT NULL,
    type VARCHAR(20) NOT NULL,
    amount LONGTEXT NOT NULL,
    transacted_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_account_transactions_account
        FOREIGN KEY (account_id) REFERENCES accounts (id)
);

CREATE TABLE orders (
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
