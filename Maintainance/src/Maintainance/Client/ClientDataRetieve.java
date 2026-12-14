package Maintainance.Client;

import Maintainance.Database.Database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class ClientDataRetieve {

    public static void clientDataRetieve(List<Client> clients) {
        clients.clear();
        String query = "SELECT State, District, City, Apartment, Pincode, UniqueKey, Username, Password, "
                     + "AccountNumber, AccountName FROM buildingregistered ORDER BY UniqueKey";
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(query)) {
            while (rs.next()) {
                clients.add(new Client(rs.getString("State"), rs.getString("District"), rs.getString("City"),
                        rs.getString("Apartment"), rs.getString("Pincode"), rs.getString("Username"),
                        rs.getString("Password"), rs.getString("UniqueKey"),
                        rs.getString("AccountNumber"), rs.getString("AccountName")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load apartments: " + e.getMessage(), e);
        }
    }
}
