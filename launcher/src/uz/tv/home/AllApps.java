package uz.tv.home;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AllApps extends Activity {
    // static nested: d8 8.2.2 crashes on inner classes
    static class Adapter extends BaseAdapter {
        final Context c;
        final PackageManager pm;
        final List<ResolveInfo> items;
        Adapter(Context c, List<ResolveInfo> items) { this.c = c; this.pm = c.getPackageManager(); this.items = items; }
        public int getCount() { return items.size(); }
        public Object getItem(int i) { return items.get(i); }
        public long getItemId(int i) { return i; }
        public View getView(int i, View v, ViewGroup p) {
            LinearLayout b = (LinearLayout) v;
            if (b == null) {
                b = new LinearLayout(c);
                b.setOrientation(LinearLayout.VERTICAL);
                b.setGravity(Gravity.CENTER);
                b.setPadding(8, 12, 8, 12);
                ImageView ic = new ImageView(c);
                b.addView(ic, new LinearLayout.LayoutParams(64, 64));
                TextView t = new TextView(c);
                t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 16);
                t.setTextColor(Color.WHITE);
                t.setGravity(Gravity.CENTER);
                t.setSingleLine();
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                b.addView(t, new LinearLayout.LayoutParams(-1, -2));
            }
            ResolveInfo r = items.get(i);
            ((ImageView) b.getChildAt(0)).setImageDrawable(r.loadIcon(pm));
            ((TextView) b.getChildAt(1)).setText(r.loadLabel(pm));
            return b;
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> all = new ArrayList<>();
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        Set<String> seen = new HashSet<>();
        seen.add(getPackageName());
        List<ResolveInfo> items = new ArrayList<>();
        for (ResolveInfo r : all) if (seen.add(r.activityInfo.packageName)) items.add(r);
        items.sort((x, y) -> x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));

        GridView g = new GridView(this);
        g.setNumColumns(5);
        g.setPadding(56, 40, 56, 40);
        g.setVerticalSpacing(8);
        g.setSelector(new android.graphics.drawable.ColorDrawable(0x33FFFFFF));
        g.setAdapter(new Adapter(this, items));
        g.setOnItemClickListener((p, v, i, id) -> {
            ResolveInfo r = items.get(i);
            Intent in = pm.getLeanbackLaunchIntentForPackage(r.activityInfo.packageName);
            if (in == null) in = pm.getLaunchIntentForPackage(r.activityInfo.packageName);
            try {
                startActivity(in);
            } catch (RuntimeException e) {
                Toast.makeText(this, "Ilova topilmadi", Toast.LENGTH_SHORT).show();
            }
        });
        g.setBackgroundColor(0xFF0B0D12);
        setContentView(g);
    }
}
