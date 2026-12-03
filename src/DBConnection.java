import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * DBConnection - Database Connection & Schema Bootstrapper Utility
 * 
 * Manages JDBC connections to MySQL database (fixit_db).
 * Includes automatic database creation, table creation, trigger setup,
 * and sample data insertion on startup if they do not exist yet.
 */
public class DBConnection {

    private static final String SERVER_URL = "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DB_URL = "jdbc:mysql://localhost:3306/fixit_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";
    
    // Configurable password: defaults to environment variable DB_PASSWORD, 
    // system property db.password, or common default "root"
    private static String password = System.getenv("DB_PASSWORD") != null 
            ? System.getenv("DB_PASSWORD") 
            : System.getProperty("db.password", "root");

    private static boolean isInitialized = false;

    static {
        try {
            // Explicitly load MySQL Driver class
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[ERROR] MySQL JDBC Driver not found! Ensure mysql-connector-j-*.jar is in the lib/ folder.");
        }
    }

    // Private constructor to prevent instantiation (Utility Class)
    private DBConnection() {}

    /**
     * Establishes a raw connection to the MySQL server (without specifying database).
     * Includes password fallback between "root" and "" (blank).
     */
    private static Connection getServerConnection() throws SQLException {
        try {
            return DriverManager.getConnection(SERVER_URL, USER, password);
        } catch (SQLException ex) {
            if ("root".equals(password)) {
                try {
                    Connection fallback = DriverManager.getConnection(SERVER_URL, USER, "");
                    password = "";
                    return fallback;
                } catch (SQLException ignored) {}
            } else if ("".equals(password)) {
                try {
                    Connection fallback = DriverManager.getConnection(SERVER_URL, USER, "root");
                    password = "root";
                    return fallback;
                } catch (SQLException ignored) {}
            }
            throw ex;
        }
    }

