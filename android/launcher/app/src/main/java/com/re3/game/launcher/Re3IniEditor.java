package com.re3.game.launcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Line-based INI editor. Only the targeted value changes: comments, ordering, spacing,
 * unknown keys and line endings stay as they were. ISO-8859-1 keeps every byte intact.
 */
public final class Re3IniEditor {

    public static final class Key {
        public final String section, name;

        public Key(String section, String name) {
            this.section = section;
            this.name = name;
        }
    }

    private static final Charset CS = Charset.forName("ISO-8859-1");
    private static final Pattern SECTION = Pattern.compile("^\\s*\\[([^\\]]+)]\\s*$");
    private static final Pattern KEY = Pattern.compile("^(\\s*)([^=;#\\[\\s][^=]*?)(\\s*=\\s*)(.*)$");

    private final File file;
    private final List<String> lines = new ArrayList<>();
    private String eol = "\n";
    private boolean trailingEol = true;

    public Re3IniEditor(File file) {
        this.file = file;
    }

    /** Finds re3.ini in the game folder regardless of letter case. */
    public static Re3IniEditor forGameDir(File dir) {
        File[] children = dir.listFiles();
        if (children != null) {
            for (File f : children) if (f.getName().equalsIgnoreCase("re3.ini")) return new Re3IniEditor(f);
        }
        return new Re3IniEditor(new File(dir, "re3.ini"));
    }

    public Re3IniEditor load() throws IOException {
        lines.clear();
        if (!file.exists()) return this;
        String text = new String(readAll(file), CS);
        eol = text.contains("\r\n") ? "\r\n" : "\n";
        trailingEol = text.endsWith("\n");
        for (String s : text.split("\r?\n", -1)) lines.add(s);
        if (trailingEol && !lines.isEmpty() && lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return this;
    }

    /** Current value, or null if the key is not in the file. */
    public String get(Key k) {
        Loc loc = locate(k);
        if (loc.keyLine < 0) return null;
        Matcher m = KEY.matcher(lines.get(loc.keyLine));
        return m.matches() ? m.group(4).trim() : null;
    }

    /** Replaces the value in place, or adds the key (and section) when missing. */
    public void set(Key k, String value) {
        Loc loc = locate(k);
        if (loc.keyLine >= 0) {
            Matcher m = KEY.matcher(lines.get(loc.keyLine));
            if (m.matches()) lines.set(loc.keyLine, m.group(1) + m.group(2) + m.group(3) + value);
        } else if (loc.sectionEnd >= 0) {
            lines.add(loc.sectionEnd + 1, k.name + "=" + value);
        } else {
            if (!lines.isEmpty() && !lines.get(lines.size() - 1).trim().isEmpty()) lines.add("");
            lines.add("[" + k.section + "]");
            lines.add(k.name + "=" + value);
        }
    }

    public void save() throws IOException {
        File bak = backupFile();
        if (file.exists() && !bak.exists()) copy(file, bak); // one-time backup of the original
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) sb.append(eol);
            sb.append(lines.get(i));
        }
        if (trailingEol && !lines.isEmpty()) sb.append(eol);
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(sb.toString().getBytes(CS));
        }
    }

    public boolean hasBackup() {
        return backupFile().exists();
    }

    public void restoreBackup() throws IOException {
        copy(backupFile(), file);
    }

    private File backupFile() {
        return new File(file.getParentFile(), file.getName() + ".bak");
    }

    private static final class Loc {
        final int keyLine, sectionEnd;

        Loc(int keyLine, int sectionEnd) {
            this.keyLine = keyLine;
            this.sectionEnd = sectionEnd;
        }
    }

    private Loc locate(Key k) {
        boolean inSection = false;
        int keyLine = -1, sectionEnd = -1;
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Matcher s = SECTION.matcher(line);
            if (s.matches()) {
                inSection = s.group(1).trim().equalsIgnoreCase(k.section);
                if (inSection) sectionEnd = i;
                continue;
            }
            if (!inSection) continue;
            if (!line.trim().isEmpty()) sectionEnd = i;
            Matcher m = KEY.matcher(line);
            if (keyLine < 0 && m.matches() && m.group(2).trim().equalsIgnoreCase(k.name)) keyLine = i;
        }
        return new Loc(keyLine, sectionEnd);
    }

    private static byte[] readAll(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        }
    }

    private static void copy(File from, File to) throws IOException {
        try (InputStream in = new FileInputStream(from); OutputStream out = new FileOutputStream(to)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }
}
