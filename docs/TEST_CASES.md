# Credence - Test Cases

## A. Automatic tests (`test/credence/TestRunner.java`)
Run `run-tests.bat` (Windows) or the command given in README. 31 checks, no MySQL needed.
Covers: Validator (email, phone, password, amount, hash), account rules (deposit, withdraw,
minimum balance, zero amount), savings interest, loan EMI, ReportService (totals, grouping,
top accounts, loan counts, CSV file).

## B. Manual tests (need MySQL + the app running)
Fill the "Actual result" and "Pass/Fail" columns while testing and keep a screenshot for the evaluation.

| # | Feature | Input / Steps | Expected result | Actual result | Pass/Fail |
|---|---|---|---|---|---|
| 1 | Login | rahul@gmail.com / rahul123 | Customer dashboard opens | | |
| 2 | Login | admin / admin123 | Admin panel opens | | |
| 3 | Wrong password | correct email, wrong password | Error message | | |
| 4 | Account lock | wrong password 3 times | Account locked, even correct password refused | | |
| 5 | Unlock | Admin > Customers > Unlock Selected | Customer can log in again | | |
| 6 | Register | invalid phone (123) | Validation error, nothing saved | | |
| 7 | Register | duplicate email | Error (email must be unique) | | |
| 8 | Open account | Savings with Rs.100 | Error: minimum is Rs.500 | | |
| 9 | Deposit | 2000 | Balance +2000, new statement row | | |
| 10 | Deposit | "abc" / -50 | Error popup, no crash | | |
| 11 | Withdraw | amount that leaves less than Rs.500 (Savings) | Insufficient balance message | | |
| 12 | Transfer | to a non-existing account number | Error "does not exist", balances unchanged | | |
| 13 | Transfer | to same account | Error "same account" | | |
| 14 | Transfer | valid amount | Both balances change, 2 statement rows | | |
| 15 | Fraud alert | deposit Rs.60000 | Alert appears in Admin > Fraud Alerts | | |
| 16 | Interest | wait 60 seconds | Savings balance increases, INTEREST row | | |
| 17 | Loan | apply Rs.1000 | Error: minimum Rs.5000 | | |
| 18 | Loan | apply Rs.50000, 2 years | Status PENDING, EMI shown | | |
| 19 | Loan approve | Admin > Loan Requests > Approve | Money credited, status APPROVED | | |
| 20 | Save statement | Accounts > Save Statement | statement_<acc>.txt created | | |
| 21 | Bank summary | Admin > Bank Summary | Totals, balance by type, top 3, loans by status | | |
| 22 | Export CSV | Admin > Export CSV | accounts_report.csv created | | |
