/*
 * ====================================================================
 *  FILE     : BankService.java   (package service)
 *  PURPOSE  : The BRAIN of the bank. Contains every money operation:
 *             open account, deposit, withdraw, transfer, interest and loans.
 *
 *  CONCEPTS USED
 *    1. Singleton pattern       - only ONE BankService object exists
 *    2. synchronized methods    - thread safety (MULTITHREADING)
 *    3. BlockingQueue           - sends alerts to FraudWatchThread
 *    4. JDBC transactions       - commit() / rollback() (DBMS)
 *    5. Polymorphism + instanceof - interest only for InterestBearing accounts
 *    6. Exception handling      - try / catch / finally
 *
 *  FILE MAP
 *    Section 1 : setup (singleton + queue)
 *    Section 2 : accounts and money
 *    Section 3 : loans
 *    Section 4 : private helper methods
 * ====================================================================
 */
package credence.service;

import credence.dao.AccountDAO;
import credence.dao.LoanDAO;
import credence.dao.TransactionDAO;
import credence.db.DBConnection;
import credence.exception.InsufficientBalanceException;
import credence.interfaces.InterestBearing;
import credence.model.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class BankService {

    // ================================================================
    //  SECTION 1 : SETUP
    // ================================================================

    private static BankService instance;

    // transactions of this amount or more are reported to the fraud thread
    public static final double LARGE_AMOUNT = 50000;

    // QUEUE shared with FraudWatchThread. Each item is {accountNumber, message}.
    // WHY BlockingQueue: it is already thread-safe, so two threads can use it
    // without extra locking code.
    public static final BlockingQueue<String[]> alertQueue = new LinkedBlockingQueue<>();

    private AccountDAO accountDAO = new AccountDAO();
    private TransactionDAO transactionDAO = new TransactionDAO();
    private LoanDAO loanDAO = new LoanDAO();

    // ===== SINGLETON =====
    // The constructor is PRIVATE, so nobody can write "new BankService()".
    // WHY: the customer screens and the InterestThread must use the SAME object.
    // The synchronized methods below only protect us if everyone shares one object.
    private BankService() {
    }

    // synchronized here so two threads cannot create two objects at the same time
    public static synchronized BankService getInstance() {
        if (instance == null) {
            instance = new BankService();
        }
        return instance;
    }

    // ================================================================
    //  SECTION 2 : ACCOUNTS AND MONEY
    //  WHY 'synchronized' ON MONEY METHODS?
    //  Imagine InterestThread adds interest at the same moment a customer
    //  withdraws. Both read the old balance, both write back, and one change
    //  is LOST. synchronized lets only ONE thread run these methods at a time.
    // ================================================================

    // ===== OPEN A NEW ACCOUNT =====
    public synchronized long openAccount(int customerId, String type, double opening) throws Exception {

        // make a temporary object only to ask for its minimum balance (polymorphism)
        Account temp;
        if (type.equals("SAVINGS")) {
            temp = new SavingsAccount(0, customerId, opening);
        } else {
            temp = new CurrentAccount(0, customerId, opening);
        }
        if (opening < temp.getMinBalance()) {
            throw new InsufficientBalanceException(
                "Minimum opening amount for " + type + " is Rs." + temp.getMinBalance());
        }

        // ----- DATABASE TRANSACTION -----
        // Two inserts must succeed together: the account row AND its first history row.
        // If the second fails, rollback() cancels the first, so we never get an
        // account without history.
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);   // do NOT save each query separately
            long accNo = accountDAO.create(con, customerId, type, opening);
            transactionDAO.add(con, accNo, "DEPOSIT", opening, opening, "Opening deposit");
            con.commit();               // save both together
            return accNo;
        } catch (SQLException e) {
            con.rollback();             // something failed: undo everything
            throw e;
        } finally {
            con.close();                // finally always runs, so the connection is always closed
        }
    }

    // ===== DEPOSIT =====
    public synchronized void deposit(long accNo, double amount) throws Exception {
        Account acc = getAccount(accNo);                      // load from database
        acc.deposit(amount);                                  // rule is inside the Account class
        saveOne(acc, "DEPOSIT", amount, "Cash deposit");      // save balance + history
        checkLarge(accNo, "Large deposit", amount);           // fraud check
    }

    // ===== WITHDRAW =====
    public synchronized void withdraw(long accNo, double amount) throws Exception {
        Account acc = getAccount(accNo);
        acc.withdraw(amount);   // throws InsufficientBalanceException if it breaks the minimum balance
        saveOne(acc, "WITHDRAW", amount, "Cash withdrawal");
        checkLarge(accNo, "Large withdrawal", amount);
    }

    // ===== TRANSFER BETWEEN TWO ACCOUNTS =====
    public synchronized void transfer(long fromAccNo, long toAccNo, double amount) throws Exception {
        if (fromAccNo == toAccNo) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }
        Account from = getAccount(fromAccNo);
        Account to = getAccount(toAccNo);

        // change the objects in memory first. If the balance is low, the exception
        // is thrown HERE, before anything is written to the database.
        from.withdraw(amount);
        to.deposit(amount);

        // ----- DATABASE TRANSACTION (most important use of commit/rollback) -----
        // 4 steps: debit one account, credit the other, write 2 history lines.
        // If the power goes after step 2, money would vanish. With a transaction,
        // either all 4 steps are saved or none.
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);
            accountDAO.updateBalance(con, fromAccNo, from.getBalance());
            accountDAO.updateBalance(con, toAccNo, to.getBalance());
            transactionDAO.add(con, fromAccNo, "TRANSFER_OUT", amount, from.getBalance(),
                    "Sent to account " + toAccNo);
            transactionDAO.add(con, toAccNo, "TRANSFER_IN", amount, to.getBalance(),
                    "Received from account " + fromAccNo);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.close();
        }
        checkLarge(fromAccNo, "Large transfer", amount);
    }

    // ===== MONTHLY INTEREST FOR ALL ACCOUNTS (called by InterestThread) =====
    public synchronized int addInterestToAll() throws Exception {
        int count = 0;
        for (Account acc : accountDAO.findAll()) {

            // instanceof asks: "does this account implement InterestBearing?"
            // Savings = yes, Current = no. So only savings accounts get interest.
            if (acc instanceof InterestBearing) {
                InterestBearing ib = (InterestBearing) acc;   // casting to use the interface method
                double interest = ib.calculateInterest();
                if (interest > 0) {
                    acc.deposit(interest);
                    saveOne(acc, "INTEREST", interest, "Monthly interest credited");
                    count++;
                }
            }
        }
        return count;
    }

    // ===== READ METHODS (no synchronized needed: they change nothing) =====

    public Account getAccount(long accNo) throws Exception {
        Account acc = accountDAO.find(accNo);
        if (acc == null) {
            throw new IllegalArgumentException("Account number " + accNo + " does not exist");
        }
        return acc;
    }

    public List<Account> getAccounts(int customerId) throws SQLException {
        return accountDAO.findByCustomer(customerId);
    }

    public List<Account> getAllAccounts() throws SQLException {
        return accountDAO.findAll();
    }

    public List<String[]> getStatement(long accNo) throws SQLException {
        return transactionDAO.findByAccount(accNo);
    }

    public List<String[]> getAlerts() throws SQLException {
        return transactionDAO.findAlerts();
    }

    // ================================================================
    //  SECTION 3 : LOANS
    // ================================================================

    // ===== CUSTOMER APPLIES FOR A LOAN =====
    public void applyLoan(int customerId, long accNo, double amount, int years) throws SQLException {
        if (amount < 5000) {
            throw new IllegalArgumentException("Minimum loan amount is Rs.5000");
        }
        if (years < 1 || years > 20) {
            throw new IllegalArgumentException("Loan period must be between 1 and 20 years");
        }
        loanDAO.add(customerId, accNo, amount, years);   // saved as PENDING
    }

    public List<Loan> getMyLoans(int customerId) throws SQLException {
        return loanDAO.findByCustomer(customerId);
    }

    public List<Loan> getAllLoans() throws SQLException {
        return loanDAO.findAll();
    }

    // ===== ADMIN APPROVES A LOAN =====
    // synchronized because it changes a balance, just like deposit().
    public synchronized void approveLoan(int loanId) throws Exception {
        Loan loan = loanDAO.findById(loanId);
        if (loan == null || !loan.getStatus().equals("PENDING")) {
            throw new IllegalArgumentException("Only pending loans can be approved");
        }
        // first put the money in the account, then mark the loan APPROVED.
        // If crediting fails, the loan correctly stays PENDING.
        Account acc = getAccount(loan.getAccNo());
        acc.deposit(loan.getAmount());
        saveOne(acc, "LOAN", loan.getAmount(), "Loan amount credited");
        loanDAO.updateStatus(loanId, "APPROVED");
    }

    // ===== ADMIN REJECTS A LOAN =====
    public void rejectLoan(int loanId) throws SQLException {
        Loan loan = loanDAO.findById(loanId);
        if (loan == null || !loan.getStatus().equals("PENDING")) {
            throw new IllegalArgumentException("Only pending loans can be rejected");
        }
        loanDAO.updateStatus(loanId, "REJECTED");
    }

    // ================================================================
    //  SECTION 4 : PRIVATE HELPERS
    // ================================================================

    // ===== SAVE ONE ACCOUNT CHANGE =====
    // Updates the balance AND writes the history line in ONE database transaction.
    // deposit, withdraw, interest and loan all use this, so the code is written once.
    private void saveOne(Account acc, String type, double amount, String note) throws SQLException {
        Connection con = DBConnection.getConnection();
        try {
            con.setAutoCommit(false);
            accountDAO.updateBalance(con, acc.getAccNo(), acc.getBalance());
            transactionDAO.add(con, acc.getAccNo(), type, amount, acc.getBalance(), note);
            con.commit();
        } catch (SQLException e) {
            con.rollback();
            throw e;
        } finally {
            con.close();
        }
    }

    // ===== FRAUD CHECK (PRODUCER) =====
    // If the amount is big, drop a message in the queue and return immediately.
    // The FraudWatchThread saves it in the database in the background, so the
    // customer does not wait for it.
    private void checkLarge(long accNo, String what, double amount) {
        if (amount >= LARGE_AMOUNT) {
            alertQueue.add(new String[]{String.valueOf(accNo), what + " of Rs." + amount});
        }
    }
}
