import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import javax.swing.table.DefaultTableModel;

/**
 * FixItDAO - Data Access Object for FixIt
 * 
 * Handles all database interactions using JDBC:
 *  1. registerVehicle(): PreparedStatement INSERT
 *  2. getVehicle(): Returns polymorphic Bike or Car object
 *  3. addServiceRecord(): ACID Transaction (setAutoCommit(false), commit, rollback)
 *  4. viewReminders(): JOIN query on Maintenance_Reminders and Vehicles
 *  5. showCostAnalysis(): GROUP BY and SUM query for service cost reporting
 */
public class FixItDAO {

    /**
     * 1. Register a new vehicle using PreparedStatement.
     *
     * @param vehicle Polymorphic Vehicle object (Bike or Car)
     * @return true if vehicle successfully registered, false otherwise
     * @throws SQLException if a database error occurs (e.g. duplicate key, connection error)
     */
    public boolean registerVehicle(Vehicle vehicle) throws SQLException {
        String sql = "INSERT INTO Vehicles (reg_number, owner_name, vehicle_type, model, current_km) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            ps.setString(1, vehicle.getRegNumber().trim().toUpperCase());
            ps.setString(2, vehicle.getOwnerName().trim());
            ps.setString(3, vehicle.getVehicleType().toUpperCase());
            ps.setString(4, vehicle.getModel().trim());
            ps.setInt(5, vehicle.getCurrentKm());

            int affectedRows = ps.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                    if (generatedKeys.next()) {
                        vehicle.setVehicleId(generatedKeys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Registering vehicle: " + e.getMessage());
            throw e; // Propagate exception to UI/caller
        }
        return false;
    }

    /**
     * 2. Retrieves vehicle by registration number and returns a polymorphic Bike or Car object.
     * Demonstrates Polymorphism and Object-Relational mapping.
     *
     * @param regNumber Vehicle registration number
     * @return polymorphic Vehicle instance (Bike or Car), or null if not found
     * @throws SQLException if a database access error occurs
     */
    public Vehicle getVehicle(String regNumber) throws SQLException {
        String sql = "SELECT vehicle_id, reg_number, owner_name, vehicle_type, model, current_km FROM Vehicles WHERE UPPER(reg_number) = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, regNumber.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToVehicle(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Fetching vehicle: " + e.getMessage());
            throw e;
        }
        return null;
    }

    /**
     * Overloaded helper: Retrieves vehicle by vehicle_id.
     *
     * @param vehicleId Unique vehicle ID
     * @return polymorphic Vehicle instance (Bike or Car), or null if not found
     * @throws SQLException if a database access error occurs
     */
    public Vehicle getVehicle(int vehicleId) throws SQLException {
        String sql = "SELECT vehicle_id, reg_number, owner_name, vehicle_type, model, current_km FROM Vehicles WHERE vehicle_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, vehicleId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToVehicle(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Fetching vehicle by ID: " + e.getMessage());
            throw e;
        }
        return null;
    }

    /**
     * Helper to map a ResultSet row to the appropriate polymorphic Vehicle subclass.
     */
    private Vehicle mapResultSetToVehicle(ResultSet rs) throws SQLException {
        int id = rs.getInt("vehicle_id");
        String reg = rs.getString("reg_number");
        String owner = rs.getString("owner_name");
        String type = rs.getString("vehicle_type");
        String model = rs.getString("model");
        int km = rs.getInt("current_km");

        if ("BIKE".equalsIgnoreCase(type)) {
            return new Bike(id, reg, owner, model, km);
        } else {
            return new Car(id, reg, owner, model, km);
        }
    }

    /**
     * Retrieves all registered vehicles from the database.
     *
     * @return List of Vehicle objects
     */
    public List<Vehicle> getAllVehicles() {
        List<Vehicle> list = new ArrayList<>();
        String sql = "SELECT vehicle_id, reg_number, owner_name, vehicle_type, model, current_km FROM Vehicles ORDER BY vehicle_id ASC";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                list.add(mapResultSetToVehicle(rs));
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] Listing vehicles: " + e.getMessage());
        }
        return list;
    }

    /**
     * Retrieves all vehicles formatted for JComboBox dropdown display: "ID - RegNo (Model - Type)".
     * Example: "2 - KA-05-CD-5678 (Yamaha R15 - BIKE)".
     *
     * @return List of formatted vehicle strings for dropdowns
     */
    public List<String> getAllVehiclesForDropdown() {
        List<String> list = new ArrayList<>();
        // Query vehicles table ordering by vehicle_id ASC
        String sql = "SELECT vehicle_id, reg_number, model, vehicle_type FROM Vehicles ORDER BY vehicle_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("vehicle_id");
                String reg = rs.getString(2);
                String model = rs.getString("model");
                String type = rs.getString("vehicle_type");
                list.add(String.format("%d - %s (%s - %s)", id, reg, model, type));
            }
        } catch (SQLException e) {
            // Fallback in case schema uses reg_no column name
            String fallbackSql = "SELECT vehicle_id, reg_no, model, vehicle_type FROM Vehicles ORDER BY vehicle_id ASC";
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(fallbackSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("vehicle_id");
                    String reg = rs.getString(2);
                    String model = rs.getString("model");
                    String type = rs.getString("vehicle_type");
                    list.add(String.format("%d - %s (%s - %s)", id, reg, model, type));
                }
            } catch (SQLException ex2) {
                System.err.println("[ERROR] getAllVehiclesForDropdown: " + ex2.getMessage());
            }
        }
        return list;
    }

    /**
     * 3. Adds a service record and updates odometer KM using an ACID Transaction.
     * Steps executed atomically:
     *   a) Calculate labour charge polymorphically from Vehicle object.
     *   b) Insert row into Service_History (which fires DB trigger trg_predict_maintenance).
     *   c) Update vehicle's current_km in Vehicles table.
     *   d) Commit on success, Rollback on failure.
     *
     * @param vehicleId Vehicle ID
     * @param kmAtService Odometer KM at time of service
     * @param serviceDetails Description of work done
     * @param partsCharge Cost of replacement parts
     * @return true if transaction succeeded and committed, false if rolled back
     * @throws SQLException if a database error occurs during the transaction
     */
    public boolean addServiceRecord(int vehicleId, int kmAtService, String serviceDetails, double partsCharge) throws SQLException {
        Connection conn = null;
        PreparedStatement psService = null;
        PreparedStatement psUpdateKm = null;
        
        String insertServiceSql = "INSERT INTO Service_History (vehicle_id, service_date, km_at_service, service_details, labour_charge, parts_charge, total_cost) " +
                                  "VALUES (?, CURRENT_DATE, ?, ?, ?, ?, ?)";
        String updateOdometerSql = "UPDATE Vehicles SET current_km = ? WHERE vehicle_id = ?";

        try {
            // Obtain connection and start ACID transaction
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // ACID: Disable auto-commit

            // Fetch vehicle to determine polymorphic base labour charge and validate
            Vehicle vehicle = getVehicle(vehicleId);
            if (vehicle == null) {
                System.err.println("[ERROR] Vehicle ID #" + vehicleId + " does not exist! Transaction aborted.");
                conn.rollback();
                return false;
            }

            if (kmAtService < vehicle.getCurrentKm()) {
                System.err.println("[WARN] Service KM (" + kmAtService + ") cannot be less than current odometer KM (" + vehicle.getCurrentKm() + ").");
                conn.rollback();
                return false;
            }

            // Polymorphic base labour charge (Rs. 300 for Bike, Rs. 1200 for Car)
            double labourCharge = vehicle.getBaseLabourCharge();
            double totalCost = labourCharge + partsCharge;

            // Step 1: Insert into Service_History (Triggers trg_predict_maintenance)
            psService = conn.prepareStatement(insertServiceSql);
            psService.setInt(1, vehicleId);
            psService.setInt(2, kmAtService);
            psService.setString(3, serviceDetails);
            psService.setDouble(4, labourCharge);
            psService.setDouble(5, partsCharge);
            psService.setDouble(6, totalCost);
            psService.executeUpdate();

            // Step 2: Update odometer KM in Vehicles
            psUpdateKm = conn.prepareStatement(updateOdometerSql);
            psUpdateKm.setInt(1, kmAtService);
            psUpdateKm.setInt(2, vehicleId);
            psUpdateKm.executeUpdate();

            // ACID: Commit both operations as a single atomic unit
            conn.commit();
            System.out.println("[ACID OK] Service record logged and odometer updated successfully!");
            System.out.println("[TRIGGER OK] Next maintenance predicted and added to Maintenance_Reminders (+5000 KM & +6 Months).");
            return true;

        } catch (SQLException e) {
            // ACID: Rollback on any failure
            if (conn != null) {
                try {
                    System.err.println("[ACID ROLLBACK] Transaction rolled back due to error: " + e.getMessage());
                    conn.rollback();
                } catch (SQLException ex) {
                    System.err.println("[ERROR] Rollback failed: " + ex.getMessage());
                }
            }
            throw e; // Propagate exception to UI/caller
        } finally {
            // Restore auto-commit and close resources
            try {
                if (psService != null) psService.close();
                if (psUpdateKm != null) psUpdateKm.close();
                if (conn != null) {
                    conn.setAutoCommit(true);
                    conn.close();
                }
            } catch (SQLException e) {
                System.err.println("[ERROR] Closing resources: " + e.getMessage());
            }
        }
    }

    /**
     * 4. View maintenance reminders using a SQL JOIN between Maintenance_Reminders and Vehicles.
     */
    public void viewReminders() {
        String sql = "SELECT " +
                     "  r.reminder_id, " +
                     "  v.reg_number, " +
                     "  v.owner_name, " +
                     "  v.model, " +
                     "  v.vehicle_type, " +
                     "  v.current_km, " +
                     "  r.predicted_km, " +
                     "  r.predicted_service_date, " +
                     "  r.status " +
                     "FROM Maintenance_Reminders r " +
                     "JOIN Vehicles v ON r.vehicle_id = v.vehicle_id " +
                     "ORDER BY r.predicted_service_date ASC, r.predicted_km ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n=========================================================================================================");
            System.out.println("                             PREDICTED MAINTENANCE REMINDERS (SQL JOIN)                                 ");
            System.out.println("=========================================================================================================");
            System.out.printf("%-5s | %-14s | %-16s | %-6s | %-14s | %-10s | %-12s | %-12s | %-9s%n",
                    "ID", "Reg No.", "Owner", "Type", "Model", "Curr KM", "Target KM", "Target Date", "Status");
            System.out.println("---------------------------------------------------------------------------------------------------------");

            boolean found = false;
            while (rs.next()) {
                found = true;
                int reminderId = rs.getInt("reminder_id");
                String reg = rs.getString("reg_number");
                String owner = rs.getString("owner_name");
                String type = rs.getString("vehicle_type");
                String model = rs.getString("model");
                int currentKm = rs.getInt("current_km");
                int predictedKm = rs.getInt("predicted_km");
                String targetDate = rs.getString("predicted_service_date");
                String status = rs.getString("status");

                System.out.printf("%-5d | %-14s | %-16s | %-6s | %-14s | %-10d | %-12d | %-12s | %-9s%n",
                        reminderId, reg, owner, type, model, currentKm, predictedKm, targetDate, status);
            }

            if (!found) {
                System.out.println("  No maintenance reminders found. Add a service record to generate automatic reminders via trigger!");
            }
            System.out.println("=========================================================================================================\n");

        } catch (SQLException e) {
            System.err.println("[ERROR] Fetching maintenance reminders: " + e.getMessage());
        }
    }

    /**
     * 5. Displays service cost analysis using GROUP BY and aggregate SUM/AVG queries.
     */
    public void showCostAnalysis() {
        // Query A: Vehicle-wise service cost aggregation
        String sqlVehicleCost = 
            "SELECT " +
            "  v.vehicle_id, " +
            "  v.reg_number, " +
            "  v.model, " +
            "  v.vehicle_type, " +
            "  COUNT(s.service_id) AS total_services, " +
            "  COALESCE(SUM(s.labour_charge), 0.0) AS total_labour, " +
            "  COALESCE(SUM(s.parts_charge), 0.0) AS total_parts, " +
            "  COALESCE(SUM(s.total_cost), 0.0) AS grand_total " +
            "FROM Vehicles v " +
            "LEFT JOIN Service_History s ON v.vehicle_id = s.vehicle_id " +
            "GROUP BY v.vehicle_id, v.reg_number, v.model, v.vehicle_type " +
            "ORDER BY grand_total DESC";

        // Query B: Fleet type summary (BIKE vs CAR)
        String sqlTypeCost = 
            "SELECT " +
            "  v.vehicle_type, " +
            "  COUNT(s.service_id) AS total_services, " +
            "  COALESCE(SUM(s.labour_charge), 0.0) AS sum_labour, " +
            "  COALESCE(SUM(s.parts_charge), 0.0) AS sum_parts, " +
            "  COALESCE(SUM(s.total_cost), 0.0) AS sum_total " +
            "FROM Vehicles v " +
            "JOIN Service_History s ON v.vehicle_id = s.vehicle_id " +
            "GROUP BY v.vehicle_type";

        try (Connection conn = DBConnection.getConnection()) {

            // Display Report 1: Individual Vehicle Cost Analysis
            try (PreparedStatement ps = conn.prepareStatement(sqlVehicleCost);
                 ResultSet rs = ps.executeQuery()) {

                System.out.println("\n==================================================================================================");
                System.out.println("                       SERVICE COST ANALYSIS PER VEHICLE (GROUP BY & SUM)                        ");
                System.out.println("==================================================================================================");
                System.out.printf("%-5s | %-14s | %-14s | %-6s | %-8s | %-12s | %-12s | %-12s%n",
                        "ID", "Reg No.", "Model", "Type", "Services", "Labour(Rs)", "Parts(Rs)", "Total(Rs)");
                System.out.println("--------------------------------------------------------------------------------------------------");

                boolean hasData = false;
                double fleetGrandTotal = 0.0;
                while (rs.next()) {
                    hasData = true;
                    int id = rs.getInt("vehicle_id");
                    String reg = rs.getString("reg_number");
                    String model = rs.getString("model");
                    String type = rs.getString("vehicle_type");
                    int services = rs.getInt("total_services");
                    double labour = rs.getDouble("total_labour");
                    double parts = rs.getDouble("total_parts");
                    double total = rs.getDouble("grand_total");
                    fleetGrandTotal += total;

                    System.out.printf("%-5d | %-14s | %-14s | %-6s | %-8d | %-12.2f | %-12.2f | %-12.2f%n",
                            id, reg, model, type, services, labour, parts, total);
                }

                if (!hasData) {
                    System.out.println("  No vehicles registered yet.");
                } else {
                    System.out.println("--------------------------------------------------------------------------------------------------");
                    System.out.printf("  OVERALL FLEET EXPENDITURE: Rs. %.2f%n", fleetGrandTotal);
                }
                System.out.println("==================================================================================================");
            }

            // Display Report 2: Summary by Vehicle Type
            try (PreparedStatement ps2 = conn.prepareStatement(sqlTypeCost);
                 ResultSet rs2 = ps2.executeQuery()) {

                System.out.println("\n--------------------------------------------------------------------------------------------------");
                System.out.println("                       CATEGORY SUMMARY (BIKE vs CAR AGGREGATION)                                ");
                System.out.println("--------------------------------------------------------------------------------------------------");
                System.out.printf("%-8s | %-14s | %-14s | %-14s | %-14s%n",
                        "Type", "Services Count", "Total Labour(Rs)", "Total Parts(Rs)", "Category Total(Rs)");
                System.out.println("--------------------------------------------------------------------------------------------------");

                boolean hasTypeData = false;
                while (rs2.next()) {
                    hasTypeData = true;
                    String type = rs2.getString("vehicle_type");
                    int count = rs2.getInt("total_services");
                    double labour = rs2.getDouble("sum_labour");
                    double parts = rs2.getDouble("sum_parts");
                    double total = rs2.getDouble("sum_total");

                    System.out.printf("%-8s | %-14d | %-14.2f | %-14.2f | %-14.2f%n",
                            type, count, labour, parts, total);
                }

                if (!hasTypeData) {
                    System.out.println("  No service logs recorded yet to generate category summaries.");
                }
                System.out.println("--------------------------------------------------------------------------------------------------\n");
            }

        } catch (SQLException e) {
            System.err.println("[ERROR] Generating cost analysis: " + e.getMessage());
        }
    }

    /**
     * Helper for Swing GUI: Returns Upcoming Maintenance Reminders as a DefaultTableModel.
     * Uses SQL JOIN on Maintenance_Reminders and Vehicles.
     *
     * @return DefaultTableModel populated with reminder records
     */
    public DefaultTableModel getRemindersTableModel() {
        String[] columnNames = {
            "Reminder ID", "Vehicle Reg", "Owner", "Type", "Model", "Current KM", "Target KM", "Target Date", "Status"
        };
        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // Column 8 is Status: can be edited in-place between PENDING and COMPLETED
                return column == 8;
            }
        };

        String sql = "SELECT " +
                     "  r.reminder_id, " +
                     "  v.reg_number, " +
                     "  v.owner_name, " +
                     "  v.vehicle_type, " +
                     "  v.model, " +
                     "  v.current_km, " +
                     "  r.predicted_km, " +
                     "  r.predicted_service_date, " +
                     "  r.status " +
                     "FROM Maintenance_Reminders r " +
                     "JOIN Vehicles v ON r.vehicle_id = v.vehicle_id " +
                     "ORDER BY r.predicted_service_date ASC, r.predicted_km ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("reminder_id"),
                    rs.getString("reg_number"),
                    rs.getString("owner_name"),
                    rs.getString("vehicle_type"),
                    rs.getString("model"),
                    String.format("%,d", rs.getInt("current_km")),
                    String.format("%,d", rs.getInt("predicted_km")),
                    rs.getString("predicted_service_date"),
                    rs.getString("status")
                });
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] getRemindersTableModel: " + e.getMessage());
        }
        return model;
    }

    /**
     * Helper for Swing GUI: Returns Service Cost Analysis as a DefaultTableModel.
     * Uses SQL GROUP BY and SUM on Vehicles and Service_History.
     *
     * @return DefaultTableModel populated with cost analysis records
     */
    public DefaultTableModel getCostAnalysisTableModel() {
        String[] columnNames = {
            "Vehicle ID", "Reg No.", "Model", "Type", "Current KM", "Total Services", "Labour Cost (Rs)", "Parts Cost (Rs)", "Total Cost (Rs)"
        };
        DefaultTableModel model = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                // All columns except Vehicle ID (Column 0 is Primary Key) can be edited manually
                return column >= 1 && column <= 8;
            }
        };

        String sql = "SELECT " +
                     "  v.vehicle_id, " +
                     "  v.reg_number, " +
                     "  v.model, " +
                     "  v.vehicle_type, " +
                     "  v.current_km, " +
                     "  COUNT(s.service_id) AS total_services, " +
                     "  COALESCE(SUM(s.labour_charge), 0.0) AS total_labour, " +
                     "  COALESCE(SUM(s.parts_charge), 0.0) AS total_parts, " +
                     "  COALESCE(SUM(s.total_cost), 0.0) AS grand_total " +
                     "FROM Vehicles v " +
                     "LEFT JOIN Service_History s ON v.vehicle_id = s.vehicle_id " +
                     "GROUP BY v.vehicle_id, v.reg_number, v.model, v.vehicle_type, v.current_km " +
                     "ORDER BY grand_total DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                model.addRow(new Object[]{
                    rs.getInt("vehicle_id"),
                    rs.getString("reg_number"),
                    rs.getString("model"),
                    rs.getString("vehicle_type"),
                    String.format("%,d", rs.getInt("current_km")),
                    rs.getInt("total_services"),
                    String.format("%.2f", rs.getDouble("total_labour")),
                    String.format("%.2f", rs.getDouble("total_parts")),
                    String.format("%.2f", rs.getDouble("grand_total"))
                });
            }
        } catch (SQLException e) {
            System.err.println("[ERROR] getCostAnalysisTableModel: " + e.getMessage());
        }
        return model;
    }

    /**
     * 6. Updates model and current_km for a vehicle (updates 2 columns).
     *
     * @param vehicleId Unique vehicle ID
     * @param newModel New model name
     * @param newCurrentKm New odometer reading
     * @return true if updated successfully, false otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean updateVehicleDetails(int vehicleId, String newModel, int newCurrentKm) throws SQLException {
        String sql = "UPDATE Vehicles SET model = ?, current_km = ? WHERE vehicle_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, newModel.trim());
            ps.setInt(2, newCurrentKm);
            ps.setInt(3, vehicleId);
            
            int affected = ps.executeUpdate();
            return affected > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] updateVehicleDetails: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Updates full vehicle details: reg_number, model, vehicle_type, current_km.
     *
     * @param vehicleId Unique vehicle ID
     * @param regNumber New registration number
     * @param model New model name
     * @param vehicleType New vehicle type ('CAR' or 'BIKE')
     * @param currentKm New odometer reading
     * @return true if updated successfully
     * @throws SQLException if a database error occurs
     */
    public boolean updateFullVehicleDetails(int vehicleId, String regNumber, String model, String vehicleType, int currentKm) throws SQLException {
        String sql = "UPDATE Vehicles SET reg_number = ?, model = ?, vehicle_type = ?, current_km = ? WHERE vehicle_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, regNumber.trim().toUpperCase());
            ps.setString(2, model.trim());
            ps.setString(3, vehicleType.trim().toUpperCase());
            ps.setInt(4, currentKm);
            ps.setInt(5, vehicleId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] updateFullVehicleDetails: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Updates all vehicle and financial cost parameters:
     * reg_number, model, vehicle_type, current_km, labour_charge, parts_charge, total_cost.
     * Synchronizes both Vehicles table and Service_History records.
     */
    public boolean updateAllColumns(int vehicleId, String regNumber, String model, String vehicleType,
                                   int currentKm, int totalServices, double labourCost, double partsCost, double totalCost) throws SQLException {
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Update Vehicles table
            String updateVehSql = "UPDATE Vehicles SET reg_number = ?, model = ?, vehicle_type = ?, current_km = ? WHERE vehicle_id = ?";
            try (PreparedStatement psVeh = conn.prepareStatement(updateVehSql)) {
                psVeh.setString(1, regNumber.trim().toUpperCase());
                psVeh.setString(2, model.trim());
                psVeh.setString(3, vehicleType.trim().toUpperCase());
                psVeh.setInt(4, currentKm);
                psVeh.setInt(5, vehicleId);
                psVeh.executeUpdate();
            }

            // 2. Check existing service history count
            int existingCount = 0;
            String countSql = "SELECT COUNT(*) FROM Service_History WHERE vehicle_id = ?";
            try (PreparedStatement psCount = conn.prepareStatement(countSql)) {
                psCount.setInt(1, vehicleId);
                try (ResultSet rs = psCount.executeQuery()) {
                    if (rs.next()) existingCount = rs.getInt(1);
                }
            }

            if (existingCount == 0 && (totalServices > 0 || totalCost > 0 || labourCost > 0 || partsCost > 0)) {
                // If no service row exists yet, insert an initial service entry with these values
                int countToInsert = Math.max(1, totalServices);
                double perLabour = labourCost / countToInsert;
                double perParts = partsCost / countToInsert;
                double perTotal = totalCost / countToInsert;
                String insSql = "INSERT INTO Service_History (vehicle_id, service_date, km_at_service, service_details, labour_charge, parts_charge, total_cost) " +
                                "VALUES (?, CURRENT_DATE, ?, 'Manual Service Record', ?, ?, ?)";
                for (int i = 0; i < countToInsert; i++) {
                    try (PreparedStatement psIns = conn.prepareStatement(insSql)) {
                        psIns.setInt(1, vehicleId);
                        psIns.setInt(2, currentKm);
                        psIns.setDouble(3, perLabour);
                        psIns.setDouble(4, perParts);
                        psIns.setDouble(5, perTotal);
                        psIns.executeUpdate();
                    }
                }
            } else if (existingCount > 0) {
                // If totalServices changed, adjust row count
                if (totalServices > 0 && totalServices != existingCount) {
                    if (totalServices < existingCount) {
                        // Delete oldest surplus rows
                        int toDelete = existingCount - totalServices;
                        String delSql = "DELETE FROM Service_History WHERE vehicle_id = ? ORDER BY service_id ASC LIMIT " + toDelete;
                        try (PreparedStatement psDel = conn.prepareStatement(delSql)) {
                            psDel.setInt(1, vehicleId);
                            psDel.executeUpdate();
                        }
                    } else {
                        // Insert additional rows to match totalServices
                        int toAdd = totalServices - existingCount;
                        String insSql = "INSERT INTO Service_History (vehicle_id, service_date, km_at_service, service_details, labour_charge, parts_charge, total_cost) " +
                                        "VALUES (?, CURRENT_DATE, ?, 'Additional Service Record', 0, 0, 0)";
                        for (int i = 0; i < toAdd; i++) {
                            try (PreparedStatement psIns = conn.prepareStatement(insSql)) {
                                psIns.setInt(1, vehicleId);
                                psIns.setInt(2, currentKm);
                                psIns.executeUpdate();
                            }
                        }
                    }
                }

                // Evenly distribute costs among the existing service history rows so SUM() exactly equals the updated values
                int targetCount = Math.max(1, totalServices > 0 ? totalServices : existingCount);
                double perLabour = labourCost / targetCount;
                double perParts = partsCost / targetCount;
                double perTotal = totalCost / targetCount;

                String updServiceSql = "UPDATE Service_History SET km_at_service = ?, labour_charge = ?, parts_charge = ?, total_cost = ? WHERE vehicle_id = ?";
                try (PreparedStatement psUpd = conn.prepareStatement(updServiceSql)) {
                    psUpd.setInt(1, currentKm);
                    psUpd.setDouble(2, perLabour);
                    psUpd.setDouble(3, perParts);
                    psUpd.setDouble(4, perTotal);
                    psUpd.setInt(5, vehicleId);
                    psUpd.executeUpdate();
                }
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            System.err.println("[ERROR] updateAllColumns: " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * 7. Deletes a vehicle by ID. Deletes associated records in Maintenance_Reminders
     * and Service_History first inside an ACID transaction so foreign key constraints do not fail.
     *
     * @param vehicleId Unique vehicle ID to delete
     * @return true if vehicle was deleted, false otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean deleteVehicle(int vehicleId) throws SQLException {
        String deleteRemindersSql = "DELETE FROM Maintenance_Reminders WHERE vehicle_id = ?";
        String deleteServiceSql = "DELETE FROM Service_History WHERE vehicle_id = ?";
        String deleteVehicleSql = "DELETE FROM Vehicles WHERE vehicle_id = ?";
        
        Connection conn = null;
        try {
            conn = DBConnection.getConnection();
            conn.setAutoCommit(false); // ACID transaction
            
            // Delete associated maintenance reminders first
            try (PreparedStatement psReminders = conn.prepareStatement(deleteRemindersSql)) {
                psReminders.setInt(1, vehicleId);
                psReminders.executeUpdate();
            }
            
            // Delete associated service history records
            try (PreparedStatement psService = conn.prepareStatement(deleteServiceSql)) {
                psService.setInt(1, vehicleId);
                psService.executeUpdate();
            }
            
            // Delete the vehicle record
            int affected;
            try (PreparedStatement psVehicle = conn.prepareStatement(deleteVehicleSql)) {
                psVehicle.setInt(1, vehicleId);
                affected = psVehicle.executeUpdate();
            }
            
            conn.commit();
            return affected > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {}
            }
            System.err.println("[ERROR] deleteVehicle: " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {}
            }
        }
    }

    /**
     * 8. Updates the status of a maintenance reminder (e.g. 'COMPLETED' or 'PENDING').
     *
     * @param reminderId Unique reminder ID
     * @param newStatus New status string
     * @return true if updated successfully, false otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean updateReminderStatus(int reminderId, String newStatus) throws SQLException {
        String sql = "UPDATE Maintenance_Reminders SET status = ? WHERE reminder_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, newStatus.trim().toUpperCase());
            ps.setInt(2, reminderId);
            
            int affected = ps.executeUpdate();
            return affected > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] updateReminderStatus: " + e.getMessage());
            throw e;
        }
    }

    /**
     * 9. Deletes a single maintenance reminder by its reminder ID.
     *
     * @param reminderId Unique reminder ID
     * @return true if deleted successfully, false otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean deleteReminder(int reminderId) throws SQLException {
        String sql = "DELETE FROM Maintenance_Reminders WHERE reminder_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, reminderId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[ERROR] deleteReminder: " + e.getMessage());
            throw e;
        }
    }
}
