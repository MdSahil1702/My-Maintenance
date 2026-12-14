package Maintainance.Payment;

import Maintainance.Database.Database;
import Maintainance.Util.Validator;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;

public class PaymentRetrieve {

    public static void paymentRetrieve(List<Payment> payments) {
        payments.clear();
        String query = "SELECT UK, UID, Month, Year, Amount, Date, Status, PaidVia, TxnRef FROM payment";
        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(query)) {
            while (rs.next()) {
                payments.add(new Payment(rs.getString("UK"), rs.getString("UID"), rs.getString("Month"),
                        rs.getString("Status"), rs.getString("Date"), rs.getBigDecimal("Amount"),
                        rs.getInt("Year"), rs.getString("PaidVia"), rs.getString("TxnRef")));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Could not load payments: " + e.getMessage(), e);
        }
        // newest month first
        payments.sort(Comparator.comparingInt(Payment::getYear)
                .thenComparingInt((Payment p) -> Validator.monthNumber(p.getMonth())).reversed());
    }
}
