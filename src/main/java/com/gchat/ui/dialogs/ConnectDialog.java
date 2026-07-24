package com.gchat.ui.dialogs;

import com.gchat.mesh.MeshNode;
import com.gchat.ui.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.geom.RoundRectangle2D;

/**
 * Material Design 3 dialog for connecting to peers.
 * Two tabs: "Direct IP:Port" and "Invite Code".
 * Input is validated before enabling the Connect button.
 */
public class ConnectDialog extends JDialog {

    private final MeshNode node;

    public ConnectDialog(Window owner, MeshNode node) {
        super(owner, "Connect to Peer", ModalityType.APPLICATION_MODAL);
        this.node = node;
        setSize(420, 320);
        setLocationRelativeTo(owner);
        setResizable(false);
        setUndecorated(false);

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(AppTheme.surfaceContainerHigh());
        root.setBorder(new EmptyBorder(24, 28, 20, 28));

        // ── Title ──
        JLabel title = new JLabel("Connect to Peer");
        title.setFont(AppTheme.HEADLINE_SMALL);
        title.setForeground(AppTheme.onSurface());
        title.setBorder(new EmptyBorder(0, 0, 20, 0));

        // ── Tabs ──
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(AppTheme.LABEL_LARGE);
        tabs.addTab("Direct IP", buildDirectTab());
        tabs.addTab("Invite Code", buildInviteTab());

        // ── My Invite Code section ──
        JPanel myCodePanel = buildMyCodePanel();

        // ── Close button ──
        JButton closeBtn = buildTextButton("Close", AppTheme.primary());
        closeBtn.addActionListener(e -> dispose());
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(closeBtn);

        root.add(title, BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        root.add(btnRow, BorderLayout.SOUTH);

        setContentPane(root);
    }

    // ─── Direct IP tab ────────────────────────────────────────────────────
    private JPanel buildDirectTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JLabel hint = new JLabel("Enter the peer's IP address and port number.");
        hint.setFont(AppTheme.BODY_SMALL);
        hint.setForeground(AppTheme.onSurfaceVariant());

        JTextField ipField = buildTextField("IP Address (e.g. 192.168.1.5)");
        JTextField portField = buildTextField("Port (e.g. 9090)");

        JButton connectBtn = buildFilledButton("Connect");
        connectBtn.setEnabled(false);

        // Enable button only when both fields have content
        DocumentListener dl = new DocumentListener() {
            void check() {
                connectBtn.setEnabled(
                    !ipField.getText().trim().isEmpty() &&
                    !portField.getText().trim().isEmpty());
            }
            public void insertUpdate(DocumentEvent e)  { check(); }
            public void removeUpdate(DocumentEvent e)  { check(); }
            public void changedUpdate(DocumentEvent e) { check(); }
        };
        ipField.getDocument().addDocumentListener(dl);
        portField.getDocument().addDocumentListener(dl);

        connectBtn.addActionListener(e -> {
            try {
                String ip = ipField.getText().trim();
                int port   = Integer.parseInt(portField.getText().trim());
                node.connectToPeerAsync(ip, port);
                JOptionPane.showMessageDialog(this,
                    "Connection initiated to " + ip + ":" + port,
                    "Connecting…", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Port must be a number.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel fields = new JPanel(new GridLayout(2, 1, 0, 8));
        fields.setOpaque(false);
        fields.add(ipField);
        fields.add(portField);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(connectBtn);

        panel.add(hint,   BorderLayout.NORTH);
        panel.add(fields, BorderLayout.CENTER);
        panel.add(btnRow, BorderLayout.SOUTH);
        return panel;
    }

    // ─── Invite Code tab ──────────────────────────────────────────────────
    private JPanel buildInviteTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 0, 0, 0));

        JLabel hint = new JLabel("<html>Paste an invite code shared by another peer,<br>or share your own code below.</html>");
        hint.setFont(AppTheme.BODY_SMALL);
        hint.setForeground(AppTheme.onSurfaceVariant());

        JTextField codeField = buildTextField("Paste invite code here…");

        JButton connectBtn = buildFilledButton("Connect with Code");
        connectBtn.setEnabled(false);
        codeField.getDocument().addDocumentListener(new DocumentListener() {
            void check() { connectBtn.setEnabled(!codeField.getText().trim().isEmpty()); }
            public void insertUpdate(DocumentEvent e)  { check(); }
            public void removeUpdate(DocumentEvent e)  { check(); }
            public void changedUpdate(DocumentEvent e) { check(); }
        });

        connectBtn.addActionListener(e -> {
            try {
                node.connectToInviteCode(codeField.getText().trim());
                JOptionPane.showMessageDialog(this, "Connection initiated!", "Connecting…", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid invite code: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        // My invite code row
        String myCode = node.generateInviteCode();
        JLabel myCodeLabel = new JLabel("Your code: " + truncateCode(myCode));
        myCodeLabel.setFont(AppTheme.LABEL_MEDIUM);
        myCodeLabel.setForeground(AppTheme.onSurfaceVariant());

        JButton copyBtn = buildTextButton("Copy", AppTheme.primary());
        copyBtn.addActionListener(e -> {
            StringSelection sel = new StringSelection(myCode);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(sel, sel);
            copyBtn.setText("✓ Copied");
            new Timer(2000, ev -> copyBtn.setText("Copy")).start();
        });

        JPanel myCodeRow = new JPanel(new BorderLayout(8, 0));
        myCodeRow.setOpaque(false);
        myCodeRow.add(myCodeLabel, BorderLayout.CENTER);
        myCodeRow.add(copyBtn,     BorderLayout.EAST);

        JPanel btnRow = new JPanel(new BorderLayout(0, 8));
        btnRow.setOpaque(false);
        btnRow.add(connectBtn, BorderLayout.NORTH);
        btnRow.add(myCodeRow,  BorderLayout.SOUTH);

        panel.add(hint,      BorderLayout.NORTH);
        panel.add(codeField, BorderLayout.CENTER);
        panel.add(btnRow,    BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildMyCodePanel() {
        return new JPanel(); // placeholder, absorbed above
    }

    // ─── Component builders ───────────────────────────────────────────────
    private JTextField buildTextField(String placeholder) {
        JTextField f = new JTextField();
        f.putClientProperty("JTextField.placeholderText", placeholder);
        f.setFont(AppTheme.BODY_MEDIUM);
        f.setBackground(AppTheme.surfaceContainerHighest());
        f.setForeground(AppTheme.onSurface());
        f.setCaretColor(AppTheme.primary());
        f.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(AppTheme.outlineVariant(), 1, AppTheme.CORNER_SMALL),
            new EmptyBorder(10, 14, 10, 14)
        ));
        return f;
    }

    private JButton buildFilledButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = isEnabled()
                    ? (getModel().isRollover() ? AppTheme.blend(AppTheme.primary(), Color.WHITE, 0.08f) : AppTheme.primary())
                    : AppTheme.withAlpha(AppTheme.onSurface(), 30);
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),AppTheme.CORNER_FULL,AppTheme.CORNER_FULL));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(AppTheme.LABEL_LARGE);
        btn.setForeground(AppTheme.onPrimary());
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(11, 24, 11, 24));
        return btn;
    }

    private JButton buildTextButton(String text, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(AppTheme.LABEL_LARGE);
        btn.setForeground(fg);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        return btn;
    }

    private String truncateCode(String code) {
        return code.length() > 20 ? code.substring(0, 20) + "…" : code;
    }

    private static class RoundedBorder extends EmptyBorder {
        private final Color c; private final int t, r;
        RoundedBorder(Color c, int t, int r) { super(t,t,t,t); this.c=c; this.t=t; this.r=r; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c);
            g2.setStroke(new BasicStroke(t));
            g2.draw(new RoundRectangle2D.Float(x+0.5f, y+0.5f, w-1, h-1, r, r));
            g2.dispose();
        }
    }
}
