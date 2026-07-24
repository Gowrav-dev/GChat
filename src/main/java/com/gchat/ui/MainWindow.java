package com.gchat.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.gchat.mesh.MeshNode;
import com.gchat.mesh.Message;
import com.gchat.ui.panels.ChatPanel;
import com.gchat.ui.panels.ComposeBar;
import com.gchat.ui.panels.SidebarPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.time.format.DateTimeFormatter;
import java.time.ZoneId;
import java.time.Instant;

/**
 * Top-level application window.
 * Wires together SidebarPanel, ChatPanel (top bar + messages), and ComposeBar.
 * Implements MeshNode.MeshListener and delegates events to the correct panels.
 */
public class MainWindow extends JFrame implements MeshNode.MeshListener {

    // ─── Core ─────────────────────────────────────────────────────────────
    private final MeshNode node;
    private       String   currentChannel = "#mesh-global";

    // ─── Panels ───────────────────────────────────────────────────────────
    private final SidebarPanel sidebar;
    private final ChatPanel    chatPanel;
    private final ComposeBar   composeBar;

    // ─── Top App Bar refs ──────────────────────────────────────────────────
    private final JLabel  barTitle;
    private final JLabel  barSubtitle;
    private final JLabel  securityBadge;

    public MainWindow(MeshNode node) {
        this.node = node;
        node.setListener(this);

        // ── Window setup ──
        setTitle("GChat — " + node.getUsername());
        setSize(1120, 760);
        setMinimumSize(new Dimension(820, 580));
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setLocationRelativeTo(null);
        setBackground(AppTheme.surface());

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                node.shutdown();
                dispose();
                System.exit(0);
            }
        });

        // ── Root layout: sidebar | chat area ──
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(AppTheme.surface());

        // ── Build panels ──
        sidebar    = new SidebarPanel(node);
        chatPanel  = new ChatPanel(node.getNodeId());
        composeBar = new ComposeBar();

        // ── Top App Bar ──
        barTitle    = new JLabel("#mesh-global");
        barSubtitle = new JLabel("P2P Mesh group lobby");
        securityBadge = new JLabel("🛡️ Mesh Routing");
        JPanel topBar = buildTopBar();

        // ── Chat area (top bar + messages + compose) ──
        JPanel chatArea = new JPanel(new BorderLayout(0, 0));
        chatArea.setBackground(AppTheme.surface());
        chatArea.add(topBar,    BorderLayout.NORTH);
        chatArea.add(chatPanel, BorderLayout.CENTER);
        chatArea.add(composeBar,BorderLayout.SOUTH);

        // ── Wire listeners ──
        sidebar.setChannelSelectListener(ch -> switchChannel(ch));

        composeBar.setSendListener(new ComposeBar.SendListener() {
            public void onSendText(String text) {
                node.sendMessage(text, currentChannel);
            }
            public void onAttachFile() {
                JFileChooser fc = new JFileChooser();
                if (fc.showOpenDialog(MainWindow.this) == JFileChooser.APPROVE_OPTION) {
                    File f = fc.getSelectedFile();
                    if (f != null && f.exists()) node.sendFile(f, currentChannel);
                }
            }
        });

        root.add(sidebar, BorderLayout.WEST);
        root.add(chatArea, BorderLayout.CENTER);
        setContentPane(root);

        // ── Initial channel ──
        switchChannel("#mesh-global");
        updateNetworkStatusBar();
        composeBar.focusInput();
    }

    // ─── Top App Bar ──────────────────────────────────────────────────────

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setBackground(AppTheme.surfaceContainer());
        bar.setBorder(BorderFactory.createCompoundBorder(
            new BottomBorder(AppTheme.outlineVariant(), 1),
            new EmptyBorder(14, 24, 14, 20)
        ));

        // Title + subtitle block
        JPanel titleBlock = new JPanel(new GridLayout(2, 1, 0, 2));
        titleBlock.setOpaque(false);
        barTitle.setFont(AppTheme.TITLE_MEDIUM);
        barTitle.setForeground(AppTheme.onSurface());
        barSubtitle.setFont(AppTheme.BODY_SMALL);
        barSubtitle.setForeground(AppTheme.onSurfaceVariant());
        titleBlock.add(barTitle);
        titleBlock.add(barSubtitle);

        // Right-side controls
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        controls.setOpaque(false);

        // Security badge (pill)
        securityBadge.setFont(AppTheme.LABEL_MEDIUM);
        securityBadge.setForeground(AppTheme.primary());
        securityBadge.setBorder(BorderFactory.createCompoundBorder(
            new PillBorder(AppTheme.primary(), 1),
            new EmptyBorder(4, 12, 4, 12)
        ));

        // Theme toggle
        JButton themeBtn = buildIconButton("🌓");
        themeBtn.setToolTipText("Toggle Dark / Light Mode");
        themeBtn.addActionListener(e -> toggleTheme());

        // Color picker
        JButton paletteBtn = buildIconButton("🎨");
        paletteBtn.setToolTipText("Change accent color");
        paletteBtn.addActionListener(e -> showColorPicker(paletteBtn));

        controls.add(securityBadge);
        controls.add(themeBtn);
        controls.add(paletteBtn);

        bar.add(titleBlock, BorderLayout.CENTER);
        bar.add(controls,   BorderLayout.EAST);
        return bar;
    }

    // ─── Channel switching ────────────────────────────────────────────────

    private void switchChannel(String channel) {
        currentChannel = channel;
        chatPanel.switchToChannel(channel);
        sidebar.setActiveChannel(channel);

        barTitle.setText(channel);
        if ("#mesh-global".equals(channel)) {
            barSubtitle.setText("Mesh group lobby — messages relay across all nodes");
            securityBadge.setText("🛡️ Mesh Routing");
            securityBadge.setForeground(AppTheme.primary());
        } else {
            barSubtitle.setText("End-to-end encrypted direct channel");
            securityBadge.setText("🔒 E2E Encrypted");
            securityBadge.setForeground(new Color(0x4CAF50));
        }
        composeBar.focusInput();
    }

    // ─── Theme toggle ─────────────────────────────────────────────────────

    private void toggleTheme() {
        try {
            if (AppTheme.isDark()) {
                UIManager.setLookAndFeel(new FlatLightLaf());
                AppTheme.setDark(false);
            } else {
                UIManager.setLookAndFeel(new FlatDarkLaf());
                AppTheme.setDark(true);
            }
            FlatLaf.updateUI();
            SwingUtilities.updateComponentTreeUI(this);
            repaint();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // ─── Accent color picker ──────────────────────────────────────────────

    private void showColorPicker(Component invoker) {
        JPopupMenu popup = new JPopupMenu();
        popup.setBackground(AppTheme.surfaceContainerHighest());
        popup.setBorder(new EmptyBorder(4, 4, 4, 4));

        JPanel swatchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        swatchRow.setBackground(AppTheme.surfaceContainerHighest());

        JLabel lbl = new JLabel("Accent color  ");
        lbl.setFont(AppTheme.LABEL_MEDIUM);
        lbl.setForeground(AppTheme.onSurfaceVariant());
        swatchRow.add(lbl);

        for (int i = 0; i < AppTheme.ACCENT_SWATCHES.length; i++) {
            final int idx = i;
            Color swatch = AppTheme.isDark()
                    ? AppTheme.ACCENT_SWATCHES[i][0]
                    : AppTheme.ACCENT_SWATCHES_LIGHT[i][0];

            JButton dot = new JButton() {
                { setPreferredSize(new Dimension(24, 24)); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                  setFocusPainted(false); setBorderPainted(false); setContentAreaFilled(false); }
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D)g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(swatch);
                    g2.fillOval(2, 2, 20, 20);
                    if (AppTheme.getAccentIndex() == idx) {
                        g2.setColor(Color.WHITE);
                        g2.setStroke(new BasicStroke(2));
                        g2.drawOval(3, 3, 18, 18);
                    }
                    g2.dispose();
                }
            };
            dot.addActionListener(e -> {
                AppTheme.setAccentIndex(idx);
                popup.setVisible(false);
                // Force repaint of top bar badge color
                securityBadge.setForeground(AppTheme.primary());
                repaint();
            });
            swatchRow.add(dot);
        }
        popup.add(swatchRow);
        popup.show(invoker, 0, invoker.getHeight() + 4);
    }

    // ─── Network status helper ────────────────────────────────────────────

    private void updateNetworkStatusBar() {
        String status = String.format("Local %s:%d  ·  WAN %s  ·  UPnP %s",
                node.getLocalIP(), node.getTcpPort(),
                node.getPublicIP(),
                node.isUpnpSuccess() ? "✓ Mapped" : "—");
        sidebar.updateNetworkStatus(status);
    }

    // ─── MeshNode.MeshListener ────────────────────────────────────────────

    @Override
    public void onPeerListChanged() {
        SwingUtilities.invokeLater(() -> sidebar.refreshPeerList());
    }

    @Override
    public void onMessageReceived(Message msg) {
        SwingUtilities.invokeLater(() -> {
            boolean isSelf = msg.getSenderId().equals(node.getNodeId());
            chatPanel.addMessage(msg, isSelf);

            // Determine which channel this belongs to for unread tracking
            String channel = "#mesh-global".equals(msg.getChannel())
                    ? "#mesh-global"
                    : (isSelf ? msg.getChannel() : msg.getSenderName());

            sidebar.updateLastMessage(channel,
                    truncate(msg.getEncryptedPayload(), 42));

            if (!channel.equals(currentChannel)) {
                sidebar.bumpUnread(channel);
            }
        });
    }

    @Override
    public void onFileProgress(String fileName, int progress, String status) {
        chatPanel.updateFileProgress(fileName, progress, status);
    }

    @Override
    public void onNetworkStatusUpdated() {
        SwingUtilities.invokeLater(this::updateNetworkStatusBar);
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private JButton buildIconButton(String icon) {
        JButton btn = new JButton(icon) {
            @Override protected void paintComponent(Graphics g) {
                if (getModel().isRollover()) {
                    Graphics2D g2 = (Graphics2D)g.create();
                    g2.setColor(AppTheme.withAlpha(AppTheme.onSurface(), 16));
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
        btn.setPreferredSize(new Dimension(40, 40));
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max-1) + "…" : s;
    }

    // ─── Border utilities ─────────────────────────────────────────────────

    private static class BottomBorder extends EmptyBorder {
        private final Color c; private final int t;
        BottomBorder(Color c, int t) { super(0,0,t,0); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c); g.fillRect(x, y+h-t, w, t);
        }
    }

    private static class PillBorder extends EmptyBorder {
        private final Color c; private final int t;
        PillBorder(Color c, int t) { super(t,t,t,t); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c); g2.setStroke(new BasicStroke(t));
            g2.draw(new RoundRectangle2D.Float(x+0.5f, y+0.5f, w-1, h-1, h, h));
            g2.dispose();
        }
    }
}
