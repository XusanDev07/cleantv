package uz.tv.home;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Process;

/**
 * Minutes earned with math sets: uz.tv.home/.Masala calls content://com.android.qorovul "earn" with extras int "min".
 * Only apps signed with our key may call it. The bonus is for today only (Qorovul.bonus) and is saved with commit()
 * because the vendor may force-stop this process at any moment.
 */
public class Bonus extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public synchronized Bundle call(String method, String arg, Bundle extras) {
        Context c = getContext();
        if (c.getPackageManager().checkSignatures(Binder.getCallingUid(), Process.myUid()) != PackageManager.SIGNATURE_MATCH)
            throw new SecurityException("earn: caller is not signed with our key");
        if (!"earn".equals(method)) throw new IllegalArgumentException("unknown method " + method);
        int min = extras == null ? -1 : extras.getInt("min", -1);
        if (min < 0 || min > 40) throw new IllegalArgumentException("min " + min);

        Qorovul.Jurnal j = Qorovul.read(c);
        long used = Vaqt.used(j.t, j.type, j.n, j.midnight, j.now);
        long b = Vaqt.bonusAfterEarn(Qorovul.bonus(c, j.day), used, Qorovul.LIMIT, min * 60_000L);
        if (!c.getSharedPreferences("qorovul", Context.MODE_PRIVATE).edit().putInt("day", j.day).putLong("bonus", b).commit())
            throw new IllegalStateException("earn: bonus not saved");
        Bundle r = new Bundle();
        r.putLong("bonus", b);
        return r;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
