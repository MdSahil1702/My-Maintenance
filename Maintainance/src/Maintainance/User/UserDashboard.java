package Maintainance.User;

import Maintainance.Client.Client;
import Maintainance.Database.Database;
import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.Util.Input;
import Maintainance.Util.PasswordUtil;
import Maintainance.Util.Validator;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class UserDashboard {

    public static void userDashboard(List<Client> clients, List<User> users, List<Payment> payments, String loginusername) {
        String username = loginusername;
        while (true) {
            User me = findUser(users, username);
            if (me == null) {
                System.out.println("Your account could not be found. Please log in again.");
                return;
            }
            System.out.println("\n==== Welcome, " + me.getFname() + " (Room " + me.roomLabel() + ") ====");
            System.out.println("1.Update Password/Username\n2.Pay Bill\n3.Paid Bill Record\n4.Exit");
            int a = Input.choice("Choose: ", 1, 4);
            if (a == 4) {
                System.out.println("Logged out.");
                return;
            }
            try {
                switch (a) {
                    case 1 -> username = updateUserPassword(username, users, clients, payments);
                    case 2 -> payBills(me, clients, users, payments);
                    case 3 -> paidrecord(me, payments);
                    default -> { }
                }
            } catch (Input.CancelledException e) {
                System.out.println("Cancelled.");
            }
        }
    }

    private static User findUser(List<User> users, String username) {
        for (User u : users) {
            if (u.isRegistered() && u.getUsername().equals(username)) return u;
        }
        return null;
    }

    private static Client findClient(List<Client> clients, String key) {
        for (Client c : clients) {
            if (c.getUniqueKey().equals(key)) return c;
        }
        return null;
    }

    /** This member's own bills. The room id comes from the logged-in user, never from typed input. */
    private static List<Payment> myBills(User me, List<Payment> payments, boolean paid) {
        String uid = Payment.makeUid(me.getUniquekey(), me.getWing(), me.getRoomno());
        List<Payment> mine = new ArrayList<>();
        for (Payment p : payments) {
            if (p.getUid().equals(uid) && p.isPaid() == paid) mine.add(p);
        }
        return mine;   // payments are already sorted newest first
    }

    private static void payBills(User me, List<Client> clients, List<User> users, List<Payment> payments) {
        System.out.println("\n==== Pay Bill ====");
        Client apartment = findClient(clients, me.getUniquekey());
        if (apartment == null || apartment.getAccountnumber() == null) {
            System.out.println("Your apartment admin has not added bank account details yet,");
            System.out.println("so online payment is not available. Please contact the admin.");
            return;
        }
        List<Payment> pending = myBills(me, payments, false);
        if (pending.isEmpty()) {
            System.out.println("You have no pending bills. All clear!");
            return;
        }
        System.out.printf("%-4s %-15s %12s%n", "sr", "Month", "Amount (Rs)");
        for (int i = 0; i < pending.size(); i++) {
            Payment p = pending.get(i);
            System.out.printf("%-4d %-15s %12s%n", i + 1, p.getMonth() + " " + p.getYear(), p.getAmount().toPlainString());
        }
        Payment bill = pending.get(Input.askInt("\nEnter the sr no. of the bill to pay (or 'exit'): ", 1, pending.size()) - 1);

        String acc = apartment.getAccountnumber();
        System.out.println("\nBill      : " + bill.getMonth() + " " + bill.getYear());
        System.out.println("Amount    : Rs " + bill.getAmount().toPlainString());
        System.out.println("Pay to    : " + apartment.getAccountname() + "  (A/c XXXXXX" + acc.substring(acc.length() - 4) + ")");
        if (!Input.askYesNo("Proceed to payment?")) {
            System.out.println("Payment cancelled.");
            return;
        }
        if (paymentMethod(me, bill)) {
            RetrievingAll.retrieveAll(users, clients, payments);
        }
    }

    /** Demo payment gateway: asks for a UPI app and id, then records the payment. No real money moves. */
    private static boolean paymentMethod(User me, Payment bill) {
        String[] methods = {"Paytm", "PhonePe", "Google Pay"};
        System.out.println("1.Paytm   2.PhonePe   3.Google Pay   4.Cancel");
        int m = Input.choice("Choose payment method: ", 1, 4);
        if (m == 4) {
            System.out.println("Payment cancelled.");
            return false;
        }
        String upi = Input.ask("Enter your " + methods[m - 1] + " UPI ID (e.g. name@okaxis): ",
                Validator::isUpiId, "Enter a valid UPI ID like name@bank.");
        System.out.println("\n[DEMO] A request for Rs " + bill.getAmount().toPlainString() + " was sent to " + upi + ".");
        if (!Input.askYesNo("Approve the request on your UPI app?")) {
            System.out.println("Payment rejected. Nothing was charged.");
            return false;
        }
        String ref = "TXN" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + ThreadLocalRandom.current().nextInt(1000, 10000);
        try {
            // UID comes from the logged-in member, and "Status='pending'" blocks paying twice.
            int rows = Database.execute(
                    "UPDATE payment SET Status='paid', Date=CURDATE(), PaidVia=?, TxnRef=? "
                  + "WHERE UID=? AND Month=? AND Year=? AND Status='pending'",
                    "UPI - " + methods[m - 1], ref,
                    Payment.makeUid(me.getUniquekey(), me.getWing(), me.getRoomno()), bill.getMonth(), bill.getYear());
            if (rows != 1) {
                System.out.println("  x This bill is no longer pending. Nothing was charged.");
                return false;
            }
        } catch (SQLException e) {
            System.out.println("  x Payment unsuccessful, try again. (" + e.getMessage() + ")");
            return false;
        }
        System.out.println("\nPayment successful!");
        System.out.println("Transaction ref : " + ref);
        System.out.println("Paid            : Rs " + bill.getAmount().toPlainString() + " for " + bill.getMonth() + " " + bill.getYear());
        System.out.println("(This is a demo gateway - no real money was moved.)");
        return true;
    }

    private static void paidrecord(User me, List<Payment> payments) {
        System.out.println("\n==== Paid Bill Record ====");
        List<Payment> paid = myBills(me, payments, true);
        if (paid.isEmpty()) {
            System.out.println("  (no paid bills yet)");
        } else {
            System.out.printf("%-4s %-15s %12s  %-11s %s%n", "sr", "Month", "Amount (Rs)", "Paid on", "Method");
            int sr = 1;
            for (Payment p : paid) {
                System.out.printf("%-4d %-15s %12s  %-11s %s%n", sr++, p.getMonth() + " " + p.getYear(),
                        p.getAmount().toPlainString(), p.getDate() == null ? "-" : p.getDate(),
                        p.getPaidVia() == null ? "-" : p.getPaidVia());
            }
        }
        Input.pause();
    }

    /** Changes the password or the username. @return the (possibly new) username */
    private static String updateUserPassword(String username, List<User> users, List<Client> clients, List<Payment> payments) {
        System.out.println("\n==== Update Password/Username ====");
        System.out.println("1.Update Password\n2.Update Username\n3.Back");
        int a = Input.choice("Choose: ", 1, 3);
        if (a == 3) return username;

        User me = findUser(users, username);
        String current = Input.secret("Current password: ");
        if (me == null || !PasswordUtil.verify(current, me.getUserpassword())) {
            System.out.println("  x Wrong password.");
            return username;
        }
        try {
            if (a == 1) {
                String np = Input.askNewPassword("New password: ");
                Database.execute("UPDATE buildingmember SET Password=? WHERE Username=?", PasswordUtil.hash(np), username);
                System.out.println("Password updated.");
            } else {
                String nu = Input.ask("New username: ", Validator::isUsername,
                        "Use 4-20 characters: letters, digits, underscore or dot.").toLowerCase();
                Database.execute("UPDATE buildingmember SET Username=? WHERE Username=?", nu, username);
                System.out.println("Username updated.");
                username = nu;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("  x That username is already taken.");
        } catch (SQLException e) {
            System.out.println("  x Database error: " + e.getMessage());
        }
        RetrievingAll.retrieveAll(users, clients, payments);
        return username;
    }
}
