package com.re3.game.launcher;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Verifies that a folder looks like a PC GTA III install (folder names compared case-insensitively). */
public final class GameFolderChecker {

    public static final List<String> DEFAULT_REQUIRED =
            Arrays.asList("models", "data", "anim", "audio", "text");

    public static final class Result {
        public final boolean readable;
        public final List<String> missing;

        Result(boolean readable, List<String> missing) {
            this.readable = readable;
            this.missing = missing;
        }

        public boolean ok() {
            return readable && missing.isEmpty();
        }

        public String describe() {
            if (!readable) return "Folder cannot be read. Check that it exists and storage access is granted.";
            if (missing.isEmpty()) return "Folder looks good.";
            return "Missing folders: " + join(missing);
        }

        private static String join(List<String> l) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < l.size(); i++) sb.append(i == 0 ? "" : ", ").append(l.get(i));
            return sb.toString();
        }
    }

    public Result check(File dir) {
        File[] children = dir.listFiles();
        if (children == null) return new Result(false, new ArrayList<>(DEFAULT_REQUIRED));
        Set<String> present = new HashSet<>();
        for (File f : children) if (f.isDirectory()) present.add(f.getName().toLowerCase(Locale.ROOT));
        List<String> missing = new ArrayList<>();
        for (String r : DEFAULT_REQUIRED) if (!present.contains(r)) missing.add(r);
        return new Result(true, missing);
    }
}
