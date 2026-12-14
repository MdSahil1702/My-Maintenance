package Maintainance.Client;

import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.User.User;
import Maintainance.Util.Input;
import Maintainance.Util.PasswordUtil;

import java.util.List;

public class ClientLogin {

    public static void clientLogin(List<Client> clients, List<User> users, List<Payment> payments) {
        RetrievingAll.retrieveAll(users, clients, payments);
        System.out.println("\n==== Administrator Login ====\n(type 'exit' to go back)");
        try {
            for (int attempt = 1; attempt <= 3; attempt++) {
                // usernames are saved in lowercase, so login works whatever capital letters are typed
                String loginusername = Input.line("Username: ").toLowerCase();
                String loginpassword = Input.secret("Password: ");

                for (Client c : clients) {
                    if (c.getUsername().equals(loginusername) && PasswordUtil.verify(loginpassword, c.getUserpassword())) {
                        System.out.println("Login successful. Welcome!");
                        ClientDashboard.clientDashboard(clients, loginusername, users, payments);
                        return;
                    }
                }
                System.out.println("  x Invalid username or password. (" + (3 - attempt) + " attempts left)");
            }
            System.out.println("Too many failed attempts. Returning to menu.");
        } catch (Input.CancelledException e) {
            System.out.println("Cancelled.");
        }
    }
}
