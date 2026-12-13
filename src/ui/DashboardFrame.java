package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

import model.*;
import service.LibrarySystem;
import undo.Undoable;
import util.LibraryClock;

/**
 * The main dashboard. Adapts its views and buttons depending on the logged-in role
 * (Borrower, Checkout Clerk, Librarian, Administrator) and features a live visual
 * inspector for the Data Structures (Doubly Linked List, Queue, Stack).
 */
public class DashboardFrame extends JFrame {

    // ---- Color Palette (matches MainFrame) ----
    private static final Color PRIMARY      = new Color(0x1B, 0x4D, 0x7A);
    private static final Color PRIMARY_LIGHT = new Color(0x2E, 0x6B, 0xA8);
    private static final Color ACCENT       = new Color(0xE8, 0x6C, 0x00);
    private static final Color ACCENT_HOVER = new Color(0xCC, 0x5A, 0x00);
    private static final Color BG_APP       = new Color(0xF0, 0xF2, 0xF5);
    private static final Color BG_CARD      = Color.WHITE;
    private static final Color BORDER       = new Color(0xD0, 0xD5, 0xDD);
    private static final Color TEXT_PRIMARY = new Color(0x1A, 0x1D, 0x21);
    private static final Color TEXT_SECOND  = new Color(0x5A, 0x5F, 0x6A);
    private static final Color TEXT_MUTED   = new Color(0x8A, 0x8F, 0x9A);
    private static final Color SUCCESS      = new Color(0x1E, 0x7E, 0x34);
    private static final Color SUCCESS_HOVER = new Color(0x1A, 0x68, 0x2A);
    private static final Color WARNING      = new Color(0xB8, 0x72, 0x00);
    private static final Color ERROR        = new Color(0xC6, 0x28, 0x28);
    private static final Color ERROR_HOVER  = new Color(0xA8, 0x20, 0x20);
    private static final Color FOCUS_RING   = new Color(0x6E, 0xA8, 0xE8);

    // Role accent colors for badge/tag styling
    private static final Color COL_ADMIN     = new Color(0x6F, 0x42, 0xC1);
    private static final Color COL_LIBRARIAN = new Color(0x0D, 0x6E, 0xF0);
    private static final Color COL_CLERK     = new Color(0x19, 0x87, 0x54);
    private static final Color COL_BORROWER  = new Color(0xE8, 0x6C, 0x00);

    private final LibrarySystem system;
    private final Member currentUser;

    private final JLabel statusLabel = new JLabel("System Ready.");
    private final JLabel clockLabel = new JLabel();

    // Data structure viewer tabs / panels
    private final DefaultListModel<String> catalogModel = new DefaultListModel<>();
    private final DefaultListModel<String> returnsBinModel = new DefaultListModel<>();
    private final DefaultListModel<String> undoStackModel = new DefaultListModel<>();
    private final DefaultListModel<String> activityLogModel = new DefaultListModel<>();

