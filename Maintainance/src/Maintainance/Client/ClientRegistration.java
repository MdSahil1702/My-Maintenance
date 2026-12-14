package Maintainance.Client;

import Maintainance.Database.Database;
import Maintainance.Database.RetrievingAll;
import Maintainance.Payment.Payment;
import Maintainance.User.User;
import Maintainance.Util.Input;
import Maintainance.Util.PasswordUtil;
import Maintainance.Util.Validator;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

public class ClientRegistration {

    private static final int MAX_ROOMS = 5000;

    public static void clientRegistration(List<Client> clients, List<User> users, List<Payment> payments) {
        RetrievingAll.retrieveAll(users, clients, payments);
        System.out.println("\n==== Apartment Registration ====\n(type 'exit' at any question to cancel)");
        try {
            String pincode = Input.ask("Pincode (6 digits): ", Validator::isPincode,
                    "Pincode must be 6 digits and cannot start with 0.");
            String state = Input.ask("State: ", Validator::isPlace, "Enter a valid state name.");
            String district = Input.ask("District: ", Validator::isPlace, "Enter a valid district name.");
            String city = Input.ask("City: ", Validator::isPlace, "Enter a valid city name.");
            String apartment = Input.ask("Apartment / society name: ", Validator::isApartmentName,
                    "Name must be 2-100 characters (letters, digits, spaces and . , & ' ( ) - only).");

            String username;
            while (true) {
                username = Input.ask("Create username (4-20 chars: a-z, 0-9, _ .): ", Validator::isUsername,
                        "Use 4-20 characters: letters, digits, underscore or dot.").toLowerCase();
                if (!usernameTaken(clients, username)) break;
                System.out.println("  x Username already exists. Choose another one.");
            }
            String password = Input.askNewPassword("Create password (min 6 chars, letter + digit): ");

            // 'exit' now cancels the whole registration - it can never be saved as the key
            String uniqueKey;
            while (true) {
                uniqueKey = Input.ask("Create a Unique Key (members use it to join; 3-20 letters/digits): ",
                        Validator::isUniqueKey, "Key must be 3-20 letters/digits.");
                if (!keyTaken(clients, uniqueKey)) break;
                System.out.println("  x This key already exists. Choose another one.");
            }

            int wingCount = Input.askInt("How many wings does the apartment have? (0 if none): ", 0, 26);
            List<String> wings = new ArrayList<>();
            for (int i = 1; i <= wingCount; i++) {
                while (true) {
                    String w = Validator.normalizeWing(Input.line("Name of wing " + i + ": "));
                    if (w == null || w.equals("-")) {
                        System.out.println("  x Wing name: letters/digits only, max 10.");
                    } else if (wings.contains(w)) {
                        System.out.println("  x You already entered wing " + w + ".");
                    } else {
                        wings.add(w);
                        break;
                    }
                }
            }
            if (wings.isEmpty()) wings.add("-");   // "-" = building without wings

            int floors = Input.askInt(wingCount > 0 ? "Floors in each wing: " : "Floors in the building: ", 1, 99);
            int roomsPerFloor = Input.askInt("Rooms on each floor: ", 1, 99);
            int total = wings.size() * floors * roomsPerFloor;
            if (total > MAX_ROOMS) {
                System.out.println("  x That makes " + total + " rooms. The maximum is " + MAX_ROOMS + ". Please start again.");
                return;
            }

            System.out.println("\nThis will create " + total + " rooms (numbered like 101, 102 ... 201 ...).");
            if (!Input.askYesNo("Create the apartment?")) {
                System.out.println("Cancelled.");
                return;
            }
            if (save(uniqueKey, pincode, state, district, city, apartment, username, password, wings, floors, roomsPerFloor)) {
                System.out.println("Apartment registered successfully! " + total + " rooms created.");
                System.out.println("Share this Unique Key with your members: " + uniqueKey);
            }
            RetrievingAll.retrieveAll(users, clients, payments);
        } catch (Input.CancelledException e) {
            System.out.println("Registration cancelled.");
        }
    }

    /** Saves the apartment AND all its rooms in ONE transaction: everything is saved, or nothing. */
    private static boolean save(String uniqueKey, String pincode, String state, String district, String city,
                                String apartment, String username, String password, List<String> wings,
                                int floors, int roomsPerFloor) {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO buildingregistered (UniqueKey, Pincode, State, District, City, Apartment, Username, Password) "
                      + "VALUES (?,?,?,?,?,?,?,?)")) {
                    ps.setString(1, uniqueKey);
                    ps.setString(2, pincode);
                    ps.setString(3, state);
                    ps.setString(4, district);
                    ps.setString(5, city);
                    ps.setString(6, apartment);
                    ps.setString(7, username);
                    ps.setString(8, PasswordUtil.hash(password));
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO buildingmember (AptKey, Wing, RoomNo) VALUES (?,?,?)")) {
                    for (String wing : wings) {
                        for (int floor = 1; floor <= floors; floor++) {
                            for (int room = 1; room <= roomsPerFloor; room++) {
                                ps.setString(1, uniqueKey);
                                ps.setString(2, wing);
                                ps.setInt(3, floor * 100 + room);
                                ps.addBatch();
                            }
                        }
                    }
                    ps.executeBatch();
                }
                connection.commit();
                return true;
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("  x That username or unique key was just taken by someone else. Please register again.");
        } catch (SQLException e) {
            System.out.println("  x Database error: " + e.getMessage());
        }
        return false;
    }

    private static boolean usernameTaken(List<Client> clients, String username) {
        for (Client c : clients) {
            if (c.getUsername().equals(username)) return true;
        }
        return false;
    }

    private static boolean keyTaken(List<Client> clients, String key) {
        for (Client c : clients) {
            if (c.getUniqueKey().equalsIgnoreCase(key)) return true;
        }
        return false;
    }
}
