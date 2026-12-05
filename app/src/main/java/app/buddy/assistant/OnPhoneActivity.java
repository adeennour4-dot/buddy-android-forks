package app.buddy.assistant;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import static app.buddy.assistant.Ui.*;

/** Settings → Agents and models → Models on this phone: download a model and pick where it runs (see OnPhone). */
public class OnPhoneActivity extends Screen {
    private static final int REQ_PICK_GGUF = 4711;

    private LinearLayout body;
    private OnPhonePanel panel;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = column(this);
        root.setBackgroundColor(BG);
        LinearLayout top = row(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPaddingRelative(dp(this, 4), dp(this, 4), dp(this, 16), dp(this, 4));
        ImageButton back = iconButton(this, R.drawable.ms_arrow_back, getString(R.string.perms_back));
        back.setLayoutParams(new LinearLayout.LayoutParams(dp(this, 44), dp(this, 44)));
        back.setOnClickListener(v -> finish());
        top.addView(back);
        TextView t = title(this, getString(R.string.onphone_title), 18);
        t.setPaddingRelative(dp(this, 6), 0, 0, 0);
        top.addView(t, weight1());
        root.addView(top, full());
        ScrollView sv = new ScrollView(this);
        body = column(this);
        body.setPaddingRelative(dp(this, 20), dp(this, 4), dp(this, 20), dp(this, 32));
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1));
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);
        frame.setFitsSystemWindows(true);
        frame.addView(root);
        setContentView(protect(frame)); // the user's own: downloads of GBs and the engine

        // --- Import GGUF button (added before the panel so it shows at the top) ---
        Button importBtn = new Button(this);
        importBtn.setText("Import GGUF from storage");
        importBtn.setAllCaps(false);
        importBtn.setOnClickListener(v -> pickGguf());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(this, 8), 0, dp(this, 12));
        body.addView(importBtn, lp);
        // --------------------------------------------------------------------------

        panel = new OnPhonePanel(this, body, true);
    }

    private void pickGguf() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, REQ_PICK_GGUF);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PICK_GGUF || res != RESULT_OK
                || data == null || data.getData() == null) return;

        Toast.makeText(this, "Importing… please wait", Toast.LENGTH_LONG).show();
        ModelImporter.importGguf(this, data.getData(), new ModelImporter.Callback() {
            @Override public void onProgress(int percent) { }

            @Override public void onDone(File f) {
                runOnUiThread(() -> {
                    Toast.makeText(OnPhoneActivity.this,
                            "Imported " + f.getName(), Toast.LENGTH_LONG).show();
                    panel.resume(); // try to refresh the list
                });
            }

            @Override public void onError(String m) {
                runOnUiThread(() -> Toast.makeText(OnPhoneActivity.this,
                        "Import failed: " + m, Toast.LENGTH_LONG).show());
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        panel.resume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        panel.pause();
    }
}