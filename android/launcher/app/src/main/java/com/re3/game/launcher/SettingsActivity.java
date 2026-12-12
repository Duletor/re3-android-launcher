package com.re3.game.launcher;

import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.re3.game.GameActivity;
import com.re3.game.R;

import java.io.File;
import java.io.IOException;
import java.util.Locale;

/**
 * Separate "re3 Settings" icon. It never starts the game itself: GameActivity's class doc explains
 * that starting it from another activity makes SDL2 hang on Android 15/16, so the game is always
 * opened from its own icon and simply reads what is saved here.
 */
public class SettingsActivity extends AppCompatActivity {

    private final GameFolderChecker checker = new GameFolderChecker();

    private TextView pathView, statusView;
    private EditText widthEt, heightEt, drawEt;
    private CheckBox limiterCb, trailsCb;
    private Button presetBtn, saveBtn, restoreBtn;

    private final ActivityResultLauncher<Uri> folderPicker = registerForActivityResult(
            new ActivityResultContracts.OpenDocumentTree(), uri -> {
                if (uri == null) return;
                File dir = TreeUriPath.toFile(uri);
                if (dir == null) toast("Could not resolve that folder to a path");
                else GamePrefs.setGameDir(this, dir);
                refresh();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_launcher_settings);

        pathView = findViewById(R.id.pathView);
        statusView = findViewById(R.id.statusView);
        widthEt = findViewById(R.id.widthEt);
        heightEt = findViewById(R.id.heightEt);
        drawEt = findViewById(R.id.drawEt);
        limiterCb = findViewById(R.id.limiterCb);
        trailsCb = findViewById(R.id.trailsCb);
        presetBtn = findViewById(R.id.presetBtn);
        saveBtn = findViewById(R.id.saveBtn);
        restoreBtn = findViewById(R.id.restoreBtn);

        findViewById(R.id.chooseBtn).setOnClickListener(v -> pickFolder());
        presetBtn.setOnClickListener(v -> applyLowEndPreset());
        saveBtn.setOnClickListener(v -> save());
        restoreBtn.setOnClickListener(v -> restore());
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh(); // also picks up a permission granted in system settings
    }

    private File gameDir() {
        return GamePrefs.gameDir(this, GameActivity.GAME_FOLDER_NAME);
    }

    private void pickFolder() {
        if (!StorageAccess.isGranted(this)) {
            toast("Grant storage access, then tap Select folder again");
            StorageAccess.request(this);
            return;
        }
        folderPicker.launch(null);
    }

    private void refresh() {
        File dir = gameDir();
        boolean granted = StorageAccess.isGranted(this);
        pathView.setText(dir.getPath());

        boolean usable = granted && dir.isDirectory();
        presetBtn.setEnabled(usable);
        saveBtn.setEnabled(usable);
        restoreBtn.setEnabled(usable);

        if (!granted) {
            setStatus("Storage access not granted. Tap Select folder to allow it.", Color.RED);
        } else {
            GameFolderChecker.Result r = checker.check(dir);
            setStatus(r.describe(), r.ok() ? Color.rgb(0, 130, 0) : Color.RED);
            if (usable) loadIni(dir);
        }
    }

    private void loadIni(File dir) {
        Re3IniEditor ini;
        try {
            ini = Re3IniEditor.forGameDir(dir).load();
        } catch (IOException e) {
            return;
        }
        widthEt.setText(orEmpty(ini.get(Re3Keys.WIDTH)));
        heightEt.setText(orEmpty(ini.get(Re3Keys.HEIGHT)));
        drawEt.setText(orEmpty(ini.get(Re3Keys.DRAW_DISTANCE)));
        // Missing key = engine default (on), so only an explicit 0 unchecks.
        limiterCb.setChecked(!"0".equals(ini.get(Re3Keys.FRAME_LIMITER)));
        trailsCb.setChecked(!"0".equals(ini.get(Re3Keys.TRAILS)));
    }

    /** Fills the fields only; the user still taps Save. Resolution is left alone on purpose. */
    private void applyLowEndPreset() {
        drawEt.setText(String.format(Locale.US, "%.1f", LowEndProfile.DRAW_DISTANCE));
        trailsCb.setChecked(LowEndProfile.TRAILS);
        limiterCb.setChecked(LowEndProfile.FRAME_LIMITER);
        toast("Low-end preset filled in. Tap Save settings to apply.");
    }

    private void save() {
        File dir = gameDir();
        String w = widthEt.getText().toString().trim();
        String h = heightEt.getText().toString().trim();
        String dd = drawEt.getText().toString().trim().replace(',', '.');

        if (w.isEmpty() != h.isEmpty()) {
            toast("Set both width and height, or leave both empty");
            return;
        }
        if (!w.isEmpty() && (parsePositive(w) <= 0 || parsePositive(h) <= 0)) {
            toast("Width and height must be positive numbers");
            return;
        }
        float draw = 0;
        if (!dd.isEmpty()) {
            try {
                draw = Float.parseFloat(dd);
            } catch (NumberFormatException e) {
                draw = -1;
            }
            if (draw < 0.8f || draw > 1.8f) {
                toast("Draw distance must be between 0.8 and 1.8");
                return;
            }
        }

        try {
            Re3IniEditor ini = Re3IniEditor.forGameDir(dir).load();
            if (!w.isEmpty()) {
                ini.set(Re3Keys.WIDTH, w);
                ini.set(Re3Keys.HEIGHT, h);
            }
            if (!dd.isEmpty()) ini.set(Re3Keys.DRAW_DISTANCE, String.format(Locale.US, "%.2f", draw));
            ini.set(Re3Keys.FRAME_LIMITER, limiterCb.isChecked() ? "1" : "0");
            ini.set(Re3Keys.TRAILS, trailsCb.isChecked() ? "1" : "0");
            ini.save();
            toast("re3.ini saved");
        } catch (IOException e) {
            toast("Could not write re3.ini: " + e.getMessage());
        }
    }

    private void restore() {
        try {
            Re3IniEditor ini = Re3IniEditor.forGameDir(gameDir()).load();
            if (!ini.hasBackup()) {
                toast("No backup yet. One is made the first time you save.");
                return;
            }
            ini.restoreBackup();
            toast("Original re3.ini restored");
            refresh();
        } catch (IOException e) {
            toast("Could not restore: " + e.getMessage());
        }
    }

    private static int parsePositive(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private void setStatus(String text, int color) {
        statusView.setText(text);
        statusView.setTextColor(color);
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
