package app.buddy.assistant;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.*;
import java.util.concurrent.Executors;

public class ModelImporter {

    public interface Callback {
        void onProgress(int percent);
        void onDone(File file);
        void onError(String message);
    }

    public static File modelsDir(Context c) {
        File d = new File(c.getFilesDir(), "models");
        if (!d.exists()) d.mkdirs();
        return d;
    }

    public static void importGguf(Context ctx, Uri uri, Callback cb) {
        Context app = ctx.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            File tmp = null;
            try {
                String name = queryName(app, uri);
                if (!name.toLowerCase().endsWith(".gguf")) {
                    cb.onError("Not a .gguf file");
                    return;
                }
                long total = querySize(app, uri);
                File out = new File(modelsDir(app), name);
                tmp = new File(out.getPath() + ".part");

                try (InputStream in = new BufferedInputStream(
                             app.getContentResolver().openInputStream(uri), 1 << 20);
                     OutputStream os = new BufferedOutputStream(
                             new FileOutputStream(tmp), 1 << 20)) {

                    byte[] buf = new byte[1 << 20];
                    long done = 0;
                    int n, last = -1;
                    boolean first = true;
                    while ((n = in.read(buf)) > 0) {
                        if (first) {
                            first = false;
                            if (n < 4 || buf[0] != 'G' || buf[1] != 'G'
                                    || buf[2] != 'U' || buf[3] != 'F') {
                                cb.onError("File is not a valid GGUF");
                                tmp.delete();
                                return;
                            }
                        }
                        os.write(buf, 0, n);
                        done += n;
                        if (total > 0) {
                            int p = (int) (done * 100 / total);
                            if (p != last) { last = p; cb.onProgress(p); }
                        }
                    }
                }
                if (out.exists()) out.delete();
                if (!tmp.renameTo(out)) {
                    cb.onError("Could not save file");
                    return;
                }
                cb.onDone(out);
            } catch (Exception e) {
                if (tmp != null) tmp.delete();
                cb.onError(String.valueOf(e.getMessage()));
            }
        });
    }

    private static String queryName(Context c, Uri uri) {
        try (Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) return cur.getString(i);
            }
        }
        return "imported-" + System.currentTimeMillis() + ".gguf";
    }

    private static long querySize(Context c, Uri uri) {
        try (Cursor cur = c.getContentResolver().query(uri, null, null, null, null)) {
            if (cur != null && cur.moveToFirst()) {
                int i = cur.getColumnIndex(OpenableColumns.SIZE);
                if (i >= 0 && !cur.isNull(i)) return cur.getLong(i);
            }
        }
        return -1;
    }
}