    /**
     * Automatically creates the fixit_db database, tables (Vehicles, Service_History,
     * Maintenance_Reminders), trigger (trg_predict_maintenance), and sample rows
     * if they do not exist yet.
     *
     * @throws SQLException if a database error occurs during initialization
     */
    public static synchronized void initializeDatabase() throws SQLException {
        if (isInitialized) {
            return;
        }

        // Step 1: Connect to MySQL server root and create database if not exists
        Connection serverConn = null;
        try {
            serverConn = getServerConnection();
            try (Statement stmt = serverConn.createStatement()) {
                stmt.execute("CREATE DATABASE IF NOT EXISTS fixit_db;");
            }
        } finally {
            if (serverConn != null && !serverConn.isClosed()) {
                serverConn.close();
            }
        }

        // Step 2: Connect directly to fixit_db and create schema tables & triggers
        try (Connection dbConn = DriverManager.getConnection(DB_URL, USER, password);
             Statement stmt = dbConn.createStatement()) {

            // Table 1: Vehicles
            String createVehiclesSQL = 
                "CREATE TABLE IF NOT EXISTS Vehicles (" +
                "    vehicle_id INT AUTO_INCREMENT PRIMARY KEY," +
                "    reg_number VARCHAR(20) NOT NULL UNIQUE," +
                "    owner_name VARCHAR(100) NOT NULL," +
                "    vehicle_type VARCHAR(20) NOT NULL," +
                "    model VARCHAR(100) NOT NULL," +
                "    current_km INT NOT NULL DEFAULT 0," +
                "    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ");";
            stmt.execute(createVehiclesSQL);

            // Table 2: Service_History
            String createServiceSQL = 
                "CREATE TABLE IF NOT EXISTS Service_History (" +
                "    service_id INT AUTO_INCREMENT PRIMARY KEY," +
                "    vehicle_id INT NOT NULL," +
                "    service_date DATE NOT NULL," +
                "    km_at_service INT NOT NULL," +
                "    service_details VARCHAR(255) NOT NULL," +
                "    labour_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00," +
                "    parts_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00," +
                "    total_cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00," +
                "    FOREIGN KEY (vehicle_id) REFERENCES Vehicles(vehicle_id) ON DELETE CASCADE" +
                ");";
            stmt.execute(createServiceSQL);

            // Table 3: Maintenance_Reminders
            String createRemindersSQL = 
                "CREATE TABLE IF NOT EXISTS Maintenance_Reminders (" +
                "    reminder_id INT AUTO_INCREMENT PRIMARY KEY," +
                "    vehicle_id INT NOT NULL," +
                "    predicted_service_date DATE NOT NULL," +
                "    predicted_km INT NOT NULL," +
                "    status VARCHAR(50) NOT NULL DEFAULT 'PENDING'," +
                "    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "    FOREIGN KEY (vehicle_id) REFERENCES Vehicles(vehicle_id) ON DELETE CASCADE" +
                ");";
            stmt.execute(createRemindersSQL);

            // Trigger: trg_predict_maintenance
            boolean triggerExists = false;
            try (ResultSet rs = stmt.executeQuery(
                    "SELECT COUNT(*) FROM information_schema.TRIGGERS " +
                    "WHERE TRIGGER_SCHEMA = 'fixit_db' AND TRIGGER_NAME = 'trg_predict_maintenance'")) {
                if (rs.next() && rs.getInt(1) > 0) {
                    triggerExists = true;
                }
            }

            if (!triggerExists) {
                String createTriggerSQL = 
                    "CREATE TRIGGER trg_predict_maintenance " +
                    "AFTER INSERT ON Service_History " +
                    "FOR EACH ROW " +
                    "BEGIN " +
                    "    INSERT INTO Maintenance_Reminders (vehicle_id, predicted_service_date, predicted_km, status) " +
                    "    VALUES (" +
                    "        NEW.vehicle_id, " +
                    "        DATE_ADD(CURRENT_DATE, INTERVAL 6 MONTH), " +
                    "        NEW.km_at_service + 5000, " +
                    "        'PENDING' " +
                    "    ); " +
                    "END;";
                stmt.execute(createTriggerSQL);
            }

            // Seed sample records if Vehicles table is empty
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM Vehicles")) {
                if (rs.next() && rs.getInt(1) == 0) {
                    try {
                        stmt.execute(
                            "INSERT IGNORE INTO Vehicles (vehicle_id, reg_number, owner_name, vehicle_type, model, current_km) VALUES " +
                            "(1, 'KA-01-AB-1234', 'John Doe', 'CAR', 'Honda City', 15000), " +
                            "(2, 'KA-05-CD-5678', 'Jane Smith', 'BIKE', 'Yamaha R15', 6000);"
                        );
                    } catch (SQLException ex) {
                        stmt.execute(
                            "INSERT IGNORE INTO Vehicles (vehicle_id, reg_no, owner_name, vehicle_type, model, current_km) VALUES " +
                            "(1, 'KA-01-AB-1234', 'John Doe', 'CAR', 'Honda City', 15000), " +
                            "(2, 'KA-05-CD-5678', 'Jane Smith', 'BIKE', 'Yamaha R15', 6000);"
                        );
                    }
                }
            }

            isInitialized = true;
            System.out.println("[OK] Database 'fixit_db', tables, and trigger initialized successfully.");
        }
    }

    /**
     * Establishes and returns a new connection to the MySQL database (fixit_db).
     * Automatically triggers schema initialization if not already done.
     *
     * @return active java.sql.Connection object
     * @throws SQLException if a database access error occurs
     */
    public static Connection getConnection() throws SQLException {
        if (!isInitialized) {
            initializeDatabase();
        }

        try {
            return DriverManager.getConnection(DB_URL, USER, password);
        } catch (SQLException ex) {
            // Password fallback between "root" and ""
            if ("root".equals(password)) {
                try {
                    Connection fallbackConn = DriverManager.getConnection(DB_URL, USER, "");
                    password = "";
                    return fallbackConn;
                } catch (SQLException ignored) {}
            } else if ("".equals(password)) {
                try {
                    Connection fallbackConn = DriverManager.getConnection(DB_URL, USER, "root");
                    password = "root";
                    return fallbackConn;
                } catch (SQLException ignored) {}
            }
            throw ex;
        }
    }

    /**
     * Allows setting a custom password programmatically if needed.
     * Resets the initialization flag so connection can be re-established.
     *
     * @param pwd Database password
     */
    public static void setPassword(String pwd) {
        password = pwd;
        isInitialized = false;
    }

    public static String getPassword() {
        return password;
    }

    /**
     * Helper to test whether the database connection is alive.
     *
     * @return true if connection is successful, false otherwise
     */
    public static boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Connection test failed: " + e.getMessage());
            return false;
        }
    }
}
