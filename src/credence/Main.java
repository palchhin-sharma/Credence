/*
 * ====================================================================
 *  FILE     : Main.java
 *  PROJECT  : Credence - Bank Management System
 *  PURPOSE  : This is the starting point of the whole project.
 *             It checks the database, starts the background threads
 *             and then opens the login screen.
 *
 *  CONCEPTS USED HERE
 *    1. JDBC connection check    (DBMS)
 *    2. Multithreading           (InterestThread and FraudWatchThread)
 *    3. Swing event thread       (SwingUtilities.invokeLater)
 * ====================================================================
 */
package credence;

import credence.db.DBConnection;
import credence.threads.FraudWatchThread;
import credence.threads.InterestThread;
import credence.ui.LoginFrame;
import java.sql.Connection;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {

        // ===== STEP 1 : CHECK THE DATABASE =====
        // WHY: If MySQL is not running or the password is wrong, the whole app is useless.
        // So we test the connection first and stop with a clear message instead of crashing later.
        // try-with-resources closes the connection automatically after the test.
        try (Connection con = DBConnection.getConnection()) {
            System.out.println("Connected to MySQL successfully");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                "Could not connect to MySQL.\nCheck username/password in DBConnection.java\n"
                + "and run sql/credence.sql first.\n\n" + e.getMessage());
            return;   // stop the program
        }

        // ===== STEP 2 : START BACKGROUND THREADS (MULTITHREADING) =====
        // WHY: Interest calculation and fraud checking are slow, repeating jobs.
        // If we did them on the main thread the screen would hang.
        // So they run on their own threads while the user keeps using the app.

        // Way 1: a class that EXTENDS Thread. 60 means "every 60 seconds" (for demo).
        InterestThread interestThread = new InterestThread(60);
        interestThread.start();   // start() creates a new thread and calls run()

        // Way 2: a class that IMPLEMENTS Runnable, given to a Thread object.
        Thread fraudThread = new Thread(new FraudWatchThread());
        fraudThread.setName("FraudWatch-Thread");
        fraudThread.setDaemon(true);   // daemon = stops automatically when the app is closed
        fraudThread.start();

        // ===== STEP 3 : OPEN THE LOGIN SCREEN =====
        // WHY invokeLater: Swing screens must be created on the Swing event thread,
        // otherwise they can freeze or behave randomly. This line puts the job on that thread.
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}
