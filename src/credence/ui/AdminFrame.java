/*
 * ====================================================================
 *  FILE     : AdminFrame.java   (package ui)
 *  PURPOSE  : The admin window. Three tabs:
 *               1. Customers      - see all customers, lock or unlock them
 *               2. Loan Requests  - approve or reject loans
 *               3. Fraud Alerts   - alerts saved by FraudWatchThread
 *             The header has "Bank Summary" and "Export CSV" buttons.
 *
 *  CONCEPTS USED
 *    1. Inheritance            - extends JFrame
 *    2. Varargs (String...)    - makeModel() accepts any number of column names
 *    3. Anonymous inner class  - read-only tables
 *    4. Code reuse             - wrap() builds the same layout for all 3 tabs
 *    5. Output of other layers - alerts here were created by a BACKGROUND THREAD
 *
 *  FILE MAP
 *    constructor / makeHeader : window and top bar
 *    customers tab            : makeCustomersTab, loadCustomers, changeLock
 *    loans tab                : makeLoansTab, loadLoans, decideLoan
 *    alerts tab               : makeAlertsTab, loadAlerts
 *    common                   : wrap, showSummary
 * ====================================================================
 */
package credence.ui;

import credence.dao.CustomerDAO;
import credence.model.Customer;
import credence.model.Loan;
import credence.service.BankService;
import credence.service.ReportService;
import credence.util.Theme;
import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class AdminFrame extends JFrame {
    private BankService bank = BankService.getInstance();
    private CustomerDAO customerDAO = new CustomerDAO();

    // one table model per tab. The model holds the data, the JTable only displays it.
    private DefaultTableModel customerModel = makeModel("Id", "Name", "Email", "Phone", "Status");
    private DefaultTableModel loanModel = makeModel("Loan Id", "Customer Id", "Account", "Amount", "Years", "EMI", "Status");
    private DefaultTableModel alertModel = makeModel("Id", "Account", "Alert", "Time");
    private JTable customerTable = new JTable(customerModel);
    private JTable loanTable = new JTable(loanModel);

    public AdminFrame(String adminName) {
        setTitle("Credence Bank - Admin Panel");
        setSize(950, 560);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(makeHeader(adminName), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);
        tabs.addTab("Customers", makeCustomersTab());
        tabs.addTab("Loan Requests", makeLoansTab());
        tabs.addTab("Fraud Alerts", makeAlertsTab());

        // reload the data of a tab every time it is opened, so the admin always sees
        // the latest information (for example a new alert from the background thread)
        tabs.addChangeListener(e -> {
            int index = tabs.getSelectedIndex();
            if (index == 0) {
                loadCustomers();
            } else if (index == 1) {
                loadLoans();
            } else {
                loadAlerts();
            }
        });
        add(tabs, BorderLayout.CENTER);

        // first load
        loadCustomers();
        loadLoans();
        loadAlerts();
    }

    // ===== VARARGS =====
    // "String... columns" means we can write makeModel("A","B") or makeModel("A","B","C","D").
    // Inside the method 'columns' behaves like a String array.
    // The anonymous inner class makes every cell read-only.
    private DefaultTableModel makeModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
    }

    // ===== BLUE HEADER =====
    private JPanel makeHeader(String adminName) {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("Credence  |  Admin: " + adminName);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        title.setForeground(Color.WHITE);

        JButton summaryButton = Theme.button("Bank Summary", Theme.ACCENT);
        summaryButton.setForeground(Color.BLACK);
        summaryButton.addActionListener(e -> showSummary());

        JButton exportButton = Theme.button("Export CSV", Theme.SUCCESS);
        exportButton.addActionListener(e -> exportCsv());

        JButton logout = Theme.button("Logout", Theme.DANGER);
        logout.addActionListener(e -> {
            new LoginFrame().setVisible(true);
            dispose();
        });

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);   // transparent, so the blue header shows through
        right.add(summaryButton);
        right.add(exportButton);
        right.add(logout);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    // ================================================================
    //  TAB 1 : CUSTOMERS  (lock / unlock)
    // ================================================================
    private JPanel makeCustomersTab() {
        Theme.styleTable(customerTable);
        JButton unlockButton = Theme.button("Unlock Selected", Theme.SUCCESS);
        JButton lockButton = Theme.button("Lock Selected", Theme.DANGER);
        unlockButton.addActionListener(e -> changeLock(false));
        lockButton.addActionListener(e -> changeLock(true));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        bottom.add(unlockButton);
        bottom.add(lockButton);
        return wrap(customerTable, bottom);
    }

    private void loadCustomers() {
        customerModel.setRowCount(0);
        try {
            for (Customer c : customerDAO.findAll()) {
                // ternary operator: condition ? valueIfTrue : valueIfFalse
                String status = c.isLocked() ? "LOCKED" : "Active";
                customerModel.addRow(new Object[]{c.getId(), c.getName(), c.getEmail(), c.getPhone(), status});
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // lock = true locks the selected customer, lock = false unlocks him.
    // One method for both buttons avoids duplicate code.
    private void changeLock(boolean lock) {
        int row = customerTable.getSelectedRow();
        if (row == -1) {
            Theme.showError(this, "Please select a customer first");
            return;
        }
        try {
            int id = (Integer) customerModel.getValueAt(row, 0);
            customerDAO.setLocked(id, lock);
            loadCustomers();
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ================================================================
    //  TAB 2 : LOAN REQUESTS  (approve / reject)
    // ================================================================
    private JPanel makeLoansTab() {
        Theme.styleTable(loanTable);
        JButton approveButton = Theme.button("Approve", Theme.SUCCESS);
        JButton rejectButton = Theme.button("Reject", Theme.DANGER);
        approveButton.addActionListener(e -> decideLoan(true));
        rejectButton.addActionListener(e -> decideLoan(false));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        bottom.add(approveButton);
        bottom.add(rejectButton);
        return wrap(loanTable, bottom);
    }

    private void loadLoans() {
        loanModel.setRowCount(0);
        try {
            for (Loan l : bank.getAllLoans()) {
                loanModel.addRow(new Object[]{l.getId(), l.getCustomerId(), l.getAccNo(),
                        l.getAmount(), l.getYears(), l.getEmi(), l.getStatus()});
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // approve = true -> approve (money is credited), approve = false -> reject
    private void decideLoan(boolean approve) {
        int row = loanTable.getSelectedRow();
        if (row == -1) {
            Theme.showError(this, "Please select a loan first");
            return;
        }
        try {
            int loanId = (Integer) loanModel.getValueAt(row, 0);
            if (approve) {
                bank.approveLoan(loanId);   // credits the loan amount into the customer's account
                Theme.showInfo(this, "Loan approved and amount credited to the account");
            } else {
                bank.rejectLoan(loanId);
                Theme.showInfo(this, "Loan rejected");
            }
            loadLoans();
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ================================================================
    //  TAB 3 : FRAUD ALERTS
    // ================================================================
    // These rows are written into MySQL by FraudWatchThread in the background.
    // The admin only READS them here.
    private JPanel makeAlertsTab() {
        JTable alertTable = new JTable(alertModel);
        Theme.styleTable(alertTable);
        JButton reload = Theme.button("Reload");
        reload.addActionListener(e -> loadAlerts());

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(reload);
        bottom.add(Theme.label("  Transactions of Rs.50000 or more and locked accounts are shown here"));
        return wrap(alertTable, bottom);
    }

    private void loadAlerts() {
        alertModel.setRowCount(0);
        try {
            for (String[] row : bank.getAlerts()) {
                alertModel.addRow(row);
            }
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ================================================================
    //  COMMON HELPERS
    // ================================================================

    // All three tabs have the same shape: table in the middle, buttons at the bottom.
    // Writing this once avoids copying the same 4 lines three times.
    private JPanel wrap(JTable table, JPanel bottom) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(new JScrollPane(table), BorderLayout.CENTER);   // scroll bars when rows are many
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    // ===== BANK SUMMARY : totals, top accounts, loan counts =====
    // The calculation is done by ReportService (Stream API).
    private void showSummary() {
        try {
            Theme.showInfo(this, ReportService.buildSummary(bank.getAllAccounts(), bank.getAllLoans()));
        } catch (Exception e) {
            Theme.showError(this, e.getMessage());
        }
    }

    // ===== EXPORT ALL ACCOUNTS TO CSV (FILE HANDLING) =====
    private void exportCsv() {
        try {
            ReportService.exportAccountsCsv(bank.getAllAccounts(), "accounts_report.csv");
            Theme.showInfo(this, "Saved as accounts_report.csv in the project folder");
        } catch (Exception e) {
            Theme.showError(this, "Could not export: " + e.getMessage());
        }
    }
}
