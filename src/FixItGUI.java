import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.DefaultCellEditor;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * FixItGUI - Swing GUI Dashboard for "FixIt - Smart Vehicle Maintenance
 * Predictor"
 * 
 * Features 3 Tabbed Panels:
 * 1. Register Vehicle: Form to register new Bike or Car polymorphically.
 * 2. Log Service & Predict: Form executing ACID transaction and maintenance
 * prediction.
 * 3. Reminders & Cost Analytics: Displays trigger-generated reminders and GROUP
 * BY cost analysis.
 */
public final class FixItGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient FixItDAO dao = new FixItDAO();

    // Fonts
    private final Font titleFont = new Font("Segoe UI", Font.BOLD, 19);
    private final Font labelFont = new Font("Segoe UI", Font.BOLD, 13);
    private final Font inputFont = new Font("Segoe UI", Font.PLAIN, 13);
    private final Font buttonFont = new Font("Segoe UI", Font.BOLD, 13);
    private final Font tableFont = new Font("Segoe UI", Font.PLAIN, 12);
    private final Font tableHeaderFont = new Font("Segoe UI", Font.BOLD, 12);

    // Tab 1 Components (Register)
    private JTextField txtRegVehicleId;
    private JTextField txtRegNo;
    private JTextField txtOwnerName;
    private JTextField txtModel;
    private JTextField txtCurrentKm;
    private JComboBox<String> cmbVehicleType;
    private JButton btnRegister;

    // Tab 1 Real-time Warning & Helper Labels & Default Border
    private JLabel lblRegNoHelper;
    private JLabel lblOwnerWarning;
    private JLabel lblModelWarning;
    private JLabel lblKmWarning;
    private transient Border defaultBorder;

    // Tab 2 Components (Log Service)
    private JComboBox<String> vehicleSelector;
    private JTextField txtServiceKm;
    private JTextField txtPartsReplaced;
    private JTextField txtPartsCost;
    private JButton btnSaveService;

    // Tab 2 Real-time Warning Labels
    private JLabel lblServiceKmWarning;
    private JLabel lblPartsReplacedWarning;
    private JLabel lblPartsCostWarning;

    // Tab 3 Components (Reminders & Analytics)
    private JTable tblReminders;
    private JTable tblCostAnalysis;
    private JButton btnRefreshData;
    private JButton btnMarkCompleted;
    private JButton btnUpdateVehicle;
    private JButton btnDeleteVehicle;

    // Footer Status
    private JLabel lblStatus;

    public FixItGUI() {
        super("FIXIT_SMART VEHICLE MAINTENANCE PREDICTOR");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1020, 680);
        setMinimumSize(new Dimension(920, 580));
        setLocationRelativeTo(null); // Center on screen

        initUI();

        // Check connection and initialize schema on startup
        checkDatabaseOnStartup();
    }

    private void initUI() {
        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // 1. Header Banner
        JPanel headerPanel = createHeaderPanel();
        mainPanel.add(headerPanel, BorderLayout.NORTH);

        // 2. Tabbed Pane
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(labelFont);

        // Tab 1: Register Vehicle
        tabbedPane.addTab("Register Vehicle", createRegisterVehiclePanel());

        // Tab 2: Log Service & Predict
        tabbedPane.addTab("Log Service & Predict", createLogServicePanel());

        // Tab 3: Reminders & Cost Analytics
        tabbedPane.addTab("Reminders & Cost Analytics", createAnalyticsPanel());

        // Auto-refresh Tab 2 and Tab 3 when selected
        tabbedPane.addChangeListener(e -> {
            if (tabbedPane.getSelectedIndex() == 1) {
                refreshVehicleSelector();
            } else if (tabbedPane.getSelectedIndex() == 2) {
                refreshAnalyticsData();
            }
        });

        mainPanel.add(tabbedPane, BorderLayout.CENTER);

        setContentPane(mainPanel);

        // Initial load of vehicle dropdown
        refreshVehicleSelector();
    }

    /**
     * Checks database connection on startup and prompts for password if access is
     * denied.
     */
    private void checkDatabaseOnStartup() {
        try {
            DBConnection.getConnection().close();
            if (lblStatus != null) {
                lblStatus.setText("Connected to MySQL 'fixit_db' | Auto-Schema Initialized");
                lblStatus.setForeground(new Color(0, 128, 0));
            }
            refreshVehicleSelector();
        } catch (SQLException ex) {
            String err = ex.getMessage();
            if (lblStatus != null) {
                lblStatus.setText("DB Disconnected: " + err);
                lblStatus.setForeground(Color.RED);
            }

            if (err != null && err.toLowerCase().contains("access denied")) {
                promptForPassword();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Could not connect to MySQL database:\n\n" + err +
                                "\n\nPlease ensure MySQL Server service is running on localhost:3306.",
                        "Database Connection Notice", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    /**
     * Helper to prompt user for password if default credentials fail.
     */
    private void promptForPassword() {
        String input = JOptionPane.showInputDialog(this,
                "Enter your MySQL root password:\n(Current password attempt: '" + DBConnection.getPassword() + "')",
                "MySQL Authentication",
                JOptionPane.QUESTION_MESSAGE);
        if (input != null) {
            DBConnection.setPassword(input);
            try {
                DBConnection.getConnection().close();
                if (lblStatus != null) {
                    lblStatus.setText("Connected to MySQL 'fixit_db' | Auto-Schema Initialized");
                    lblStatus.setForeground(new Color(0, 128, 0));
                }
                refreshVehicleSelector();
                refreshAnalyticsData();
                JOptionPane.showMessageDialog(this, "Connected successfully to MySQL!", "Connection Success",
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                if (lblStatus != null) {
                    lblStatus.setText("DB Disconnected: " + ex.getMessage());
                    lblStatus.setForeground(Color.RED);
                }
                JOptionPane.showMessageDialog(this,
                        "Connection failed with provided password:\n\n" + ex.getMessage(),
                        "Connection Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Creates the top header banner.
     */
    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(33, 50, 75));
        panel.setBorder(new EmptyBorder(14, 20, 14, 20));

        JLabel lblTitle = new JLabel("FIXIT_SMART VEHICLE MAINTENANCE PREDICTOR", SwingConstants.CENTER);
        lblTitle.setFont(titleFont);
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setHorizontalAlignment(SwingConstants.CENTER);

        panel.add(lblTitle, BorderLayout.CENTER);
        return panel;
    }

    /**
     * Tab 1: Register Vehicle Panel
     */
    private JPanel createRegisterVehiclePanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(new EmptyBorder(20, 40, 20, 40));

        JPanel formCard = new JPanel(new BorderLayout(10, 15));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                new TitledBorder(BorderFactory.createEtchedBorder(), " Register New Vehicle (Car / Bike) ",
                        TitledBorder.LEFT, TitledBorder.TOP, labelFont),
                new EmptyBorder(20, 25, 20, 25)));

        JPanel grid = new JPanel(new GridLayout(6, 2, 15, 10));

        // 1. Vehicle ID (Auto)
        grid.add(createLabel("Vehicle ID (Auto):"));
        txtRegVehicleId = new JTextField("(Auto-Generated by Database)");
        txtRegVehicleId.setFont(inputFont);
        txtRegVehicleId.setEditable(false);
        txtRegVehicleId.setBackground(new Color(245, 245, 245));
        grid.add(createFieldPanel(txtRegVehicleId, null));

        // 2. Vehicle Type (BIKE / CAR)
        grid.add(createLabel("Vehicle Type:"));
        cmbVehicleType = new JComboBox<>(new String[] { "BIKE", "CAR" });
        cmbVehicleType.setFont(inputFont);
        grid.add(createFieldPanel(cmbVehicleType, null));

        // 3. Registration Number
        grid.add(createLabel("Registration Number:"));
        txtRegNo = new JTextField() {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(java.awt.Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                    g2.setColor(new Color(160, 160, 160));
                    g2.setFont(new Font("Segoe UI", Font.ITALIC, 13));
                    java.awt.Insets insets = getInsets();
                    g2.drawString("e.g., KA-01-EG-2008", insets.left + 2, (getHeight() / 2) + 5);
                    g2.dispose();
                }
            }
        };
        txtRegNo.setFont(inputFont);
        txtRegNo.setToolTipText("e.g., KA-01-EG-2008");
        txtRegNo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                txtRegNo.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                txtRegNo.repaint();
            }
        });
        defaultBorder = txtRegNo.getBorder();

        lblRegNoHelper = new JLabel("Example: KA-01-EG-2008 (Format: XX-00-XX-0000)");
        lblRegNoHelper.setFont(new Font("SansSerif", Font.ITALIC, 11));
        lblRegNoHelper.setForeground(Color.GRAY);

        setupRegistrationNumberValidation(txtRegNo, lblRegNoHelper);
        grid.add(createFieldPanel(txtRegNo, lblRegNoHelper));

        // 4. Owner Name (Alphabets only)
        grid.add(createLabel("Owner Name:"));
        txtOwnerName = new JTextField();
        txtOwnerName.setFont(inputFont);
        lblOwnerWarning = createWarningLabel();
        setupAlphabeticValidation(txtOwnerName, lblOwnerWarning);
        grid.add(createFieldPanel(txtOwnerName, lblOwnerWarning));

        // 5. Vehicle Model (Alphanumeric: letters, numbers, and spaces allowed, e.g.,
        // "R15", "Duke 390", "BMW 320d")
        grid.add(createLabel("Vehicle Model:"));
        txtModel = new JTextField();
        txtModel.setFont(inputFont);
        lblModelWarning = createWarningLabel();
        setupAlphanumericValidation(txtModel, lblModelWarning);
        grid.add(createFieldPanel(txtModel, lblModelWarning));

        // 6. Current Odometer KM (Numbers only)
        grid.add(createLabel("Current Odometer KM:"));
        txtCurrentKm = new JTextField();
        txtCurrentKm.setFont(inputFont);
        lblKmWarning = createWarningLabel();
        setupNumericValidation(txtCurrentKm, lblKmWarning);
        grid.add(createFieldPanel(txtCurrentKm, lblKmWarning));

        formCard.add(grid, BorderLayout.CENTER);

        // Register Button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnRegister = createStyledButton("Register Vehicle", new Color(46, 125, 50), Color.WHITE);
        btnRegister.setPreferredSize(new Dimension(170, 36));
        btnRegister.addActionListener(e -> handleRegisterAction());
        buttonPanel.add(btnRegister);

        formCard.add(buttonPanel, BorderLayout.SOUTH);
        wrapper.add(formCard, BorderLayout.NORTH);

        return wrapper;
    }

    /**
     * Sets up auto-uppercase filter and real-time Indian registration format
     * validation.
     * Pattern: ^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$ (e.g. KA-01-EG-2008)
     */
    private void setupRegistrationNumberValidation(JTextField field, JLabel helperLabel) {
        // 1. Auto-uppercase DocumentFilter
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                    throws BadLocationException {
                if (string != null) {
                    super.insertString(fb, offset, string.toUpperCase(), attr);
                }
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text != null) {
                    super.replace(fb, offset, length, text.toUpperCase(), attrs);
                }
            }
        });

        // 2. Real-time format validation listener
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void validate() {
                SwingUtilities.invokeLater(() -> updateRegistrationNumberFormat(field, helperLabel));
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                validate();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                validate();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                validate();
            }
        });
    }

    /**
     * Validates Registration Number format in real-time and updates the helper
     * label and border.
     */
    private void updateRegistrationNumberFormat(JTextField field, JLabel helperLabel) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            helperLabel.setText("Example: KA-01-EG-2008 (Format: XX-00-XX-0000)");
            helperLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
            helperLabel.setForeground(Color.GRAY);
            if (defaultBorder != null) {
                field.setBorder(defaultBorder);
            }
        } else if (text.matches("^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$")) {
            helperLabel.setText("Valid Format ✓");
            helperLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
            helperLabel.setForeground(new Color(46, 125, 50));
            if (defaultBorder != null) {
                field.setBorder(defaultBorder);
            }
        } else {
            helperLabel.setText("Invalid format! Enter like: KA-01-EG-2008");
            helperLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            helperLabel.setForeground(Color.RED);
            field.setBorder(BorderFactory.createLineBorder(Color.RED));
        }
    }

    /**
     * Sets up real-time validation for fields requiring only alphabets and spaces
     * (e.g. Owner Name).
     * Blocks numbers and symbols immediately, sets red border and red warning
     * message.
     */
    private void setupAlphabeticValidation(JTextField field, JLabel warnLabel) {
        Timer clearTimer = new Timer(2500, evt -> {
            String text = field.getText().trim();
            if (text.isEmpty() || text.matches("[a-zA-Z ]+")) {
                if (defaultBorder != null) {
                    field.setBorder(defaultBorder);
                }
                warnLabel.setText(" ");
            }
        });
        clearTimer.setRepeats(false);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                // Allow control characters like backspace, delete, enter
                if (Character.isISOControl(c)) {
                    return;
                }
                if (!Character.isLetter(c) && c != ' ') {
                    e.consume(); // Block invalid character
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only characters are allowed!");
                    clearTimer.restart();
                } else {
                    // Valid character typed: clear warning and restore normal border
                    clearTimer.stop();
                    if (defaultBorder != null) {
                        field.setBorder(defaultBorder);
                    }
                    warnLabel.setText(" ");
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                String text = field.getText().trim();
                if (text.isEmpty() || text.matches("[a-zA-Z ]+")) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE || e.getKeyCode() == KeyEvent.VK_DELETE) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    }
                } else {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only characters are allowed!");
                }
            }
        });

        // Handle pasted text and programmatic changes
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                SwingUtilities.invokeLater(() -> {
                    String text = field.getText().trim();
                    if (text.isEmpty() || text.matches("[a-zA-Z ]+")) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    } else {
                        field.setBorder(BorderFactory.createLineBorder(Color.RED));
                        warnLabel.setText("Only characters are allowed!");
                    }
                });
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }
        });
    }

    /**
     * Sets up real-time validation for Vehicle Model field (allowing both letters,
     * numbers, hyphens, and spaces, e.g. "R15", "Duke 390", "BMW 320d").
     * Blocks invalid symbols, sets red border and warning message if illegal
     * characters are typed.
     */
    private void setupAlphanumericValidation(JTextField field, JLabel warnLabel) {
        Timer clearTimer = new Timer(2500, evt -> {
            String text = field.getText().trim();
            if (text.isEmpty() || text.matches("[a-zA-Z0-9 -]+")) {
                if (defaultBorder != null) {
                    field.setBorder(defaultBorder);
                }
                warnLabel.setText(" ");
            }
        });
        clearTimer.setRepeats(false);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                if (Character.isISOControl(c)) {
                    return;
                }
                if (!Character.isLetterOrDigit(c) && c != ' ' && c != '-') {
                    e.consume(); // Block invalid symbol
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only letters, numbers, and spaces are allowed!");
                    clearTimer.restart();
                } else {
                    clearTimer.stop();
                    if (defaultBorder != null) {
                        field.setBorder(defaultBorder);
                    }
                    warnLabel.setText(" ");
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                String text = field.getText().trim();
                if (text.isEmpty() || text.matches("[a-zA-Z0-9 -]+")) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE || e.getKeyCode() == KeyEvent.VK_DELETE) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    }
                } else {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only letters, numbers, and spaces are allowed!");
                }
            }
        });

        field.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                SwingUtilities.invokeLater(() -> {
                    String text = field.getText().trim();
                    if (text.isEmpty() || text.matches("[a-zA-Z0-9 -]+")) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    } else {
                        field.setBorder(BorderFactory.createLineBorder(Color.RED));
                        warnLabel.setText("Only letters, numbers, and spaces are allowed!");
                    }
                });
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }
        });
    }

    /**
     * Sets up real-time validation for fields requiring only numbers (e.g. Current
     * Odometer KM).
     * Blocks letters and symbols immediately, sets red border and red warning
     * message.
     */
    private void setupNumericValidation(JTextField field, JLabel warnLabel) {
        Timer clearTimer = new Timer(2500, evt -> {
            String text = field.getText().trim();
            if (text.isEmpty() || text.matches("\\d+")) {
                if (defaultBorder != null) {
                    field.setBorder(defaultBorder);
                }
                warnLabel.setText(" ");
            }
        });
        clearTimer.setRepeats(false);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                // Allow control characters like backspace, delete, enter
                if (Character.isISOControl(c)) {
                    return;
                }
                if (!Character.isDigit(c)) {
                    e.consume(); // Block invalid non-digit character
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only numbers are allowed!");
                    clearTimer.restart();
                } else {
                    // Valid digit typed: clear warning and restore normal border
                    clearTimer.stop();
                    if (defaultBorder != null) {
                        field.setBorder(defaultBorder);
                    }
                    warnLabel.setText(" ");
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                String text = field.getText().trim();
                if (text.isEmpty() || text.matches("\\d+")) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE || e.getKeyCode() == KeyEvent.VK_DELETE) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    }
                } else {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only numbers are allowed!");
                }
            }
        });

        // Handle pasted text and programmatic changes
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                SwingUtilities.invokeLater(() -> {
                    String text = field.getText().trim();
                    if (text.isEmpty() || text.matches("\\d+")) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    } else {
                        field.setBorder(BorderFactory.createLineBorder(Color.RED));
                        warnLabel.setText("Only numbers are allowed!");
                    }
                });
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }
        });
    }

    /**
     * Sets up real-time validation for Parts Replaced / Details (allowing
     * alphabets, spaces, and commas).
     * Blocks numbers and non-allowed characters, sets red border and red warning
     * message.
     */
    private void setupPartsReplacedValidation(JTextField field, JLabel warnLabel) {
        Timer clearTimer = new Timer(2500, evt -> {
            String text = field.getText().trim();
            if (text.isEmpty() || text.matches("[a-zA-Z, ]+")) {
                if (defaultBorder != null) {
                    field.setBorder(defaultBorder);
                }
                warnLabel.setText(" ");
            }
        });
        clearTimer.setRepeats(false);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                // Allow control characters like backspace, delete, enter
                if (Character.isISOControl(c)) {
                    return;
                }
                // Disallow numbers and special characters other than spaces and commas
                if (Character.isDigit(c) || (!Character.isLetter(c) && c != ' ' && c != ',')) {
                    e.consume(); // Block invalid character
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only characters are allowed!");
                    clearTimer.restart();
                } else {
                    // Valid character typed: clear warning and restore normal border
                    clearTimer.stop();
                    if (defaultBorder != null) {
                        field.setBorder(defaultBorder);
                    }
                    warnLabel.setText(" ");
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                String text = field.getText().trim();
                if (text.isEmpty() || text.matches("[a-zA-Z, ]+")) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE || e.getKeyCode() == KeyEvent.VK_DELETE) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    }
                } else {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only characters are allowed!");
                }
            }
        });

        // Handle pasted text and programmatic changes
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                SwingUtilities.invokeLater(() -> {
                    String text = field.getText().trim();
                    if (text.isEmpty() || text.matches("[a-zA-Z, ]+")) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    } else {
                        field.setBorder(BorderFactory.createLineBorder(Color.RED));
                        warnLabel.setText("Only characters are allowed!");
                    }
                });
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }
        });
    }

    /**
     * Sets up real-time validation for Parts Cost (allowing digits and optional
     * decimal point [0-9.]).
     * Blocks letters and invalid symbols, sets red border and red warning message.
     */
    private void setupDecimalValidation(JTextField field, JLabel warnLabel) {
        Timer clearTimer = new Timer(2500, evt -> {
            String text = field.getText().trim();
            if (text.isEmpty() || text.matches("^\\d+(\\.\\d+)?$") || text.matches("^\\d+\\.$")) {
                if (defaultBorder != null) {
                    field.setBorder(defaultBorder);
                }
                warnLabel.setText(" ");
            }
        });
        clearTimer.setRepeats(false);

        field.addKeyListener(new KeyAdapter() {
            @Override
            public void keyTyped(KeyEvent e) {
                char c = e.getKeyChar();
                // Allow control characters like backspace, delete, enter
                if (Character.isISOControl(c)) {
                    return;
                }
                // If it's a letter, or not a digit and not a decimal point, or second decimal
                // point
                if (Character.isLetter(c) || (!Character.isDigit(c) && c != '.')
                        || (c == '.' && field.getText().contains("."))) {
                    e.consume(); // Block non-number character
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only numbers are allowed!");
                    clearTimer.restart();
                } else {
                    // Valid digit/decimal typed: clear warning and restore normal border
                    clearTimer.stop();
                    if (defaultBorder != null) {
                        field.setBorder(defaultBorder);
                    }
                    warnLabel.setText(" ");
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                String text = field.getText().trim();
                if (text.isEmpty() || text.matches("^\\d+(\\.\\d+)?$") || text.matches("^\\d+\\.$")) {
                    if (e.getKeyCode() == KeyEvent.VK_BACK_SPACE || e.getKeyCode() == KeyEvent.VK_DELETE) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    }
                } else {
                    field.setBorder(BorderFactory.createLineBorder(Color.RED));
                    warnLabel.setText("Only numbers are allowed!");
                }
            }
        });

        // Handle pasted text and programmatic changes
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void check() {
                SwingUtilities.invokeLater(() -> {
                    String text = field.getText().trim();
                    if (text.isEmpty() || text.matches("^\\d+(\\.\\d+)?$") || text.matches("^\\d+\\.$")) {
                        if (defaultBorder != null) {
                            field.setBorder(defaultBorder);
                        }
                        warnLabel.setText(" ");
                    } else {
                        field.setBorder(BorderFactory.createLineBorder(Color.RED));
                        warnLabel.setText("Only numbers are allowed!");
                    }
                });
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                check();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                check();
            }
        });
    }

    /**
     * Helper to wrap a component and its optional warning label in a vertically
     * stacked panel.
     */
    private JPanel createFieldPanel(JComponent comp, JLabel warnLabel) {
        JPanel panel = new JPanel(new BorderLayout(0, 2));
        panel.setOpaque(false);
        panel.add(comp, BorderLayout.CENTER);
        if (warnLabel != null) {
            panel.add(warnLabel, BorderLayout.SOUTH);
        } else {
            JLabel dummy = new JLabel(" ");
            dummy.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            panel.add(dummy, BorderLayout.SOUTH);
        }
        return panel;
    }

    /**
     * Helper to create a styled red warning label.
     */
    private JLabel createWarningLabel() {
        JLabel label = new JLabel(" ");
        label.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        label.setForeground(Color.RED);
        return label;
    }

    /**
     * Tab 2: Log Service & Predict Panel
     */
    private JPanel createLogServicePanel() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(new EmptyBorder(20, 40, 20, 40));

        JPanel formCard = new JPanel(new BorderLayout(10, 15));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                new TitledBorder(BorderFactory.createEtchedBorder(),
                        " Log Service Record (ACID Transaction & Automated Prediction) ", TitledBorder.LEFT,
                        TitledBorder.TOP, labelFont),
                new EmptyBorder(20, 25, 20, 25)));

        JPanel grid = new JPanel(new GridLayout(4, 2, 15, 10));

        // 1. Select Vehicle (Dropdown)
        grid.add(createLabel("Select Vehicle:"));
        vehicleSelector = new JComboBox<>();
        vehicleSelector.setFont(inputFont);
        vehicleSelector.setToolTipText("Select registered vehicle to log service for");
        grid.add(createFieldPanel(vehicleSelector, null));

        // 2. Odometer KM at Service (Numbers only)
        grid.add(createLabel("Odometer KM at Service:"));
        txtServiceKm = new JTextField();
        txtServiceKm.setFont(inputFont);
        lblServiceKmWarning = createWarningLabel();
        setupNumericValidation(txtServiceKm, lblServiceKmWarning);
        grid.add(createFieldPanel(txtServiceKm, lblServiceKmWarning));

        // 3. Parts Replaced / Details (Characters only: alphabets, spaces, commas)
        grid.add(createLabel("Parts Replaced / Details:"));
        txtPartsReplaced = new JTextField();
        txtPartsReplaced.setFont(inputFont);
        lblPartsReplacedWarning = createWarningLabel();
        setupPartsReplacedValidation(txtPartsReplaced, lblPartsReplacedWarning);
        grid.add(createFieldPanel(txtPartsReplaced, lblPartsReplacedWarning));

        // 4. Parts Cost (Rs.) (Numbers only: digits & optional decimal point)
        grid.add(createLabel("Parts Cost (Rs.):"));
        txtPartsCost = new JTextField();
        txtPartsCost.setFont(inputFont);
        lblPartsCostWarning = createWarningLabel();
        setupDecimalValidation(txtPartsCost, lblPartsCostWarning);
        grid.add(createFieldPanel(txtPartsCost, lblPartsCostWarning));

        formCard.add(grid, BorderLayout.CENTER);

        // Save & Predict Button
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnSaveService = createStyledButton("Save Service & Predict", new Color(21, 101, 192), Color.WHITE);
        btnSaveService.setPreferredSize(new Dimension(200, 36));
        btnSaveService.addActionListener(e -> handleSaveServiceAction());
        buttonPanel.add(btnSaveService);

        formCard.add(buttonPanel, BorderLayout.SOUTH);
        wrapper.add(formCard, BorderLayout.NORTH);

        return wrapper;
    }

    /**
     * Tab 3: Reminders & Cost Analytics Panel
     */
    private JPanel createAnalyticsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        // Top Action Bar with CRUD & Refresh Buttons
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));

        btnMarkCompleted = createStyledButton("Toggle Status (Completed / Pending)", new Color(46, 125, 50),
                Color.WHITE);
        btnMarkCompleted.setToolTipText("Switches the selected reminder between COMPLETED and PENDING");
        btnMarkCompleted.addActionListener(e -> handleToggleReminderStatus());
        topBar.add(btnMarkCompleted);

        btnUpdateVehicle = createStyledButton("Update Selected Vehicle (All Columns)", new Color(21, 101, 192),
                Color.WHITE);
        btnUpdateVehicle.setToolTipText("Updates all vehicle details and service costs for the selected vehicle");
        btnUpdateVehicle.addActionListener(e -> handleUpdateVehicle());
        topBar.add(btnUpdateVehicle);

        btnDeleteVehicle = createStyledButton("Delete Selected Item", new Color(198, 40, 40), Color.WHITE);
        btnDeleteVehicle.setToolTipText("Deletes selected reminder from top table, or vehicle from bottom table");
        btnDeleteVehicle.addActionListener(e -> handleDeleteSelectedItem());
        topBar.add(btnDeleteVehicle);

        btnRefreshData = createStyledButton("Refresh Data", new Color(69, 90, 100), Color.WHITE);
        btnRefreshData.setPreferredSize(new Dimension(130, 34));
        btnRefreshData.addActionListener(e -> refreshAnalyticsData());
        topBar.add(btnRefreshData);

        panel.add(topBar, BorderLayout.NORTH);

        // Split Pane with two tables
        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        splitPane.setResizeWeight(0.5);
        splitPane.setContinuousLayout(true);

        // Section A: Upcoming Reminders Table
        JPanel remindersPanel = new JPanel(new BorderLayout(5, 5));
        remindersPanel.setBorder(new TitledBorder(BorderFactory.createEtchedBorder(),
                " Trigger-Generated Maintenance Reminders (SQL JOIN) ", TitledBorder.LEFT, TitledBorder.TOP,
                labelFont));

        tblReminders = new JTable();
        tblReminders.setFont(tableFont);
        tblReminders.getTableHeader().setFont(tableHeaderFont);
        tblReminders.setRowHeight(24);
        tblReminders.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblReminders.getSelectedRow() != -1) {
                tblCostAnalysis.clearSelection();
            }
        });
        JScrollPane scrollReminders = new JScrollPane(tblReminders);
        remindersPanel.add(scrollReminders, BorderLayout.CENTER);
        splitPane.setTopComponent(remindersPanel);

        // Section B: Service Cost Analysis Table
        JPanel costPanel = new JPanel(new BorderLayout(5, 5));
        costPanel.setBorder(new TitledBorder(BorderFactory.createEtchedBorder(),
                " Service Cost Analysis & Reporting (Editable: Double-click Reg No, Model, Type, Current KM, Costs) ",
                TitledBorder.LEFT, TitledBorder.TOP, labelFont));

        tblCostAnalysis = new JTable();
        tblCostAnalysis.setFont(tableFont);
        tblCostAnalysis.getTableHeader().setFont(tableHeaderFont);
        tblCostAnalysis.setRowHeight(24);
        tblCostAnalysis.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        tblCostAnalysis.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tblCostAnalysis.getSelectedRow() != -1) {
                tblReminders.clearSelection();
            }
        });
        JScrollPane scrollCost = new JScrollPane(tblCostAnalysis);
        costPanel.add(scrollCost, BorderLayout.CENTER);
        splitPane.setBottomComponent(costPanel);

        panel.add(splitPane, BorderLayout.CENTER);

        // Initial Data Load
        refreshAnalyticsData();

        return panel;
    }

    /**
     * Action Handler: Update Selected Vehicle Details & Costs (All Columns)
     */
    private void handleUpdateVehicle() {
        int selectedRow = tblCostAnalysis.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a vehicle from the bottom table ('Service Cost Analysis & Reporting') to update.",
                    "Vehicle Selection Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int vehicleId = Integer.parseInt(tblCostAnalysis.getValueAt(selectedRow, 0).toString());
        String curReg = tblCostAnalysis.getValueAt(selectedRow, 1).toString();
        String curModel = tblCostAnalysis.getValueAt(selectedRow, 2).toString();
        String curType = tblCostAnalysis.getValueAt(selectedRow, 3).toString();
        String curKm = tblCostAnalysis.getValueAt(selectedRow, 4).toString().replaceAll("[,\\s]", "");
        String curServices = tblCostAnalysis.getValueAt(selectedRow, 5).toString().replaceAll("[,\\s]", "");
        String curLabour = tblCostAnalysis.getValueAt(selectedRow, 6).toString().replaceAll("[,\\s]", "");
        String curParts = tblCostAnalysis.getValueAt(selectedRow, 7).toString().replaceAll("[,\\s]", "");
        String curTotal = tblCostAnalysis.getValueAt(selectedRow, 8).toString().replaceAll("[,\\s]", "");

        // Pre-filled form dialog for all columns
        JTextField txtEditReg = new JTextField(curReg, 16);
        txtEditReg.setFont(inputFont);
        JTextField txtEditModel = new JTextField(curModel, 16);
        txtEditModel.setFont(inputFont);
        JComboBox<String> cmbEditType = new JComboBox<>(new String[] { "CAR", "BIKE" });
        cmbEditType.setFont(inputFont);
        cmbEditType.setSelectedItem("BIKE".equalsIgnoreCase(curType) ? "BIKE" : "CAR");
        JTextField txtEditKm = new JTextField(curKm, 16);
        txtEditKm.setFont(inputFont);
        JTextField txtEditServices = new JTextField(curServices, 16);
        txtEditServices.setFont(inputFont);
        JTextField txtEditLabour = new JTextField(curLabour, 16);
        txtEditLabour.setFont(inputFont);
        JTextField txtEditParts = new JTextField(curParts, 16);
        txtEditParts.setFont(inputFont);
        JTextField txtEditTotal = new JTextField(curTotal, 16);
        txtEditTotal.setFont(inputFont);

        // Auto-recalculate Total Cost when Labour or Parts changes in dialog
        java.awt.event.KeyAdapter costRecalc = new java.awt.event.KeyAdapter() {
            @Override
            public void keyReleased(java.awt.event.KeyEvent e) {
                try {
                    double l = txtEditLabour.getText().trim().isEmpty() ? 0
                            : Double.parseDouble(txtEditLabour.getText().trim());
                    double p = txtEditParts.getText().trim().isEmpty() ? 0
                            : Double.parseDouble(txtEditParts.getText().trim());
                    txtEditTotal.setText(String.format("%.2f", (l + p)));
                } catch (Exception ignored) {
                }
            }
        };
        txtEditLabour.addKeyListener(costRecalc);
        txtEditParts.addKeyListener(costRecalc);

        JPanel editPanel = new JPanel(new GridLayout(8, 2, 10, 8));
        editPanel.add(new JLabel("1. Registration Number:"));
        editPanel.add(txtEditReg);
        editPanel.add(new JLabel("2. Vehicle Model:"));
        editPanel.add(txtEditModel);
        editPanel.add(new JLabel("3. Vehicle Type:"));
        editPanel.add(cmbEditType);
        editPanel.add(new JLabel("4. Current Odometer KM:"));
        editPanel.add(txtEditKm);
        editPanel.add(new JLabel("5. Total Services Count:"));
        editPanel.add(txtEditServices);
        editPanel.add(new JLabel("6. Total Labour Cost (Rs):"));
        editPanel.add(txtEditLabour);
        editPanel.add(new JLabel("7. Total Parts Cost (Rs):"));
        editPanel.add(txtEditParts);
        editPanel.add(new JLabel("8. Total Cost (Rs):"));
        editPanel.add(txtEditTotal);

        int option = JOptionPane.showConfirmDialog(
                this,
                editPanel,
                "Update All Columns - Vehicle #" + vehicleId + " (" + curReg + ")",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (option == JOptionPane.OK_OPTION) {
            String newReg = txtEditReg.getText().trim().toUpperCase();
            String newModel = txtEditModel.getText().trim();
            String newType = (String) cmbEditType.getSelectedItem();
            String kmStr = txtEditKm.getText().trim();
            String servStr = txtEditServices.getText().trim();
            String labourStr = txtEditLabour.getText().trim();
            String partsStr = txtEditParts.getText().trim();
            String totalStr = txtEditTotal.getText().trim();

            if (newReg.isEmpty() || newModel.isEmpty() || kmStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Reg No, Model, and Current KM cannot be empty.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            if (!newReg.matches("^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$")) {
                JOptionPane.showMessageDialog(this,
                        "Invalid Registration Number format!\n\nEnter like: KA-01-EG-2008\n(Pattern: XX-00-XX-0000)",
                        "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            int newKm, newServices;
            double newLabour, newParts, newTotal;
            try {
                newKm = Integer.parseInt(kmStr);
                newServices = servStr.isEmpty() ? 0 : Integer.parseInt(servStr);
                newLabour = labourStr.isEmpty() ? 0.0 : Double.parseDouble(labourStr);
                newParts = partsStr.isEmpty() ? 0.0 : Double.parseDouble(partsStr);
                newTotal = totalStr.isEmpty() ? (newLabour + newParts) : Double.parseDouble(totalStr);

                if (newKm < 0 || newServices < 0 || newLabour < 0 || newParts < 0 || newTotal < 0) {
                    JOptionPane.showMessageDialog(this, "Numeric values cannot be negative.", "Validation Error",
                            JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Please enter valid numeric values for KM and costs.",
                        "Validation Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean success = dao.updateAllColumns(vehicleId, newReg, newModel, newType, newKm, newServices,
                        newLabour, newParts, newTotal);
                if (success) {
                    JOptionPane.showMessageDialog(this,
                            String.format(
                                    "Vehicle #%d updated successfully!\n\n• Reg: %s\n• Model: %s (%s)\n• Odometer: %,d KM\n• Total Services: %d\n• Total Cost: Rs. %.2f",
                                    vehicleId, newReg, newModel, newType, newKm, newServices, newTotal),
                            "Vehicle Details Updated",
                            JOptionPane.INFORMATION_MESSAGE);
                    refreshAnalyticsData();
                    refreshVehicleSelector();
                } else {
                    JOptionPane.showMessageDialog(this, "Update failed. Vehicle ID not found.", "Update Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this,
                        "Database Error while updating vehicle:\n\n" + ex.getMessage(),
                        "Update Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Action Handler: Delete Selected Item (CRUD: DELETE from either Reminders or
     * Vehicles table)
     */
    private void handleDeleteSelectedItem() {
        int remRow = tblReminders.getSelectedRow();
        int vehRow = tblCostAnalysis.getSelectedRow();

        if (remRow == -1 && vehRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select an item to delete:\n\n" +
                            "• Select a row from the TOP table to delete a Maintenance Reminder\n" +
                            "• Select a row from the BOTTOM table to delete a Vehicle Record",
                    "Selection Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // If top table (Reminders) is selected:
        if (remRow != -1) {
            int reminderId = Integer.parseInt(tblReminders.getValueAt(remRow, 0).toString());
            String regNo = tblReminders.getValueAt(remRow, 1).toString();
            String targetDate = tblReminders.getValueAt(remRow, 7).toString();
            String status = tblReminders.getValueAt(remRow, 8).toString();

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    String.format("Are you sure you want to delete Maintenance Reminder #%d?\n\n" +
                            "• Vehicle Reg: %s\n" +
                            "• Target Date: %s\n" +
                            "• Current Status: %s",
                            reminderId, regNo, targetDate, status),
                    "Confirm Delete Reminder",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    boolean success = dao.deleteReminder(reminderId);
                    if (success) {
                        JOptionPane.showMessageDialog(this,
                                String.format("Maintenance Reminder #%d for vehicle %s deleted successfully.",
                                        reminderId, regNo),
                                "Reminder Deleted",
                                JOptionPane.INFORMATION_MESSAGE);
                        refreshAnalyticsData();
                    } else {
                        JOptionPane.showMessageDialog(this, "Could not delete reminder. Reminder ID not found.",
                                "Delete Failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this,
                            "Database Error while deleting reminder:\n\n" + ex.getMessage(),
                            "Delete Error", JOptionPane.ERROR_MESSAGE);
                }
            }
            return;
        }

        // Otherwise bottom table (Vehicles) is selected:
        if (vehRow != -1) {
            int vehicleId = Integer.parseInt(tblCostAnalysis.getValueAt(vehRow, 0).toString());
            String regNo = tblCostAnalysis.getValueAt(vehRow, 1).toString();
            String model = tblCostAnalysis.getValueAt(vehRow, 2).toString();

            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    String.format("Are you sure you want to delete Vehicle #%d (%s - %s)?\n\n" +
                            "Note: All associated service history records and maintenance\n" +
                            "reminders will also be deleted automatically.",
                            vehicleId, regNo, model),
                    "Confirm Delete Vehicle",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    boolean success = dao.deleteVehicle(vehicleId);
                    if (success) {
                        JOptionPane.showMessageDialog(this,
                                String.format("Vehicle #%d (%s) and all associated records deleted successfully.",
                                        vehicleId, regNo),
                                "Vehicle Deleted",
                                JOptionPane.INFORMATION_MESSAGE);
                        refreshAnalyticsData();
                        refreshVehicleSelector();
                    } else {
                        JOptionPane.showMessageDialog(this, "Could not delete vehicle. Vehicle ID not found.",
                                "Delete Failed", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this,
                            "Database Error while deleting vehicle:\n\n" + ex.getMessage(),
                            "Delete Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

    /**
     * Action Handler: Toggle Reminder Status between COMPLETED and PENDING (CRUD:
     * UPDATE)
     */
    private void handleToggleReminderStatus() {
        int selectedRow = tblReminders.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a maintenance reminder from the top table to toggle its status.",
                    "Reminder Selection Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int reminderId = Integer.parseInt(tblReminders.getValueAt(selectedRow, 0).toString());
        String regNo = tblReminders.getValueAt(selectedRow, 1).toString();
        String currentStatus = tblReminders.getValueAt(selectedRow, 8).toString().trim();
        String targetStatus = "COMPLETED".equalsIgnoreCase(currentStatus) ? "PENDING" : "COMPLETED";

        try {
            boolean success = dao.updateReminderStatus(reminderId, targetStatus);
            if (success) {
                JOptionPane.showMessageDialog(this,
                        String.format("Maintenance Reminder #%d for vehicle %s updated to: %s", reminderId, regNo,
                                targetStatus),
                        "Reminder Status Updated",
                        JOptionPane.INFORMATION_MESSAGE);
                refreshAnalyticsData();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to update reminder status. Reminder ID not found.",
                        "Update Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Database Error while updating reminder:\n\n" + ex.getMessage(),
                    "Update Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Action Handler: Register Vehicle (Tab 1)
     */
    private void handleRegisterAction() {
        String regNo = txtRegNo.getText().trim().toUpperCase();
        String owner = txtOwnerName.getText().trim();
        String model = txtModel.getText().trim();
        String type = (String) cmbVehicleType.getSelectedItem();
        String kmStr = txtCurrentKm.getText().trim();

        if (regNo.isEmpty() || owner.isEmpty() || model.isEmpty() || kmStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all vehicle details.", "Input Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 0. Submit Check: Registration Number (Indian Pattern:
        // ^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$)
        if (!regNo.matches("^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$")) {
            txtRegNo.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblRegNoHelper.setText("Invalid format! Enter like: KA-01-EG-2008");
            lblRegNoHelper.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblRegNoHelper.setForeground(Color.RED);
            txtRegNo.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Registration Number format!\n\nEnter like: KA-01-EG-2008\n(Pattern: XX-00-XX-0000)",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 1. Submit Check: Owner Name (Alphabets and spaces only)
        if (!owner.matches("[a-zA-Z ]+")) {
            txtOwnerName.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblOwnerWarning.setText("Only characters are allowed!");
            txtOwnerName.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Owner Name!\n\nOwner Name can contain only letters and spaces.",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 2. Submit Check: Vehicle Model (Alphanumeric: letters, numbers, hyphens, and
        // spaces allowed)
        if (!model.matches("[a-zA-Z0-9 -]+")) {
            txtModel.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblModelWarning.setText("Only letters, numbers, and spaces are allowed!");
            txtModel.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Vehicle Model!\n\nVehicle Model can contain letters, numbers, and spaces (e.g. Duke 390, R15, BMW 320d).",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 3. Submit Check: Current Odometer KM (Numbers only)
        if (!kmStr.matches("\\d+")) {
            txtCurrentKm.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblKmWarning.setText("Only numbers are allowed!");
            txtCurrentKm.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Current Odometer KM!\n\nOdometer KM can contain only numbers (digits 0-9).",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int currentKm;
        try {
            currentKm = Integer.parseInt(kmStr);
            if (currentKm < 0) {
                txtCurrentKm.setBorder(BorderFactory.createLineBorder(Color.RED));
                lblKmWarning.setText("Only numbers are allowed!");
                JOptionPane.showMessageDialog(this, "Current KM cannot be negative.", "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException ex) {
            txtCurrentKm.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblKmWarning.setText("Only numbers are allowed!");
            JOptionPane.showMessageDialog(this, "Current KM must be a valid number.", "Validation Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Polymorphic Object Instantiation
        Vehicle vehicle;
        if ("BIKE".equalsIgnoreCase(type)) {
            vehicle = new Bike(regNo, owner, model, currentKm);
        } else {
            vehicle = new Car(regNo, owner, model, currentKm);
        }

        try {
            boolean success = dao.registerVehicle(vehicle);
            if (success) {
                String msg = String.format(
                        "Vehicle Registered Successfully!\n\n" +
                                "Assigned Vehicle ID: #%d\n" +
                                "Registration No.: %s\n" +
                                "Owner: %s\n" +
                                "Type: %s\n" +
                                "Model: %s\n" +
                                "Current KM: %,d\n\n" +
                                "Polymorphic Properties:\n" +
                                "• Base Labour Charge: Rs. %.2f\n" +
                                "• Service Interval: %,d KM\n" +
                                "• Next Recommended Service: %,d KM",
                        vehicle.getVehicleId(), vehicle.getRegNumber(), vehicle.getOwnerName(),
                        vehicle.getVehicleType(), vehicle.getModel(), vehicle.getCurrentKm(),
                        vehicle.getBaseLabourCharge(), vehicle.getServiceIntervalKm(), vehicle.getNextRecommendedKm());

                JOptionPane.showMessageDialog(this, msg, "Vehicle Registered", JOptionPane.INFORMATION_MESSAGE);

                // Reset inputs
                txtRegNo.setText("");
                txtOwnerName.setText("");
                txtModel.setText("");
                txtCurrentKm.setText("");

                // Reset borders & warning/helper labels
                if (defaultBorder != null) {
                    txtRegNo.setBorder(defaultBorder);
                    txtOwnerName.setBorder(defaultBorder);
                    txtModel.setBorder(defaultBorder);
                    txtCurrentKm.setBorder(defaultBorder);
                }
                lblRegNoHelper.setText("Example: KA-01-EG-2008 (Format: XX-00-XX-0000)");
                lblRegNoHelper.setFont(new Font("SansSerif", Font.ITALIC, 11));
                lblRegNoHelper.setForeground(Color.GRAY);
                lblOwnerWarning.setText(" ");
                lblModelWarning.setText(" ");
                lblKmWarning.setText(" ");
                refreshVehicleSelector();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Failed to register vehicle. No database record was created.",
                        "Registration Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            // Displays actual SQLException message to user
            JOptionPane.showMessageDialog(this,
                    "Failed to register vehicle.\n\nDatabase Error (SQLException):\n" + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Action Handler: Log Service Record & Predict (Tab 2)
     */
    private void handleSaveServiceAction() {
        String selectedVehicle = (String) vehicleSelector.getSelectedItem();
        if (selectedVehicle == null || !selectedVehicle.contains(" - ")) {
            JOptionPane.showMessageDialog(this,
                    "Please select a valid registered vehicle from the dropdown.\n(If no vehicles are available, register one in the 'Register Vehicle' tab).",
                    "Vehicle Selection Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int vehicleId;
        try {
            int dashIdx = selectedVehicle.indexOf(" - ");
            vehicleId = Integer.parseInt(selectedVehicle.substring(0, dashIdx).trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not determine Vehicle ID from selection.", "Selection Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String kmStr = txtServiceKm.getText().trim();
        String parts = txtPartsReplaced.getText().trim();
        String costStr = txtPartsCost.getText().trim();

        if (kmStr.isEmpty() || parts.isEmpty() || costStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all service details (KM, Parts Replaced, and Cost).",
                    "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // 1. Submit Check: Odometer KM at Service (Numbers only)
        if (!kmStr.matches("\\d+")) {
            txtServiceKm.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblServiceKmWarning.setText("Only numbers are allowed!");
            txtServiceKm.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Odometer KM at Service!\n\nOdometer KM can contain only numbers (digits 0-9).",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 2. Submit Check: Parts Replaced / Details (Characters only: letters, spaces,
        // commas)
        if (!parts.matches("[a-zA-Z, ]+")) {
            txtPartsReplaced.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblPartsReplacedWarning.setText("Only characters are allowed!");
            txtPartsReplaced.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Parts Replaced / Details!\n\nOnly characters, spaces, and commas are allowed.",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // 3. Submit Check: Parts Cost (Numbers only: digits & optional decimal point)
        if (!costStr.matches("^\\d+(\\.\\d+)?$")) {
            txtPartsCost.setBorder(BorderFactory.createLineBorder(Color.RED));
            lblPartsCostWarning.setText("Only numbers are allowed!");
            txtPartsCost.requestFocusInWindow();
            JOptionPane.showMessageDialog(this,
                    "Invalid Parts Cost!\n\nParts Cost can contain only numbers (digits and optional decimal point).",
                    "Input Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        int serviceKm;
        double partsCost;

        try {
            serviceKm = Integer.parseInt(kmStr);
            partsCost = Double.parseDouble(costStr);

            if (serviceKm < 0 || partsCost < 0) {
                JOptionPane.showMessageDialog(this, "KM and Cost cannot be negative.", "Validation Error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter valid numeric values for KM and Parts Cost.",
                    "Validation Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            // Fetch polymorphic Vehicle object (Bike or Car)
            Vehicle v = dao.getVehicle(vehicleId);
            if (v == null) {
                JOptionPane.showMessageDialog(this,
                        "Vehicle with ID #" + vehicleId + " does not exist in the database.", "Vehicle Not Found",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (serviceKm < v.getCurrentKm()) {
                JOptionPane.showMessageDialog(this,
                        String.format("Service KM (%,d) cannot be lower than current vehicle odometer (%,d KM).",
                                serviceKm, v.getCurrentKm()),
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return;
            }

            // Polymorphic cost calculation
            double baseLabour = v.getBaseLabourCharge();
            double totalCost = baseLabour + partsCost;
            int nextRecommendedKm = serviceKm + v.getServiceIntervalKm();

            // Execute ACID transaction
            boolean success = dao.addServiceRecord(vehicleId, serviceKm, parts, partsCost);
            if (success) {
                String msg = String.format(
                        "Service Record Logged & Maintenance Predicted!\n\n" +
                                "Vehicle: %s (%s - %s)\n" +
                                "Updated Odometer: %,d KM\n" +
                                "Service Details: %s\n\n" +
                                "Cost Breakdown (Polymorphic):\n" +
                                "• Base Labour Charge (%s): Rs. %.2f\n" +
                                "• Parts Replacement Cost: Rs. %.2f\n" +
                                "• Total Service Cost: Rs. %.2f\n\n" +
                                "Maintenance Predictions:\n" +
                                "• Next Recommended Service (OOP Interval): %,d KM\n" +
                                "• Next Target (Trigger Prediction): %,d KM (Within 6 Months)",
                        v.getModel(), v.getRegNumber(), v.getVehicleType(),
                        serviceKm, parts,
                        v.getVehicleType(), baseLabour,
                        partsCost, totalCost,
                        nextRecommendedKm, (serviceKm + 5000));

                JOptionPane.showMessageDialog(this, msg, "Service Recorded Successfully (ACID Committed)",
                        JOptionPane.INFORMATION_MESSAGE);

                // Clear inputs
                txtServiceKm.setText("");
                txtPartsReplaced.setText("");
                txtPartsCost.setText("");

                // Reset borders & warning labels
                if (defaultBorder != null) {
                    txtServiceKm.setBorder(defaultBorder);
                    txtPartsReplaced.setBorder(defaultBorder);
                    txtPartsCost.setBorder(defaultBorder);
                }
                lblServiceKmWarning.setText(" ");
                lblPartsReplacedWarning.setText(" ");
                lblPartsCostWarning.setText(" ");

                // Refresh vehicle dropdown to reflect updated data
                refreshVehicleSelector();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to log service record. Transaction was rolled back.",
                        "Transaction Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (SQLException ex) {
            // Displays actual SQLException message to user
            JOptionPane.showMessageDialog(this,
                    "Failed to log service record.\n\nDatabase Error (SQLException):\n" + ex.getMessage(),
                    "Transaction Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Refreshes the vehicleSelector dropdown in Tab 2 with all existing vehicles
     * from the database.
     * Format: "ID - RegNo (Model - Type)"
     */
    private void refreshVehicleSelector() {
        if (vehicleSelector == null) {
            return;
        }
        String previousSelection = (String) vehicleSelector.getSelectedItem();
        vehicleSelector.removeAllItems();

        List<String> vehicles = dao.getAllVehiclesForDropdown();
        if (vehicles.isEmpty()) {
            vehicleSelector.addItem("-- No Vehicles Found (Register in Tab 1) --");
        } else {
            for (String v : vehicles) {
                vehicleSelector.addItem(v);
            }
            if (previousSelection != null) {
                vehicleSelector.setSelectedItem(previousSelection);
            }
        }
    }

    private boolean isUpdatingCostTable = false;
    private boolean isUpdatingRemindersTable = false;

    /**
     * Refreshes the JTable models in Tab 3 and binds in-place editing listeners.
     */
    private void refreshAnalyticsData() {
        try {
            if (tblReminders != null) {
                DefaultTableModel remModel = dao.getRemindersTableModel();
                tblReminders.setModel(remModel);

                // Attach dropdown editor for 'Status' column (Column Index 8)
                JComboBox<String> statusEditorBox = new JComboBox<>(new String[] { "PENDING", "COMPLETED" });
                statusEditorBox.setFont(tableFont);
                tblReminders.getColumnModel().getColumn(8).setCellEditor(new DefaultCellEditor(statusEditorBox));

                // Listener for in-place direct editing of Reminder Status
                remModel.addTableModelListener(new TableModelListener() {
                    @Override
                    public void tableChanged(TableModelEvent e) {
                        if (e.getType() != TableModelEvent.UPDATE)
                            return;
                        if (isUpdatingRemindersTable)
                            return;

                        int row = e.getFirstRow();
                        int col = e.getColumn();
                        if (row < 0 || col != 8)
                            return;

                        Object idObj = remModel.getValueAt(row, 0);
                        if (idObj == null)
                            return;
                        int reminderId = Integer.parseInt(idObj.toString());

                        String newStatus = remModel.getValueAt(row, 8) != null
                                ? remModel.getValueAt(row, 8).toString().trim().toUpperCase()
                                : "PENDING";

                        if (!"PENDING".equalsIgnoreCase(newStatus) && !"COMPLETED".equalsIgnoreCase(newStatus)) {
                            newStatus = "PENDING";
                        }

                        try {
                            boolean success = dao.updateReminderStatus(reminderId, newStatus);
                            if (success) {
                                isUpdatingRemindersTable = true;
                                try {
                                    remModel.setValueAt(newStatus, row, 8);
                                } finally {
                                    isUpdatingRemindersTable = false;
                                }
                                if (lblStatus != null) {
                                    lblStatus.setText(
                                            String.format("Reminder #%d status updated to: %s", reminderId, newStatus));
                                    lblStatus.setForeground(new Color(0, 128, 0));
                                }
                            } else {
                                JOptionPane.showMessageDialog(FixItGUI.this,
                                        "Could not update reminder status. Reminder ID not found.",
                                        "Update Error", JOptionPane.ERROR_MESSAGE);
                                SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            }
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Database Error updating reminder status:\n\n" + ex.getMessage(),
                                    "Database Error", JOptionPane.ERROR_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                        }
                    }
                });
            }
            if (tblCostAnalysis != null) {
                DefaultTableModel costModel = dao.getCostAnalysisTableModel();
                tblCostAnalysis.setModel(costModel);

                // Attach dropdown editor for 'Type' column (Column Index 3)
                JComboBox<String> typeEditorBox = new JComboBox<>(new String[] { "CAR", "BIKE" });
                typeEditorBox.setFont(tableFont);
                tblCostAnalysis.getColumnModel().getColumn(3).setCellEditor(new DefaultCellEditor(typeEditorBox));

                // TableModelListener for in-place direct editing with automatic database
                // synchronization
                costModel.addTableModelListener(new TableModelListener() {
                    @Override
                    public void tableChanged(TableModelEvent e) {
                        if (e.getType() != TableModelEvent.UPDATE)
                            return;
                        if (isUpdatingCostTable)
                            return;

                        int row = e.getFirstRow();
                        int col = e.getColumn();
                        if (row < 0 || col < 0)
                            return;

                        // Columns 1 to 8 correspond to all editable fields:
                        // 1: Reg No, 2: Model, 3: Type, 4: Current KM, 5: Total Services, 6: Labour
                        // Cost, 7: Parts Cost, 8: Total Cost
                        if (col < 1 || col > 8)
                            return;

                        Object idObj = costModel.getValueAt(row, 0);
                        if (idObj == null)
                            return;
                        int vehicleId = Integer.parseInt(idObj.toString());

                        String regNo = costModel.getValueAt(row, 1) != null
                                ? costModel.getValueAt(row, 1).toString().trim().toUpperCase()
                                : "";
                        String model = costModel.getValueAt(row, 2) != null
                                ? costModel.getValueAt(row, 2).toString().trim()
                                : "";
                        String type = costModel.getValueAt(row, 3) != null
                                ? costModel.getValueAt(row, 3).toString().trim().toUpperCase()
                                : "CAR";
                        String kmStr = costModel.getValueAt(row, 4) != null
                                ? costModel.getValueAt(row, 4).toString().replaceAll("[,\\s]", "").trim()
                                : "0";
                        String servStr = costModel.getValueAt(row, 5) != null
                                ? costModel.getValueAt(row, 5).toString().replaceAll("[,\\s]", "").trim()
                                : "0";
                        String labourStr = costModel.getValueAt(row, 6) != null
                                ? costModel.getValueAt(row, 6).toString().replaceAll("[,\\s]", "").trim()
                                : "0.00";
                        String partsStr = costModel.getValueAt(row, 7) != null
                                ? costModel.getValueAt(row, 7).toString().replaceAll("[,\\s]", "").trim()
                                : "0.00";
                        String totalStr = costModel.getValueAt(row, 8) != null
                                ? costModel.getValueAt(row, 8).toString().replaceAll("[,\\s]", "").trim()
                                : "0.00";

                        // Validation: Reg No
                        if (col == 1 && !regNo.matches("^[A-Z]{2}-[0-9]{2}-[A-Z]{1,2}-[0-9]{4}$")) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Invalid Registration Number format!\n\nEnter like: KA-01-EG-2008\n(Pattern: XX-00-XX-0000)",
                                    "Validation Error", JOptionPane.ERROR_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            return;
                        }

                        // Validation: Model
                        if (col == 2 && model.isEmpty()) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Vehicle Model cannot be empty.",
                                    "Validation Error", JOptionPane.WARNING_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            return;
                        }

                        // Validation: Type
                        if (col == 3 && (!"CAR".equalsIgnoreCase(type) && !"BIKE".equalsIgnoreCase(type))) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Vehicle Type must be either CAR or BIKE.",
                                    "Validation Error", JOptionPane.WARNING_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            return;
                        }

                        // Validation: Numbers & Costs
                        int kmVal, servicesVal;
                        double labourVal, partsVal, totalVal;
                        try {
                            kmVal = Integer.parseInt(kmStr);
                            servicesVal = Integer.parseInt(servStr);
                            labourVal = Double.parseDouble(labourStr);
                            partsVal = Double.parseDouble(partsStr);
                            totalVal = Double.parseDouble(totalStr);

                            if (kmVal < 0 || servicesVal < 0 || labourVal < 0 || partsVal < 0 || totalVal < 0) {
                                throw new NumberFormatException("Negative values not allowed");
                            }
                        } catch (Exception ex) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Please enter a valid non-negative number for KM, Services, and Costs.",
                                    "Validation Error", JOptionPane.ERROR_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            return;
                        }

                        // If user edited Labour or Parts directly, automatically compute Total Cost
                        if (col == 6 || col == 7) {
                            totalVal = labourVal + partsVal;
                        }

                        // Persist update directly into MySQL Database
                        try {
                            boolean success = dao.updateAllColumns(vehicleId, regNo, model, type, kmVal, servicesVal,
                                    labourVal, partsVal, totalVal);
                            if (success) {
                                isUpdatingCostTable = true;
                                try {
                                    costModel.setValueAt(regNo, row, 1);
                                    costModel.setValueAt(model, row, 2);
                                    costModel.setValueAt(type, row, 3);
                                    costModel.setValueAt(String.format("%,d", kmVal), row, 4);
                                    costModel.setValueAt(servicesVal, row, 5);
                                    costModel.setValueAt(String.format("%.2f", labourVal), row, 6);
                                    costModel.setValueAt(String.format("%.2f", partsVal), row, 7);
                                    costModel.setValueAt(String.format("%.2f", totalVal), row, 8);
                                } finally {
                                    isUpdatingCostTable = false;
                                }
                                refreshVehicleSelector();
                                if (lblStatus != null) {
                                    lblStatus.setText(String.format(
                                            "Saved: Vehicle #%d all columns updated (%s - %s - Total: Rs. %.2f)",
                                            vehicleId, regNo, model, totalVal));
                                    lblStatus.setForeground(new Color(0, 128, 0));
                                }
                            } else {
                                JOptionPane.showMessageDialog(FixItGUI.this,
                                        "Update failed. Vehicle ID #" + vehicleId + " was not found.",
                                        "Update Error", JOptionPane.ERROR_MESSAGE);
                                SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                            }
                        } catch (SQLException ex) {
                            JOptionPane.showMessageDialog(FixItGUI.this,
                                    "Database Error updating vehicle:\n\n" + ex.getMessage(),
                                    "Database Update Error", JOptionPane.ERROR_MESSAGE);
                            SwingUtilities.invokeLater(() -> refreshAnalyticsData());
                        }
                    }
                });
            }
        } catch (Exception ex) {
            System.err.println("[ERROR] refreshAnalyticsData: " + ex.getMessage());
        }
    }

    /**
     * Helper to create modern styled buttons with custom background and hover
     * illumination.
     */
    private JButton createStyledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(java.awt.Graphics g) {
                java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
                g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                        java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

                if (getModel().isPressed()) {
                    g2.setColor(bg.darker());
                } else if (getModel().isRollover()) {
                    g2.setColor(bg.brighter());
                } else {
                    g2.setColor(bg);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(buttonFont);
        btn.setForeground(fg);
        btn.setContentAreaFilled(false);
        btn.setBorder(BorderFactory.createEmptyBorder(7, 14, 7, 14));
        btn.setFocusPainted(false);
        btn.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
        return btn;
    }

    /**
     * Helper to create styled form labels.
     */
    private JLabel createLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(labelFont);
        label.setHorizontalAlignment(SwingConstants.RIGHT);
        return label;
    }

    /**
     * GUI Application Main Method
     */
    public static void main(String[] args) {
        // Apply System Look and Feel for native OS appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing look and feel
        }

        SwingUtilities.invokeLater(() -> {
            FixItGUI gui = new FixItGUI();
            gui.setVisible(true);
        });
    }
}
