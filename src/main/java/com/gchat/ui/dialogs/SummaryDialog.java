package com.gchat.ui.dialogs;

import com.gchat.mesh.Message;
import com.gchat.summary.SummaryEngine;
import com.gchat.ui.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * Dialog that displays the TF-IDF summary rollup for a channel's
 * unread messages in a clean, formatted list.
 */
public class SummaryDialog extends JDialog {

    public SummaryDialog(Window owner, List<Message> messages) {
        super(owner, "Conversation Summary", ModalityType.APPLICATION_MODAL);
        setSize(500, 420);
        setLocationRelativeTo(owner);
        setResizable(true);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(AppTheme.surfaceContainerHigh());
        root.setBorder(new EmptyBorder(24, 28, 20, 28));

        // Title
        JLabel title = new JLabel("📋  Conversation Summary");
        title.setFont(AppTheme.HEADLINE_SMALL);
        title.setForeground(AppTheme.onSurface());

        JLabel subtitle = new JLabel("Key points from " + messages.size() + " messages (TF-IDF)");
        subtitle.setFont(AppTheme.BODY_SMALL);
        subtitle.setForeground(AppTheme.onSurfaceVariant());
        subtitle.setBorder(new EmptyBorder(4, 0, 16, 0));

        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 0, 2));
        headerPanel.setOpaque(false);
        headerPanel.add(title);
        headerPanel.add(subtitle);

        // Summary content
        String summary = SummaryEngine.generateSummary(messages, 6);

        JPanel summaryPanel = new JPanel();
        summaryPanel.setLayout(new BoxLayout(summaryPanel, BoxLayout.Y_AXIS));
        summaryPanel.setBackground(AppTheme.surfaceContainer());
        summaryPanel.setBorder(new EmptyBorder(12, 16, 12, 16));

        for (String line : summary.split("\n")) {
            if (line.trim().isEmpty() || line.startsWith("Summary Rollup:") || line.startsWith("Key points:")) continue;
            String cleaned = line.replaceFirst("^•\\s*", "").trim();
            if (cleaned.isEmpty()) continue;

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
            row.setBorder(new EmptyBorder(6, 0, 6, 0));

            // Bullet
            JLabel bullet = new JLabel("•");
            bullet.setFont(AppTheme.TITLE_MEDIUM);
            bullet.setForeground(AppTheme.primary());
            bullet.setVerticalAlignment(SwingConstants.TOP);
            bullet.setBorder(new EmptyBorder(0, 0, 0, 8));

            // Content
            JLabel content = new JLabel("<html><body style='width:360px'>" +
                    cleaned.replace("**", "") + "</body></html>");
            content.setFont(AppTheme.BODY_MEDIUM);
            content.setForeground(AppTheme.onSurface());

            row.add(bullet,  BorderLayout.WEST);
            row.add(content, BorderLayout.CENTER);
            summaryPanel.add(row);
        }

        JScrollPane scroll = new JScrollPane(summaryPanel);
        scroll.setBorder(null);
        scroll.setBackground(AppTheme.surfaceContainer());
        scroll.getViewport().setBackground(AppTheme.surfaceContainer());

        // Close button
        JButton closeBtn = new JButton("Close");
        closeBtn.setFont(AppTheme.LABEL_LARGE);
        closeBtn.setForeground(AppTheme.primary());
        closeBtn.setBorderPainted(false);
        closeBtn.setContentAreaFilled(false);
        closeBtn.setFocusPainted(false);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addActionListener(e -> dispose());

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        btnRow.setOpaque(false);
        btnRow.add(closeBtn);

        root.add(headerPanel, BorderLayout.NORTH);
        root.add(scroll,      BorderLayout.CENTER);
        root.add(btnRow,      BorderLayout.SOUTH);

        setContentPane(root);
    }
}
