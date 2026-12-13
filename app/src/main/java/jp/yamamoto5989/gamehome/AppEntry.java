package jp.yamamoto5989.gamehome;

/** 起動可能なアプリ1件分の情報。アイコンは {@link IconLoader} が必要に応じて取得する。 */
final class AppEntry {
    final String packageName;
    final String label;
    final boolean game;

    AppEntry(String packageName, String label, boolean game) {
        this.packageName = packageName;
        this.label = label;
        this.game = game;
    }
}
