package Maintainance.Running;

import Maintainance.Client.Client;
import Maintainance.Client.ClientLogin;
import Maintainance.Client.ClientRegistration;
import Maintainance.Database.Database;
import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.User.User;
import Maintainance.User.UserLogin;
import Maintainance.User.UserRegistration;
import Maintainance.Util.Input;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class run {

    public static void main(String[] args) {
        System.out.println("=======================================");
        System.out.println("   Apartment Maintenance Payment System");
        System.out.println("=======================================");

        List<User> users = new ArrayList<>();
        List<Client> clients = new ArrayList<>();
        List<Payment> payments = new ArrayList<>();

        try {
            Database.createTables();
            RetrievingAll.retrieveAll(users, clients, payments);
        } catch (SQLException | RuntimeException e) {
            System.out.println("\nCould not connect to the database: " + e.getMessage());
            System.out.println("Check that MySQL is running and that db.properties has the right");
            System.out.println("db.url, db.user and db.password (see db.properties.example).");
            return;
        }

        try {
            while (true) {
                try {
                    System.out.println("\nWho are you?");
                    System.out.println("1.Apartment (Administrator)\n2.Apartment Member\n3.Exit");
                    int a = Input.choice("Choose: ", 1, 3);
                    if (a == 1) {
                        apartment(clients, users, payments);
                    } else if (a == 2) {
                        apartmentMember(clients, users, payments);
                    } else {
                        System.out.println("Goodbye!");
                        return;
                    }
                } catch (Input.InputEndedException e) {
                    throw e;
                } catch (RuntimeException e) {
                    // Safety net: an unexpected error must not kill the whole program.
                    System.out.println("\n  x Something went wrong: " + e.getMessage());
                }
            }
        } catch (Input.InputEndedException e) {
            System.out.println("\nInput closed. Goodbye!");
        }
    }

    public static void apartment(List<Client> clients, List<User> users, List<Payment> payments) {
        while (true) {
            System.out.println("\n==== Apartment Administrator ====\n1.Registration\n2.Login\n3.Back");
            int a = Input.choice("Choose: ", 1, 3);
            if (a == 1) {
                ClientRegistration.clientRegistration(clients, users, payments);
            } else if (a == 2) {
                ClientLogin.clientLogin(clients, users, payments);
            } else {
                return;
            }
        }
    }

    public static void apartmentMember(List<Client> clients, List<User> users, List<Payment> payments) {
        while (true) {
            System.out.println("\n==== Apartment Member ====\n1.Registration\n2.Login\n3.Back");
            int a = Input.choice("Choose: ", 1, 3);
            if (a == 1) {
                UserRegistration.userRegistration(clients, users, payments);
            } else if (a == 2) {
                UserLogin.userLogin(clients, users, payments);
            } else {
                return;
            }
        }
    }
}
