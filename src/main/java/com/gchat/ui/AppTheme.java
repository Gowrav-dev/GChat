package com.gchat.ui;

import java.awt.*;

/**
 * GChat Material Design 3 Theme System.
 * Single source of truth for all colors, fonts, and spacing constants.
 * Supports Dark and Light modes with full M3 color role mapping.
 */
public final class AppTheme {

    private AppTheme() {}

    // ─── Current theme state ───────────────────────────────────────────────
    private static boolean dark = true;

    // ─── Accent swatch (user-customizable) ────────────────────────────────
    private static int accentIndex = 0;

    public static final Color[][] ACCENT_SWATCHES = {
        // { primary, onPrimary, primaryContainer, onPrimaryContainer }
        { new Color(0xD0BCFF), new Color(0x381E72), new Color(0x4F378B), new Color(0xEADDFF) }, // Purple (default)
        { new Color(0x80CBFF), new Color(0x003352), new Color(0x004A77), new Color(0xC8E6FF) }, // Blue
        { new Color(0x4CDAAC), new Color(0x003828), new Color(0x005141), new Color(0xA8F5DD) }, // Teal
        { new Color(0xA8D973), new Color(0x173800), new Color(0x285200), new Color(0xC3F08C) }, // Green
        { new Color(0xFFB955), new Color(0x462A00), new Color(0x633E00), new Color(0xFFDDB3) }, // Amber
        { new Color(0xFFB3B0), new Color(0x680008), new Color(0x930010), new Color(0xFFDAD6) }, // Red
    };

    // ─── Dark theme color roles ────────────────────────────────────────────
    private static final Color DK_SURFACE                  = new Color(0x141218);
    private static final Color DK_SURFACE_DIM              = new Color(0x141218);
    private static final Color DK_SURFACE_CONTAINER        = new Color(0x211F26);
    private static final Color DK_SURFACE_CONTAINER_LOW    = new Color(0x1D1B20);
    private static final Color DK_SURFACE_CONTAINER_HIGH   = new Color(0x2B2930);
    private static final Color DK_SURFACE_CONTAINER_HIGHEST= new Color(0x36343B);
    private static final Color DK_ON_SURFACE               = new Color(0xE6E1E5);
    private static final Color DK_ON_SURFACE_VARIANT       = new Color(0xCAC4D0);
    private static final Color DK_OUTLINE                  = new Color(0x938F99);
    private static final Color DK_OUTLINE_VARIANT          = new Color(0x49454F);
    private static final Color DK_INVERSE_SURFACE          = new Color(0xE6E1E5);
    private static final Color DK_INVERSE_ON_SURFACE       = new Color(0x322F35);
    private static final Color DK_SCRIM                    = new Color(0x000000);

    // ─── Light theme color roles ───────────────────────────────────────────
    private static final Color LT_SURFACE                  = new Color(0xFEF7FF);
    private static final Color LT_SURFACE_DIM              = new Color(0xDED8E1);
    private static final Color LT_SURFACE_CONTAINER        = new Color(0xF3EDF7);
    private static final Color LT_SURFACE_CONTAINER_LOW    = new Color(0xF7F2FA);
    private static final Color LT_SURFACE_CONTAINER_HIGH   = new Color(0xECE6F0);
    private static final Color LT_SURFACE_CONTAINER_HIGHEST= new Color(0xE6E0E9);
    private static final Color LT_ON_SURFACE               = new Color(0x1C1B1F);
    private static final Color LT_ON_SURFACE_VARIANT       = new Color(0x49454F);
    private static final Color LT_OUTLINE                  = new Color(0x79747E);
    private static final Color LT_OUTLINE_VARIANT          = new Color(0xCAC4D0);
    private static final Color LT_INVERSE_SURFACE          = new Color(0x322F35);
    private static final Color LT_INVERSE_ON_SURFACE       = new Color(0xF5EFF7);
    private static final Color LT_SCRIM                    = new Color(0x000000);

    // Light accent overrides (lighter primary for light mode)
    public static final Color[][] ACCENT_SWATCHES_LIGHT = {
        { new Color(0x6750A4), new Color(0xFFFFFF), new Color(0xEADDFF), new Color(0x21005D) },
        { new Color(0x006591), new Color(0xFFFFFF), new Color(0xC8E6FF), new Color(0x001E2C) },
        { new Color(0x006B56), new Color(0xFFFFFF), new Color(0xA8F5DD), new Color(0x00201A) },
        { new Color(0x3A6A00), new Color(0xFFFFFF), new Color(0xC3F08C), new Color(0x102000) },
        { new Color(0x7D5700), new Color(0xFFFFFF), new Color(0xFFDDB3), new Color(0x261A00) },
        { new Color(0xBA1A1A), new Color(0xFFFFFF), new Color(0xFFDAD6), new Color(0x410002) },
    };

    // ─── Typography Scale (M3) ─────────────────────────────────────────────
    public static final Font DISPLAY_LARGE   = loadFont("Roboto", Font.BOLD,  57);
    public static final Font DISPLAY_MEDIUM  = loadFont("Roboto", Font.BOLD,  45);
    public static final Font HEADLINE_LARGE  = loadFont("Roboto", Font.BOLD,  32);
    public static final Font HEADLINE_MEDIUM = loadFont("Roboto", Font.BOLD,  28);
    public static final Font HEADLINE_SMALL  = loadFont("Roboto", Font.BOLD,  24);
    public static final Font TITLE_LARGE     = loadFont("Roboto", Font.BOLD,  22);
    public static final Font TITLE_MEDIUM    = loadFont("Roboto", Font.BOLD,  16);
    public static final Font TITLE_SMALL     = loadFont("Roboto", Font.BOLD,  14);
    public static final Font BODY_LARGE      = loadFont("Roboto", Font.PLAIN, 16);
    public static final Font BODY_MEDIUM     = loadFont("Roboto", Font.PLAIN, 14);
    public static final Font BODY_SMALL      = loadFont("Roboto", Font.PLAIN, 12);
    public static final Font LABEL_LARGE     = loadFont("Roboto", Font.BOLD,  14);
    public static final Font LABEL_MEDIUM    = loadFont("Roboto", Font.BOLD,  12);
    public static final Font LABEL_SMALL     = loadFont("Roboto", Font.PLAIN, 11);

