-- ============================================================
-- Bank Management System - MySQL Schema
-- Run this in MySQL Workbench / CLI before starting the app:
--     mysql -u root -p < schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS bankdb;
USE bankdb;

-- ---------------------------------------------------------
-- USERS  (customer login accounts)
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    user_id       INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password      VARCHAR(255) NOT NULL,      -- SHA-256 hash
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(100),
    phone         VARCHAR(20),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ---------------------------------------------------------
-- ACCOUNTS  (bank accounts, one user can have multiple)
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS accounts (
    account_id      INT AUTO_INCREMENT PRIMARY KEY,
    account_number  VARCHAR(20)  NOT NULL UNIQUE,
    user_id         INT NOT NULL,
    account_type    VARCHAR(20)  DEFAULT 'SAVINGS',
    balance         DECIMAL(15,2) DEFAULT 0.00,
    status          VARCHAR(20)  DEFAULT 'ACTIVE',   -- ACTIVE / BLOCKED
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------
-- TRANSACTIONS  (ledger of every deposit/withdraw/transfer)
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS transactions (
    transaction_id    INT AUTO_INCREMENT PRIMARY KEY,
    account_id        INT NOT NULL,
    type              VARCHAR(20)  NOT NULL,   -- DEPOSIT, WITHDRAW, TRANSFER_IN, TRANSFER_OUT
    amount            DECIMAL(15,2) NOT NULL,
    balance_after     DECIMAL(15,2) NOT NULL,
    description       VARCHAR(255),
    related_account   VARCHAR(20),             -- other account number, for transfers
    transaction_date  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
);

-- ---------------------------------------------------------
-- ADMINS  (bank staff who use the Admin Panel)
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS admins (
    admin_id     INT AUTO_INCREMENT PRIMARY KEY,
    username     VARCHAR(50)  NOT NULL UNIQUE,
    password     VARCHAR(255) NOT NULL,       -- SHA-256 hash
    full_name    VARCHAR(100),
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Default admin login -> username: admin / password: admin123
-- (hash below is SHA-256 of "admin123")
INSERT INTO admins (username, password, full_name)
VALUES ('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'System Administrator')
ON DUPLICATE KEY UPDATE username = username;
