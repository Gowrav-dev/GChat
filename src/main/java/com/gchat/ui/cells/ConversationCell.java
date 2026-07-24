package com.gchat.ui.cells;

import com.gchat.ui.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Custom ListCellRenderer for the sidebar conversation list.
 * Renders a WhatsApp/Material-style contact row with avatar,
 * name, last message preview, timestamp, and unread count badge.
 */
public class ConversationCell extends JPanel implements ListCellRenderer<ConversationCell.Item> {

    // ─── Data model ───────────────────────────────────────────────────────
    public static class Item {
        public final String name;
        public String lastMessage;
        public long lastTimestamp;
        public int unreadCount;
        public boolean isOnline;
        public boolean isGroup;

        public Item(String name, boolean isGroup) {
            this.name = name;
            this.isGroup = isGroup;
            this.lastMessage = isGroup ? "Mesh Group Lobby" : "E2E Encrypted channel";
            this.lastTimestamp = System.currentTimeMillis();
            this.unreadCount = 0;
            this.isOnline = true;
        }
    }

    // ─── Sub-components ───────────────────────────────────────────────────
    private final AvatarBadge    avatarBadge;
    private final JLabel         nameLabel;
    private final JLabel         previewLabel;
    private final JLabel         timeLabel;
    private final UnreadBadge    unreadBadge;

    public ConversationCell() {
        setLayout(new BorderLayout(12, 0));
        setOpaque(true);
        setBorder(new EmptyBorder(10, 16, 10, 16));

        avatarBadge = new AvatarBadge();

        JPanel textBlock = new JPanel(new GridLayout(2, 1, 0, 3));
        textBlock.setOpaque(false);

        nameLabel = new JLabel();
        nameLabel.setFont(AppTheme.TITLE_SMALL);

        previewLabel = new JLabel();
        previewLabel.setFont(AppTheme.BODY_SMALL);

        textBlock.add(nameLabel);
        textBlock.add(previewLabel);

        JPanel rightBlock = new JPanel(new GridLayout(2, 1, 0, 4));
        rightBlock.setOpaque(false);

        timeLabel = new JLabel();
        timeLabel.setFont(AppTheme.LABEL_SMALL);
        timeLabel.setHorizontalAlignment(SwingConstants.RIGHT);

        unreadBadge = new UnreadBadge();
        unreadBadge.setHorizontalAlignment(SwingConstants.RIGHT);

        rightBlock.add(timeLabel);
        rightBlock.add(unreadBadge);

        add(avatarBadge, BorderLayout.WEST);
        add(textBlock, BorderLayout.CENTER);
        add(rightBlock, BorderLayout.EAST);
    }

    @Override
    public Component getListCellRendererComponent(
            JList<? extends Item> list, Item item, int index,
            boolean isSelected, boolean cellHasFocus) {

        if (item == null) return this;

        // ── Colors ──
        Color bg = isSelected
                ? AppTheme.blend(AppTheme.primary(), AppTheme.surfaceContainer(), 0.85f)
                : AppTheme.surfaceContainer();
        Color fg = AppTheme.onSurface();
        Color fgSub = isSelected ? AppTheme.onSurface() : AppTheme.onSurfaceVariant();

        setBackground(bg);
        nameLabel.setForeground(isSelected ? AppTheme.primary() : fg);
        previewLabel.setForeground(fgSub);
        timeLabel.setForeground(item.unreadCount > 0 ? AppTheme.primary() : fgSub);

        // ── Content ──
        nameLabel.setText(item.isGroup ? "# " + item.name : item.name);
        previewLabel.setText(truncate(item.lastMessage, 38));
        timeLabel.setText(AppTheme.relativeTime(item.lastTimestamp));

        avatarBadge.setItem(item);
        unreadBadge.setCount(item.unreadCount);

        return this;
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    // ─── Avatar with online presence dot ─────────────────────────────────
    private static class AvatarBadge extends JComponent {
        private Item item;
        private static final int SIZE = AppTheme.AVATAR_SIZE_MD;

        AvatarBadge() {
            setPreferredSize(new Dimension(SIZE + 8, SIZE + 8));
            setOpaque(false);
        }

        void setItem(Item item) { this.item = item; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            if (item == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            // Avatar circle
            Color bg = item.isGroup ? AppTheme.primary() : AppTheme.avatarColorFor(item.name);
            g2.setColor(bg);
            g2.fillOval(0, 0, SIZE, SIZE);

            // Initial letter
            String initial = item.isGroup ? "#" : item.name.substring(0, 1).toUpperCase();
            g2.setColor(Color.WHITE);
            g2.setFont(AppTheme.TITLE_SMALL);
            FontMetrics fm = g2.getFontMetrics();
            int tx = (SIZE - fm.stringWidth(initial)) / 2;
            int ty = (SIZE - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(initial, tx, ty);

            // Online dot
            if (item.isOnline) {
                int dotSize = 11;
                int dx = SIZE - dotSize + 2, dy = SIZE - dotSize + 2;
                g2.setColor(getParent() != null ? getParent().getBackground() : AppTheme.surfaceContainer());
                g2.fillOval(dx - 2, dy - 2, dotSize + 4, dotSize + 4);
                g2.setColor(new Color(0x4CAF50));
                g2.fillOval(dx, dy, dotSize, dotSize);
            }
            g2.dispose();
        }
    }

    // ─── Unread count badge ───────────────────────────────────────────────
    private static class UnreadBadge extends JLabel {
        private int count = 0;

        UnreadBadge() {
            setFont(AppTheme.LABEL_SMALL);
            setForeground(AppTheme.onPrimary());
            setOpaque(false);
        }

        void setCount(int count) {
            this.count = count;
            setText(count > 0 ? (count > 99 ? "99+" : String.valueOf(count)) : "");
            setPreferredSize(count > 0 ? new Dimension(22, 18) : new Dimension(0, 18));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (count <= 0) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(AppTheme.primary());
            int h = getHeight();
            int w = Math.max(h, getWidth());
            g2.fillRoundRect(getWidth() - w, 0, w, h, h, h);
            g2.setColor(AppTheme.onPrimary());
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            String s = getText();
            int tx = getWidth() - w + (w - fm.stringWidth(s)) / 2;
            int ty = (h - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(s, tx, ty);
            g2.dispose();
        }
    }
}
