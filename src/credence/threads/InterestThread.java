/*
 * ====================================================================
 *  FILE     : InterestThread.java   (package threads)
 *  PURPOSE  : A background worker that adds interest to all savings
 *             accounts again and again after a fixed time.
 *
 *  CONCEPTS USED  (MULTITHREADING)
 *    1. Creating a thread by EXTENDING the Thread class
 *    2. Thread.sleep()        - wait between two rounds
 *    3. Daemon thread         - dies automatically when the app closes
 *    4. volatile variable     - safe stop flag shared between threads
 *    5. interrupt()           - wakes a sleeping thread so it can stop
 *
 *  WHY A THREAD?
 *    Interest must be given by the bank on its own, without any customer
 *    pressing a button, and without freezing the screen. A separate thread
 *    works silently in the background.
 *
 *  NOTE: For the demo it runs every 60 seconds. A real bank would run it
 *  once a month.
 * ====================================================================
 */
package credence.threads;

import credence.service.BankService;

public class InterestThread extends Thread {

    private int seconds;   // gap between two rounds

    // volatile: when another thread changes this value, this thread sees the new
    // value immediately (without volatile it might keep reading an old copy).
    private volatile boolean running = true;

    public InterestThread(int seconds) {
        this.seconds = seconds;
        setName("Interest-Thread");
        // daemon = background helper. If only daemon threads are left, Java exits.
        // Without this, closing the window would leave the program running.
        setDaemon(true);
    }

    // call this to stop the thread politely
    public void stopThread() {
        running = false;
        interrupt();   // wakes the thread if it is sleeping
    }

    // ===== run() : the code that the new thread executes =====
    @Override
    public void run() {
        while (running) {
            try {
                Thread.sleep(seconds * 1000L);   // wait (milliseconds)

                // BankService is synchronized, so this cannot clash with a
                // customer who is depositing money at the same moment.
                int count = BankService.getInstance().addInterestToAll();
                System.out.println("[Interest-Thread] Interest added to " + count + " accounts");

            } catch (InterruptedException e) {
                break;   // someone asked us to stop
            } catch (Exception e) {
                // an error in one round must not kill the thread forever
                System.out.println("[Interest-Thread] Error: " + e.getMessage());
            }
        }
    }
}
