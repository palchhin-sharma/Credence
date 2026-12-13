# Credence - Architecture and Data Flow

## 1. Layers
```
 UI (Swing)         LoginFrame, DashboardFrame, AccountsPanel, TransactionPanel, LoanPanel, AdminFrame
      |
 Service            AuthService, BankService, ReportService      <- business rules
      |
 DAO (JDBC)         CustomerDAO, AccountDAO, TransactionDAO, LoanDAO   <- all SQL
      |
 MySQL (credence_db)

 Model: Person, Customer, Account, SavingsAccount, CurrentAccount, Loan   (used by every layer)
 Threads: InterestThread, FraudWatchThread                                (run beside the UI)
```
Rule: the UI never writes SQL and the DAO never shows a popup.

## 2. Package structure
| Package | Purpose |
|---|---|
| `credence` | `Main` - starts the threads and the login window |
| `credence.model` | data classes and account rules (OOP) |
| `credence.dao` | JDBC queries with `PreparedStatement` |
| `credence.service` | business logic (`synchronized` money methods, reports) |
| `credence.threads` | background threads |
| `credence.ui` | Swing screens |
| `credence.util` | `Validator`, `Theme` |
| `credence.exception`, `credence.interfaces` | custom exception, `Transactable`, `InterestBearing` |
| `test/credence` | `TestRunner` (automatic tests) |

## 3. Data flow : money transfer
```
TransactionPanel.transfer()
   -> Validator.parseAmount()                 (input check)
   -> BankService.transfer()                  (synchronized)
        -> AccountDAO.find() x2               (load both accounts)
        -> Account.withdraw() / deposit()     (rules: minimum balance)
        -> setAutoCommit(false)
        -> AccountDAO.updateBalance() x2 + TransactionDAO.add() x2
        -> commit()   (or rollback() on SQLException)
        -> amount >= 50000 ? alertQueue.add()  ---> FraudWatchThread ---> alerts table
```

## 4. Data flow : background threads
```
Main starts  ->  InterestThread (every 60 s)  -> BankService.addInterestToAll()
                 FraudWatchThread             -> waits on alertQueue (producer-consumer) -> TransactionDAO.addAlert() -> alerts table
```

## 5. Database design (ER)
```
customers (id PK, name, email UNIQUE, phone, password[hash], failed_attempts, locked)
    |1
    |---< accounts (acc_no PK, customer_id FK, type, balance, created_on)
    |          |1
    |          |---< transactions (id PK, acc_no FK, type, amount, balance_after, note, txn_time)
    |1
    |---< loans (id PK, customer_id FK, acc_no FK, amount, years, status, applied_on)

admins (id PK, username UNIQUE, password[hash])
alerts (id PK, acc_no, message, created_on)       <- written by FraudWatchThread
```

## 6. Design decisions
| Decision | Reason |
|---|---|
| `DECIMAL(12,2)` for money | no floating point rounding errors in the database |
| Abstract `Account` | a plain account never exists; it is Savings or Current |
| DAO classes | SQL kept in one place, easy to change |
| `BlockingQueue` between service and fraud thread | thread-safe hand-over without extra locking |
| DB transactions (`commit`/`rollback`) | a transfer is never half saved |
| `ReportService` uses lists, not SQL | reports are testable without MySQL |
