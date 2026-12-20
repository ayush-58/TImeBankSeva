package com.timebankseva.gui;

import com.timebankseva.exception.TimeBankException;
import com.timebankseva.jdbc.JdbcDatabaseManager;
import com.timebankseva.jdbc.TimeBankJdbcDao;
import com.timebankseva.model.*;
import com.timebankseva.util.AppConstants;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.net.URI;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Full-featured Java Swing Desktop GUI for TimeBank Seva.
 * Connects directly to MySQL 8 via pure JDBC ({@link TimeBankJdbcDao}).
 *
 * Demonstrates:
 *  - Swing layouts (BorderLayout, GridBagLayout, CardLayout, GridLayout, JTabbedPane)
 *  - Forms, JTable, dialogs, JFileChooser, validation, and visual feedback
 *  - Multithreading via SwingWorker so database operations never block the EDT
 *  - Custom exception handling and polymorphic CommunityMember usage
 */
public class TimeBankSwingApp extends JFrame {

    // Palette matching the TimeBank Seva Tactile Editorial Web UI
    private static final Color CREAM = new Color(253, 246, 233);
    private static final Color PAPER = new Color(255, 252, 245);
    private static final Color PLUM = new Color(43, 27, 84);
    private static final Color CORAL = new Color(232, 77, 47);
    private static final Color MARIGOLD = new Color(255, 183, 3);
    private static final Color TEAL = new Color(11, 110, 105);
    private static final Color INK = new Color(26, 20, 46);

    private static final Font TITLE_FONT = new Font("Georgia", Font.BOLD, 26);
    private static final Font SUB_FONT = new Font("Segoe UI", Font.BOLD, 14);
    private static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font BTN_FONT = new Font("Segoe UI", Font.BOLD, 13);

    private TimeBankJdbcDao dao;
    private CommunityMember currentUser;

    private final CardLayout rootLayout = new CardLayout();
    private final JPanel rootPanel = new JPanel(rootLayout);
    private final JLabel statusLabel = new JLabel(" Ready — TimeBank Seva Desktop Edition (Java Swing + Pure JDBC)");

    // Login components
    private JTextField loginEmailField;
    private JPasswordField loginPassField;

    // Workspace header components
    private JLabel welcomeLabel;
    private JLabel badgeLabel;
    private JLabel availCreditLabel;
    private JLabel heldCreditLabel;
    private JTabbedPane tabs;

    // Stats labels
    private JLabel stMembers, stVerified, stOpen, stCompleted, stHours, stCredits, stOopCount;

    // Tables
    private DefaultTableModel browseModel, mineModel, txModel, coordModel, repCatModel;
    private JTable browseTable, mineTable, coordTable;

    // Filter fields
    private JComboBox<String> filterCatBox;
    private JTextField filterAreaField, filterKwField;

    public TimeBankSwingApp(TimeBankJdbcDao dao) {
        super(AppConstants.APP_NAME + " — Java Swing & JDBC Desktop App");
        this.dao = dao;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1160, 740);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        getContentPane().setBackground(CREAM);

        rootPanel.add(buildLoginScreen(), "LOGIN");
        rootPanel.add(buildWorkspaceScreen(), "APP");