    public DashboardFrame(LibrarySystem system, Member currentUser) {
        this.system = system;
        this.currentUser = currentUser;

        setTitle("Library Management System — " + currentUser.getName() + " (" + currentUser.getRole().label() + ")");
        setSize(1380, 900);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));

        // Top banner
        add(createTopBanner(), BorderLayout.NORTH);

        // Center split: Left = System workspace, Right = Live Data Structures Inspector
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, createWorkspacePanel(), createInspectorPanel());
        splitPane.setDividerLocation(880);
        splitPane.setBorder(null);
        splitPane.setContinuousLayout(true);
        add(splitPane, BorderLayout.CENTER);

        // Bottom status bar
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBackground(BG_CARD);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                new EmptyBorder(8, 16, 8, 16)
        ));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(TEXT_SECOND);
        clockLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        clockLabel.setForeground(TEXT_MUTED);
        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(clockLabel, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        refreshAll();
    }

    // =========================== TOP BANNER ===========================

    private JPanel createTopBanner() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(PRIMARY);
        panel.setBorder(new EmptyBorder(14, 24, 14, 24));

        JLabel title = new JLabel("Library Management System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        panel.add(title, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);

        JLabel userLbl = new JLabel("Signed in as: " + currentUser.getName() + "  •  " + roleBadge(currentUser.getRole()));
        userLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        userLbl.setForeground(new Color(0xD0, 0xDB, 0xEE));
        right.add(userLbl);

        JButton advanceClockBtn = createButton("Advance Clock (+7 Days)", ACCENT, ACCENT_HOVER);
        advanceClockBtn.addActionListener(e -> {
            LibraryClock.advanceDays(7);
            refreshAll();
            statusLabel.setText("Clock advanced by 7 days. Today is " + LibraryClock.todayText() + ".");
        });
        right.add(advanceClockBtn);

        JButton signoutBtn = createButton("Sign Out", new Color(0xFF, 0xFF, 0xFF, 0x20), new Color(0xFF, 0xFF, 0xFF, 0x35));
        signoutBtn.setForeground(Color.WHITE);
        signoutBtn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xFF, 0xFF, 0xFF, 0x40), 1),
                BorderFactory.createEmptyBorder(8, 16, 8, 16)
        ));
        signoutBtn.addActionListener(e -> {
            dispose();
            new MainFrame().setVisible(true);
        });
        right.add(signoutBtn);

        panel.add(right, BorderLayout.EAST);
        return panel;
    }

    private JLabel roleBadge(Role role) {
        String text = role.label();
        Color bg = roleColor(role);
        JLabel badge = new JLabel("  " + text + "  ");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(Color.WHITE);
        badge.setBackground(bg);
        badge.setOpaque(true);
        badge.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        return badge;
    }

    private Color roleColor(Role role) {
        switch (role) {
            case ADMINISTRATOR: return COL_ADMIN;
            case LIBRARIAN:     return COL_LIBRARIAN;
            case CHECKOUT_CLERK: return COL_CLERK;
            default:            return COL_BORROWER;
        }
    }

    // =========================== WORKSPACE TABS ===========================

    private JTabbedPane createWorkspacePanel() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        tabs.setBackground(BG_APP);
        tabs.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        // 1. Catalogue & Search (Available to ALL)
        tabs.addTab("  Catalogue & Search  ", createCatalogPanel());

        // 2. My Account & Holds (Available to ALL)
        tabs.addTab("  My Account & Holds  ", createMyAccountPanel());

        // 3. Circulation Desk (Checkout Clerk, Librarian, Admin)
        if (currentUser.getRole().atLeast(Role.CHECKOUT_CLERK)) {
            tabs.addTab("  Circulation Desk  ", createCirculationPanel());
        }

        // 4. Collection Management (Librarian, Admin)
        if (currentUser.getRole().atLeast(Role.LIBRARIAN)) {
            tabs.addTab("  Collection Management  ", createCollectionPanel());
        }

        // 5. Administration & Reports (Administrator only)
        if (currentUser.getRole() == Role.ADMINISTRATOR) {
            tabs.addTab("  Administration  ", createAdminPanel());
        }

        return tabs;
    }

    // =========================== TAB 1: CATALOGUE & SEARCH ===========================

    private JPanel createCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        JPanel searchBar = createCardPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        JComboBox<String> fieldBox = createComboBox(new String[]{"All fields", "Title", "Author", "Subject", "Item ID"});
        JTextField searchField = createTextField();
        searchField.setColumns(24);
        JButton searchBtn = createButton("Search", PRIMARY, PRIMARY_LIGHT);
        JButton resetBtn = createButton("Show All", new Color(0xE8, 0xEA, 0xED), new Color(0xD0, 0xD5, 0xDD), TEXT_PRIMARY);
        JButton sortTitleBtn = createButton("Sort by Title", new Color(0xE8, 0xF0, 0xFE), new Color(0xD0, 0xE0, 0xF8), PRIMARY);
        JButton sortAuthorBtn = createButton("Sort by Author", new Color(0xE8, 0xF0, 0xFE), new Color(0xD0, 0xE0, 0xF8), PRIMARY);

        searchBar.add(createLabel("Search by:"));
        searchBar.add(fieldBox);
        searchBar.add(searchField);
        searchBar.add(searchBtn);
        searchBar.add(resetBtn);
        searchBar.add(createVSeparator());
        searchBar.add(sortTitleBtn);
        searchBar.add(sortAuthorBtn);

        panel.add(searchBar, BorderLayout.NORTH);

        // Table of books
        String[] cols = {"Item ID", "Title", "Author", "Subject", "Year", "Total", "Available", "Status", "Hold Queue"};
        javax.swing.table.DefaultTableModel tableModel = new javax.swing.table.DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int row, int col) { return false; }
        };
        JTable table = createTable(tableModel);

        Runnable loadBooks = () -> {
            tableModel.setRowCount(0);
            String field = ((String) fieldBox.getSelectedItem()).toLowerCase();
            if (field.equals("all fields")) field = "any";
            List<Book> books = system.search(field, searchField.getText().trim());
            for (Book b : books) {
                tableModel.addRow(new Object[]{
                        b.getItemId(), b.getTitle(), b.getAuthor(), b.getSubject(),
                        Integer.valueOf(b.getYear()), Integer.valueOf(b.getTotalCopies()),
                        Integer.valueOf(b.getAvailableCopies()), b.statusText(),
                        b.waitingCount() > 0 ? b.waitingCount() + " waiting" : "None"
                });
            }
        };

        searchBtn.addActionListener(e -> loadBooks.run());
        resetBtn.addActionListener(e -> { searchField.setText(""); loadBooks.run(); });
        sortTitleBtn.addActionListener(e -> { system.sortCatalog("title"); loadBooks.run(); statusLabel.setText("Catalogue sorted by title in-place."); });
        sortAuthorBtn.addActionListener(e -> { system.sortCatalog("author"); loadBooks.run(); statusLabel.setText("Catalogue sorted by author in-place."); });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(8, 8, 8, 8)
        ));
        scroll.getViewport().setBackground(BG_CARD);
        panel.add(scroll, BorderLayout.CENTER);

        // Bottom action: Place Hold
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        bottom.setBackground(BG_CARD);
        bottom.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        JButton holdBtn = createButton("Place Hold on Selected Book", ACCENT, ACCENT_HOVER);
        holdBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Please select a book from the table.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String itemId = (String) tableModel.getValueAt(row, 0);
            try {
                int pos = system.placeHold(itemId, currentUser.getMemberId());
                refreshAll();
                loadBooks.run();
                JOptionPane.showMessageDialog(this, "Hold placed successfully! You are position " + pos + " in the queue.", "Hold Confirmed", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot Place Hold", JOptionPane.WARNING_MESSAGE);
            }
        });
        bottom.add(holdBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        loadBooks.run();
        return panel;
    }

    // =========================== TAB 2: MY ACCOUNT & HOLDS ===========================

    private JPanel createMyAccountPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));

        JPanel topInfo = new JPanel(new GridLayout(2, 1, 8, 8));
        topInfo.setBackground(BG_APP);
        JLabel nameLbl = new JLabel("Account: " + currentUser.getName() + " (" + currentUser.getMemberId() + ")");
        nameLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        nameLbl.setForeground(TEXT_PRIMARY);
        JLabel fineLbl = new JLabel();
        fineLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fineLbl.setForeground(TEXT_SECOND);
        topInfo.add(nameLbl);
        topInfo.add(fineLbl);
        panel.add(topInfo, BorderLayout.NORTH);

        JPanel center = new JPanel(new GridLayout(2, 1, 12, 12));
        center.setBackground(BG_APP);

        // Active Loans table
        JPanel loansPanel = createCardPanel(new BorderLayout());
        loansPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Books Currently Borrowed",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        String[] loanCols = {"Loan ID", "Item ID", "Title", "Checkout Date", "Due Date", "Status"};
        javax.swing.table.DefaultTableModel loanModel = new javax.swing.table.DefaultTableModel(loanCols, 0);
        JTable loanTable = createTable(loanModel);
        loansPanel.add(new JScrollPane(loanTable), BorderLayout.CENTER);

        // Holds table
        JPanel holdsPanel = createCardPanel(new BorderLayout());
        holdsPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "My Active Holds",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        String[] holdCols = {"Item ID", "Title", "Placed On", "Queue Position", "Status"};
        javax.swing.table.DefaultTableModel holdModel = new javax.swing.table.DefaultTableModel(holdCols, 0);
        JTable holdTable = createTable(holdModel);
        JButton cancelHoldBtn = createButton("Cancel Selected Hold", ERROR, ERROR_HOVER);
        holdsPanel.add(new JScrollPane(holdTable), BorderLayout.CENTER);
        holdsPanel.add(cancelHoldBtn, BorderLayout.SOUTH);

        cancelHoldBtn.addActionListener(e -> {
            int row = holdTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Select a hold to cancel.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String itemId = (String) holdModel.getValueAt(row, 0);
            try {
                system.cancelHold(itemId, currentUser.getMemberId());
                refreshAll();
                JOptionPane.showMessageDialog(this, "Hold cancelled.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        center.add(loansPanel);
        center.add(holdsPanel);
        panel.add(center, BorderLayout.CENTER);

        // Refresh method for this tab
        Runnable reloadAccount = () -> {
            Member m = system.findMember(currentUser.getMemberId());
            fineLbl.setText("Outstanding Fines: $" + String.format("%.2f", m.getOutstandingFines())
                    + "  |  Role: " + m.getRole().label() + "  |  Phone: " + m.getPhone() + "  |  Email: " + m.getEmail());

            loanModel.setRowCount(0);
            for (Loan l : system.activeLoansFor(currentUser.getMemberId())) {
                loanModel.addRow(new Object[]{l.getLoanId(), l.getItemId(), l.getBookTitle(), l.getCheckoutDate(), l.getDueDate(), l.statusText()});
            }

            holdModel.setRowCount(0);
            for (Object[] row : system.holdsFor(currentUser.getMemberId())) {
                holdModel.addRow(row);
            }
        };

        panel.addComponentListener(new java.awt.event.ComponentAdapter() {
            public void componentShown(java.awt.event.ComponentEvent e) { reloadAccount.run(); }
        });

        return panel;
    }

    // =========================== TAB 3: CIRCULATION DESK ===========================

    private JPanel createCirculationPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 3, 12, 12));
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Column 1: Check out item
        JPanel coPanel = createCardPanel(new BorderLayout(5, 5));
        coPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Check Out Item",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel coForm = new JPanel(new GridLayout(4, 1, 8, 8));
        coForm.setBackground(BG_CARD);
        JTextField coItem = createTextField();
        JTextField coMember = createTextField();
        coForm.add(createLabel("Item ID (e.g. BK-101):"));
        coForm.add(coItem);
        coForm.add(createLabel("Borrower Card Number (e.g. BRW-1001):"));
        coForm.add(coMember);
        JButton coBtn = createButton("Check Out Item", PRIMARY, PRIMARY_LIGHT);
        coBtn.addActionListener(e -> {
            try {
                system.checkout(coItem.getText().trim(), coMember.getText().trim());
                refreshAll();
                JOptionPane.showMessageDialog(this, "Item checked out successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                coItem.setText(""); coMember.setText("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Checkout Error", JOptionPane.WARNING_MESSAGE);
            }
        });
        coPanel.add(coForm, BorderLayout.CENTER);
        coPanel.add(coBtn, BorderLayout.SOUTH);

        // Column 2: Returns Bin & Check-in
        JPanel retPanel = createCardPanel(new BorderLayout(5, 5));
        retPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Returns Bin & Check-in",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel retForm = new JPanel(new GridLayout(3, 1, 8, 8));
        retForm.setBackground(BG_CARD);
        JTextField retItem = createTextField();
        retForm.add(createLabel("Drop item into returns bin (Item ID):"));
        retForm.add(retItem);
        JButton dropBinBtn = createButton("Drop in Returns Bin", ACCENT, ACCENT_HOVER);
        retForm.add(dropBinBtn);

        dropBinBtn.addActionListener(e -> {
            try {
                system.sendToReturnsBin(retItem.getText().trim());
                refreshAll();
                retItem.setText("");
                JOptionPane.showMessageDialog(this, "Item dropped into returns bin.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel retBottom = new JPanel(new GridLayout(2, 1, 8, 8));
        retBottom.setBackground(BG_CARD);
        JButton processReturnBtn = createButton("Process Next Return", SUCCESS, SUCCESS_HOVER);
        processReturnBtn.addActionListener(e -> {
            try {
                String res = system.processNextReturn();
                refreshAll();
                JOptionPane.showMessageDialog(this, res, "Return Processed", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
            }
        });
        retBottom.add(processReturnBtn);

        retPanel.add(retForm, BorderLayout.NORTH);
        retPanel.add(createListPanel(returnsBinModel), BorderLayout.CENTER);
        retPanel.add(retBottom, BorderLayout.SOUTH);

        // Column 3: Renew & Fine Payment
        JPanel renPanel = createCardPanel(new BorderLayout(5, 5));
        renPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Renew & Pay Fines",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel renForm = new JPanel(new GridLayout(6, 1, 6, 6));
        renForm.setBackground(BG_CARD);
        JTextField renItem = createTextField();
        JTextField renMember = createTextField();
        JTextField fineMember = createTextField();
        JTextField fineAmount = createTextField();

        renForm.add(createLabel("Renew Item ID:"));
        renForm.add(renItem);
        renForm.add(createLabel("Borrower Card Number:"));
        renForm.add(renMember);
        JButton renewBtn = createButton("Renew Item", new Color(0xE8, 0xF0, 0xFE), new Color(0xD0, 0xE0, 0xF8), PRIMARY);

        JPanel renBottom = new JPanel(new GridLayout(5, 1, 6, 6));
        renBottom.setBackground(BG_CARD);
        renBottom.add(renewBtn);
        renBottom.add(createLabel("Pay Fine Card Number:"));
        renBottom.add(fineMember);
        renBottom.add(createLabel("Amount ($):"));
        renBottom.add(fineAmount);
        JButton payFineBtn = createButton("Record Fine Payment", ACCENT, ACCENT_HOVER);
        renBottom.add(payFineBtn);

        renewBtn.addActionListener(e -> {
            try {
                String msg = system.renew(renItem.getText().trim(), renMember.getText().trim());
                refreshAll();
                JOptionPane.showMessageDialog(this, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Renewal Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        payFineBtn.addActionListener(e -> {
            try {
                system.payFine(fineMember.getText().trim(), Double.parseDouble(fineAmount.getText().trim()));
                refreshAll();
                JOptionPane.showMessageDialog(this, "Fine payment recorded.", "Success", JOptionPane.INFORMATION_MESSAGE);
                fineMember.setText(""); fineAmount.setText("");
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Payment Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        renPanel.add(renForm, BorderLayout.NORTH);
        renPanel.add(renBottom, BorderLayout.CENTER);

        panel.add(coPanel);
        panel.add(retPanel);
        panel.add(renPanel);
        return panel;
    }

    // =========================== TAB 4: COLLECTION MANAGEMENT ===========================

    private JPanel createCollectionPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 12, 12));
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Add new item form
        JPanel addPanel = createCardPanel(new BorderLayout(5, 5));
        addPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Add New Item to Collection",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel form = new JPanel(new GridLayout(6, 2, 8, 8));
        form.setBackground(BG_CARD);
        JTextField idField = createTextField();
        idField.setText(system.nextItemId());
        JTextField titleField = createTextField();
        JTextField authorField = createTextField();
        JTextField subjectField = createTextField();
        JTextField yearField = createTextField(String.valueOf(LocalDate.now().getYear()));
        JTextField copiesField = createTextField("1");

        form.add(createLabel("Item ID:")); form.add(idField);
        form.add(createLabel("Title:")); form.add(titleField);
        form.add(createLabel("Author:")); form.add(authorField);
        form.add(createLabel("Subject:")); form.add(subjectField);
        form.add(createLabel("Year:")); form.add(yearField);
        form.add(createLabel("Total Copies:")); form.add(copiesField);

        JButton addBtn = createButton("Add Item to Catalogue", PRIMARY, PRIMARY_LIGHT);
        addBtn.addActionListener(e -> {
            try {
                system.addBook(idField.getText().trim(), titleField.getText().trim(),
                        authorField.getText().trim(), subjectField.getText().trim(),
                        Integer.parseInt(yearField.getText().trim()),
                        Integer.parseInt(copiesField.getText().trim()));
                refreshAll();
                idField.setText(system.nextItemId());
                titleField.setText(""); authorField.setText(""); subjectField.setText("");
                JOptionPane.showMessageDialog(this, "Book added to catalogue successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        addPanel.add(form, BorderLayout.CENTER);
        addPanel.add(addBtn, BorderLayout.SOUTH);

        // Delete / Edit panel
        JPanel editPanel = createCardPanel(new BorderLayout(5, 5));
        editPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Delete Item from Catalogue",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel editForm = new JPanel(new GridLayout(3, 1, 8, 8));
        editForm.setBackground(BG_CARD);
        JTextField delIdField = createTextField();
        editForm.add(createLabel("Enter Item ID to Delete:"));
        editForm.add(delIdField);
        JButton delBtn = createButton("Delete Item from Catalogue", ERROR, ERROR_HOVER);
        editForm.add(delBtn);

        delBtn.addActionListener(e -> {
            try {
                system.deleteBook(delIdField.getText().trim());
                refreshAll();
                delIdField.setText("");
                JOptionPane.showMessageDialog(this, "Item deleted from catalogue.", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        editPanel.add(editForm, BorderLayout.CENTER);
        panel.add(addPanel);
        panel.add(editPanel);
        return panel;
    }

    // =========================== TAB 5: ADMINISTRATION ===========================

    private JPanel createAdminPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 12, 12));
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(12, 12, 12, 12));

        // Add staff form
        JPanel staffPanel = createCardPanel(new BorderLayout(5, 5));
        staffPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Add Clerk / Librarian",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        JPanel form = new JPanel(new GridLayout(7, 2, 8, 8));
        form.setBackground(BG_CARD);
        JComboBox<Role> roleBox = createComboBox(new Role[]{Role.CHECKOUT_CLERK, Role.LIBRARIAN});
        JTextField nameF = createTextField();
        JTextField passF = createTextField("pass123");
        JTextField addrF = createTextField();
        JTextField phoneF = createTextField();
        JTextField emailF = createTextField();

        form.add(createLabel("Role:")); form.add(roleBox);
        form.add(createLabel("Name:")); form.add(nameF);
        form.add(createLabel("Password:")); form.add(passF);
        form.add(createLabel("Address:")); form.add(addrF);
        form.add(createLabel("Phone:")); form.add(phoneF);
        form.add(createLabel("Email:")); form.add(emailF);

        JButton addStaffBtn = createButton("Register New Staff Member", PRIMARY, PRIMARY_LIGHT);
        addStaffBtn.addActionListener(e -> {
            try {
                Role r = (Role) roleBox.getSelectedItem();
                if (r == Role.CHECKOUT_CLERK) {
                    system.addClerk(null, nameF.getText(), passF.getText(), addrF.getText(), phoneF.getText(), emailF.getText());
                } else {
                    system.addLibrarian(null, nameF.getText(), passF.getText(), addrF.getText(), phoneF.getText(), emailF.getText());
                }
                refreshAll();
                nameF.setText(""); addrF.setText(""); phoneF.setText(""); emailF.setText("");
                JOptionPane.showMessageDialog(this, "Staff member registered!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.WARNING_MESSAGE);
            }
        });

        staffPanel.add(form, BorderLayout.CENTER);
        staffPanel.add(addStaffBtn, BorderLayout.SOUTH);

        // Issued history reports
        JPanel repPanel = createCardPanel(new BorderLayout(5, 5));
        repPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                "Issued Books History Report",
                javax.swing.border.TitledBorder.LEFT,
                javax.swing.border.TitledBorder.TOP,
                new Font("Segoe UI", Font.BOLD, 12),
                TEXT_SECOND
        ));
        String[] cols = {"Loan ID", "Item", "Borrower", "Checkout", "Due", "Status"};
        javax.swing.table.DefaultTableModel repModel = new javax.swing.table.DefaultTableModel(cols, 0);
        JTable repTable = createTable(repModel);
        JButton refreshRep = createButton("Refresh Report", new Color(0xE8, 0xEA, 0xED), new Color(0xD0, 0xD5, 0xDD), TEXT_PRIMARY);
        refreshRep.addActionListener(e -> {
            repModel.setRowCount(0);
            for (Loan l : system.issuedHistory()) {
                repModel.addRow(new Object[]{l.getLoanId(), l.getBookTitle(), l.getMemberName(), l.getCheckoutDate(), l.getDueDate(), l.statusText()});
            }
        });
        refreshRep.doClick();

        repPanel.add(new JScrollPane(repTable), BorderLayout.CENTER);
        repPanel.add(refreshRep, BorderLayout.SOUTH);

        panel.add(staffPanel);
        panel.add(repPanel);
        return panel;
    }

    // =========================== RIGHT PANEL: LIVE DATA STRUCTURES INSPECTOR ===========================

    private JPanel createInspectorPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 0));
        panel.setBackground(BG_APP);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER),
                new EmptyBorder(8, 8, 8, 8)
        ));
        panel.setPreferredSize(new Dimension(480, 0));

        JTabbedPane inspectorTabs = new JTabbedPane();
        inspectorTabs.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        inspectorTabs.setBackground(BG_APP);

        // 1. Doubly Linked List Inspector (Catalogue)
        JPanel listPanel = createCardPanel(new BorderLayout(5, 5));
        JList<String> catalogListUI = new JList<>(catalogModel);
        catalogListUI.setFont(new Font("Monospaced", Font.PLAIN, 11));
        catalogListUI.setBackground(BG_CARD);
        catalogListUI.setSelectionBackground(new Color(0xE8, 0xF0, 0xFE));
        catalogListUI.setSelectionForeground(PRIMARY);
        listPanel.add(catalogListUI, BorderLayout.CENTER);

        // 2. Queue Inspector (Returns Bin)
        JPanel queuePanel = createCardPanel(new BorderLayout(5, 5));
        JList<String> binListUI = new JList<>(returnsBinModel);
        binListUI.setFont(new Font("Monospaced", Font.PLAIN, 11));
        binListUI.setBackground(BG_CARD);
        binListUI.setSelectionBackground(new Color(0xFF, 0xF3, 0xE0));
        binListUI.setSelectionForeground(ACCENT);
        queuePanel.add(binListUI, BorderLayout.CENTER);

        // 3. Stack Inspector (Undo)
        JPanel stackPanel = createCardPanel(new BorderLayout(5, 5));
        JList<String> undoListUI = new JList<>(undoStackModel);
        undoListUI.setFont(new Font("Monospaced", Font.PLAIN, 11));
        undoListUI.setBackground(BG_CARD);
        undoListUI.setSelectionBackground(new Color(0xFF, 0xEB, 0xEE));
        undoListUI.setSelectionForeground(ERROR);

        JPanel undoTop = new JPanel(new BorderLayout(0, 8));
        undoTop.setBackground(BG_CARD);
        JButton undoBtn = createButton("Undo Last Action", ERROR, ERROR_HOVER);
        undoBtn.addActionListener(e -> {
            try {
                String undone = system.undoLast();
                refreshAll();
                JOptionPane.showMessageDialog(this, "Successfully undid: " + undone, "Undo Executed", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Undo Error", JOptionPane.WARNING_MESSAGE);
            }
        });
        stackPanel.add(undoTop, BorderLayout.NORTH);
        stackPanel.add(new JScrollPane(undoListUI), BorderLayout.CENTER);

        // 4. Activity Log (Stack)
        JPanel logPanel = createCardPanel(new BorderLayout(5, 5));
        JList<String> logListUI = new JList<>(activityLogModel);
        logListUI.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logListUI.setBackground(BG_CARD);
        logListUI.setSelectionBackground(new Color(0xE8, 0xF5, 0xE9));
        logListUI.setSelectionForeground(SUCCESS);
        logPanel.add(logListUI, BorderLayout.CENTER);

        inspectorTabs.addTab("Catalogue", listPanel);
        inspectorTabs.addTab("Returns Bin", queuePanel);
        inspectorTabs.addTab("Undo", stackPanel);
        inspectorTabs.addTab("Activity Log", logPanel);

        panel.add(inspectorTabs, BorderLayout.CENTER);
        return panel;
    }

    // =========================== REFRESH ALL VIEWS ===========================

    private void refreshAll() {
        clockLabel.setText("Library Date: " + LibraryClock.todayText() + " ");

        // 1. Catalogue
        catalogModel.clear();
        for (Book b : system.catalogList().toList()) {
            catalogModel.addElement(b.getItemId() + "  —  " + b.getTitle() + "  (" + b.statusText() + ")");
        }

        // 2. Returns bin queue model
        returnsBinModel.clear();
        int qPos = 1;
        for (Loan l : system.returnsBinQueue().toList()) {
            returnsBinModel.addElement((qPos == 1 ? "[Next]     " : "          ") + (qPos++) + ". " + l.getLoanId() + " — " + l.getBookTitle() + " (" + l.getMemberName() + ")");
        }
        if (returnsBinModel.isEmpty()) {
            returnsBinModel.addElement("< Returns bin is empty >");
        }

        // 3. Undo stack model
        undoStackModel.clear();
        int sPos = 1;
        for (Undoable u : system.undoStackView()) {
            undoStackModel.addElement((sPos == 1 ? "[MOST RECENT] " : "            ") + u.describe());
            sPos++;
        }
        if (undoStackModel.isEmpty()) {
            undoStackModel.addElement("< No actions to undo >");
        }

        // 4. Activity log
        activityLogModel.clear();
        for (String logMsg : system.recentActivity()) {
            activityLogModel.addElement(logMsg);
        }
    }

    // =========================== UI HELPERS ===========================

    private JPanel createCardPanel(LayoutManager layout) {
        JPanel p = new JPanel(layout);
        p.setBackground(BG_CARD);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(12, 12, 12, 12)
        ));
        return p;
    }

    private JLabel createLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        lbl.setForeground(TEXT_SECOND);
        return lbl;
    }

    private JTextField createTextField() {
        return createTextField("");
    }

    private JTextField createTextField(String text) {
        JTextField f = new JTextField(text);
        f.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        f.setForeground(TEXT_PRIMARY);
        f.setBackground(Color.WHITE);
        f.setCaretColor(PRIMARY);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(PRIMARY, 2),
                        BorderFactory.createEmptyBorder(7, 9, 7, 9)
                ));
            }
            @Override public void focusLost(java.awt.event.FocusEvent e) {
                f.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER, 1),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10)
                ));
            }
        });
        return f;
    }

    private JComboBox<String> createComboBox(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_PRIMARY);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        box.setFocusable(false);
        return box;
    }

    private <T> JComboBox<T> createComboBox(T[] items) {
        JComboBox<T> box = new JComboBox<>(items);
        box.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        box.setBackground(Color.WHITE);
        box.setForeground(TEXT_PRIMARY);
        box.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)
        ));
        box.setFocusable(false);
        return box;
    }

    private JButton createButton(String text, Color base, Color hover) {
        return createButton(text, base, hover, Color.WHITE);
    }

    private JButton createButton(String text, Color base, Color hover, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(base);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { btn.setBackground(hover); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { btn.setBackground(base); }
            @Override public void mousePressed(java.awt.event.MouseEvent e) { btn.setBackground(base.darker()); }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) { btn.setBackground(hover); }
        });
        return btn;
    }

    private JSeparator createVSeparator() {
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 28));
        sep.setForeground(BORDER);
        return sep;
    }

    private JTable createTable(javax.swing.table.DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setShowGrid(false);
        table.setSelectionBackground(new Color(0xE8, 0xF0, 0xFE));
        table.setSelectionForeground(PRIMARY);
        table.setBackground(BG_CARD);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(0xF8, 0xF9, 0xFA));
        table.getTableHeader().setForeground(TEXT_SECOND);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.setFillsViewportHeight(true);
        return table;
    }

    private JPanel createListPanel(DefaultListModel<String> model) {
        JList<String> list = new JList<>(model);
        list.setFont(new Font("Monospaced", Font.PLAIN, 11));
        list.setBackground(BG_CARD);
        list.setSelectionBackground(new Color(0xE8, 0xF0, 0xFE));
        list.setSelectionForeground(PRIMARY);
        list.setBorder(new EmptyBorder(4, 4, 4, 4));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(4, 4, 4, 4)
        ));
        scroll.getViewport().setBackground(BG_CARD);
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(BG_CARD);
        p.add(scroll, BorderLayout.CENTER);
        return p;
    }
}