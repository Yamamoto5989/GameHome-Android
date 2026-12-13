package jp.yamamoto5989.gamehome;

import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** アイコンを裏で読み込んで ImageView に表示する。メモリ使用量は上限つき。 */
final class IconLoader {
    private static final int ICON_DP = 64;
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(
            (int) Math.min(Runtime.getRuntime().maxMemory() / 8, 24 * 1024 * 1024)) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private IconLoader() {
    }

    static void clear() {
        CACHE.evictAll();
    }

    static void load(ImageView view, final String packageName) {
        // 再利用されたViewに古いアイコンが入らないよう、tagで対象を確認する
        view.setTag(packageName);
        Bitmap hit = CACHE.get(packageName);
        if (hit != null) {
            view.setImageBitmap(hit);
            return;
        }
        view.setImageResource(android.R.drawable.sym_def_app_icon);
        Context context = view.getContext().getApplicationContext();
        final PackageManager pm = context.getPackageManager();
        final int size = Math.round(ICON_DP * context.getResources().getDisplayMetrics().density);
        final ImageView target = view;
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                if (!packageName.equals(target.getTag())) {
                    return;
                }
                final Bitmap bitmap;
                try {
                    bitmap = render(pm.getApplicationIcon(packageName), size);
                } catch (PackageManager.NameNotFoundException e) {
                    return;
                } catch (RuntimeException e) {
                    return;
                } catch (OutOfMemoryError e) {
                    CACHE.evictAll();
                    return;
                }
                CACHE.put(packageName, bitmap);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (packageName.equals(target.getTag())) {
                            target.setImageBitmap(bitmap);
                        }
                    }
                });
            }
        });
    }

    private static Bitmap render(Drawable icon, int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        // 共有されているDrawableのboundsを書き換えないようコピーする
        Drawable.ConstantState state = icon.getConstantState();
        Drawable copy = state != null ? state.newDrawable() : icon;
        copy.setBounds(0, 0, size, size);
        copy.draw(new Canvas(bitmap));
        return bitmap;
    }
}
