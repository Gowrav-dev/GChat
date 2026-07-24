package com.gchat.ui;

import com.gchat.mesh.MeshNode;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Full-screen splash / onboarding screen.
 * Uses an undecorated JFrame (NOT JWindow) so keyboard focus works correctly.
 */
public class SplashLoginScreen extends JFrame {

    private static final int W = 500, H = 620;
    private JTextField usernameField;
    private JButton    launchBtn;
    private JLabel     statusLabel;
    private boolean    launching = false;

    // Gradient animation state
    private float gradientPhase = 0f;
    private Timer animTimer;

    public SplashLoginScreen() {
        setUndecorated(true);
        setSize(W, H);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setResizable(false);

        // Rounded window corners
        try {
            setShape(new RoundRectangle2D.Double(0, 0, W, H, 32, 32));
        } catch (Exception ignored) {
            // Some platforms don't support shaped windows — just run without rounding
        }

        JPanel root = new GradientPanel();
        root.setLayout(new BorderLayout());
        setContentPane(root);

        // Center card
        JPanel card = new JPanel(new GridBagLayout());
        card.setOpaque(false);
        card.add(buildInnerCard());
        root.add(card, BorderLayout.CENTER);

        // Drag the undecorated window by clicking anywhere on the background
        MouseAdapter drag = new MouseAdapter() {
            Point startPt;
            public void mousePressed(MouseEvent e)  { startPt = e.getLocationOnScreen(); }
            public void mouseDragged(MouseEvent e) {
                Point cur  = e.getLocationOnScreen();
                Point loc  = getLocation();
                setLocation(loc.x + cur.x - startPt.x, loc.y + cur.y - startPt.y);
                startPt = cur;
            }
        };
        root.addMouseListener(drag);
        root.addMouseMotionListener(drag);

        // Start gradient animation
        animTimer = new Timer(40, e -> {
            gradientPhase += 0.008f;
            if (gradientPhase > 1f) gradientPhase = 0f;
            root.repaint();
        });
        animTimer.start();

        // Focus the text field after the window is shown
        addWindowListener(new WindowAdapter() {
            @Override public void windowOpened(WindowEvent e) {
                usernameField.requestFocusInWindow();
            }
        });
    }

