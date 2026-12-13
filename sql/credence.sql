/* ====================================================================
   FILE    : credence.sql
   PURPOSE : Creates the MySQL database of the Credence Bank project.
             Run this file ONCE in MySQL Workbench before starting the app.

   TABLES  : customers, admins, accounts, transactions, loans, alerts

   RELATIONS (Foreign Keys)
     customers 1 ---- many accounts
     accounts  1 ---- many transactions
     customers 1 ---- many loans
   WHY FOREIGN KEYS? They stop wrong data, e.g. an account can never
   belong to a customer who does not exist.
   ==================================================================== */

CREATE DATABASE IF NOT EXISTS credence_db;
USE credence_db;

-- Drop old tables so the script can be run again and again.
-- Child tables (with foreign keys) are dropped first, parent tables last.
DROP TABLE IF EXISTS alerts, loans, transactions, accounts, admins, customers;


-- ===== TABLE 1 : customers =====
-- email is UNIQUE : two customers cannot register with the same email.
-- password stores the SHA-256 HASH, never the real password.
-- failed_attempts + locked : used for the "3 wrong passwords = locked" rule.
CREATE TABLE customers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL,
    email VARCHAR(80) NOT NULL UNIQUE,
    phone VARCHAR(15) NOT NULL,
    password VARCHAR(64) NOT NULL,
    failed_attempts INT DEFAULT 0,
    locked BOOLEAN DEFAULT FALSE
) ENGINE=InnoDB;
-- InnoDB is used because it supports TRANSACTIONS (commit/rollback) and foreign keys.


-- ===== TABLE 2 : admins =====
CREATE TABLE admins (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(30) NOT NULL UNIQUE,
    password VARCHAR(64) NOT NULL
) ENGINE=InnoDB;


-- ===== TABLE 3 : accounts =====
-- acc_no starts from 1001 (AUTO_INCREMENT=1001) so numbers look like real account numbers.
-- DECIMAL(12,2) is used for money, NOT float/double, because DECIMAL has no rounding errors.
CREATE TABLE accounts (
    acc_no BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    type VARCHAR(10) NOT NULL,                  -- SAVINGS or CURRENT
    balance DECIMAL(12,2) NOT NULL DEFAULT 0,
    created_on TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id)
) ENGINE=InnoDB AUTO_INCREMENT=1001;


-- ===== TABLE 4 : transactions =====
-- One row for every money movement. This is the account statement.
-- balance_after keeps the balance at that moment, so the history never needs recalculation.
CREATE TABLE transactions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    acc_no BIGINT NOT NULL,
    type VARCHAR(15) NOT NULL,                  -- DEPOSIT, WITHDRAW, TRANSFER_IN, TRANSFER_OUT, INTEREST, LOAN
    amount DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    note VARCHAR(100),
    txn_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,   -- MySQL fills the time automatically
    FOREIGN KEY (acc_no) REFERENCES accounts(acc_no)
) ENGINE=InnoDB;


-- ===== TABLE 5 : loans =====
-- status starts as PENDING, the admin changes it to APPROVED or REJECTED.
CREATE TABLE loans (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    acc_no BIGINT NOT NULL,                     -- account that receives the money after approval
    amount DECIMAL(12,2) NOT NULL,
    years INT NOT NULL,
    status VARCHAR(10) DEFAULT 'PENDING',
    applied_on TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id),
    FOREIGN KEY (acc_no) REFERENCES accounts(acc_no)
) ENGINE=InnoDB;


-- ===== TABLE 6 : alerts =====
-- Written by FraudWatchThread (a background thread of the Java program).
-- acc_no can be 0 for alerts that are not about an account (e.g. locked customer).
CREATE TABLE alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    acc_no BIGINT,
    message VARCHAR(200) NOT NULL,
    created_on TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;


-- ====================================================================
--  DEMO DATA
-- ====================================================================

-- Default admin  (username: admin   password: admin123)
-- SHA2(text, 256) creates the same hash that Java's Validator.hashPassword() creates,
-- so the Java login can compare them.
INSERT INTO admins(username, password) VALUES ('admin', SHA2('admin123', 256));

-- Demo customer  (email: rahul@gmail.com   password: rahul123)
INSERT INTO customers(name, email, phone, password)
VALUES ('Rahul Sharma', 'rahul@gmail.com', '9876543210', SHA2('rahul123', 256));

-- Demo savings account of Rahul with Rs.10000 (account number will be 1001)
INSERT INTO accounts(customer_id, type, balance) VALUES (1, 'SAVINGS', 10000);
INSERT INTO transactions(acc_no, type, amount, balance_after, note)
VALUES (1001, 'DEPOSIT', 10000, 10000, 'Opening deposit');
