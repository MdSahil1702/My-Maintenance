package Maintainance.Database;

import Maintainance.Client.Client;
import Maintainance.Client.ClientDataRetieve;
import Maintainance.Payment.Payment;
import Maintainance.Payment.PaymentRetrieve;
import Maintainance.User.User;
import Maintainance.User.UserDataRetieve;

import java.util.List;

public class RetrievingAll {

    /** Reloads the three lists from the database. Tables always exist (Database.createTables runs at start-up). */
    public static void retrieveAll(List<User> users, List<Client> clients, List<Payment> payments) {
        ClientDataRetieve.clientDataRetieve(clients);
        UserDataRetieve.loginuser(users);
        PaymentRetrieve.paymentRetrieve(payments);
    }
}
