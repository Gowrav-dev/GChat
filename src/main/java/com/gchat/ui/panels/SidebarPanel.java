package com.gchat.ui.panels;

import com.gchat.mesh.MeshNode;
import com.gchat.mesh.PeerConnection;
import com.gchat.ui.AppTheme;
import com.gchat.ui.cells.ConversationCell;
import com.gchat.ui.dialogs.ConnectDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;

/**
 * Left navigation drawer panel (Material Design 3 style).
 * Contains: user profile header, search bar, channel/contact list,
 * connect section, and network status footer.
 */
public class SidebarPanel extends JPanel {

    public interface ChannelSelectListener {
        void onChannelSelected(String channel);
    }

    // ─── State ────────────────────────────────────────────────────────────
    private final MeshNode node;
    private ChannelSelectListener channelListener;
    private String activeChannel = "#mesh-global";

    // ─── List model ───────────────────────────────────────────────────────
    private final DefaultListModel<ConversationCell.Item> listModel = new DefaultListModel<>();
    private final Map<String, ConversationCell.Item> itemMap = new HashMap<>();
    private final JList<ConversationCell.Item> contactList;

    // ─── UI refs ──────────────────────────────────────────────────────────
    private final JLabel  networkStatusLabel;
    private final JLabel  userNameLabel;
    private final JTextField searchField;

