package Maintainance.Client;

import Maintainance.Database.Database;
import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.User.User;
import Maintainance.Util.Input;
import Maintainance.Util.PasswordUtil;
import Maintainance.Util.Validator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ClientDashboard {

    public static void clientDashboard(List<Client> clients, String loginusername, List<User> users, List<Payment> payments) {
        String username = loginusername;
        while (true) {
            Client me = findClient(clients, username);
            if (me == null) {
                System.out.println("Your account could not be found. Please log in again.");
                return;
            }
            System.out.println("\n==== Admin Dashboard - " + me.getApartment() + " ====");
            System.out.println("1.Update Password/Username\n2.UpdateMaintenaince\n3.Check Payment\n4.Add Bank Account"
                    + (me.getAccountnumber() == null ? "   <-- not added yet" : "") + "\n5.Exit");
            int a = Input.choice("Choose: ", 1, 5);
            if (a == 5) {
                System.out.println("Logged out.");
                return;
            }
            try {
                switch (a) {
                    case 1 -> username = updatePassword(me, clients, users, payments);
                    case 2 -> updateMaintenaince(me, users, payments);
                    case 3 -> checkStatuss(me, users, payments);
                    case 4 -> addBank(me);
                    default -> { }
                }
            } catch (Input.CancelledException e) {
                System.out.println("Cancelled.");
            }
            RetrievingAll.retrieveAll(users, clients, payments);   // show fresh data on the next screen
        }
    }

    private static Client findClient(List<Client> clients, String username) {
        for (Client c : clients) {
            if (c.getUsername().equals(username)) return c;
        }
        return null;
    }

    // ------------------------------------------------------------------ bank account

    private static void addBank(Client me) {
        System.out.println("\n==== Bank Account ====");
        if (me.getAccountnumber() != null) {
            System.out.println("Current account : " + me.getAccountnumber());
            System.out.println("Account holder  : " + me.getAccountname());
            if (!Input.askYesNo("Change it?")) return;
        }
        String accnumber = Input.ask("Enter the Account Number (9-18 digits): ", Validator::isAccountNumber,
                "Account number must be 9 to 18 digits.");
        while (true) {
            String again = Input.line("Confirm the Account number: ");
            if (again.equals(accnumber)) break;
            System.out.println("  x Account numbers do not match.");
        }
        String accname = Input.ask("Enter Account Name: ", Validator::isAccountName, "Enter a valid account name.");
        try {
            Database.execute("UPDATE buildingregistered SET AccountNumber=?, AccountName=? WHERE UniqueKey=?",
                    accnumber, accname, me.getUniqueKey());
            System.out.println("Bank account saved.");
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("  x This account number is already linked to another apartment.");
        } catch (SQLException e) {
            System.out.println("  x Database error: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ check payments

    private static void checkStatuss(Client me, List<User> users, List<Payment> payments) {
        System.out.println("\n==== Check Payment ====");
        System.out.println("1.Pending   2.Paid  3.By Month  4.By Room No  5.Monthly Summary  6.Members  7.Back");
        int a = Input.choice("Choose: ", 1, 7);
        if (a == 7) return;

        String key = me.getUniqueKey();
        Map<String, User> rooms = new HashMap<>();      // uid -> room, so every bill shows ITS OWN room
        for (User u : users) {
            if (u.getUniquekey().equals(key)) {
                rooms.put(Payment.makeUid(key, u.getWing(), u.getRoomno()), u);
            }
        }
        List<Payment> mine = new ArrayList<>();
        for (Payment p : payments) {
            if (p.getUk().equals(key)) mine.add(p);
        }

        List<Payment> result = new ArrayList<>();
        switch (a) {
            case 1 -> mine.stream().filter(p -> !p.isPaid()).forEach(result::add);
            case 2 -> mine.stream().filter(Payment::isPaid).forEach(result::add);
            case 3 -> {
                String month = Input.askMonth("Enter the Month Name: ");
                int year = Input.askYear("Enter the Year: ");
                System.out.println("1.Pending 2.Paid 3.Together");
                int b = Input.choice("Choose: ", 1, 3);
                for (Payment p : mine) {
                    boolean statusOk = b == 3 || (b == 1 && !p.isPaid()) || (b == 2 && p.isPaid());
                    if (statusOk && p.getMonth().equals(month) && p.getYear() == year) result.add(p);
                }
            }
            case 4 -> {
                String wing = Input.askWing("Enter the Wing (if no wing enter -): ");
                int room = Input.askInt("Enter the Roomno: ", 1, 9999);
                String uid = Payment.makeUid(key, wing, String.valueOf(room));
                if (!rooms.containsKey(uid)) {
                    System.out.println("  x No such wing / room in your apartment.");
                    return;
                }
                for (Payment p : mine) {
                    if (p.getUid().equals(uid)) result.add(p);
                }
            }
            case 5 -> {
                monthlySummary(mine);
                return;
            }
            case 6 -> {
                showMembers(users, key);
                return;
            }
            default -> { }
        }
        printPayments(result, rooms);
        Input.pause();
    }

    private static void printPayments(List<Payment> list, Map<String, User> rooms) {
        if (list.isEmpty()) {
            System.out.println("  (no matching payment found)");
            return;
        }
        System.out.printf("%-4s %-10s %-15s %12s  %-8s %-11s %s%n", "sr", "Room", "Month", "Amount (Rs)", "Status", "Paid on", "Method");
        System.out.println("-".repeat(85));
        int sr = 1;
        for (Payment p : list) {
            User u = rooms.get(p.getUid());
            System.out.printf("%-4d %-10s %-15s %12s  %-8s %-11s %s%n", sr++, u == null ? "?" : u.roomLabel(),
                    p.getMonth() + " " + p.getYear(), p.getAmount().toPlainString(), p.getStatus(),
                    p.getDate() == null ? "-" : p.getDate(), p.getPaidVia() == null ? "-" : p.getPaidVia());
        }
    }

    private static void monthlySummary(List<Payment> mine) {
        String month = Input.askMonth("Enter the Month Name: ");
        int year = Input.askYear("Enter the Year: ");
        int paid = 0, pending = 0;
        BigDecimal paidAmount = BigDecimal.ZERO, pendingAmount = BigDecimal.ZERO;
        for (Payment p : mine) {
            if (p.getMonth().equals(month) && p.getYear() == year) {
                if (p.isPaid()) {
                    paid++;
                    paidAmount = paidAmount.add(p.getAmount());
                } else {
                    pending++;
                    pendingAmount = pendingAmount.add(p.getAmount());
                }
            }
        }
        System.out.println("\n" + month + " " + year);
        if (paid + pending == 0) {
            System.out.println("  No bills created for this month yet.");
        } else {
            System.out.printf("  Bills created : %d%n", paid + pending);
            System.out.printf("  Paid          : %d rooms   Rs %s%n", paid, paidAmount.toPlainString());
            System.out.printf("  Pending       : %d rooms   Rs %s%n", pending, pendingAmount.toPlainString());
            System.out.printf("  Total billed  : Rs %s%n", paidAmount.add(pendingAmount).toPlainString());
        }
        Input.pause();
    }

    private static void showMembers(List<User> users, String key) {
        System.out.printf("%-4s %-10s %-25s %-12s %s%n", "sr", "Room", "Member", "Phone", "Username");
        System.out.println("-".repeat(70));
        int sr = 1, registered = 0;
        for (User u : users) {
            if (!u.getUniquekey().equals(key)) continue;
            if (u.isRegistered()) registered++;
            System.out.printf("%-4d %-10s %-25s %-12s %s%n", sr++, u.roomLabel(), u.fullName(),
                    u.getPhoneno() == null ? "-" : u.getPhoneno(), u.getUsername() == null ? "-" : u.getUsername());
        }
        System.out.println("\n" + registered + " of " + (sr - 1) + " rooms registered.");
        Input.pause();
    }

    // ------------------------------------------------------------------ maintenance bills

    private static void updateMaintenaince(Client me, List<User> users, List<Payment> payments) {
        System.out.println("\n==== Update Maintenaince ====");
        System.out.println("1.Maintenaince for All at a time\n2.Maintenaince for Particular Member\n"
                + "3.Updating status of Member(Paid or Pending)\n4.Back");
        int a = Input.choice("Choose: ", 1, 4);
        if (a == 4) return;
        String key = me.getUniqueKey();
        try {
            if (a == 1) {
                BigDecimal amount = Input.askAmount("Enter the Amount (Rs): ");
                String month = Input.askMonth("Enter the Month Name: ");
                int year = Input.askYear("Enter the Year: ");
                if (!Input.askYesNo("Create/update Rs " + amount + " bills for ALL rooms for " + month + " " + year + "?")) return;

                int rooms = 0, alreadyPaid = 0;
                for (User u : users) {
                    if (u.getUniquekey().equals(key)) rooms++;
                }
                for (Payment p : payments) {
                    if (p.getUk().equals(key) && p.isPaid() && p.getMonth().equals(month) && p.getYear() == year) alreadyPaid++;
                }
                // Only THIS apartment's rooms (AptKey = ?), and a paid bill is never changed.
                Database.execute(
                        "INSERT INTO payment (UK, UID, Month, Year, Amount, Status) "
                      + "SELECT AptKey, CONCAT(AptKey,'|',Wing,'|',RoomNo), ?, ?, ?, 'pending' "
                      + "FROM buildingmember WHERE AptKey = ? "
                      + "ON DUPLICATE KEY UPDATE Amount = IF(Status='pending', VALUES(Amount), Amount)",
                        month, year, amount, key);
                System.out.println("Done. Bills set for " + rooms + " rooms for " + month + " " + year + ".");
                if (alreadyPaid > 0) {
                    System.out.println("Note: " + alreadyPaid + " bill(s) were already PAID and were left unchanged.");
                }
            } else {
                String wing = Input.askWing("Enter Wing (if no wing enter -): ");
                int room = Input.askInt("Enter RoomNo: ", 1, 9999);
                String uid = Payment.makeUid(key, wing, String.valueOf(room));
                if (!roomExists(users, key, wing, String.valueOf(room))) {
                    System.out.println("  x The particular roomno was not found in your apartment.");
                    return;
                }
                if (a == 2) {
                    BigDecimal amount = Input.askAmount("Enter the Amount (Rs): ");
                    String month = Input.askMonth("Enter the Month Name: ");
                    int year = Input.askYear("Enter the Year: ");
                    Payment existing = findPayment(payments, uid, month, year);
                    if (existing != null && existing.isPaid()) {
                        System.out.println("  x That bill is already PAID, so its amount cannot be changed.");
                        return;
                    }
                    Database.execute(
                            "INSERT INTO payment (UK, UID, Month, Year, Amount, Status) VALUES (?,?,?,?,?,'pending') "
                          + "ON DUPLICATE KEY UPDATE Amount = IF(Status='pending', VALUES(Amount), Amount)",
                            key, uid, month, year, amount);
                    System.out.println("Bill saved.");
                } else {
                    String month = Input.askMonth("Enter the Month Name: ");
                    int year = Input.askYear("Enter the Year: ");
                    if (findPayment(payments, uid, month, year) == null) {
                        System.out.println("  x No bill exists for that room and month. Create the bill first.");
                        return;
                    }
                    System.out.println("1.Mark as PAID (cash / cheque received)\n2.Mark as PENDING (undo a mistake)\n3.Back");
                    int s = Input.choice("Choose: ", 1, 3);
                    if (s == 3) return;
                    int rows = (s == 1)
                        ? Database.execute("UPDATE payment SET Status='paid', Date=CURDATE(), PaidVia='Cash/Manual (admin)', TxnRef=NULL "
                                         + "WHERE UID=? AND Month=? AND Year=? AND Status='pending'", uid, month, year)
                        : Database.execute("UPDATE payment SET Status='pending', Date=NULL, PaidVia=NULL, TxnRef=NULL "
                                         + "WHERE UID=? AND Month=? AND Year=? AND Status='paid'", uid, month, year);
                    System.out.println(rows == 1 ? "Bill updated."
                            : "  x Nothing changed - the bill is already " + (s == 1 ? "paid." : "pending."));
                }
            }
        } catch (SQLException e) {
            System.out.println("  x Database error: " + e.getMessage());
        }
    }

    private static boolean roomExists(List<User> users, String key, String wing, String roomNo) {
        for (User u : users) {
            if (u.getUniquekey().equals(key) && u.getWing().equals(wing) && u.getRoomno().equals(roomNo)) return true;
        }
        return false;
    }

    private static Payment findPayment(List<Payment> payments, String uid, String month, int year) {
        for (Payment p : payments) {
            if (p.getUid().equals(uid) && p.getMonth().equals(month) && p.getYear() == year) return p;
        }
        return null;
    }

    // ------------------------------------------------------------------ account settings

    /** Changes the password or the username. @return the (possibly new) username */
    private static String updatePassword(Client me, List<Client> clients, List<User> users, List<Payment> payments) {
        System.out.println("\n==== Update Password/Username ====");
        System.out.println("1.Update Password\n2.Update Username\n3.Back");
        int a = Input.choice("Choose: ", 1, 3);
        if (a == 3) return me.getUsername();

        String current = Input.secret("Current password: ");
        if (!PasswordUtil.verify(current, me.getUserpassword())) {
            System.out.println("  x Wrong password.");
            return me.getUsername();
        }
        String username = me.getUsername();
        try {
            if (a == 1) {
                String np = Input.askNewPassword("New password: ");
                Database.execute("UPDATE buildingregistered SET Password=? WHERE UniqueKey=?", PasswordUtil.hash(np), me.getUniqueKey());
                System.out.println("Password updated.");
            } else {
                String nu = Input.ask("New username: ", Validator::isUsername,
                        "Use 4-20 characters: letters, digits, underscore or dot.").toLowerCase();
                Database.execute("UPDATE buildingregistered SET Username=? WHERE UniqueKey=?", nu, me.getUniqueKey());
                System.out.println("Username updated.");
                username = nu;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("  x That username is already taken.");
        } catch (SQLException e) {
            System.out.println("  x Database error: " + e.getMessage());
        }
        return username;
    }
}
