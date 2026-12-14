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
import java.util.ArrayList;
import java.util.List;

public class UserRegistration {

    public static void userRegistration(List<Client> clients, List<User> users, List<Payment> payments) {
        RetrievingAll.retrieveAll(users, clients, payments);
        System.out.println("\n==== Member Registration ====\n(type 'exit' at any question to cancel)");
        try {
            Client apartment = findApartment(clients);
            System.out.println("\nApartment found: " + apartment.getApartment() + ", " + apartment.getCity()
                    + ", " + apartment.getDistrict() + ", " + apartment.getState() + " - " + apartment.getPincode());
            if (!Input.askYesNo("Is this your apartment?")) {
                System.out.println("Cancelled.");
                return;
            }
            String key = apartment.getUniqueKey();

            // wings that exist in this apartment ("-" means the building has no wings)
            List<String> wings = new ArrayList<>();
            for (User u : users) {
                if (u.getUniquekey().equals(key) && !wings.contains(u.getWing())) wings.add(u.getWing());
            }
            boolean hasWings = wings.stream().anyMatch(w -> !w.equals("-"));

            User room;
            while (true) {
                String wing = "-";
                if (hasWings) {
                    System.out.println("Wings in this apartment: " + String.join(", ", wings));
                    wing = Input.askWing("Your wing: ");
                }
                int roomNo = Input.askInt("Your room number: ", 1, 9999);
                room = findRoom(users, key, wing, String.valueOf(roomNo));
                if (room == null) {
                    System.out.println("  x This wing / room number does not exist in the apartment. Try again (or 'exit').");
                } else if (room.isRegistered()) {
                    System.out.println("  x This room is already registered by another member. Try again (or 'exit').");
                } else {
                    break;
                }
            }

            String fname = Input.ask("First name: ", Validator::isPersonName, "Enter a valid first name (letters only).");
            String lname = Input.ask("Last name: ", Validator::isPersonName, "Enter a valid last name (letters only).");
            String phone = Input.ask("Phone number (10 digits): ", Validator::isPhone,
                    "Enter a valid 10-digit mobile number.");

            String username;
            while (true) {
                username = Input.ask("Create username (4-20 chars: a-z, 0-9, _ .): ", Validator::isUsername,
                        "Use 4-20 characters: letters, digits, underscore or dot.").toLowerCase();
                if (!usernameTaken(users, username)) break;
                System.out.println("  x Username already taken. Choose another one.");
            }
            String password = Input.askNewPassword("Create password (min 6 chars, letter + digit): ");

            try {
                // "Username IS NULL" makes sure two people cannot claim the same room at the same moment
                int rows = Database.execute(
                        "UPDATE buildingmember SET FirstName=?, LastName=?, PhoneNo=?, Username=?, Password=? "
                      + "WHERE AptKey=? AND Wing=? AND RoomNo=? AND Username IS NULL",
                        fname, lname, phone, username, PasswordUtil.hash(password),
                        key, room.getWing(), Integer.parseInt(room.getRoomno()));
                if (rows == 1) {
                    System.out.println("Registered successfully! You can now log in as '" + username + "'.");
                } else {
                    System.out.println("  x This room was just registered by someone else.");
                }
            } catch (SQLIntegrityConstraintViolationException e) {
                System.out.println("  x That username was just taken. Please register again.");
            } catch (SQLException e) {
                System.out.println("  x Database error: " + e.getMessage());
            }
            RetrievingAll.retrieveAll(users, clients, payments);
        } catch (Input.CancelledException e) {
            System.out.println("Registration cancelled.");
        }
    }

    private static Client findApartment(List<Client> clients) {
        if (Input.askYesNo("Do you have your apartment's Unique Key?")) {
            while (true) {
                String key = Input.line("Unique Key: ");
                for (Client c : clients) {
                    if (c.getUniqueKey().equalsIgnoreCase(key)) return c;
                }
                System.out.println("  x No apartment found with that key. Try again (or type 'exit').");
            }
        }
        while (true) {
            String state = Input.ask("State: ", Validator::isPlace, "Enter a valid state name.");
            String district = Input.ask("District: ", Validator::isPlace, "Enter a valid district name.");
            String city = Input.ask("City: ", Validator::isPlace, "Enter a valid city name.");
            String name = Input.ask("Apartment name: ", Validator::isApartmentName, "Enter a valid apartment name.");
            List<Client> found = new ArrayList<>();
            for (Client c : clients) {
                if (c.getState().equalsIgnoreCase(state) && c.getDistrict().equalsIgnoreCase(district)
                        && c.getCity().equalsIgnoreCase(city) && c.getApartment().equalsIgnoreCase(name)) {
                    found.add(c);
                }
            }
            if (found.isEmpty()) {
                System.out.println("  x Your apartment is not registered here. Check the spelling and try again (or 'exit').");
                continue;
            }
            if (found.size() == 1) return found.get(0);
            System.out.println("Several apartments match:");
            for (int i = 0; i < found.size(); i++) {
                Client c = found.get(i);
                System.out.println((i + 1) + ". " + c.getApartment() + ", pincode " + c.getPincode());
            }
            return found.get(Input.askInt("Choose yours: ", 1, found.size()) - 1);
        }
    }

    private static User findRoom(List<User> users, String key, String wing, String roomNo) {
        for (User u : users) {
            if (u.getUniquekey().equals(key) && u.getWing().equals(wing) && u.getRoomno().equals(roomNo)) return u;
        }
        return null;
    }

    private static boolean usernameTaken(List<User> users, String username) {
        for (User u : users) {
            if (u.isRegistered() && u.getUsername().equals(username)) return true;
        }
        return false;
    }
}
