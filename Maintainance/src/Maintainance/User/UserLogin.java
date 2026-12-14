package Maintainance.User;

import Maintainance.Client.Client;
import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.Util.Input;
import Maintainance.Util.PasswordUtil;

import java.util.List;

public class UserLogin {

    public static void userLogin(List<Client> clients, List<User> users, List<Payment> payments) {
        RetrievingAll.retrieveAll(users, clients, payments);
        System.out.println("\n==== Member Login ====\n(type 'exit' to go back)");
        try {
            for (int attempt = 1; attempt <= 3; attempt++) {
                // usernames are saved in lowercase, so login works whatever capital letters are typed
                String loginusername = Input.line("Username: ").toLowerCase();
                String loginpassword = Input.secret("Password: ");

                User found = null;
                for (User u : users) {
                    if (u.isRegistered() && u.getUsername().equals(loginusername)) {
                        found = u;
                        break;
                    }
                }
                if (found != null && PasswordUtil.verify(loginpassword, found.getUserpassword())) {
                    System.out.println("Login successful.");
                    UserDashboard.userDashboard(clients, users, payments, loginusername);
                    return;
                }
                System.out.println("  x Invalid username or password. (" + (3 - attempt) + " attempts left)");
            }
            System.out.println("Too many failed attempts. Returning to menu.");
        } catch (Input.CancelledException e) {
            System.out.println("Cancelled.");
        }
    }
}
