package com.gchat.ui.cells;

import com.gchat.mesh.Message;
import com.gchat.translate.TranslationEngine;
import com.gchat.ui.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Custom message bubble component. A properly named JComponent (not anonymous)
 * that renders a single chat message with:
 * - Rounded card with directional tail nub
 * - Sender name (received messages only)
 * - Body text with proper HTML word-wrap
 * - Timestamp + status icons (hover to reveal)
 * - Inline translate button for foreign-language messages
 */
public class MessageBubble extends JPanel {

    private static final DateTimeFormatter TIME_FMT =
            DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private static final int TAIL_W = 8, TAIL_H = 12;

    private final Message  msg;
    private final boolean  isSelf;
    private       boolean  translated = false;
    private       String   bodyText;

    // Sub-components
    private final JLabel   bodyLabel;
    private final JLabel   metaLabel;
    private       JButton  translateBtn;

    public MessageBubble(Message msg, boolean isSelf) {
        this.msg    = msg;
        this.isSelf = isSelf;
        this.bodyText = msg.getEncryptedPayload() != null ? msg.getEncryptedPayload() : "";

        setOpaque(false);
        setLayout(new BorderLayout(0, 0));

        // ── Outer alignment wrapper ──
        JPanel aligner = new JPanel(new FlowLayout(isSelf ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
        aligner.setOpaque(false);

        // ── Avatar (received only) ──
        if (!isSelf) {
            JComponent av = buildAvatar(msg.getSenderName());
            aligner.add(av);
            aligner.add(Box.createHorizontalStrut(6));
        }

        // ── Bubble card ──
        JPanel bubble = new BubbleCard();
        bubble.setLayout(new BorderLayout(0, 4));
        bubble.setBorder(new EmptyBorder(10, 14, 8, 14));
        bubble.setMaximumSize(new Dimension(520, Integer.MAX_VALUE));

        // Sender name row (received only)
        if (!isSelf && !"System".equals(msg.getSenderName())) {
            JLabel senderLabel = new JLabel(msg.getSenderName());
            senderLabel.setFont(AppTheme.LABEL_LARGE);
            senderLabel.setForeground(AppTheme.avatarColorFor(msg.getSenderName()));
            bubble.add(senderLabel, BorderLayout.NORTH);
        }

        // Body text
        bodyLabel = new JLabel();
        bodyLabel.setFont(AppTheme.BODY_MEDIUM);
        bodyLabel.setVerticalAlignment(SwingConstants.TOP);
        updateBodyLabel();
        bubble.add(bodyLabel, BorderLayout.CENTER);

        // Footer: timestamp + optional translate
        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.setOpaque(false);

        metaLabel = new JLabel(buildMeta());
        metaLabel.setFont(AppTheme.LABEL_SMALL);
        metaLabel.setForeground(AppTheme.withAlpha(
                isSelf ? AppTheme.onPrimaryContainer() : AppTheme.onSurfaceVariant(), 180));
        footer.add(metaLabel, BorderLayout.EAST);

        // Translate button (hidden for English or self messages)
        if (!isSelf && !bodyText.startsWith("Received file:")) {
            String lang = TranslationEngine.detectLanguage(bodyText);
            if (!"en".equals(lang)) {
                translateBtn = buildTranslateButton(lang.toUpperCase());
                footer.add(translateBtn, BorderLayout.WEST);
            }
        }

        bubble.add(footer, BorderLayout.SOUTH);
        aligner.add(bubble);

        if (isSelf) {
            aligner.add(Box.createHorizontalStrut(4));
        }

        add(aligner, BorderLayout.CENTER);
        setBorder(new EmptyBorder(3, isSelf ? 60 : 12, 3, isSelf ? 12 : 60));
    }

    private void updateBodyLabel() {
        String html = "<html><body style='width:380px; font-family:Roboto,Segoe UI,Arial; font-size:9px;'>"
                + escHtml(bodyText) + "</body></html>";
        bodyLabel.setText(html);
        Color fg = isSelf ? AppTheme.onPrimaryContainer() : AppTheme.onSurface();
        bodyLabel.setForeground(fg);
    }

    private String buildMeta() {
        String time = TIME_FMT.format(Instant.ofEpochMilli(msg.getTimestamp()));
        if (isSelf) {
            return time + "  ✓✓";
        }
        return time;
    }

    private JButton buildTranslateButton(String fromLang) {
        JButton btn = new JButton("Translate from " + fromLang + " 🌐");
        btn.setFont(AppTheme.LABEL_SMALL);
        btn.setForeground(AppTheme.primary());
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(0, 0, 0, 0));
        btn.addActionListener(e -> {
            if (!translated) {
                bodyText = TranslationEngine.translateToEnglish(bodyText);
                translated = true;
                updateBodyLabel();
                btn.setText("✓ Translated");
                btn.setEnabled(false);
                revalidate();
                repaint();
            }
        });
        return btn;
    }

    private JComponent buildAvatar(String name) {
        return new JComponent() {
            {
                int s = AppTheme.AVATAR_SIZE_SM;
                setPreferredSize(new Dimension(s, s));
                setMinimumSize(new Dimension(s, s));
                setOpaque(false);
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int s = AppTheme.AVATAR_SIZE_SM;
                g2.setColor(AppTheme.avatarColorFor(name));
                g2.fillOval(0, 0, s, s);
                g2.setColor(Color.WHITE);
                g2.setFont(AppTheme.LABEL_MEDIUM);
                FontMetrics fm = g2.getFontMetrics();
                String ch = name.isEmpty() ? "?" : name.substring(0,1).toUpperCase();
                g2.drawString(ch, (s - fm.stringWidth(ch))/2, (s - fm.getHeight())/2 + fm.getAscent());
                g2.dispose();
            }
        };
    }

    private String escHtml(String s) {
        if (s == null) return "";
        return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
                .replace("\n","<br>").replace("  ","&nbsp;&nbsp;");
    }

    // ─── Custom painted bubble card ────────────────────────────────────────
    private class BubbleCard extends JPanel {
        BubbleCard() { setOpaque(false); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg = isSelf ? AppTheme.primaryContainer() : AppTheme.surfaceContainerHigh();
            int r = AppTheme.BUBBLE_RADIUS;
            int w = getWidth(), h = getHeight();

            // Main rounded rect
            g2.setColor(bg);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, r, r));

            // Tail nub
            g2.setColor(bg);
            if (isSelf) {
                // Right tail
                int[] xp = { w - 1, w + TAIL_W, w - 1 };
                int[] yp = { 10, 10 + TAIL_H / 2, 10 + TAIL_H };
                g2.fillPolygon(xp, yp, 3);
            } else {
                // Left tail
                int[] xp = { 1, -TAIL_W, 1 };
                int[] yp = { 10, 10 + TAIL_H / 2, 10 + TAIL_H };
                g2.fillPolygon(xp, yp, 3);
            }

            g2.dispose();
        }
    }
}