    // ─── Spacing constants ─────────────────────────────────────────────────
    public static final int SIDEBAR_WIDTH   = 300;
    public static final int CORNER_SMALL    = 8;
    public static final int CORNER_MEDIUM   = 12;
    public static final int CORNER_LARGE    = 16;
    public static final int CORNER_FULL     = 50;   // pill shape
    public static final int BUBBLE_RADIUS   = 18;
    public static final int AVATAR_SIZE_LG  = 48;
    public static final int AVATAR_SIZE_MD  = 40;
    public static final int AVATAR_SIZE_SM  = 32;

    // ─── Theme toggle ─────────────────────────────────────────────────────
    public static void setDark(boolean isDark)    { dark = isDark; }
    public static boolean isDark()                { return dark; }
    public static void setAccentIndex(int index)  { accentIndex = Math.max(0, Math.min(5, index)); }
    public static int getAccentIndex()            { return accentIndex; }

    // ─── Color accessors ──────────────────────────────────────────────────
    public static Color primary()             { return swatch()[0]; }
    public static Color onPrimary()           { return swatch()[1]; }
    public static Color primaryContainer()    { return swatch()[2]; }
    public static Color onPrimaryContainer()  { return swatch()[3]; }

    public static Color surface()                  { return dark ? DK_SURFACE : LT_SURFACE; }
    public static Color surfaceDim()               { return dark ? DK_SURFACE_DIM : LT_SURFACE_DIM; }
    public static Color surfaceContainer()         { return dark ? DK_SURFACE_CONTAINER : LT_SURFACE_CONTAINER; }
    public static Color surfaceContainerLow()      { return dark ? DK_SURFACE_CONTAINER_LOW : LT_SURFACE_CONTAINER_LOW; }
    public static Color surfaceContainerHigh()     { return dark ? DK_SURFACE_CONTAINER_HIGH : LT_SURFACE_CONTAINER_HIGH; }
    public static Color surfaceContainerHighest()  { return dark ? DK_SURFACE_CONTAINER_HIGHEST : LT_SURFACE_CONTAINER_HIGHEST; }
    public static Color onSurface()                { return dark ? DK_ON_SURFACE : LT_ON_SURFACE; }
    public static Color onSurfaceVariant()         { return dark ? DK_ON_SURFACE_VARIANT : LT_ON_SURFACE_VARIANT; }
    public static Color outline()                  { return dark ? DK_OUTLINE : LT_OUTLINE; }
    public static Color outlineVariant()           { return dark ? DK_OUTLINE_VARIANT : LT_OUTLINE_VARIANT; }
    public static Color inverseSurface()           { return dark ? DK_INVERSE_SURFACE : LT_INVERSE_SURFACE; }
    public static Color inverseOnSurface()         { return dark ? DK_INVERSE_ON_SURFACE : LT_INVERSE_ON_SURFACE; }

    // ─── Utility methods ──────────────────────────────────────────────────

    /** Returns accent swatch for current mode. */
    private static Color[] swatch() {
        return dark ? ACCENT_SWATCHES[accentIndex] : ACCENT_SWATCHES_LIGHT[accentIndex];
    }

    /** Returns color with modified alpha channel (0–255). */
    public static Color withAlpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    /** Linearly blends two colors. t=0 returns a, t=1 returns b. */
    public static Color blend(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int)(a.getRed()   + (b.getRed()   - a.getRed())   * t);
        int g = (int)(a.getGreen() + (b.getGreen() - a.getGreen()) * t);
        int bl = (int)(a.getBlue()  + (b.getBlue()  - a.getBlue())  * t);
        return new Color(r, g, bl);
    }

    /** Generates a deterministic avatar background color from a name string. */
    public static Color avatarColorFor(String name) {
        Color[] palette = {
            new Color(0x6750A4), new Color(0x006591), new Color(0x006B56),
            new Color(0x3A6A00), new Color(0x7D5700), new Color(0xBA1A1A),
            new Color(0x7B3F00), new Color(0x004D6B)
        };
        return palette[Math.abs(name.hashCode()) % palette.length];
    }

    /** Returns relative time string ("just now", "2m ago", "Yesterday"). */
    public static String relativeTime(long epochMillis) {
        long diff = System.currentTimeMillis() - epochMillis;
        if (diff < 60_000)      return "just now";
        if (diff < 3_600_000)   return (diff / 60_000) + "m ago";
        if (diff < 86_400_000)  return (diff / 3_600_000) + "h ago";
        return "Yesterday";
    }

    /** Formats file size as human-readable string. */
    public static String formatFileSize(long bytes) {
        if (bytes < 1024)          return bytes + " B";
        if (bytes < 1_048_576)     return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1_073_741_824) return String.format("%.1f MB", bytes / 1_048_576.0);
        return String.format("%.1f GB", bytes / 1_073_741_824.0);
    }

    private static Font loadFont(String family, int style, int size) {
        return new Font(family, style, size);
    }
}
