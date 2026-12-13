/*
 * ====================================================================
 *  FILE     : LoanPanel.java   (package ui)
 *  PURPOSE  : Third tab. Customer calculates the EMI, applies for a loan
 *             and sees the status of all his loan requests.
 *
 *  CONCEPTS USED
 *    1. Inheritance            - extends JPanel
 *    2. static method call     - Loan.calculateEmi() needs no Loan object
 *    3. Anonymous inner class  - read-only table
 *    4. Wrapper class / casting - JSpinner returns Object -> (Integer)
 *    5. Exception handling     - invalid input shown as popup
 * ====================================================================
 */
package credence.ui;

import credence.model.Account;
import credence.model.Customer;
import credence.model.Loan;
import credence.service.BankService;
import credence.util.Theme;
import credence.util.Validator;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class LoanPanel extends JPanel {
    private Customer customer;
    private BankService bank = BankService.getInstance();
    private JComboBox<Long> accountBox = new JComboBox<>();   // which account gets the loan money
    private JTextField amountField = new JTextField(8);

    // JSpinner = small up/down number box. Values: start 1, min 1, max 20, step 1.
    // WHY a spinner: the user cannot type a wrong number of years like 500.
    private JSpinner yearsSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 20, 1));
    private JLabel emiLabel = Theme.label("EMI: -");
    private DefaultTableModel model;

    public LoanPanel(Customer customer) {
        this.customer = customer;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // read-only table (anonymous inner class, same idea as in AccountsPanel)
        model = new DefaultTableModel(
                new String[]{"Loan Id", "Account", "Amount", "Years", "EMI", "Status", "Applied On"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        JTable table = new JTable(model);
        Theme.styleTable(table);

        JButton emiButton = Theme.button("Calculate EMI", Theme.ACCENT);
        emiButton.setForeground(Color.BLACK);
        JButton applyButton = Theme.button("Apply for Loan");
        emiButton.addActionListener(e -> showEmi());
        applyButton.addActionListener(e -> applyLoan());

        // ----- top form: account, amount, years and the two buttons -----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        top.add(Theme.label("Credit to account:"));
        top.add(accountBox);
        top.add(Theme.label("Amount:"));
        top.add(amountField);
        top.add(Theme.label("Years:"));
        top.add(yearsSpinner);
        top.add(emiButton);
        top.add(applyButton);

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.CENTER);
        north.add(emiLabel, BorderLayout.SOUTH);   // EMI result is shown under the form

        add(north, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        loadData();
    }

    // ===== LOAD ACCOUNT LIST + LOAN HISTORY FROM MYSQL =====
    private void loadData() {
        accountBox.removeAllItems();
        model.setRowCount(0);
        try {
            for (Account acc : bank.getAccounts(customer.getId())) {
                accountBox.addItem(acc.getAccNo());
            }
            for (Loan l : bank.getMyLoans(customer.getId())) {
                // l.getEmi() calculates the EMI from the loan's own amount and years
                model.addRow(new Object[]{l.getId(), l.getAccNo(), l.getAmount(), l.getYears(),
                        l.getEmi(), l.getStatus(), l.getAppliedOn()});
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ===== "CALCULATE EMI" BUTTON =====
    // The customer can check the EMI BEFORE applying. No loan exists yet, so we use
    // the STATIC method Loan.calculateEmi() directly with the class name.
    private void showEmi() {
        try {
            double amount = Validator.parseAmount(amountField.getText());
            int years = (Integer) yearsSpinner.getValue();   // spinner gives Object, cast to Integer
            emiLabel.setText("EMI: Rs." + Loan.calculateEmi(amount, years)
                    + " per month at " + Loan.RATE + "% yearly interest");
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    // ===== "APPLY FOR LOAN" BUTTON =====
    private void applyLoan() {
        try {
            Object selected = accountBox.getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("Please open an account first");
            }
            double amount = Validator.parseAmount(amountField.getText());
            int years = (Integer) yearsSpinner.getValue();

            // the minimum amount and maximum years rules are checked inside BankService
            bank.applyLoan(customer.getId(), (Long) selected, amount, years);

            Theme.showInfo(this, "Loan request sent. Admin will approve or reject it.");
            amountField.setText("");
            loadData();   // refresh so the new PENDING loan appears in the table
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }
}
