package Maintainance.User;

import Maintainance.Database.Database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class UserDataRetieve {

    /** Loads every room of every apartment (registered or vacant) into the list. */
    public static void loginuser(List<User> users) {
        users.clear();
        // One JOIN replaces the old "load one table into an array, then search it for every row".
        String query = "SELECT m.FirstName, m.LastName, m.Username, m.Password, m.PhoneNo, m.RoomNo, m.AptKey, m.Wing, "
                     + "r.State, r.District, r.City, r.Apartment, r.Pincode "
                     + "FROM buildingmember m JOIN buildingregistered r ON r.UniqueKey = m.AptKey "
                     + "ORDER BY m.AptKey, m.Wing, m.RoomNo";
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(query)) {
            while (rs.next()) {
                users.add(new User(rs.getString("State"), rs.getString("District"), rs.getString("City"),
                        rs.getString("Apartment"), rs.getString("FirstName"), rs.getString("LastName"),
                        rs.getString("Username"), rs.getString("Password"), rs.getString("Pincode"),
                        rs.getString("PhoneNo"), rs.getString("RoomNo"), rs.getString("Wing"),
                        rs.getString("AptKey")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load members: " + e.getMessage(), e);
        }
    }
}
