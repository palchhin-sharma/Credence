/*
 * ====================================================================
 *  FILE     : ReportService.java   (package service)
 *  PURPOSE  : Reports for the admin: totals, top accounts, loan counts
 *             and a CSV export of all accounts.
 *
 *  CONCEPTS USED
 *    1. Stream API + lambda      - filter / map / sorted / limit / collect
 *    2. Method references        - Account::getBalance
 *    3. Comparator               - sort accounts by balance (highest first)
 *    4. Collectors.groupingBy    - total per account type, loans per status
 *    5. File handling            - writing a CSV file with FileWriter
 *
 *  WHY STATIC METHODS THAT TAKE A LIST?
 *    The methods do not touch the database. They only work on the list
 *    they receive, so they are easy to test without MySQL.
 * ====================================================================
 */
package credence.service;

import credence.model.Account;
import credence.model.Loan;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public class ReportService {

    // ===== TOTAL MONEY IN THE BANK =====
    public static double totalBalance(List<Account> accounts) {
        return accounts.stream().mapToDouble(Account::getBalance).sum();
    }

    // ===== TOTAL BALANCE OF EACH ACCOUNT TYPE (SAVINGS / CURRENT) =====
    // TreeMap keeps the types in alphabetical order.
    public static Map<String, Double> balanceByType(List<Account> accounts) {
        return accounts.stream().collect(
            Collectors.groupingBy(Account::getType, TreeMap::new,
                                  Collectors.summingDouble(Account::getBalance)));
    }

    // ===== TOP N ACCOUNTS BY BALANCE =====
    public static List<Account> topAccounts(List<Account> accounts, int n) {
        return accounts.stream()
                .sorted(Comparator.comparingDouble(Account::getBalance).reversed())
                .limit(n)
                .collect(Collectors.toList());
    }

    // ===== NUMBER OF LOANS IN EACH STATUS (PENDING / APPROVED / REJECTED) =====
    public static Map<String, Long> loansByStatus(List<Loan> loans) {
        return loans.stream().collect(
            Collectors.groupingBy(Loan::getStatus, TreeMap::new, Collectors.counting()));
    }

    // ===== TEXT SHOWN IN THE "BANK SUMMARY" POPUP =====
    public static String buildSummary(List<Account> accounts, List<Loan> loans) {
        StringBuilder sb = new StringBuilder();
        sb.append("Total accounts: ").append(accounts.size()).append("\n");
        sb.append(String.format("Total money in bank: Rs.%.2f%n", totalBalance(accounts)));

        sb.append("\nBalance by account type\n");
        balanceByType(accounts).forEach((type, sum) ->
            sb.append(String.format("  %-8s Rs.%.2f%n", type, sum)));

        sb.append("\nTop 3 accounts\n");
        for (Account a : topAccounts(accounts, 3)) {
            sb.append(String.format("  %d (%s)  Rs.%.2f%n", a.getAccNo(), a.getType(), a.getBalance()));
        }

        sb.append("\nLoans by status\n");
        if (loans.isEmpty()) {
            sb.append("  no loan requests yet\n");
        }
        loansByStatus(loans).forEach((status, count) ->
            sb.append("  ").append(status).append(" : ").append(count).append("\n"));
        return sb.toString();
    }

    // ===== EXPORT ALL ACCOUNTS TO A CSV FILE =====
    // try-with-resources closes the file even if an error happens.
    public static void exportAccountsCsv(List<Account> accounts, String fileName) throws IOException {
        try (BufferedWriter out = new BufferedWriter(new FileWriter(fileName))) {
            out.write("acc_no,customer_id,type,balance");
            out.newLine();
            for (Account a : accounts) {
                out.write(a.getAccNo() + "," + a.getCustomerId() + "," + a.getType() + ","
                          + String.format("%.2f", a.getBalance()));
                out.newLine();
            }
        }
    }
}
