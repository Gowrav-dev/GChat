package com.gchat.ui.panels;

import com.gchat.ui.AppTheme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Bottom compose bar with:
 * - Attach file button (📎)
 * - Multi-line text input (Segmented/Pill shaped)
 * - FAB Send button
 * - Enter = send, Shift+Enter = newline
 */
public class ComposeBar extends JPanel {

    public interface SendListener {
        void onSendText(String text);
        void onAttachFile();
    }

    private final JTextArea   input;
    private       SendListener listener;

    public ComposeBar() {
        setBackground(AppTheme.surfaceContainer());
        setLayout(new BorderLayout(12, 0));
        setBorder(BorderFactory.createCompoundBorder(
            new TopBorder(AppTheme.outlineVariant(), 1),
            new EmptyBorder(12, 20, 14, 20)
        ));

        // ── Attach button ──
        JButton attachBtn = buildIconButton("📎", "Attach file");
        attachBtn.addActionListener(e -> { if (listener != null) listener.onAttachFile(); });

        // ── Text input (pill-shaped) ──
        input = new JTextArea(1, 30);
        input.setFont(AppTheme.BODY_LARGE);
        input.setLineWrap(true);
        input.setWrapStyleWord(true);
        input.setBackground(AppTheme.surfaceContainerHighest());
        input.setForeground(AppTheme.onSurface());
        input.setCaretColor(AppTheme.primary());
        input.setBorder(new EmptyBorder(10, 18, 10, 18));

        // Enter sends, Shift+Enter = newline
        input.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "send");
        input.getInputMap().put(KeyStroke.getKeyStroke("shift ENTER"), "newline");
        input.getActionMap().put("send", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { doSend(); }
        });
        input.getActionMap().put("newline", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { input.append("\n"); }
        });

        // Wrap input in pill-border scroll pane
        JScrollPane inputScroll = new JScrollPane(input) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AppTheme.surfaceContainerHighest());
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),AppTheme.CORNER_FULL,AppTheme.CORNER_FULL));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        inputScroll.setBorder(new RoundedBorder(AppTheme.outlineVariant(), 1, AppTheme.CORNER_FULL));
        inputScroll.setOpaque(false);
        inputScroll.getViewport().setOpaque(false);
        inputScroll.getViewport().setBackground(AppTheme.surfaceContainerHighest());
        inputScroll.getHorizontalScrollBar().setVisible(false);

        // ── FAB Send button ──
        JButton sendFab = new JButton("➤") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Shadow
                g2.setColor(AppTheme.withAlpha(Color.BLACK, 50));
                g2.fillRoundRect(2, 4, getWidth()-2, getHeight()-4, 16, 16);
                // Fill
                Color fill = getModel().isRollover()
                        ? AppTheme.blend(AppTheme.primary(), Color.WHITE, 0.1f)
                        : AppTheme.primary();
                g2.setColor(fill);
                g2.fillRoundRect(0, 0, getWidth()-2, getHeight()-2, 16, 16);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        sendFab.setFont(new Font("Segoe UI Emoji", Font.BOLD, 18));
        sendFab.setForeground(AppTheme.onPrimary());
        sendFab.setPreferredSize(new Dimension(52, 52));
        sendFab.setBorderPainted(false);
        sendFab.setContentAreaFilled(false);
        sendFab.setFocusPainted(false);
        sendFab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        sendFab.addActionListener(e -> doSend());

        // ── Layout ──
        JPanel leftWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        leftWrap.setOpaque(false);
        leftWrap.add(attachBtn);

        JPanel rightWrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightWrap.setOpaque(false);
        rightWrap.add(sendFab);

        add(leftWrap,   BorderLayout.WEST);
        add(inputScroll,BorderLayout.CENTER);
        add(rightWrap,  BorderLayout.EAST);
    }

    // ─── Public API ───────────────────────────────────────────────────────
    public void setSendListener(SendListener l) { this.listener = l; }

    public void focusInput() { input.requestFocusInWindow(); }

    // ─── Internal ─────────────────────────────────────────────────────────
    private void doSend() {
        String text = input.getText().trim();
        if (!text.isEmpty() && listener != null) {
            listener.onSendText(text);
            input.setText("");
        }
    }

    private JButton buildIconButton(String icon, String tip) {
        JButton btn = new JButton(icon) {
            @Override protected void paintComponent(Graphics g) {
                if (getModel().isRollover()) {
                    Graphics2D g2 = (Graphics2D)g.create();
                    g2.setColor(AppTheme.withAlpha(AppTheme.onSurface(), 18));
                    g2.fillOval(0, 0, getWidth(), getHeight());
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        btn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        btn.setForeground(AppTheme.onSurfaceVariant());
        btn.setToolTipText(tip);
        btn.setPreferredSize(new Dimension(44, 44));
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ─── Border utilities ─────────────────────────────────────────────────
    private static class TopBorder extends EmptyBorder {
        private final Color c; private final int t;
        TopBorder(Color c, int t) { super(t,0,0,0); this.c=c; this.t=t; }
        public void paintBorder(Component cp, Graphics g, int x, int y, int w, int h) {
            g.setColor(c); g.fillRect(x, y, w, t);
        }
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
