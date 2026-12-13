/*
 * ====================================================================
 *  FILE     : TransactionPanel.java   (package ui)
 *  PURPOSE  : Second tab. Customer can deposit, withdraw and transfer money.
 *
 *  CONCEPTS USED
 *    1. Inheritance            - extends JPanel
 *    2. Exception handling     - multiple catch blocks (specific first,
 *                                general last)
 *    3. Event handling         - lambda listeners
 *    4. Wrapper classes        - Long / Object casting for the combo box
 *
 *  WHERE DOES THE REAL WORK HAPPEN?
 *    NOT here. This screen only reads the text boxes and calls BankService.
 *    The checks (minimum balance, locks, database transaction) are done in
 *    the service and model classes. This is called separation of concerns.
 * ====================================================================
 */
package credence.ui;

import credence.model.Account;
import credence.model.Customer;
import credence.service.BankService;
import credence.util.Theme;
import credence.util.Validator;
import java.awt.*;
import javax.swing.*;

public class TransactionPanel extends JPanel {
    private Customer customer;
    private BankService bank = BankService.getInstance();   // the one shared object (singleton)
    private JComboBox<Long> accountBox = new JComboBox<>(); // list of this customer's account numbers
    private JTextField amountField = new JTextField();
    private JTextField toField = new JTextField();          // destination account for transfer

    public TransactionPanel(Customer customer) {
        this.customer = customer;
        setLayout(new FlowLayout(FlowLayout.CENTER));

        // two columns: label | field.  0 rows = as many rows as needed
        JPanel form = new JPanel(new GridLayout(0, 2, 10, 14));
        form.setPreferredSize(new Dimension(520, 300));
        form.setBorder(BorderFactory.createEmptyBorder(20, 0, 0, 0));

        // green = money in, red = money out, blue = neutral (colour tells the meaning)
        JButton depositButton = Theme.button("Deposit", Theme.SUCCESS);
        JButton withdrawButton = Theme.button("Withdraw", Theme.DANGER);
        JButton transferButton = Theme.button("Transfer");

        depositButton.addActionListener(e -> deposit());
        withdrawButton.addActionListener(e -> withdraw());
        transferButton.addActionListener(e -> transfer());

        form.add(Theme.label("From / Own account"));
        form.add(accountBox);
        form.add(Theme.label("Amount (Rs.)"));
        form.add(amountField);
        form.add(Theme.label("Transfer to account no"));
        form.add(toField);
        form.add(depositButton);
        form.add(withdrawButton);
        form.add(transferButton);
        add(form);
        loadAccounts();
    }

    // fill the combo box with the customer's own account numbers.
    // The customer can only pick HIS accounts, so nobody can withdraw from another person's account.
    private void loadAccounts() {
        accountBox.removeAllItems();
        try {
            for (Account acc : bank.getAccounts(customer.getId())) {
                accountBox.addItem(acc.getAccNo());   // long is auto-boxed into Long
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ===== DEPOSIT BUTTON =====
    private void deposit() {
        try {
            long accNo = selectedAccount();
            bank.deposit(accNo, Validator.parseAmount(amountField.getText()));
            done("Deposit successful. New balance: Rs." + balanceOf(accNo));
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    // ===== WITHDRAW BUTTON =====
    // If the minimum balance rule is broken, InsufficientBalanceException is thrown
    // inside Account.withdraw() and its message appears here as a popup.
    private void withdraw() {
        try {
            long accNo = selectedAccount();
            bank.withdraw(accNo, Validator.parseAmount(amountField.getText()));
            done("Withdrawal successful. New balance: Rs." + balanceOf(accNo));
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    // ===== TRANSFER BUTTON =====
    private void transfer() {
        try {
            long from = selectedAccount();
            long to = Long.parseLong(toField.getText().trim());   // may throw NumberFormatException
            bank.transfer(from, to, Validator.parseAmount(amountField.getText()));
            done("Transfer successful. New balance: Rs." + balanceOf(from));

        } catch (NumberFormatException ex) {
            // MULTIPLE CATCH: the SPECIFIC exception comes first...
            Theme.showError(this, "Enter a valid account number");
        } catch (Exception ex) {
            // ...and the general Exception last. If the order was reversed, the
            // specific block would never run (compile error).
            Theme.showError(this, ex.getMessage());
        }
    }

    // returns the account number selected in the combo box
    private long selectedAccount() {
        Object selected = accountBox.getSelectedItem();
        if (selected == null) {
            throw new IllegalArgumentException("Please open an account first");
        }
        return (Long) selected;   // casting Object back to Long
    }

    // reads the fresh balance from the database to show it in the success message
    private double balanceOf(long accNo) throws Exception {
        return bank.getAccount(accNo).getBalance();
    }

    // common code after a successful operation: show message and clear the boxes
    private void done(String message) {
        Theme.showInfo(this, message);
        amountField.setText("");
        toField.setText("");
    }
}
