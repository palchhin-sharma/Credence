/*
 * ====================================================================
 *  FILE     : LoginFrame.java   (package ui)
 *  PURPOSE  : The first screen. Customers and admin login here, and new
 *             customers can register through a popup form.
 *
 *  CONCEPTS USED
 *    1. Inheritance            - LoginFrame extends JFrame (a window)
 *    2. Swing layouts          - GridLayout, BoxLayout, FlowLayout
 *    3. Event handling         - lambda expressions as button listeners
 *    4. Exception handling     - errors from the service become popups
 *    5. Layered design         - this screen has NO business rules; it only
 *                                collects text and calls AuthService
 *
 *  FILE MAP
 *    makeBanner()          : blue panel on the left
 *    makeForm()            : login form on the right
 *    doLogin()             : what happens when Login is clicked
 *    showRegisterDialog()  : popup for a new customer
 * ====================================================================
 */
package credence.ui;

import credence.model.Customer;
import credence.service.AuthService;
import credence.util.Theme;
import java.awt.*;
import javax.swing.*;

// extends JFrame = "a LoginFrame IS-A window", so it gets all window features for free
public class LoginFrame extends JFrame {

    // ===== SCREEN COMPONENTS =====
    private JTextField userField = new JTextField();
    private JPasswordField passField = new JPasswordField();   // hides the typed characters
    private JRadioButton customerButton = new JRadioButton("Customer", true);
    private JRadioButton adminButton = new JRadioButton("Admin");

    // the screen talks only to the service, never to the database directly
    private AuthService authService = new AuthService();

    public LoginFrame() {
        setTitle("Credence Bank - Login");
        setSize(820, 480);
        setDefaultCloseOperation(EXIT_ON_CLOSE);   // closing this window ends the program
        setLocationRelativeTo(null);               // null = centre of the screen

        // GridLayout(1, 2) = 1 row and 2 equal columns: banner | form
        setLayout(new GridLayout(1, 2));
        add(makeBanner());
        add(makeForm());
    }

    // ================================================================
    //  LEFT SIDE : blue banner with the bank name
    // ================================================================
    private JPanel makeBanner() {
        JPanel banner = new JPanel();
        banner.setBackground(Theme.PRIMARY);
        // BoxLayout.Y_AXIS stacks the components one below the other
        banner.setLayout(new BoxLayout(banner, BoxLayout.Y_AXIS));
        banner.setBorder(BorderFactory.createEmptyBorder(150, 30, 0, 20));   // top, left, bottom, right gap

        JLabel name = new JLabel("CREDENCE");
        name.setFont(new Font("SansSerif", Font.BOLD, 40));
        name.setForeground(Color.WHITE);

        JLabel tag = new JLabel("Banking you can trust");
        tag.setFont(new Font("SansSerif", Font.PLAIN, 16));
        tag.setForeground(Theme.ACCENT);

        banner.add(name);
        banner.add(Box.createVerticalStrut(10));   // empty space of 10 pixels
        banner.add(tag);
        return banner;
    }

    // ================================================================
    //  RIGHT SIDE : the login form
    // ================================================================
    private JPanel makeForm() {
        // GridLayout(0, 1) = any number of rows, 1 column -> a simple vertical form
        JPanel form = new JPanel(new GridLayout(0, 1, 8, 8));
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createEmptyBorder(40, 40, 40, 40));

        // ButtonGroup makes the two radio buttons exclusive (only one can be selected)
        ButtonGroup group = new ButtonGroup();
        group.add(customerButton);
        group.add(adminButton);
        customerButton.setBackground(Color.WHITE);
        adminButton.setBackground(Color.WHITE);
        JPanel roles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        roles.setBackground(Color.WHITE);
        roles.add(customerButton);
        roles.add(adminButton);

        JButton loginButton = Theme.button("Login");
        JButton registerButton = Theme.button("New customer? Register", Theme.ACCENT);
        registerButton.setForeground(Color.BLACK);

        // ===== EVENT HANDLING =====
        // A lambda "e -> doLogin()" is a short way of writing an ActionListener.
        // It means: "when this button is clicked, run doLogin()".
        loginButton.addActionListener(e -> doLogin());
        registerButton.addActionListener(e -> showRegisterDialog());
        passField.addActionListener(e -> doLogin());   // pressing ENTER in the password box also logs in

        form.add(Theme.heading("Welcome"));
        form.add(roles);
        form.add(Theme.label("Email / Admin username"));
        form.add(userField);
        form.add(Theme.label("Password"));
        form.add(passField);
        form.add(loginButton);
        form.add(registerButton);
        return form;
    }

    // ================================================================
    //  LOGIN BUTTON CLICKED
    // ================================================================
    private void doLogin() {
        String user = userField.getText().trim();
        String pass = new String(passField.getPassword());   // password box gives char[], convert to String
        try {
            if (adminButton.isSelected()) {
                String admin = authService.adminLogin(user, pass);
                new AdminFrame(admin).setVisible(true);
            } else {
                Customer customer = authService.login(user, pass);
                new DashboardFrame(customer).setVisible(true);
            }
            dispose();   // close the login window after a successful login

        } catch (Exception ex) {
            // The service throws an exception for wrong password, locked account, etc.
            // We show its message in a popup. The program does not crash.
            Theme.showError(this, ex.getMessage());
        }
    }

    // ================================================================
    //  REGISTER POPUP
    // ================================================================
    // WHY a popup and not a new class: JOptionPane can show a ready form,
    // so we avoid writing a whole extra window class.
    private void showRegisterDialog() {
        JTextField nameField = new JTextField();
        JTextField emailField = new JTextField();
        JTextField phoneField = new JTextField();
        JPasswordField newPassField = new JPasswordField();

        // label, field, label, field ... JOptionPane lays them out in order
        Object[] fields = {
            "Full name", nameField,
            "Email", emailField,
            "Phone (10 digits)", phoneField,
            "Password (minimum 6 characters)", newPassField
        };

        int choice = JOptionPane.showConfirmDialog(this, fields,
                "Register new customer", JOptionPane.OK_CANCEL_OPTION);

        if (choice == JOptionPane.OK_OPTION) {
            try {
                authService.register(nameField.getText(), emailField.getText().trim(),
                        phoneField.getText().trim(), new String(newPassField.getPassword()));
                Theme.showInfo(this, "Registration successful! You can login now.");
            } catch (Exception ex) {
                Theme.showError(this, ex.getMessage());
            }
        }
    }
}
