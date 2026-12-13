package jp.yamamoto5989.gamehome;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/** 手動追加・非表示・自動検出設定の保存。アプリ名やアイコンは保存しない。 */
final class Prefs {
    private static final String FILE = "gamehome";
    private static final String KEY_MANUAL = "manual_packages";
    private static final String KEY_HIDDEN = "hidden_packages";
    private static final String KEY_AUTO = "auto_detect";
    private static final String KEY_BACKGROUND = "background_animation";

    private final SharedPreferences sp;

    Prefs(Context context) {
        sp = context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** getStringSet の戻り値は変更してはいけないのでコピーを返す。 */
    Set<String> manual() {
        return new HashSet<String>(sp.getStringSet(KEY_MANUAL, new HashSet<String>()));
    }

    Set<String> hidden() {
        return new HashSet<String>(sp.getStringSet(KEY_HIDDEN, new HashSet<String>()));
    }

    boolean autoDetect() {
        return sp.getBoolean(KEY_AUTO, true);
    }

    void setAutoDetect(boolean enabled) {
        sp.edit().putBoolean(KEY_AUTO, enabled).apply();
    }

    boolean backgroundAnimation() {
        return sp.getBoolean(KEY_BACKGROUND, true);
    }

    void setBackgroundAnimation(boolean enabled) {
        sp.edit().putBoolean(KEY_BACKGROUND, enabled).apply();
    }

    /** 手動追加する。非表示になっていた場合は解除する。 */
    void add(String packageName) {
        Set<String> manual = manual();
        Set<String> hidden = hidden();
        manual.add(packageName);
        hidden.remove(packageName);
        sp.edit().putStringSet(KEY_MANUAL, manual).putStringSet(KEY_HIDDEN, hidden).apply();
    }

    /** 非表示にする。手動追加の情報は残す。 */
    void hide(String packageName) {
        Set<String> hidden = hidden();
        hidden.add(packageName);
        sp.edit().putStringSet(KEY_HIDDEN, hidden).apply();
    }

    void unhide(String packageName) {
        Set<String> hidden = hidden();
        hidden.remove(packageName);
        sp.edit().putStringSet(KEY_HIDDEN, hidden).apply();
    }

    void forget(Set<String> packageNames) {
        Set<String> manual = manual();
        Set<String> hidden = hidden();
        boolean changed = manual.removeAll(packageNames);
        changed |= hidden.removeAll(packageNames);
        if (changed) {
            sp.edit().putStringSet(KEY_MANUAL, manual).putStringSet(KEY_HIDDEN, hidden).apply();
        }
    }
}
