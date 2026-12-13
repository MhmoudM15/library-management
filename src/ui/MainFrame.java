package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import service.LibrarySystem;

/**
 * Main application window for the Library Management System.
 */
public class MainFrame extends JFrame {

    // ---- Color Palette ----
    private static final Color PRIMARY      = new Color(0x1B, 0x4D, 0x7A);
    private static final Color PRIMARY_LIGHT = new Color(0x2E, 0x6B, 0xA8);
    private static final Color BG_APP       = new Color(0xF0, 0xF2, 0xF5);
    private static final Color BG_CARD      = Color.WHITE;
    private static final Color BORDER       = new Color(0xD0, 0xD5, 0xDD);
    private static final Color TEXT_PRIMARY = new Color(0x1A, 0x1D, 0x21);
    private static final Color TEXT_SECOND  = new Color(0x5A, 0x5F, 0x6A);

    private final LibrarySystem system;

    public MainFrame() {
        this.system = new LibrarySystem();
        setTitle("Library Management System");
        setSize(900, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // --- Root background ---
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(BG_APP);
        root.setBorder(new EmptyBorder(40, 40, 40, 40));

        // --- Login card ---
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(BG_CARD);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(40, 60, 40, 60)
        ));
        card.setPreferredSize(new Dimension(480, 360));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.anchor = GridBagConstraints.CENTER;

        // Row 0: Title
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 30, 0);
        JLabel title = new JLabel("Library Management System");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(TEXT_PRIMARY);
        card.add(title, gbc);

        // Row 1: Subtitle
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 32, 0);
        JLabel subtitle = new JLabel("Sign in to access your account");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        subtitle.setForeground(TEXT_SECOND);
        card.add(subtitle, gbc);

        // Row 2: Card Number label
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        gbc.anchor = GridBagConstraints.WEST;
        JLabel cardLbl = new JLabel("Card Number");
        cardLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        cardLbl.setForeground(TEXT_SECOND);
        cardLbl.setBorder(new EmptyBorder(0, 4, 0, 0));
        card.add(cardLbl, gbc);

        // Row 3: Card Number field
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 24, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        JTextField cardField = new JTextField("ADM-0001");
        cardField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        cardField.setForeground(TEXT_PRIMARY);
        cardField.setBackground(Color.WHITE);
        cardField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(10, 14, 10, 14)
        ));
        cardField.setCaretColor(PRIMARY);
        card.add(cardField, gbc);

        // Row 4: Password label
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 6, 0);
        JLabel passLbl = new JLabel("Password");
        passLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        passLbl.setForeground(TEXT_SECOND);
        passLbl.setBorder(new EmptyBorder(0, 4, 0, 0));
        card.add(passLbl, gbc);

        // Row 5: Password field
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 32, 0);
        JPasswordField passField = new JPasswordField("admin123");
        passField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        passField.setForeground(TEXT_PRIMARY);
        passField.setBackground(Color.WHITE);
        passField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(10, 14, 10, 14)
        ));
        card.add(passField, gbc);

        // Row 6: Sign In button
        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 0, 0);
        JButton signinBtn = new JButton("Sign In");
        signinBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        signinBtn.setBackground(PRIMARY);
        signinBtn.setForeground(Color.WHITE);
        signinBtn.setFocusPainted(false);
        signinBtn.setContentAreaFilled(true);
        signinBtn.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 0));
        signinBtn.setOpaque(true);
        signinBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        signinBtn.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { signinBtn.setBackground(PRIMARY_LIGHT); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { signinBtn.setBackground(PRIMARY); }
            @Override public void mousePressed(java.awt.event.MouseEvent e) { signinBtn.setBackground(new Color(0x14, 0x3A, 0x5E)); }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) { signinBtn.setBackground(PRIMARY_LIGHT); }
        });

        signinBtn.addActionListener(e -> {
            try {
                model.Member user = system.authenticate(cardField.getText().trim(), new String(passField.getPassword()));
                dispose();
                new DashboardFrame(system, user).setVisible(true);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(MainFrame.this, ex.getMessage(), "Sign-in Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        card.add(signinBtn, gbc);

        root.add(card, new GridBagConstraints());
        add(root);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {}
            new MainFrame().setVisible(true);
        });
    }
}