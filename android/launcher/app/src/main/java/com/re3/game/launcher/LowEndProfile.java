package com.re3.game.launcher;

/**
 * Cheap-to-run settings for weak GPUs. Deliberately does not touch the resolution: re3 picks the
 * largest video mode not bigger than Width/Height, and a value below every mode the device exposes
 * makes startup fail, so the resolution stays a manual, opt-in field.
 */
public final class LowEndProfile {
    private LowEndProfile() {}

    public static final float DRAW_DISTANCE = 0.8f; // lowest value the in-game slider allows
    public static final boolean TRAILS = false;
    public static final boolean FRAME_LIMITER = true; // engine caps at 30 FPS when on
}
