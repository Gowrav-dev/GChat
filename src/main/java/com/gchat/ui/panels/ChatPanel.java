package com.gchat.ui.panels;

import com.gchat.mesh.Message;
import com.gchat.summary.SummaryEngine;
import com.gchat.ui.AppTheme;
import com.gchat.ui.cells.MessageBubble;
import com.gchat.ui.dialogs.SummaryDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.AdjustmentEvent;
import java.awt.event.AdjustmentListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The main chat content area. Uses CardLayout to maintain one cached
 * panel per channel — switching channels never re-renders old messages.
 *
 * Each channel panel contains:
 * - A scrollable BoxLayout messages column
 * - A "scroll to bottom" FAB that appears when user scrolls up
 * - An unread summary banner
 */
public class ChatPanel extends JPanel {

    // ─── Per-channel state ────────────────────────────────────────────────
    private static class ChannelPane {
        final JPanel        messagesPanel;
        final JScrollPane   scroll;
        final List<Message> unreadMessages = new ArrayList<>();
        boolean             atBottom = true;

        ChannelPane(JPanel mp, JScrollPane sc) {
            this.messagesPanel = mp;
            this.scroll        = sc;
        }
    }

    private final String              localNodeId;
    private final CardLayout          cardLayout   = new CardLayout();
    private final JPanel              cardHost     = new JPanel(cardLayout);
    private final Map<String, ChannelPane> panes   = new HashMap<>();
    private       String              activeChannel = "";

    // ─── Summary banner (top of chat, shared) ─────────────────────────────
    private final JPanel  summaryBanner;
    private final JLabel  summaryLabel;

    // ─── File transfer toast area ─────────────────────────────────────────
    private final JPanel              toastPanel   = new JPanel();
    private final Map<String, JProgressBar> transferBars = new HashMap<>();

    public ChatPanel(String localNodeId) {
        this.localNodeId = localNodeId;
        setLayout(new BorderLayout(0, 0));
        setBackground(AppTheme.surface());

        // Summary banner
        summaryBanner = buildSummaryBanner();
        summaryLabel  = (JLabel) ((BorderLayout)summaryBanner.getLayout())
                            .getLayoutComponent(BorderLayout.CENTER);

        // Toast panel for file transfers
        toastPanel.setLayout(new BoxLayout(toastPanel, BoxLayout.Y_AXIS));
        toastPanel.setBackground(AppTheme.surfaceContainerHigh());
        toastPanel.setVisible(false);

        JPanel northArea = new JPanel(new BorderLayout());
        northArea.setOpaque(false);
        northArea.add(summaryBanner, BorderLayout.NORTH);

        cardHost.setBackground(AppTheme.surface());

        JPanel southArea = new JPanel(new BorderLayout());
        southArea.setOpaque(false);
        southArea.add(toastPanel, BorderLayout.CENTER);

        add(northArea,  BorderLayout.NORTH);
        add(cardHost,   BorderLayout.CENTER);
        add(southArea,  BorderLayout.SOUTH);

        // Create default global channel pane
        ensurePane("#mesh-global");
    }

    // ─── Public API ───────────────────────────────────────────────────────

    /** Switch to the given channel, creating its pane if needed. */
    public void switchToChannel(String channel) {
        ensurePane(channel);
        activeChannel = channel;
        cardLayout.show(cardHost, channel);

        // Clear unread for this channel
        ChannelPane pane = panes.get(channel);
        if (pane != null) {
            pane.unreadMessages.clear();
            summaryBanner.setVisible(false);
        }
        scrollToBottom(channel);
    }

    /** Append a message to the correct channel pane. */
    public void addMessage(Message msg, boolean isSelf) {
        String channel = resolveChannel(msg, isSelf);
        ensurePane(channel);
        ChannelPane pane = panes.get(channel);

        SwingUtilities.invokeLater(() -> {
            MessageBubble bubble = new MessageBubble(msg, isSelf);
            pane.messagesPanel.add(bubble);
            pane.messagesPanel.add(Box.createVerticalStrut(2));
            pane.messagesPanel.revalidate();
            pane.messagesPanel.repaint();

            if (channel.equals(activeChannel)) {
                scrollToBottom(channel);
            } else {
                pane.unreadMessages.add(msg);
            }
        });
    }

