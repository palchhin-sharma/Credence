/*
 * ====================================================================
 *  FILE     : Loan.java   (package model)
 *  PURPOSE  : Represents one loan request (one row of the loans table)
 *             and calculates its EMI.
 *
 *  CONCEPTS USED
 *    1. Encapsulation       - private fields + getters
 *    2. static constant     - RATE is common for all loans
 *    3. static method       - calculateEmi() can be used without making a Loan
 *                             (the screen uses it for the "Calculate EMI" button)
 * ====================================================================
 */
package credence.model;

public class Loan {

    // yearly interest rate of every loan, in percent
    public static final double RATE = 10.0;

    private int id;
    private int customerId;
    private long accNo;
    private double amount;
    private int years;
    private String status;      // PENDING, APPROVED or REJECTED
    private String appliedOn;

    public Loan(int id, int customerId, long accNo, double amount,
                int years, String status, String appliedOn) {
        this.id = id;
        this.customerId = customerId;
        this.accNo = accNo;
        this.amount = amount;
        this.years = years;
        this.status = status;
        this.appliedOn = appliedOn;
    }

    public int getId() { return id; }
    public int getCustomerId() { return customerId; }
    public long getAccNo() { return accNo; }
    public double getAmount() { return amount; }
    public int getYears() { return years; }
    public String getStatus() { return status; }
    public String getAppliedOn() { return appliedOn; }

    // EMI of this particular loan
    public double getEmi() {
        return calculateEmi(amount, years);
    }

    // ===== EMI FORMULA =====
    // EMI = P x r x (1+r)^n / ((1+r)^n - 1)
    //   P = loan amount, r = monthly rate, n = number of months
    // WHY static: the customer wants to see the EMI BEFORE applying,
    // so there is no Loan object yet.
    public static double calculateEmi(double principal, int years) {
        double r = RATE / 12 / 100;   // monthly interest rate
        int n = years * 12;           // total months
        double power = Math.pow(1 + r, n);
        double emi = principal * r * power / (power - 1);
        return Math.round(emi * 100) / 100.0;
    }
}
