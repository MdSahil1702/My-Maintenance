package Maintainance.Database;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * The single place that knows how to reach MySQL.
 * Settings come from environment variables (DB_URL, DB_USER, DB_PASSWORD) or from a
 * db.properties file - the password is never written in the source code.
 */
public class Database {

    private static final Properties FILE = loadFile();

    private static Properties loadFile() {
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream("db.properties")) {
            p.load(in);
        } catch (IOException ignored) {
            // the file is optional; environment variables can be used instead
        }
        return p;
    }

    private static String setting(String envName, String fileKey, String defaultValue) {
        String v = System.getenv(envName);
        if (v == null || v.isBlank()) v = FILE.getProperty(fileKey);
        return (v == null || v.isBlank()) ? defaultValue : v.trim();
    }

    public static Connection getConnection() throws SQLException {
        String url = setting("DB_URL", "db.url",
                "jdbc:mysql://localhost:3306/maintenance_db?createDatabaseIfNotExist=true");
        return DriverManager.getConnection(url, setting("DB_USER", "db.user", "root"),
                setting("DB_PASSWORD", "db.password", ""));
    }

    /**
     * Runs an INSERT / UPDATE / DELETE safely. Values are passed separately from the SQL text
     * (PreparedStatement), so what the user types can never change the meaning of the query.
     *
     * @return number of rows changed
     */
    public static int execute(String sql, Object... params) throws SQLException {
        try (Connection connection = getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps.executeUpdate();
        }
    }

    /** Creates the tables if they do not exist yet. Called once when the program starts. */
    public static void createTables() throws SQLException {
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS buildingregistered ("
          + " UniqueKey VARCHAR(20) PRIMARY KEY,"
          + " Pincode CHAR(6) NOT NULL,"
          + " State VARCHAR(50) NOT NULL,"
          + " District VARCHAR(50) NOT NULL,"
          + " City VARCHAR(50) NOT NULL,"
          + " Apartment VARCHAR(100) NOT NULL,"
          + " Username VARCHAR(30) NOT NULL UNIQUE,"
          + " Password VARCHAR(255) NOT NULL,"
          + " AccountNumber VARCHAR(18) NULL UNIQUE,"
          + " AccountName VARCHAR(100) NULL)",

            "CREATE TABLE IF NOT EXISTS buildingmember ("
          + " AptKey VARCHAR(20) NOT NULL,"
          + " Wing VARCHAR(20) NOT NULL,"
          + " RoomNo INT NOT NULL,"
          + " FirstName VARCHAR(50) NULL,"
          + " LastName VARCHAR(50) NULL,"
          + " PhoneNo VARCHAR(10) NULL,"
          + " Username VARCHAR(30) NULL UNIQUE,"
          + " Password VARCHAR(255) NULL,"
          + " PRIMARY KEY (AptKey, Wing, RoomNo),"
          + " FOREIGN KEY (AptKey) REFERENCES buildingregistered(UniqueKey) ON DELETE CASCADE)",

            // One row per room per month: a new month adds a row, it never overwrites the old one.
            "CREATE TABLE IF NOT EXISTS payment ("
          + " UK VARCHAR(20) NOT NULL,"
          + " UID VARCHAR(80) NOT NULL,"
          + " Month VARCHAR(20) NOT NULL,"
          + " Year INT NOT NULL,"
          + " Amount DECIMAL(10,2) NOT NULL,"
          + " Date DATE NULL,"
          + " Status ENUM('paid','pending') NOT NULL DEFAULT 'pending',"
          + " PaidVia VARCHAR(30) NULL,"
          + " TxnRef VARCHAR(40) NULL,"
          + " PRIMARY KEY (UID, Month, Year),"
          + " FOREIGN KEY (UK) REFERENCES buildingregistered(UniqueKey) ON DELETE CASCADE)"
        };
        try (Connection connection = getConnection(); Statement st = connection.createStatement()) {
            for (String sql : ddl) {
                st.execute(sql);
            }
        }
    }

    /**
     * OLD method - builds SQL from plain text, which allows SQL injection.
     * Kept only so the program still compiles while the rest is being fixed;
     * it is removed in the last commit.
     */
    @Deprecated
    public static void DatabaseInsert(String statement) throws Exception {
        try (Connection connection = getConnection(); Statement st = connection.createStatement()) {
            st.executeUpdate(statement);
        }
    }
}
