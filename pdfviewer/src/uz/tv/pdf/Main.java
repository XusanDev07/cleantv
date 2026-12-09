package uz.tv.pdf;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;

/** List mode (no data): PDFs in Download. Viewer mode: "path" extra or VIEW intent data. */
public class Main extends Activity {
    static final int MATCH = FrameLayout.LayoutParams.MATCH_PARENT, WRAP = FrameLayout.LayoutParams.WRAP_CONTENT;

    PdfRenderer pdf;
    ParcelFileDescriptor fd;
    int page;
    boolean fitWidth = true;
    ScrollView scroll;
    ImageView img;
    TextView label;
    Bitmap bmp;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String path = getIntent().getStringExtra("path");
        Uri uri = getIntent().getData();
        if (path == null && uri == null) return; // list mode, built in onResume
        try {
            fd = path != null ? ParcelFileDescriptor.open(new File(path), ParcelFileDescriptor.MODE_READ_ONLY) : open(uri);
            pdf = new PdfRenderer(fd);
        } catch (Exception e) {
            Toast.makeText(this, "PDF ochilmadi: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        scroll = new ScrollView(this);
        img = new ImageView(this);
        scroll.addView(img, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER_HORIZONTAL));
        label = new TextView(this);
        label.setTextSize(20);
        label.setBackgroundColor(0xAA000000);
        label.setTextColor(Color.WHITE);
        label.setPadding(12, 4, 12, 4);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.DKGRAY);
        root.addView(scroll);
        root.addView(label, new FrameLayout.LayoutParams(WRAP, WRAP, Gravity.BOTTOM | Gravity.RIGHT));
        setContentView(root);
        show();
    }

    ParcelFileDescriptor open(Uri u) throws IOException {
        if ("file".equals(u.getScheme())) return ParcelFileDescriptor.open(new File(u.getPath()), ParcelFileDescriptor.MODE_READ_ONLY);
        ParcelFileDescriptor p = getContentResolver().openFileDescriptor(u, "r");
        if (p.getStatSize() >= 0) return p; // real file, seekable
        // ponytail: pipe-backed provider, PdfRenderer needs seek, so copy to cache
        p.close();
        File f = new File(getCacheDir(), "tmp.pdf");
        try (InputStream in = getContentResolver().openInputStream(u); OutputStream out = new FileOutputStream(f)) {
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        }
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override protected void onResume() {
        super.onResume();
        if (pdf != null) return;
        if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE}, 1);
            return; // onResume runs again after the dialog
        }
        showList(0);
    }

    void showList(int sel) {
        File[] fs = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                .listFiles((d, n) -> !n.startsWith(".") && n.toLowerCase().endsWith(".pdf")); // skip .pending- downloads
        if (fs == null) fs = new File[0];
        Arrays.sort(fs, (a, b) -> Long.compare(b.lastModified(), a.lastModified())); // newest first
        if (fs.length == 0) {
            TextView t = new TextView(this);
            t.setText("Download papkasida PDF yo'q");
            t.setTextSize(24);
            t.setGravity(Gravity.CENTER);
            setContentView(t);
            return;
        }
        final File[] files = fs;
        String[] names = new String[fs.length];
        for (int i = 0; i < fs.length; i++) names[i] = fs[i].getName();
        ListView lv = new ListView(this);
        TextView hint = new TextView(this);
        hint.setText("O'chirish uchun: OK tugmasini bosib turing");
        hint.setPadding(24, 8, 24, 8);
        hint.setTextColor(Color.GRAY);
        lv.addHeaderView(hint, null, false); // header shifts item positions by 1
        lv.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names));
        lv.setOnItemClickListener((p, v, i, id) ->
                startActivity(new Intent(this, Main.class).putExtra("path", files[i - 1].getPath())));
        lv.setOnItemLongClickListener((p, v, i, id) -> {
            File f = files[i - 1];
            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setMessage("O'chirilsinmi?\n\n" + f.getName())
                    .setNegativeButton("Yo'q", null)
                    .setPositiveButton("O'chirish", (d, w) -> {
                        if (!f.delete()) Toast.makeText(this, "O'chirib bo'lmadi", Toast.LENGTH_LONG).show();
                        showList(i - 1);
                    })
                    .show();
            dlg.getButton(AlertDialog.BUTTON_NEGATIVE).requestFocus(); // safe default: a stray OK never deletes
            return true;
        });
        setContentView(lv);
        lv.requestFocus(); // after the delete dialog closes, focus must come back to the list
        if (sel > 0) lv.setSelection(Math.min(sel, fs.length - 1) + 1); // sel 0: keep hint header visible
    }

    void show() {
        PdfRenderer.Page p = pdf.openPage(page);
        DisplayMetrics m = getResources().getDisplayMetrics();
        float s = (float) m.widthPixels / p.getWidth();
        if (!fitWidth) s = Math.min(s, (float) m.heightPixels / p.getHeight());
        Bitmap nb = Bitmap.createBitmap(Math.round(p.getWidth() * s), Math.round(p.getHeight() * s), Bitmap.Config.ARGB_8888);
        nb.eraseColor(Color.WHITE); // PDFs are transparent by default
        p.render(nb, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
        p.close();
        img.setImageBitmap(nb);
        if (bmp != null) bmp.recycle();
        bmp = nb;
        scroll.scrollTo(0, 0);
        label.setText((page + 1) + " / " + pdf.getPageCount() + (fitWidth ? "" : "  (butun sahifa)"));
    }

    void go(int d) {
        int n = page + d;
        if (n < 0 || n >= pdf.getPageCount()) return;
        page = n;
        show();
    }

    @Override public boolean onKeyDown(int k, KeyEvent e) {
        if (pdf == null) return super.onKeyDown(k, e);
        int step = getResources().getDisplayMetrics().heightPixels / 2;
        switch (k) {
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_PAGE_DOWN: case KeyEvent.KEYCODE_MEDIA_NEXT:
                go(1); return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_PAGE_UP: case KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                go(-1); return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (scroll.canScrollVertically(1)) scroll.smoothScrollBy(0, step); else go(1); // bottom → next page
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                scroll.smoothScrollBy(0, -step); return true;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER:
                fitWidth = !fitWidth; show(); return true;
        }
        return super.onKeyDown(k, e);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        try {
            if (pdf != null) pdf.close();
            if (fd != null) fd.close();
        } catch (IOException ignored) { }
    }
}