        setLayout(new BorderLayout());
        add(rootPanel, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        rootLayout.show(rootPanel, "LOGIN");
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(PLUM);
        bar.setBorder(new EmptyBorder(6, 14, 6, 14));
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        bar.add(statusLabel, BorderLayout.WEST);

        JLabel jdbcLbl = new JLabel("MySQL JDBC: " + JdbcDatabaseManager.getConfiguredUser() + "@localhost:3306/timebank_db");
        jdbcLbl.setForeground(MARIGOLD);
        jdbcLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        bar.add(jdbcLbl, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildLoginScreen() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(CREAM);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(PAPER);
        card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(INK, 2),
                new EmptyBorder(30, 38, 30, 38)
        ));

        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 6, 6, 6);
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridx = 0; g.gridy = 0; g.gridwidth = 2;

        JLabel title = new JLabel("TimeBank Seva", SwingConstants.CENTER);
        title.setFont(new Font("Georgia", Font.BOLD, 34));
        title.setForeground(PLUM);
        card.add(title, g);

        g.gridy++;
        JLabel tag = new JLabel("\"" + AppConstants.APP_TAGLINE + "\"  •  1 Hour = 1 Time Credit", SwingConstants.CENTER);
        tag.setFont(new Font("Georgia", Font.ITALIC, 15));
        tag.setForeground(CORAL);
        card.add(tag, g);

        g.gridy++; g.gridwidth = 1;
        g.insets = new Insets(16, 6, 6, 6);
        JLabel emLbl = new JLabel("Email Address:");
        emLbl.setFont(SUB_FONT);
        card.add(emLbl, g);

        g.gridx = 1;
        loginEmailField = new JTextField(24);
        loginEmailField.setFont(BODY_FONT);
        loginEmailField.setPreferredSize(new Dimension(280, 36));
        card.add(loginEmailField, g);

        g.gridx = 0; g.gridy++; g.insets = new Insets(6, 6, 6, 6);
        JLabel pwLbl = new JLabel("Password:");
        pwLbl.setFont(SUB_FONT);
        card.add(pwLbl, g);

        g.gridx = 1;
        loginPassField = new JPasswordField(24);
        loginPassField.setFont(BODY_FONT);
        loginPassField.setPreferredSize(new Dimension(280, 36));
        card.add(loginPassField, g);

        g.gridx = 0; g.gridy++; g.gridwidth = 2; g.insets = new Insets(14, 6, 6, 6);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnRow.setOpaque(false);

        JButton loginBtn = styledButton("Sign In", CORAL, Color.WHITE);
        loginBtn.setPreferredSize(new Dimension(140, 42));
        loginBtn.addActionListener(e -> handleLogin());

        JButton regBtn = styledButton("Register New Member", TEAL, Color.WHITE);
        regBtn.setPreferredSize(new Dimension(190, 42));
        regBtn.addActionListener(e -> openRegisterDialog());

        JButton webBtn = styledButton("Open Web App", PLUM, Color.WHITE);
        webBtn.setPreferredSize(new Dimension(150, 42));
        webBtn.addActionListener(e -> openWebApp());

        btnRow.add(loginBtn);
        btnRow.add(regBtn);
        btnRow.add(webBtn);
        card.add(btnRow, g);

        g.gridy++; g.insets = new Insets(16, 6, 4, 6);
        JLabel demoHint = new JLabel("Quick Demo Accounts (Password: Seva@2026)", SwingConstants.CENTER);
        demoHint.setFont(new Font("Segoe UI", Font.BOLD, 12));
        demoHint.setForeground(PLUM);
        card.add(demoHint, g);

        g.gridy++; g.insets = new Insets(4, 6, 4, 6);
        JPanel demoRow = new JPanel(new GridLayout(2, 2, 8, 8));
        demoRow.setOpaque(false);
        demoRow.add(demoButton("Meera (Senior)", "meera.senior@timebank.local"));
        demoRow.add(demoButton("Aarav (Verified Student)", "aarav.student@timebank.local"));
        demoRow.add(demoButton("Diya (Unverified Student)", "diya.student@timebank.local"));
        demoRow.add(demoButton("Ananya (Coordinator)", "coordinator@timebank.local"));
        card.add(demoRow, g);

        outer.add(card);
        return outer;
    }

    private JButton demoButton(String label, String email) {
        JButton b = styledButton(label, MARIGOLD, INK);
        b.addActionListener(e -> {
            loginEmailField.setText(email);
            loginPassField.setText("Seva@2026");
        });
        return b;
    }

    private JPanel buildWorkspaceScreen() {
        JPanel ws = new JPanel(new BorderLayout(0, 10));
        ws.setBackground(CREAM);
        ws.setBorder(new EmptyBorder(12, 14, 12, 14));

        // Top Header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PAPER);
        header.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(INK, 2),
                new EmptyBorder(12, 18, 12, 18)
        ));

        JPanel left = new JPanel(new GridLayout(2, 1));
        left.setOpaque(false);
        welcomeLabel = new JLabel("Namaste!");
        welcomeLabel.setFont(TITLE_FONT);
        welcomeLabel.setForeground(PLUM);
        badgeLabel = new JLabel("Role");
        badgeLabel.setFont(SUB_FONT);
        badgeLabel.setForeground(CORAL);
        left.add(welcomeLabel);
        left.add(badgeLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 2));
        right.setOpaque(false);
        availCreditLabel = new JLabel("Available: 0.00 cr");
        availCreditLabel.setFont(SUB_FONT);
        availCreditLabel.setForeground(TEAL);
        heldCreditLabel = new JLabel("Held: 0.00 cr");
        heldCreditLabel.setFont(SUB_FONT);
        heldCreditLabel.setForeground(PLUM);

        JButton refreshBtn = styledButton("Refresh", MARIGOLD, INK);
        refreshBtn.addActionListener(e -> refreshAllData());
        JButton webBtn = styledButton("Web View", TEAL, Color.WHITE);
        webBtn.addActionListener(e -> openWebApp());
        JButton logoutBtn = styledButton("Sign Out", PLUM, Color.WHITE);
        logoutBtn.addActionListener(e -> {
            currentUser = null;
            rootLayout.show(rootPanel, "LOGIN");
            setStatus("Signed out.");
        });

        right.add(availCreditLabel);
        right.add(heldCreditLabel);
        right.add(refreshBtn);
        right.add(webBtn);
        right.add(logoutBtn);

        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        ws.add(header, BorderLayout.NORTH);

        // Tabs
        tabs = new JTabbedPane();
        tabs.setFont(SUB_FONT);
        tabs.addTab("Dashboard", buildDashboardTab());
        tabs.addTab("Browse & Match", buildBrowseTab());
        tabs.addTab("My Exchanges", buildMyExchangesTab());
        tabs.addTab("Time Wallet", buildWalletTab());
        tabs.addTab("Coordinator", buildCoordinatorTab());
        tabs.addTab("Reports & CSV", buildReportsTab());

        ws.add(tabs, BorderLayout.CENTER);
        return ws;
    }

    private JPanel buildDashboardTab() {
        JPanel p = new JPanel(new BorderLayout(12, 12));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(14, 6, 6, 6));

        JPanel grid = new JPanel(new GridLayout(2, 3, 14, 14));
        grid.setOpaque(false);
        stMembers = addStatCard(grid, "Active Members", MARIGOLD);
        stVerified = addStatCard(grid, "Verified Volunteers", TEAL);
        stOpen = addStatCard(grid, "Open Help Requests", CORAL);
        stCompleted = addStatCard(grid, "Completed Exchanges", PLUM);
        stHours = addStatCard(grid, "Total Hours Exchanged", TEAL);
        stCredits = addStatCard(grid, "Credits in Circulation", MARIGOLD);
        p.add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(PAPER);
        footer.setBorder(BorderFactory.createCompoundBorder(new LineBorder(INK, 2), new EmptyBorder(12, 16, 12, 16)));
        stOopCount = new JLabel("OOP Polymorphic CommunityMember objects instantiated this session: 0");
        stOopCount.setFont(SUB_FONT);
        stOopCount.setForeground(PLUM);
        footer.add(stOopCount, BorderLayout.WEST);
        p.add(footer, BorderLayout.SOUTH);
        return p;
    }

    private JLabel addStatCard(JPanel parent, String title, Color accent) {
        JPanel c = new JPanel(new BorderLayout());
        c.setBackground(PAPER);
        c.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(INK, 2),
                BorderFactory.createMatteBorder(8, 0, 0, 0, accent)
        ));
        JLabel t = new JLabel(title, SwingConstants.CENTER);
        t.setFont(SUB_FONT);
        t.setForeground(PLUM);
        t.setBorder(new EmptyBorder(16, 10, 4, 10));
        JLabel v = new JLabel("—", SwingConstants.CENTER);
        v.setFont(new Font("Georgia", Font.BOLD, 34));
        v.setForeground(INK);
        v.setBorder(new EmptyBorder(0, 10, 18, 10));
        c.add(t, BorderLayout.NORTH);
        c.add(v, BorderLayout.CENTER);
        parent.add(c);
        return v;
    }

    private JPanel buildBrowseTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(10, 6, 6, 6));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        top.setBackground(PAPER);
        top.setBorder(new LineBorder(INK, 2));

        filterCatBox = new JComboBox<>(new String[]{"ALL", "DIGITAL_HELP", "TUTORING", "ERRANDS", "COMPANIONSHIP"});
        filterAreaField = new JTextField(12);
        filterKwField = new JTextField(12);
        JButton searchBtn = styledButton("Filter", PLUM, Color.WHITE);
        searchBtn.addActionListener(e -> loadBrowseTable());
        JButton acceptBtn = styledButton("Accept Selected", TEAL, Color.WHITE);
        acceptBtn.addActionListener(e -> handleAcceptSelected());
        JButton newBtn = styledButton("+ Post Request", CORAL, Color.WHITE);
        newBtn.addActionListener(e -> openPostRequestDialog());

        top.add(new JLabel("Category:")); top.add(filterCatBox);
        top.add(new JLabel("Area:")); top.add(filterAreaField);
        top.add(new JLabel("Keyword:")); top.add(filterKwField);
        top.add(searchBtn);
        top.add(acceptBtn);
        top.add(newBtn);

        browseModel = new DefaultTableModel(new String[]{"ID", "Match %", "Title", "Category", "Area", "Date", "Hours", "Requester", "Reason"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        browseTable = styledTable(browseModel);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(browseTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildMyExchangesTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(10, 6, 6, 6));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.setBackground(PAPER);
        bar.setBorder(new LineBorder(INK, 2));

        JButton confirmBtn = styledButton("Confirm Completion", TEAL, Color.WHITE);
        confirmBtn.addActionListener(e -> handleConfirmSelected());
        JButton cancelBtn = styledButton("Cancel & Release Escrow", CORAL, Color.WHITE);
        cancelBtn.addActionListener(e -> handleCancelSelected());
        JButton rateBtn = styledButton("Rate Partner (1–5)", MARIGOLD, INK);
        rateBtn.addActionListener(e -> handleRateSelected());

        bar.add(confirmBtn);
        bar.add(cancelBtn);
        bar.add(rateBtn);

        mineModel = new DefaultTableModel(new String[]{"ID", "Status", "Title", "Category", "Hours", "Requester", "Volunteer", "Req OK", "Vol OK"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        mineTable = styledTable(mineModel);

        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(mineTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildWalletTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(10, 6, 6, 6));

        txModel = new DefaultTableModel(new String[]{"Tx ID", "Type", "Amount", "Balance After", "Description", "Timestamp"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        p.add(new JScrollPane(styledTable(txModel)), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildCoordinatorTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(10, 6, 6, 6));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.setBackground(PAPER);
        bar.setBorder(new LineBorder(INK, 2));

        JButton verifyBtn = styledButton("Toggle Verification", TEAL, Color.WHITE);
        verifyBtn.addActionListener(e -> handleVerifySelected());
        JButton poolBtn = styledButton("Grant +2 Pool Credits", MARIGOLD, INK);
        poolBtn.addActionListener(e -> handleGrantPoolSelected());

        bar.add(new JLabel("Coordinator Controls:"));
        bar.add(verifyBtn);
        bar.add(poolBtn);

        coordModel = new DefaultTableModel(new String[]{"ID", "Full Name", "Role", "Area", "Verified", "Avg Rating", "Summary"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        coordTable = styledTable(coordModel);

        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(coordTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildReportsTab() {
        JPanel p = new JPanel(new BorderLayout(10, 10));
        p.setBackground(CREAM);
        p.setBorder(new EmptyBorder(10, 6, 6, 6));

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.setBackground(PAPER);
        bar.setBorder(new LineBorder(INK, 2));

        JButton csvBtn = styledButton("Export Requests CSV (File I/O)", CORAL, Color.WHITE);
        csvBtn.addActionListener(e -> handleExportCsv());
        bar.add(csvBtn);

        repCatModel = new DefaultTableModel(new String[]{"Category", "Completed Sessions", "Total Hours"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };

        p.add(bar, BorderLayout.NORTH);
        p.add(new JScrollPane(styledTable(repCatModel)), BorderLayout.CENTER);
        return p;
    }

    // ---- Async Actions using SwingWorker ----

    private void handleLogin() {
        String email = loginEmailField.getText().trim();
        String pass = new String(loginPassField.getPassword());
        if (email.isEmpty() || pass.isEmpty()) {
            showError("Validation Error", "Please enter both email and password.");
            return;
        }
        setStatus("Signing in via JDBC...");
        new SwingWorker<CommunityMember, Void>() {
            @Override protected CommunityMember doInBackground() throws Exception {
                return dao.authenticate(email, pass);
            }
            @Override protected void done() {
                try {
                    currentUser = get();
                    welcomeLabel.setText("Namaste, " + currentUser.getFullName());
                    badgeLabel.setText(currentUser.getRoleBadge() + "  •  " + currentUser.getVerificationBadge() + "  •  " + currentUser.getArea());
                    tabs.setEnabledAt(4, currentUser.canVerifyMembers());
                    rootLayout.show(rootPanel, "APP");
                    refreshAllData();
                    setStatus("Signed in as " + currentUser.getMemberCardSummary());
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void refreshAllData() {
        if (currentUser == null) return;
        loadDashboardAndWallet();
        loadBrowseTable();
        loadMyExchanges();
        if (currentUser.canVerifyMembers()) loadCoordinatorTable();
        loadReports();
    }

    private void loadDashboardAndWallet() {
        new SwingWorker<Void, Void>() {
            Map<String, Object> stats;
            Wallet wallet;
            List<WalletTransaction> txs;
            @Override protected Void doInBackground() throws Exception {
                stats = dao.loadDashboardStats();
                wallet = dao.getWallet(currentUser.getId());
                txs = dao.getTransactions(currentUser.getId());
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    stMembers.setText(String.valueOf(stats.get("members")));
                    stVerified.setText(String.valueOf(stats.get("verified")));
                    stOpen.setText(String.valueOf(stats.get("openRequests")));
                    stCompleted.setText(String.valueOf(stats.get("completedRequests")));
                    stHours.setText(stats.get("totalHours") + " hrs");
                    stCredits.setText(stats.get("totalCredits") + " cr");
                    stOopCount.setText("OOP CommunityMember instances created (static counter): " + CommunityMember.getMemberObjectsCreated());

                    availCreditLabel.setText("Available: " + wallet.getAvailableCredits().toPlainString() + " cr");
                    heldCreditLabel.setText("Held: " + wallet.getHeldCredits().toPlainString() + " cr");

                    txModel.setRowCount(0);
                    for (WalletTransaction tx : txs) {
                        txModel.addRow(new Object[]{tx.getId(), tx.getTxType(), tx.getAmount(), tx.getBalanceAfter(), tx.getDescription(), tx.getFormattedCreatedAt()});
                    }
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void loadBrowseTable() {
        String cat = String.valueOf(filterCatBox.getSelectedItem());
        String area = filterAreaField.getText().trim();
        String kw = filterKwField.getText().trim();
        new SwingWorker<List<HelpRequest>, Void>() {
            @Override protected List<HelpRequest> doInBackground() throws Exception {
                return dao.searchOpenRequests(currentUser, cat, area, kw);
            }
            @Override protected void done() {
                try {
                    List<HelpRequest> list = get();
                    browseModel.setRowCount(0);
                    for (HelpRequest r : list) {
                        browseModel.addRow(new Object[]{r.getId(), r.getMatchScore() + "%", r.getTitle(), r.getCategory(),
                                r.getArea(), r.getScheduledDate(), r.getDurationHours(), r.getRequesterName(), r.getMatchReason()});
                    }
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void loadMyExchanges() {
        new SwingWorker<List<HelpRequest>, Void>() {
            @Override protected List<HelpRequest> doInBackground() throws Exception {
                return dao.getMyRequests(currentUser.getId());
            }
            @Override protected void done() {
                try {
                    List<HelpRequest> list = get();
                    mineModel.setRowCount(0);
                    for (HelpRequest r : list) {
                        mineModel.addRow(new Object[]{r.getId(), r.getStatus(), r.getTitle(), r.getCategory(),
                                r.getDurationHours(), r.getRequesterName(),
                                r.getVolunteerName() != null ? r.getVolunteerName() : "Waiting",
                                r.isRequesterConfirmed() ? "Yes" : "No",
                                r.isVolunteerConfirmed() ? "Yes" : "No"});
                    }
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void loadCoordinatorTable() {
        new SwingWorker<List<CommunityMember>, Void>() {
            @Override protected List<CommunityMember> doInBackground() throws Exception {
                return dao.findAllMembers();
            }
            @Override protected void done() {
                try {
                    List<CommunityMember> list = get();
                    coordModel.setRowCount(0);
                    for (CommunityMember m : list) {
                        coordModel.addRow(new Object[]{m.getId(), m.getFullName(), m.getRole(), m.getArea(),
                                m.isVerified() ? "Yes" : "No", String.format("%.1f", m.getAverageRating()), m.getMemberCardSummary()});
                    }
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void loadReports() {
        new SwingWorker<List<String[]>, Void>() {
            @Override protected List<String[]> doInBackground() throws Exception {
                return dao.loadHoursByCategory();
            }
            @Override protected void done() {
                try {
                    repCatModel.setRowCount(0);
                    for (String[] row : get()) repCatModel.addRow(row);
                } catch (Exception ex) {
                    showAsyncError(ex);
                }
            }
        }.execute();
    }

    private void handleAcceptSelected() {
        int row = browseTable.getSelectedRow();
        if (row < 0) { showError("Select a Request", "Please select an open request row first."); return; }
        long reqId = Long.parseLong(String.valueOf(browseModel.getValueAt(row, 0)));
        runDbAction("Request accepted!", () -> dao.acceptRequest(reqId, currentUser));
    }

    private void handleConfirmSelected() {
        int row = mineTable.getSelectedRow();
        if (row < 0) { showError("Select an Exchange", "Please select an exchange row first."); return; }
        long reqId = Long.parseLong(String.valueOf(mineModel.getValueAt(row, 0)));
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws Exception {
                return dao.confirmCompletion(reqId, currentUser.getId());
            }
            @Override protected void done() {
                try {
                    boolean settled = get();
                    JOptionPane.showMessageDialog(TimeBankSwingApp.this,
                            settled ? "Both parties confirmed! Time credits transferred." : "Your confirmation is saved. Waiting for partner.",
                            "Success", JOptionPane.INFORMATION_MESSAGE);
                    refreshAllData();
                } catch (Exception ex) { showAsyncError(ex); }
            }
        }.execute();
    }

    private void handleCancelSelected() {
        int row = mineTable.getSelectedRow();
        if (row < 0) { showError("Select an Exchange", "Please select an exchange row first."); return; }
        long reqId = Long.parseLong(String.valueOf(mineModel.getValueAt(row, 0)));
        runDbAction("Cancelled and held credits released.", () -> dao.cancelRequest(reqId, currentUser.getId()));
    }

    private void handleRateSelected() {
        int row = mineTable.getSelectedRow();
        if (row < 0) { showError("Select an Exchange", "Please select a completed exchange row first."); return; }
        long reqId = Long.parseLong(String.valueOf(mineModel.getValueAt(row, 0)));
        JComboBox<Integer> scoreBox = new JComboBox<>(new Integer[]{5, 4, 3, 2, 1});
        JTextField commentField = new JTextField(20);
        JPanel form = new JPanel(new GridLayout(2, 2, 6, 6));
        form.add(new JLabel("Rating (1–5):")); form.add(scoreBox);
        form.add(new JLabel("Comment:")); form.add(commentField);
        if (JOptionPane.showConfirmDialog(this, form, "Rate Completed Exchange", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            int score = (Integer) scoreBox.getSelectedItem();
            String comment = commentField.getText();
            runDbAction("Thank you for submitting your rating!", () -> dao.submitRating(reqId, currentUser.getId(), score, comment));
        }
    }

    private void handleVerifySelected() {
        int row = coordTable.getSelectedRow();
        if (row < 0) { showError("Select a Member", "Select a member row in the Coordinator table."); return; }
        long uid = Long.parseLong(String.valueOf(coordModel.getValueAt(row, 0)));
        boolean isVerified = "Yes".equals(String.valueOf(coordModel.getValueAt(row, 4)));
        runDbAction("Verification updated.", () -> dao.setMemberVerification(uid, !isVerified));
    }

    private void handleGrantPoolSelected() {
        int row = coordTable.getSelectedRow();
        if (row < 0) { showError("Select a Member", "Select a member row in the Coordinator table."); return; }
        long uid = Long.parseLong(String.valueOf(coordModel.getValueAt(row, 0)));
        runDbAction("Granted +2.00 Community Pool credits!", () -> dao.grantPoolCredits(uid, new BigDecimal("2.00"), "Coordinator Swing grant"));
    }

    private void handleExportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("timebank-seva-requests.csv"));
        if (fc.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File target = fc.getSelectedFile();
            runDbAction("CSV exported to: " + target.getAbsolutePath(), () -> dao.exportRequestsCsv(target.toPath()));
        }
    }

    private void openPostRequestDialog() {
        JTextField titleF = new JTextField(22);
        JComboBox<RequestCategory> catBox = new JComboBox<>(RequestCategory.values());
        JTextField areaF = new JTextField(currentUser.getArea(), 15);
        JTextField dateF = new JTextField(LocalDate.now().plusDays(1).toString(), 12);
        JTextField durF = new JTextField("1.0", 6);
        JTextArea descF = new JTextArea(3, 22);

        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.add(new JLabel("Title:")); form.add(titleF);
        form.add(new JLabel("Category:")); form.add(catBox);
        form.add(new JLabel("Area:")); form.add(areaF);
        form.add(new JLabel("Date (YYYY-MM-DD):")); form.add(dateF);
        form.add(new JLabel("Duration (hrs, 0.5–4.0):")); form.add(durF);
        form.add(new JLabel("Description:")); form.add(new JScrollPane(descF));

        if (JOptionPane.showConfirmDialog(this, form, "Post Help Request & Hold Credits", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            try {
                String title = titleF.getText().trim();
                String desc = descF.getText().trim();
                RequestCategory cat = (RequestCategory) catBox.getSelectedItem();
                String area = areaF.getText().trim();
                LocalDate date = LocalDate.parse(dateF.getText().trim());
                BigDecimal dur = new BigDecimal(durF.getText().trim());
                if (title.isEmpty() || desc.isEmpty() || area.isEmpty()) {
                    throw new IllegalArgumentException("All fields are required.");
                }
                runDbAction("Request posted and credits held in escrow!", () -> dao.createRequest(currentUser.getId(), title, desc, cat, area, date, dur));
            } catch (Exception ex) {
                showError("Invalid Input", ex.getMessage());
            }
        }
    }

    private void openRegisterDialog() {
        JTextField nameF = new JTextField(20);
        JTextField emailF = new JTextField(20);
        JPasswordField passF = new JPasswordField(20);
        JComboBox<Role> roleBox = new JComboBox<>(new Role[]{Role.STUDENT, Role.SENIOR});
        JTextField areaF = new JTextField("Indiranagar", 20);

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Full Name:")); form.add(nameF);
        form.add(new JLabel("Email:")); form.add(emailF);
        form.add(new JLabel("Password (min 6):")); form.add(passF);
        form.add(new JLabel("Role:")); form.add(roleBox);
        form.add(new JLabel("Area:")); form.add(areaF);

        if (JOptionPane.showConfirmDialog(this, form, "Join TimeBank Seva (+2 Welcome Credits)", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
            String name = nameF.getText().trim();
            String email = emailF.getText().trim();
            String pass = new String(passF.getPassword());
            Role role = (Role) roleBox.getSelectedItem();
            String area = areaF.getText().trim();
            if (name.isEmpty() || !email.contains("@") || pass.length() < 6) {
                showError("Validation Error", "Enter a valid name, email, and 6+ character password.");
                return;
            }
            new SwingWorker<CommunityMember, Void>() {
                @Override protected CommunityMember doInBackground() throws Exception {
                    return dao.registerMember(name, email, pass, role, area, "");
                }
                @Override protected void done() {
                    try {
                        currentUser = get();
                        loginEmailField.setText(email);
                        JOptionPane.showMessageDialog(TimeBankSwingApp.this,
                                "Account created! You received 2.00 welcome time credits.", "Welcome", JOptionPane.INFORMATION_MESSAGE);
                        handleLogin();
                    } catch (Exception ex) { showAsyncError(ex); }
                }
            }.execute();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable { void run() throws Exception; }

    private void runDbAction(String successMsg, ThrowingRunnable action) {
        setStatus("Processing...");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                action.run();
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(TimeBankSwingApp.this, successMsg, "Success", JOptionPane.INFORMATION_MESSAGE);
                    setStatus(successMsg);
                    refreshAllData();
                } catch (Exception ex) { showAsyncError(ex); }
            }
        }.execute();
    }

    private void showAsyncError(Exception ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        if (cause instanceof TimeBankException) {
            showError("Business Rule", cause.getMessage());
        } else if (cause instanceof SQLException) {
            showError("MySQL Database Error", "Database operation failed: " + cause.getMessage());
        } else {
            showError("Error", cause.getMessage());
        }
    }

    private void showError(String title, String message) {
        setStatus("Error: " + message);
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private void setStatus(String text) {
        statusLabel.setText(" " + text);
    }

    private void openWebApp() {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(new URI("http://localhost:8080"));
            }
        } catch (Exception ex) {
            showError("Browser Error", "Open http://localhost:8080 manually.");
        }
    }

    private JButton styledButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(BTN_FONT);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(INK, 2),
                new EmptyBorder(6, 14, 6, 14)
        ));
        return b;
    }

    private JTable styledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(30);
        t.setFont(BODY_FONT);
        t.setSelectionBackground(MARIGOLD);
        t.setSelectionForeground(INK);
        JTableHeader h = t.getTableHeader();
        h.setBackground(PLUM);
        h.setForeground(Color.WHITE);
        h.setFont(SUB_FONT);
        return t;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            String url = System.getenv().getOrDefault("DB_URL", AppConstants.DEFAULT_DB_URL);
            String user = System.getenv().getOrDefault("DB_USERNAME", AppConstants.DEFAULT_DB_USER);
            String pass = System.getenv().getOrDefault("DB_PASSWORD", "");

            if (pass.isEmpty()) {
                JPasswordField pf = new JPasswordField(18);
                JPanel p = new JPanel(new GridLayout(2, 1, 4, 4));
                p.add(new JLabel("Enter MySQL password for '" + user + "' (timebank_db):"));
                p.add(pf);
                int ok = JOptionPane.showConfirmDialog(null, p, "TimeBank Seva — MySQL JDBC Login", JOptionPane.OK_CANCEL_OPTION);
                if (ok != JOptionPane.OK_OPTION) return;
                pass = new String(pf.getPassword());
            }

            TimeBankJdbcDao dao = new TimeBankJdbcDao(url, user, pass);
            try {
                dao.testConnection();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(null,
                        "Could not connect to MySQL 8 (timebank_db).\n" + ex.getMessage(),
                        "Database Connection Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            new TimeBankSwingApp(dao).setVisible(true);
        });
    }
}
