# Credence - Bank Management System
Java (OOP) + MySQL (JDBC) + Swing UI + Multithreading

## Setup (one time)
1. Install JDK 11 or above and MySQL.
2. Open MySQL Workbench and run `sql/credence.sql` (creates database `credence_db` with demo data).
3. Download "mysql-connector-j" (Platform Independent) from https://dev.mysql.com/downloads/connector/j/
   and copy the `.jar` file into the `lib` folder.
4. Open `src/credence/db/DBConnection.java` and change USER and PASSWORD to your MySQL login.

## Run
- Windows: double click `run.bat`
- Linux/Mac:
  `mkdir -p out && javac -cp "lib/*" -d out $(find src -name "*.java") && java -cp "out:lib/*" credence.Main`
- Or open the folder in Eclipse / IntelliJ / NetBeans, add the jar to the build path and run `Main.java`.

## Run the automatic tests (no MySQL needed)
- Windows: double click `run-tests.bat`
- Linux/Mac:
  `mkdir -p out && javac -cp "lib/*" -d out $(find src test -name "*.java") && java -cp "out:lib/*" credence.TestRunner`

## Demo logins
| Role     | Login           | Password |
|----------|-----------------|----------|
| Admin    | admin           | admin123 |
| Customer | rahul@gmail.com | rahul123 |
| Customer | sehgalpriya2104@gmail.com | priya123 |
| Customer | amit@gmail.com | amit123 |
| Customer | neha@gmail.com | neha123 |

## How to read the code
Every file starts with a heading block (purpose + concepts used). Inside the files, section headings
like `=====  ... =====` mark each part, and comments say WHY a concept (singleton, synchronized,
commit/rollback, polymorphism ...) is used at that place.

## Documentation
- `docs/ARCHITECTURE.md` - layers, package structure, data flow, ER diagram, design decisions
- `docs/TEST_CASES.md` - automatic and manual test cases

## Team
| Name | Roll No | Main work |
|---|---|---|
| (name) | (roll no) | (modules) |
| (name) | (roll no) | (modules) |
| (name) | (roll no) | (modules) |

GitHub repository: (paste link here)

## Files (28 Java files + 1 test file)
```
src/credence
  Main.java                      program starts here
  db/DBConnection.java           MySQL connection
  exception/InsufficientBalanceException.java
  interfaces/Transactable.java, InterestBearing.java
  model/Person, Customer, Account, SavingsAccount, CurrentAccount, Loan
  dao/CustomerDAO, AccountDAO, TransactionDAO, LoanDAO       (all SQL queries)
  service/BankService, AuthService, ReportService            (business rules, Stream reports)
  threads/InterestThread, FraudWatchThread
  util/Validator (checks + password hash), Theme (colours, fonts)
  ui/LoginFrame, DashboardFrame, AccountsPanel, TransactionPanel, LoanPanel, AdminFrame
sql/credence.sql
test/credence/TestRunner.java
docs/ARCHITECTURE.md, docs/TEST_CASES.md
```

---------------------------------------------------------------------

# Project Notes

## 1. Which problem does Credence solve?
Small banks, co-operative societies and local finance offices still use paper registers or Excel sheets.
This causes: calculation mistakes in balance and interest, slow searching of customer history,
no protection against password guessing or suspicious large transactions, and lost loan applications.

Credence keeps everything in MySQL, calculates balance / interest / EMI automatically,
locks an account after 3 wrong passwords, flags large transactions (Rs.50000 and above) in the
background, and gives customers a simple screen for accounts, transfers, statements and loan requests.

## 2. Which things make Credence unique ? 
1. Interest is credited automatically by a background thread
2. Fraud watch thread works in the background while the user keeps using the app
3. Account locks after 3 wrong passwords (admin can unlock)
4. Loan module with EMI calculator; admin approval credits the money automatically
5. Statement can be saved as a text file; admin can export all accounts as CSV
6. Admin Bank Summary (Stream API): total money, balance per account type, top 3 accounts, loans per status
7. Passwords are stored as SHA-256 hash, never as plain text

## 3. OOP concepts and where to find them
| Concept | Where |
|---|---|
| Abstraction | `Person` and `Account` are abstract classes |
| Inheritance | `Customer` extends Person; `SavingsAccount`, `CurrentAccount` extend Account |
| Polymorphism | `getType()` and `getMinBalance()` work differently for each account type; `AccountDAO.build()` returns the right object |
| Encapsulation | private fields with getters in all model classes |
| Interface | `Transactable`, `InterestBearing` |
| Overriding | `@Override` on deposit, withdraw, getType, getRole ... |
| Constructor overloading | `Customer` has two constructors |
| Custom exception | `InsufficientBalanceException` |
| Singleton | `BankService.getInstance()` |
| static / final | `Loan.RATE`, `BankService.LARGE_AMOUNT` |
| Collections | `List`, `ArrayList`, `BlockingQueue` |
| Stream API, lambda, Comparator | `ReportService` (`filter/sorted/limit/groupingBy`, `Account::getBalance`) |
| File handling | `AccountsPanel.saveToFile()` (txt), `ReportService.exportAccountsCsv()` (CSV) |
| instanceof + casting | `BankService.addInterestToAll()` |
| Exception handling | try / catch / finally, try-with-resources in DAOs |

## 4. Multithreading
- `InterestThread` (extends Thread): credits interest every 60 seconds (demo time).
- `FraudWatchThread` (implements Runnable): waits on a `BlockingQueue` (producer-consumer) and saves alerts in MySQL.
- `synchronized` methods in `BankService` stop two threads from changing a balance together.
- `volatile` flag is used to stop InterestThread safely. Both threads are daemon threads.

## 5. DBMS
- 6 tables: customers, admins, accounts, transactions, loans, alerts (primary key, foreign key, UNIQUE).
- JDBC with `PreparedStatement` (prevents SQL injection).
- Transactions: `setAutoCommit(false)`, `commit()` and `rollback()` so a transfer never half-completes.