    public SidebarPanel(MeshNode node) {
        this.node = node;
        setPreferredSize(new Dimension(AppTheme.SIDEBAR_WIDTH, 0));
        setBackground(AppTheme.surfaceContainer());
        setLayout(new BorderLayout(0, 0));

        // ── Right border divider ──
        setBorder(new RightBorder(AppTheme.outlineVariant(), 1));

        // ── 1. Profile header ──
        JPanel header = buildProfileHeader();

        // ── 2. Search bar ──
        searchField = buildSearchField();
        JPanel searchWrapper = new JPanel(new BorderLayout());
        searchWrapper.setOpaque(false);
        searchWrapper.setBorder(new EmptyBorder(4, 16, 8, 16));
        searchWrapper.add(searchField, BorderLayout.CENTER);

        JPanel topSection = new JPanel(new BorderLayout());
        topSection.setOpaque(false);
        topSection.add(header, BorderLayout.NORTH);
        topSection.add(searchWrapper, BorderLayout.SOUTH);

        // ── 3. Contact/channel list ──
        contactList = new JList<>(listModel);
        contactList.setCellRenderer(new ConversationCell());
        contactList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        contactList.setFixedCellHeight(70);
        contactList.setBackground(AppTheme.surfaceContainer());
        contactList.setBorder(null);
        contactList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && contactList.getSelectedValue() != null) {
                String ch = contactList.getSelectedValue().name;
                if (channelListener != null) channelListener.onChannelSelected(ch);
            }
        });

        JScrollPane scrollPane = new JScrollPane(contactList);
        scrollPane.setBorder(null);
        scrollPane.setBackground(AppTheme.surfaceContainer());
        scrollPane.getViewport().setBackground(AppTheme.surfaceContainer());
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);

        // ── 4. Bottom section: connect + status ──
        JPanel connectSection = buildConnectSection();
        networkStatusLabel = new JLabel("Initializing network...");
        networkStatusLabel.setFont(AppTheme.LABEL_SMALL);
        networkStatusLabel.setForeground(AppTheme.onSurfaceVariant());
        networkStatusLabel.setBorder(new EmptyBorder(4, 16, 12, 16));

        JPanel bottomSection = new JPanel(new BorderLayout());
        bottomSection.setOpaque(false);
        bottomSection.add(connectSection, BorderLayout.NORTH);
        bottomSection.add(networkStatusLabel, BorderLayout.SOUTH);

        // ── Assemble ──
        add(topSection, BorderLayout.NORTH);
        add(scrollPane,  BorderLayout.CENTER);
        add(bottomSection, BorderLayout.SOUTH);

        // Initialize global channel
        addOrUpdateItem("#mesh-global", true);
        userNameLabel = null; // set inside buildProfileHeader via field ref trick
    }

    // ─── Profile Header ───────────────────────────────────────────────────
    private JPanel buildProfileHeader() {
        JPanel panel = new JPanel(new BorderLayout(12, 0));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(18, 16, 14, 16));

        // Avatar circle
        JComponent avatar = new JComponent() {
            { setPreferredSize(new Dimension(AppTheme.AVATAR_SIZE_LG, AppTheme.AVATAR_SIZE_LG)); setOpaque(false); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = AppTheme.AVATAR_SIZE_LG;
                g2.setColor(AppTheme.primary());
                g2.fillOval(0, 0, s, s);
                g2.setColor(AppTheme.onPrimary());
                g2.setFont(AppTheme.TITLE_MEDIUM);
                FontMetrics fm = g2.getFontMetrics();
                String init = node.getUsername().substring(0,1).toUpperCase();
                g2.drawString(init, (s-fm.stringWidth(init))/2, (s-fm.getHeight())/2+fm.getAscent());
                g2.dispose();
            }
        };

        JPanel userInfo = new JPanel(new GridLayout(2, 1, 0, 2));
        userInfo.setOpaque(false);
        JLabel nameLabel = new JLabel(node.getUsername());
        nameLabel.setFont(AppTheme.TITLE_MEDIUM);
        nameLabel.setForeground(AppTheme.onSurface());
        JLabel statusLabel = new JLabel("● Online");
        statusLabel.setFont(AppTheme.BODY_SMALL);
        statusLabel.setForeground(new Color(0x4CAF50));
        userInfo.add(nameLabel);
        userInfo.add(statusLabel);

        JPanel userRow = new JPanel(new BorderLayout(12, 0));
        userRow.setOpaque(false);
        userRow.add(avatar, BorderLayout.WEST);
        userRow.add(userInfo, BorderLayout.CENTER);

        // Icon buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        btnRow.setOpaque(false);
        panel.add(userRow, BorderLayout.CENTER);
        panel.add(btnRow, BorderLayout.EAST);

        // Bottom divider
        panel.setBorder(BorderFactory.createCompoundBorder(
            new BottomBorder(AppTheme.outlineVariant(), 1),
            new EmptyBorder(18, 16, 14, 16)
        ));
        return panel;
    }

    // ─── Search Bar ───────────────────────────────────────────────────────
    private JTextField buildSearchField() {
        JTextField field = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppTheme.surfaceContainerHighest());
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), AppTheme.CORNER_FULL, AppTheme.CORNER_FULL));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        field.putClientProperty("JTextField.placeholderText", "🔍  Search conversations");
        field.setFont(AppTheme.BODY_MEDIUM);
        field.setBorder(new EmptyBorder(8, 16, 8, 16));
        field.setOpaque(false);
        field.setBackground(new Color(0,0,0,0));

        // Filter list on typing
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { filterList(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { filterList(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { filterList(); }
        });
        return field;
    }

    private void filterList() {
        String query = searchField.getText().toLowerCase().trim();
        listModel.clear();
        for (ConversationCell.Item item : itemMap.values()) {
            if (query.isEmpty() || item.name.toLowerCase().contains(query)) {
                listModel.addElement(item);
            }
        }
    }

    // ─── Connect Section ──────────────────────────────────────────────────
    private JPanel buildConnectSection() {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createCompoundBorder(
            new TopBorder(AppTheme.outlineVariant(), 1),
            new EmptyBorder(10, 16, 10, 16)
        ));

        JLabel label = new JLabel("Connect to Peer");
        label.setFont(AppTheme.LABEL_MEDIUM);
        label.setForeground(AppTheme.onSurfaceVariant());

        JButton openDialogBtn = buildFilledButton("＋  Connect / Invite");
        openDialogBtn.addActionListener(e -> {
            ConnectDialog dlg = new ConnectDialog(SwingUtilities.getWindowAncestor(this), node);
            dlg.setVisible(true);
        });

        panel.add(label, BorderLayout.NORTH);
        panel.add(openDialogBtn, BorderLayout.CENTER);
        return panel;
    }

    // ─── Public API ───────────────────────────────────────────────────────

    public void setChannelSelectListener(ChannelSelectListener l) { this.channelListener = l; }

    public void setActiveChannel(String channel) {
        this.activeChannel = channel;
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).name.equals(channel)) {
                contactList.setSelectedIndex(i);
                // Clear unread badge
                listModel.get(i).unreadCount = 0;
                contactList.repaint();
                break;
            }
        }
    }

    public void refreshPeerList() {
        SwingUtilities.invokeLater(() -> {
            // Keep existing items, add/remove peers
            for (PeerConnection conn : node.getActiveConnections()) {
                if (conn.isHandshaked()) {
                    addOrUpdateItem(conn.getRemoteName(), false);
                }
            }
            // Remove disconnected peers (keep global)
            for (String name : itemMap.keySet().toArray(new String[0])) {
                if (!"#mesh-global".equals(name)) {
                    boolean found = false;
                    for (PeerConnection conn : node.getActiveConnections()) {
                        if (conn.isHandshaked() && conn.getRemoteName().equals(name)) {
                            found = true; break;
                        }
                    }
                    if (!found) {
                        itemMap.remove(name);
                        filterList();
                    }
                }
            }
            filterList();
            // Re-select active channel
            setActiveChannel(activeChannel);
        });
    }

    public void bumpUnread(String channel) {
        SwingUtilities.invokeLater(() -> {
            ConversationCell.Item item = itemMap.get(channel);
            if (item != null) {
                item.unreadCount++;
                item.lastTimestamp = System.currentTimeMillis();
                contactList.repaint();
            }
        });
    }

    public void updateLastMessage(String channel, String preview) {
        SwingUtilities.invokeLater(() -> {
            ConversationCell.Item item = itemMap.get(channel);
            if (item != null) {
                item.lastMessage = preview;
                item.lastTimestamp = System.currentTimeMillis();
                contactList.repaint();
            }
        });
    }

    public void updateNetworkStatus(String status) {
        SwingUtilities.invokeLater(() -> networkStatusLabel.setText(status));
    }

    // ─── Helpers ──────────────────────────────────────────────────────────

    private void addOrUpdateItem(String name, boolean isGroup) {
        if (!itemMap.containsKey(name)) {
            ConversationCell.Item item = new ConversationCell.Item(name, isGroup);
            itemMap.put(name, item);
            filterList();
        }
    }

    private JButton buildFilledButton(String text) {
        JButton btn = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg = getModel().isRollover()
                        ? AppTheme.blend(AppTheme.primary(), Color.WHITE, 0.1f)
                        : AppTheme.primary();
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
        btn.setBorder(new EmptyBorder(10, 0, 10, 0));
        return btn;
    }

    // ─── Simple custom borders ────────────────────────────────────────────

    private static class RightBorder extends EmptyBorder {
        private final Color c; private final int t;
        RightBorder(Color c, int t) { super(0,0,0,t); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c); g.fillRect(x+w-t, y, t, h);
        }
    }
    private static class BottomBorder extends EmptyBorder {
        private final Color c; private final int t;
        BottomBorder(Color c, int t) { super(0,0,t,0); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c); g.fillRect(x, y+h-t, w, t);
        }
    }
    private static class TopBorder extends EmptyBorder {
        private final Color c; private final int t;
        TopBorder(Color c, int t) { super(t,0,0,0); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c); g.fillRect(x, y, w, t);
        }
    }
}