    /** Updates file transfer progress in the toast panel. */
    public void updateFileProgress(String fileName, int progress, String status) {
        SwingUtilities.invokeLater(() -> {
            JProgressBar bar = transferBars.computeIfAbsent(fileName, k -> {
                JPanel row = new JPanel(new BorderLayout(10, 0));
                row.setOpaque(false);
                row.setBorder(new EmptyBorder(6, 16, 6, 16));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
                JLabel lbl = new JLabel(fileName);
                lbl.setFont(AppTheme.LABEL_MEDIUM);
                lbl.setForeground(AppTheme.onSurface());
                JProgressBar pb = new JProgressBar(0, 100);
                pb.setStringPainted(true);
                pb.setFont(AppTheme.LABEL_SMALL);
                pb.setForeground(AppTheme.primary());
                row.add(lbl, BorderLayout.WEST);
                row.add(pb, BorderLayout.CENTER);
                toastPanel.add(row);
                toastPanel.setVisible(true);
                return pb;
            });
            bar.setValue(progress);
            bar.setString(status + " " + progress + "%");
            if (progress >= 100 || status.contains("Failed") || status.contains("Error")) {
                new Thread(() -> {
                    try { Thread.sleep(3500); } catch (InterruptedException ignored) {}
                    SwingUtilities.invokeLater(() -> {
                        Container row = bar.getParent();
                        if (row != null) toastPanel.remove(row);
                        transferBars.remove(fileName);
                        if (transferBars.isEmpty()) toastPanel.setVisible(false);
                        toastPanel.revalidate(); toastPanel.repaint();
                    });
                }).start();
            }
            toastPanel.revalidate(); toastPanel.repaint();
        });
    }

    /** Returns unread count for a given channel. */
    public int getUnreadCount(String channel) {
        ChannelPane p = panes.get(channel);
        return p == null ? 0 : p.unreadMessages.size();
    }

    // ─── Internal helpers ─────────────────────────────────────────────────

    private void ensurePane(String channel) {
        if (panes.containsKey(channel)) return;

        // Messages container
        JPanel msgPanel = new JPanel();
        msgPanel.setLayout(new BoxLayout(msgPanel, BoxLayout.Y_AXIS));
        msgPanel.setBackground(AppTheme.surface());
        msgPanel.setBorder(new EmptyBorder(16, 12, 16, 12));

        JScrollPane scroll = new JScrollPane(msgPanel);
        scroll.setBorder(null);
        scroll.setBackground(AppTheme.surface());
        scroll.getViewport().setBackground(AppTheme.surface());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.getHorizontalScrollBar().setVisible(false);

        ChannelPane pane = new ChannelPane(msgPanel, scroll);

        // Track whether user is at bottom
        scroll.getVerticalScrollBar().addAdjustmentListener(e -> {
            JScrollBar sb = scroll.getVerticalScrollBar();
            pane.atBottom = (sb.getValue() + sb.getVisibleAmount()) >= sb.getMaximum() - 10;
        });

        panes.put(channel, pane);
        cardHost.add(scroll, channel);
    }

    private void scrollToBottom(String channel) {
        ChannelPane pane = panes.get(channel);
        if (pane == null) return;
        SwingUtilities.invokeLater(() -> {
            JScrollBar sb = pane.scroll.getVerticalScrollBar();
            sb.setValue(sb.getMaximum());
        });
    }

    /**
     * Resolves which channel key to use for a message.
     * Group messages use their channel field.
     * DM messages are keyed by the other party's name.
     */
    private String resolveChannel(Message msg, boolean isSelf) {
        if ("#mesh-global".equals(msg.getChannel())) return "#mesh-global";
        // For DMs: use the other person's name as channel key
        return isSelf ? msg.getChannel() : msg.getSenderName();
    }

    // ─── Summary banner ───────────────────────────────────────────────────

    private JPanel buildSummaryBanner() {
        JPanel banner = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setColor(AppTheme.primaryContainer());
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(new EmptyBorder(10, 20, 10, 20));

        JLabel lbl = new JLabel("You have unread messages.");
        lbl.setFont(AppTheme.BODY_MEDIUM);
        lbl.setForeground(AppTheme.onPrimaryContainer());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);

        JButton summarize = buildTextButton("Summarize", AppTheme.onPrimaryContainer());
        summarize.addActionListener(e -> showSummaryFor(activeChannel));

        JButton dismiss = buildTextButton("Dismiss", AppTheme.onPrimaryContainer());
        dismiss.addActionListener(e -> {
            ChannelPane p = panes.get(activeChannel);
            if (p != null) p.unreadMessages.clear();
            banner.setVisible(false);
        });

        btns.add(summarize);
        btns.add(dismiss);

        banner.add(lbl, BorderLayout.CENTER);
        banner.add(btns, BorderLayout.EAST);
        banner.setVisible(false);
        return banner;
    }

    private void showSummaryFor(String channel) {
        ChannelPane pane = panes.get(channel);
        if (pane == null || pane.unreadMessages.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No unread messages to summarize.",
                    "Summary", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        SummaryDialog dlg = new SummaryDialog(
                SwingUtilities.getWindowAncestor(this), pane.unreadMessages);
        dlg.setVisible(true);
        pane.unreadMessages.clear();
        summaryBanner.setVisible(false);
    }

    private JButton buildTextButton(String text, Color fg) {
        JButton btn = new JButton(text);
        btn.setFont(AppTheme.LABEL_LARGE);
        btn.setForeground(fg);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(4, 8, 4, 8));
        return btn;
    }
}
