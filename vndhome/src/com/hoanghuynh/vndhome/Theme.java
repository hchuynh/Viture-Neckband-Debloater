package com.hoanghuynh.vndhome;

import android.content.Context;

/**
 * Colour themes. VND Purple (default) uses the maintainer's purple; Classic Blue matches the stock
 * taskbar (pill #263054). Settings › Theme switches between them and the change applies at once.
 */
final class Theme {
    static final int PURPLE = 0, BLUE = 1;
    static final String[] NAMES = {"VND Purple", "Classic Blue"};

    // popup, panel, button, track, text, dim text, accent (CTA), text on accent, hover tint, switch off, switch knob
    static final int[][] PALETTES = {
        {0xFF1A0838, 0xF01A0838, 0xFF34135E, 0xFF26104A, 0xFFF4EAF8, 0xFFC3AED6, 0xFFD94BA8, 0xFF1A0530, 0xFFF0A6D6, 0xFF4A2A70, 0xFFF9F2FC},
        {0xFF151A2E, 0xF0151A2E, 0xFF263054, 0xFF1C2340, 0xFFE8ECF8, 0xFFA9B2CF, 0xFF6F8CFF, 0xFF0F1426, 0xFF9FB3FF, 0xFF3A4366, 0xFFF4F6FC},
    };

    /** The saved theme; anything unknown falls back to the default. */
    static int saved(Context c) { return valid(Prefs.getInt(c, Prefs.THEME, PURPLE)); }

    static int valid(int t) { return t == BLUE ? BLUE : PURPLE; }

    static void apply(int t) {
        int[] p = PALETTES[valid(t)];
        ControlService.POPUP = p[0]; ControlService.PANEL = p[1];
        ControlService.BUTTON = p[2]; ControlService.PILL = p[2]; ControlService.TRACK = p[3];
        ControlService.FG = p[4]; ControlService.DIM = p[5];
        ControlService.ACCENT = p[6]; ControlService.ON_ACCENT = p[7]; ControlService.HOVER = p[8];
        Toggle.OFF = p[9]; Toggle.KNOB = p[10];
    }

    private Theme() { }
}
