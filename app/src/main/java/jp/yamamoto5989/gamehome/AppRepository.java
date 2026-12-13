package jp.yamamoto5989.gamehome;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.reflect.Field;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 起動可能なアプリの一覧をバックグラウンドで取得してキャッシュする。 */
final class AppRepository {
    interface Callback {
        void onLoaded(List<AppEntry> apps);
    }

    private static final String TAG = "GameHome";
    /** ApplicationInfo.CATEGORY_GAME (API 26) の値。 */
    private static final int CATEGORY_GAME = 0;
    /** ApplicationInfo.FLAG_IS_GAME (API 21) の値。Android 7.1以前向けの補助判定。 */
    private static final int FLAG_IS_GAME = 1 << 25;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static volatile List<AppEntry> cache;

    private AppRepository() {
    }

    /** 直近の取得結果。まだ一度も取得していなければ null。 */
    static List<AppEntry> cached() {
        return cache;
    }

    /**
     * アプリ一覧を再取得する。同時にアンインストール済みアプリの登録情報も整理する。
     * コールバックはメインスレッドで呼ばれる。
     */
    static void load(Context context, final Callback callback) {
        final Context app = context.getApplicationContext();
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                List<AppEntry> result;
                try {
                    result = Collections.unmodifiableList(query(app));
                    cache = result;
                    prune(app);
                } catch (RuntimeException e) {
                    // 端末によっては大量のアプリがあると一覧取得に失敗することがある
                    Log.e(TAG, "Failed to load apps", e);
                    List<AppEntry> old = cache;
                    result = old != null ? old : Collections.<AppEntry>emptyList();
                }
                final List<AppEntry> delivered = result;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        callback.onLoaded(delivered);
                    }
                });
            }
        });
    }

    private static List<AppEntry> query(Context context) {
        PackageManager pm = context.getPackageManager();
        Map<String, AppEntry> found = new LinkedHashMap<String, AppEntry>();
        String[] categories = {Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_INFO};
        for (String category : categories) {
            Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(category);
            for (ResolveInfo info : pm.queryIntentActivities(intent, 0)) {
                if (info.activityInfo == null) {
                    continue;
                }
                String pkg = info.activityInfo.packageName;
                if (found.containsKey(pkg) || pkg.equals(context.getPackageName())) {
                    continue;
                }
                ApplicationInfo ai = info.activityInfo.applicationInfo;
                CharSequence label = ai.loadLabel(pm);
                found.put(pkg, new AppEntry(pkg,
                        label == null ? pkg : label.toString(), isGame(ai)));
            }
        }
        List<AppEntry> apps = new ArrayList<AppEntry>(found.values());
        final Collator collator = Collator.getInstance();
        Collections.sort(apps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                int c = collator.compare(a.label, b.label);
                return c != 0 ? c : a.packageName.compareTo(b.packageName);
            }
        });
        return apps;
    }

    @SuppressWarnings("deprecation")
    private static boolean isGame(ApplicationInfo ai) {
        if (Build.VERSION.SDK_INT >= 26 && category(ai) == CATEGORY_GAME) {
            return true;
        }
        // API 21以降の旧式ゲームフラグ(android:isGame)。古いゲームはこちらだけのことがある。
        return Build.VERSION.SDK_INT >= 21 && (ai.flags & FLAG_IS_GAME) != 0;
    }

    /** ApplicationInfo.category を取得する(古いSDKでもコンパイルできるようリフレクション)。 */
    private static int category(ApplicationInfo ai) {
        try {
            Field field = ApplicationInfo.class.getField("category");
            return field.getInt(ai);
        } catch (NoSuchFieldException e) {
            return -1;
        } catch (IllegalAccessException e) {
            return -1;
        }
    }

    /** アンインストールされたアプリを保存データから取り除く。無効化中のアプリは残す。 */
    private static void prune(Context context) {
        Prefs prefs = new Prefs(context);
        Set<String> registered = prefs.manual();
        registered.addAll(prefs.hidden());
        Set<String> removed = new HashSet<String>();
        PackageManager pm = context.getPackageManager();
        for (String pkg : registered) {
            try {
                pm.getApplicationInfo(pkg, 0);
            } catch (PackageManager.NameNotFoundException e) {
                removed.add(pkg);
            }
        }
        if (!removed.isEmpty()) {
            prefs.forget(removed);
        }
    }
}
