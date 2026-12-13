/*
 * ====================================================================
 *  FILE     : TestRunner.java   (folder test)
 *  PURPOSE  : Automatic test cases for the parts of Credence that do
 *             not need MySQL: validation, account rules, interest,
 *             EMI and reports.
 *
 *  HOW TO RUN : see run-tests.bat  (or the command in README.md)
 *  Each check prints PASS or FAIL. The program ends with a summary.
 * ====================================================================
 */
package credence;

import credence.exception.InsufficientBalanceException;
import credence.model.Account;
import credence.model.CurrentAccount;
import credence.model.Loan;
import credence.model.SavingsAccount;
import credence.service.ReportService;
import credence.util.Validator;
import java.util.ArrayList;
import java.util.List;

public class TestRunner {

    private static int passed = 0;
    private static int failed = 0;

    // prints PASS / FAIL and keeps count
    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS  " + name);
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }

    public static void main(String[] args) throws Exception {
        validatorTests();
        accountTests();
        loanTests();
        reportTests();

        System.out.println("\nTotal: " + (passed + failed) + "   Passed: " + passed + "   Failed: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------------- Validator ----------------
    private static void validatorTests() {
        check("valid email accepted", Validator.isValidEmail("rahul@gmail.com"));
        check("email without @ rejected", !Validator.isValidEmail("rahulgmail.com"));
        check("null email rejected", !Validator.isValidEmail(null));
        check("valid phone accepted", Validator.isValidPhone("9876543210"));
        check("phone starting with 5 rejected", !Validator.isValidPhone("5876543210"));
        check("9 digit phone rejected", !Validator.isValidPhone("987654321"));
        check("short password rejected", !Validator.isValidPassword("abc"));
        check("short name rejected", !Validator.isValidName("Al"));
        check("amount text parsed", Validator.parseAmount(" 250.5 ") == 250.5);

        boolean thrown = false;
        try {
            Validator.parseAmount("abc");
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("non-numeric amount throws exception", thrown);

        thrown = false;
        try {
            Validator.parseAmount("-5");
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("negative amount throws exception", thrown);

        // same hash that MySQL SHA2('admin123',256) gives in credence.sql
        check("SHA-256 hash is correct",
              Validator.hashPassword("admin123")
                  .equals("240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9"));
    }

    // ---------------- Account rules ----------------
    private static void accountTests() throws Exception {
        Account sav = new SavingsAccount(1001, 1, 10000);
        sav.deposit(500);
        check("deposit increases balance", sav.getBalance() == 10500);

        sav.withdraw(1000);
        check("withdraw decreases balance", sav.getBalance() == 9500);

        boolean thrown = false;
        try {
            sav.withdraw(9500);   // would leave 0, minimum for savings is 500
        } catch (InsufficientBalanceException e) {
            thrown = true;
        }
        check("savings minimum balance rule", thrown);
        check("balance unchanged after failed withdraw", sav.getBalance() == 9500);

        Account cur = new CurrentAccount(1002, 1, 1000);
        cur.withdraw(1000);
        check("current account can go to zero", cur.getBalance() == 0);

        thrown = false;
        try {
            cur.deposit(0);
        } catch (IllegalArgumentException e) {
            thrown = true;
        }
        check("zero deposit rejected", thrown);

        check("polymorphism: min balance differs", sav.getMinBalance() == 500 && cur.getMinBalance() == 0);

        SavingsAccount s2 = new SavingsAccount(1003, 1, 12000);
        check("monthly interest = 12000 x 4% / 12 = 40.00", s2.calculateInterest() == 40.0);
    }

    // ---------------- Loan EMI ----------------
    private static void loanTests() {
        double emi = Loan.calculateEmi(100000, 1);   // 10% for 1 year
        check("EMI of 1,00,000 for 1 year is about 8791.59", Math.abs(emi - 8791.59) < 0.01);
        check("longer period gives smaller EMI", Loan.calculateEmi(100000, 5) < emi);
    }

    // ---------------- Reports (Stream API) ----------------
    private static void reportTests() throws Exception {
        List<Account> list = new ArrayList<>();
        list.add(new SavingsAccount(1, 1, 5000));
        list.add(new CurrentAccount(2, 1, 20000));
        list.add(new SavingsAccount(3, 2, 7000));

        check("total balance", ReportService.totalBalance(list) == 32000);
        check("balance by type: SAVINGS", ReportService.balanceByType(list).get("SAVINGS") == 12000);
        check("balance by type: CURRENT", ReportService.balanceByType(list).get("CURRENT") == 20000);
        check("top account is the richest", ReportService.topAccounts(list, 2).get(0).getAccNo() == 2);
        check("top N limits the list", ReportService.topAccounts(list, 2).size() == 2);

        List<Loan> loans = new ArrayList<>();
        loans.add(new Loan(1, 1, 1, 10000, 2, "PENDING", ""));
        loans.add(new Loan(2, 1, 1, 20000, 2, "APPROVED", ""));
        loans.add(new Loan(3, 2, 3, 30000, 2, "PENDING", ""));
        check("loans grouped by status", ReportService.loansByStatus(loans).get("PENDING") == 2L);
        check("summary text is not empty", ReportService.buildSummary(list, loans).contains("Total accounts: 3"));

        // CSV export: write the file, read it back, delete it
        java.io.File f = java.io.File.createTempFile("credence_test", ".csv");
        ReportService.exportAccountsCsv(list, f.getAbsolutePath());
        List<String> lines = java.nio.file.Files.readAllLines(f.toPath());
        check("CSV has header + 3 rows", lines.size() == 4);
        check("CSV header is correct", lines.get(0).equals("acc_no,customer_id,type,balance"));
        f.delete();
    }
}
