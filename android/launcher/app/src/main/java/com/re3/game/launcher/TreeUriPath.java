package com.re3.game.launcher;

import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;

import java.io.File;

/** Converts a folder-picker (SAF) tree URI to a real path; native re3 needs a plain path. */
public final class TreeUriPath {
    private TreeUriPath() {}

    public static File toFile(Uri uri) {
        String docId;
        try {
            docId = DocumentsContract.getTreeDocumentId(uri);
        } catch (IllegalArgumentException e) {
            return null;
        }
        int split = docId.indexOf(':');
        if (split < 0) return null;
        String volume = docId.substring(0, split);
        String relative = docId.substring(split + 1);
        File root = volume.equalsIgnoreCase("primary")
                ? Environment.getExternalStorageDirectory()
                : new File("/storage/" + volume); // SD card / USB volume
        return relative.isEmpty() ? root : new File(root, relative);
    }
}
