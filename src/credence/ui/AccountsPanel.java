/*
 * ====================================================================
 *  FILE     : AccountsPanel.java   (package ui)
 *  PURPOSE  : First tab. Shows the customer's accounts, lets them open a
 *             new account, and shows the statement of the selected account.
 *
 *  CONCEPTS USED
 *    1. Inheritance              - extends JPanel
 *    2. Anonymous inner class    - non-editable table model
 *    3. Event handling           - ListSelectionListener (row click)
 *    4. Singleton usage          - BankService.getInstance()
 *    5. File handling            - saving the statement as a text file
 *    6. Exception handling       - every database call is in try/catch
 *
 *  FILE MAP
 *    constructor     : builds the screen
 *    loadAccounts()  : fills the top table from MySQL
 *    showStatement() : fills the bottom table for the clicked account
 *    openAccount()   : "Open New Account" button
 *    saveToFile()    : "Save Statement" button
 * ====================================================================
 */
package credence.ui;

import credence.model.Account;
import credence.model.Customer;
import credence.service.BankService;
import credence.util.Theme;
import credence.util.Validator;
import java.awt.*;
import java.io.FileWriter;
import java.io.PrintWriter;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class AccountsPanel extends JPanel {
    private Customer customer;

    // we do NOT write "new BankService()" (it is private). We ask for the one shared object.
    private BankService bank = BankService.getInstance();

    private DefaultTableModel accountModel;     // data of the top table
    private DefaultTableModel statementModel;   // data of the bottom table
    private JTable accountTable;
    private JComboBox<String> typeBox = new JComboBox<>(new String[]{"SAVINGS", "CURRENT"});
    private JTextField amountField = new JTextField(10);

    public AccountsPanel(Customer customer) {
        this.customer = customer;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // ===== ANONYMOUS INNER CLASS =====
        // A normal table lets the user edit any cell by double clicking.
        // We make a small unnamed subclass of DefaultTableModel and override
        // isCellEditable() to return false, so the cells are read-only.
        accountModel = new DefaultTableModel(new String[]{"Account No", "Type", "Balance (Rs.)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        statementModel = new DefaultTableModel(
                new String[]{"Date & Time", "Type", "Amount", "Balance After", "Note"}, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        accountTable = new JTable(accountModel);
        JTable statementTable = new JTable(statementModel);
        Theme.styleTable(accountTable);
        Theme.styleTable(statementTable);

        // ===== EVENT: ROW CLICKED =====
        // When the customer selects an account row, load its statement below.
        // getValueIsAdjusting() is true while the selection is still changing,
        // so we wait until it is final to avoid running the query twice.
        accountTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showStatement();
            }
        });

        JButton openButton = Theme.button("Open New Account");
        openButton.addActionListener(e -> openAccount());
        JButton saveButton = Theme.button("Save Statement as Text File", Theme.SUCCESS);
        saveButton.addActionListener(e -> saveToFile());

        // ----- top bar: open a new account -----
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        top.add(Theme.label("New account type:"));
        top.add(typeBox);
        top.add(Theme.label("Opening amount:"));
        top.add(amountField);
        top.add(openButton);

        // ----- middle: two tables, one above the other, with a movable divider -----
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(accountTable), new JScrollPane(statementTable));
        split.setDividerLocation(150);

        // ----- bottom bar: save button and a short note -----
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(saveButton);
        bottom.add(Theme.label("   Savings: min balance Rs.500, 4% yearly interest.  Current: no minimum, no interest."));

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);
        loadAccounts();
    }

    // ================================================================
    //  LOAD THE ACCOUNTS INTO THE TOP TABLE
    // ================================================================
    private void loadAccounts() {
        accountModel.setRowCount(0);   // clear old rows
        try {
            // for-each loop over the List<Account> that came from MySQL
            for (Account acc : bank.getAccounts(customer.getId())) {
                // polymorphism: acc.getType() gives SAVINGS or CURRENT automatically
                accountModel.addRow(new Object[]{acc.getAccNo(), acc.getType(),
                        String.format("%.2f", acc.getBalance())});
            }
            if (accountModel.getRowCount() > 0) {
                accountTable.setRowSelectionInterval(0, 0);   // select the first account automatically
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ================================================================
    //  LOAD THE STATEMENT OF THE SELECTED ACCOUNT
    // ================================================================
    private void showStatement() {
        statementModel.setRowCount(0);
        int row = accountTable.getSelectedRow();   // -1 means nothing is selected
        if (row == -1) {
            return;
        }
        try {
            long accNo = (Long) accountModel.getValueAt(row, 0);
            for (String[] line : bank.getStatement(accNo)) {
                statementModel.addRow(line);
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ================================================================
    //  "OPEN NEW ACCOUNT" BUTTON
    // ================================================================
    private void openAccount() {
        try {
            // parseAmount throws a friendly error if the text is not a positive number
            double opening = Validator.parseAmount(amountField.getText());
            long accNo = bank.openAccount(customer.getId(), (String) typeBox.getSelectedItem(), opening);
            Theme.showInfo(this, "Account opened. Your account number is " + accNo);
            amountField.setText("");
            loadAccounts();   // show the new account in the table
        } catch (Exception ex) {
            Theme.showError(this, ex.getMessage());
        }
    }

    // ================================================================
    //  "SAVE STATEMENT" BUTTON  (FILE HANDLING)
    // ================================================================
    private void saveToFile() {
        int row = accountTable.getSelectedRow();
        if (row == -1) {
            Theme.showError(this, "Select an account first");
            return;
        }
        long accNo = (Long) accountModel.getValueAt(row, 0);
        String fileName = "statement_" + accNo + ".txt";

        // FileWriter creates the file, PrintWriter lets us use println() like System.out.
        // try-with-resources closes (and saves) the file automatically.
        try (PrintWriter out = new PrintWriter(new FileWriter(fileName))) {
            out.println("CREDENCE BANK - ACCOUNT STATEMENT");
            out.println("Customer: " + customer.getName());
            out.println("Account : " + accNo);
            out.println("----------------------------------------");
            for (String[] t : bank.getStatement(accNo)) {
                out.println(t[0] + " | " + t[1] + " | " + t[2] + " | Bal: " + t[3] + " | " + t[4]);
            }
            Theme.showInfo(this, "Saved as " + fileName + " in the project folder");
        } catch (Exception e) {
            Theme.showError(this, "Could not save file: " + e.getMessage());
        }
    }
}
