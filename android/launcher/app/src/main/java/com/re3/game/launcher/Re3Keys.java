package com.re3.game.launcher;

import com.re3.game.launcher.Re3IniEditor.Key;

/** re3.ini keys the launcher edits. Names and sections match core/re3.cpp (LoadINISettings). */
public final class Re3Keys {
    private Re3Keys() {}

    public static final Key WIDTH = new Key("VideoMode", "Width");
    public static final Key HEIGHT = new Key("VideoMode", "Height");
    public static final Key DRAW_DISTANCE = new Key("Display", "DrawDistance"); // float, 0.8 - 1.8
    public static final Key FRAME_LIMITER = new Key("Graphics", "FrameLimiter"); // 0/1, cap is 30 FPS
    public static final Key TRAILS = new Key("Graphics", "Trails");              // 0/1, motion blur trails
}
