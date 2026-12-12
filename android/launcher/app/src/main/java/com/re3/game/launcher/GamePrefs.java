package com.re3.game.launcher;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import java.io.File;

/** Remembers the game folder chosen in the settings screen; falls back to the built-in default. */
public final class GamePrefs {
    private static final String FILE = "launcher";
    private static final String KEY_DIR = "game_dir";

    private GamePrefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Saved folder, or "<internal storage>/<defaultFolderName>" when none was chosen. */
    public static File gameDir(Context c, String defaultFolderName) {
        String saved = sp(c).getString(KEY_DIR, null);
        if (saved != null && !saved.isEmpty()) return new File(saved);
        return new File(Environment.getExternalStorageDirectory(), defaultFolderName);
    }

    public static void setGameDir(Context c, File dir) {
        sp(c).edit().putString(KEY_DIR, dir.getAbsolutePath()).apply();
    }
}
