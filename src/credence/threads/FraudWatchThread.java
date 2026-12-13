/*
 * ====================================================================
 *  FILE     : FraudWatchThread.java   (package threads)
 *  PURPOSE  : A background watchman that saves suspicious-activity alerts
 *             in the database.
 *
 *  CONCEPTS USED  (MULTITHREADING)
 *    1. Creating a thread by IMPLEMENTING Runnable
 *    2. BlockingQueue        - PRODUCER-CONSUMER pattern
 *    3. queue.take()         - sleeps until a message arrives (no wasted CPU)
 *
 *  HOW IT WORKS (producer-consumer)
 *    PRODUCER : BankService / AuthService put a message in the queue
 *               ("Large withdrawal of Rs.60000").
 *    CONSUMER : this thread takes the message out and saves it in MySQL.
 *    The customer's transaction does not have to wait for the database write.
 *
 *  WHY Runnable AND NOT extends Thread?
 *    Here we show the second way of making threads. Runnable is more flexible
 *    because the class can still extend some other class if needed.
 * ====================================================================
 */
package credence.threads;

import credence.dao.TransactionDAO;
import credence.service.BankService;

public class FraudWatchThread implements Runnable {

    private TransactionDAO transactionDAO = new TransactionDAO();

    @Override
    public void run() {
        while (true) {
            try {
                // take() BLOCKS: the thread sleeps here until an alert is available.
                // BlockingQueue is thread-safe, so the producer and consumer do not
                // need any extra synchronized code.
                String[] alert = BankService.alertQueue.take();

                // alert[0] = account number, alert[1] = message
                transactionDAO.addAlert(Long.parseLong(alert[0]), alert[1]);
                System.out.println("[FraudWatch] " + alert[1]);

            } catch (InterruptedException e) {
                break;   // thread was asked to stop
            } catch (Exception e) {
                System.out.println("[FraudWatch] Error: " + e.getMessage());
            }
        }
    }
}