    private JPanel buildInnerCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x1C1B1F));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 24, 24));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(380, 490));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(40, 44, 40, 44));

        // ── Logo circle ──
        JComponent logo = new JComponent() {
            { setPreferredSize(new Dimension(72, 72)); setMaximumSize(new Dimension(72, 72)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, new Color(0xD0BCFF), 72, 72, new Color(0x4F378B));
                g2.setPaint(gp);
                g2.fillOval(0, 0, 72, 72);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Roboto", Font.BOLD, 36));
                FontMetrics fm = g2.getFontMetrics();
                String t = "G";
                g2.drawString(t, (72 - fm.stringWidth(t)) / 2, (72 - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        logo.setAlignmentX(CENTER_ALIGNMENT);

        // ── App name ──
        JLabel appName = label("GChat Mesh", new Font("Roboto", Font.BOLD, 28), new Color(0xE6E1E5));
        appName.setAlignmentX(CENTER_ALIGNMENT);

        JLabel tagline = label("Serverless · Encrypted · Offline-Ready",
                new Font("Roboto", Font.PLAIN, 12), new Color(0x938F99));
        tagline.setAlignmentX(CENTER_ALIGNMENT);

        // ── Feature pills ──
        JPanel pills = buildFeaturePills();
        pills.setAlignmentX(LEFT_ALIGNMENT);

        // ── Field label ──
        JLabel fieldLabel = label("Choose your username",
                new Font("Roboto", Font.BOLD, 13), new Color(0xCAC4D0));
        fieldLabel.setAlignmentX(LEFT_ALIGNMENT);

        // ── Username field ──
        usernameField = new JTextField(20);
        usernameField.setFont(new Font("Roboto", Font.PLAIN, 15));
        usernameField.setForeground(new Color(0xE6E1E5));
        usernameField.setBackground(new Color(0x2B2930));
        usernameField.setCaretColor(new Color(0xD0BCFF));
        usernameField.setSelectionColor(new Color(0x4F378B));
        usernameField.setOpaque(true);
        usernameField.setBorder(BorderFactory.createCompoundBorder(
            new RoundedBorder(new Color(0x49454F), 1, 12),
            new EmptyBorder(12, 16, 12, 16)
        ));
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        usernameField.setAlignmentX(LEFT_ALIGNMENT);
        usernameField.putClientProperty("JTextField.placeholderText", "e.g. Alice");

        // ── Status/error label ──
        statusLabel = label(" ", new Font("Roboto", Font.PLAIN, 12), new Color(0xF2B8B5));
        statusLabel.setAlignmentX(LEFT_ALIGNMENT);

        // ── Launch button ──
        launchBtn = new JButton("Launch GChat") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean enabled = isEnabled();
                boolean hover   = getModel().isRollover();
                Color from = enabled ? (hover ? new Color(0xBEAEE8) : new Color(0xD0BCFF)) : new Color(0x49454F);
                Color to   = enabled ? (hover ? new Color(0x3D2E68) : new Color(0x4F378B)) : new Color(0x36343B);
                GradientPaint gp = new GradientPaint(0, 0, from, 0, getHeight(), to);
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 50, 50));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        launchBtn.setFont(new Font("Roboto", Font.BOLD, 15));
        launchBtn.setForeground(Color.WHITE);
        launchBtn.setBorderPainted(false);
        launchBtn.setContentAreaFilled(false);
        launchBtn.setFocusPainted(false);
        launchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        launchBtn.setBorder(new EmptyBorder(14, 0, 14, 0));
        launchBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        launchBtn.setAlignmentX(LEFT_ALIGNMENT);
        launchBtn.setEnabled(false);
        launchBtn.addActionListener(e -> doLaunch());

        // ── Validation ──
        usernameField.getDocument().addDocumentListener(new DocumentListener() {
            void check() {
                String t = usernameField.getText().trim();
                boolean valid = t.length() >= 2;
                launchBtn.setEnabled(valid);
                statusLabel.setText(valid || t.isEmpty() ? " " : "At least 2 characters required.");
            }
            public void insertUpdate(DocumentEvent e)  { check(); }
            public void removeUpdate(DocumentEvent e)  { check(); }
            public void changedUpdate(DocumentEvent e) { check(); }
        });

        // Enter key = launch
        usernameField.addActionListener(e -> { if (launchBtn.isEnabled()) doLaunch(); });

        // ── Close (X) button top-right ──
        JButton closeBtn = new JButton("✕");
        closeBtn.setFont(new Font("Roboto", Font.PLAIN, 14));
        closeBtn.setForeground(new Color(0x938F99));
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.setAlignmentX(RIGHT_ALIGNMENT);
        closeBtn.addActionListener(e -> System.exit(0));

        // ── Assembly ──
        card.add(closeBtn);
        card.add(Box.createVerticalStrut(8));
        card.add(logo);
        card.add(Box.createVerticalStrut(14));
        card.add(appName);
        card.add(Box.createVerticalStrut(4));
        card.add(tagline);
        card.add(Box.createVerticalStrut(22));
        card.add(pills);
        card.add(Box.createVerticalStrut(26));
        card.add(fieldLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(6));
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(launchBtn);

        return card;
    }

    private JPanel buildFeaturePills() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        row.setOpaque(false);
        String[] features = { "🔒 E2E Encrypted", "📶 LAN Mesh", "🌐 WAN P2P", "🌍 Auto-Translate" };
        for (String f : features) {
            JLabel pill = new JLabel(f);
            pill.setFont(new Font("Roboto", Font.PLAIN, 10));
            pill.setForeground(new Color(0xD0BCFF));
            pill.setBorder(BorderFactory.createCompoundBorder(
                new RoundedBorder(new Color(0x4F378B), 1, 50),
                new EmptyBorder(3, 8, 3, 8)
            ));
            row.add(pill);
        }
        return row;
    }

    private void doLaunch() {
        if (launching) return;
        String username = usernameField.getText().trim();

        if (username.length() < 2) {
            statusLabel.setText("Please enter a username (min 2 characters).");
            usernameField.requestFocusInWindow();
            return;
        }

        launching = true;
        launchBtn.setText("Starting mesh node…");
        launchBtn.setEnabled(false);
        usernameField.setEnabled(false);
        statusLabel.setText("Initializing encrypted P2P node…");
        statusLabel.setForeground(new Color(0xD0BCFF));

        new Thread(() -> {
            try {
                MeshNode meshNode = new MeshNode(username);
                meshNode.start();
                SwingUtilities.invokeLater(() -> {
                    animTimer.stop();
                    dispose();
                    MainWindow win = new MainWindow(meshNode);
                    win.setVisible(true);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    launching = false;
                    launchBtn.setEnabled(true);
                    launchBtn.setText("Launch GChat");
                    usernameField.setEnabled(true);
                    statusLabel.setForeground(new Color(0xF2B8B5));
                    statusLabel.setText("Error: " + ex.getMessage());
                });
            }
        }, "MeshNode-Startup").start();
    }

    // ─── Animated gradient background ─────────────────────────────────────
    private class GradientPanel extends JPanel {
        GradientPanel() { setOpaque(true); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Base dark background
            g2.setColor(new Color(0x0F0D13));
            g2.fillRect(0, 0, getWidth(), getHeight());

            // Animated purple glow
            float cx = (float)(Math.sin(gradientPhase * 2 * Math.PI) * 0.3 + 0.3) * getWidth();
            float cy = (float)(Math.cos(gradientPhase * 2 * Math.PI) * 0.2 + 0.2) * getHeight();
            try {
                RadialGradientPaint rp = new RadialGradientPaint(
                    cx, cy, getWidth() * 0.7f,
                    new float[]{ 0f, 1f },
                    new Color[]{ new Color(0x4F378B, false), new Color(0x0F0D13, false) }
                );
                g2.setPaint(rp);
                g2.fillRect(0, 0, getWidth(), getHeight());
            } catch (Exception ignored) {}

            g2.dispose();
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────
    private JLabel label(String text, Font font, Color fg) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(fg);
        return l;
    }

    private static class RoundedBorder extends EmptyBorder {
        private final Color c; private final int t, r;
        RoundedBorder(Color c, int t, int r) { super(t,t,t,t); this.c=c; this.t=t; this.r=r; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c); g2.setStroke(new BasicStroke(t));
            g2.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, r, r));
            g2.dispose();
        }
    }
}
