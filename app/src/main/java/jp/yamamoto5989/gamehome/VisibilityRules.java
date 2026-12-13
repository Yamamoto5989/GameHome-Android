package jp.yamamoto5989.gamehome;

import java.util.Set;

/** ホーム画面への表示ルール(仕様書 5章)。Androidに依存しない純粋なロジック。 */
final class VisibilityRules {
    private VisibilityRules() {
    }

    static boolean isVisible(String packageName, boolean game, Set<String> manual,
                             Set<String> hidden, boolean autoDetect) {
        if (hidden.contains(packageName)) {
            return false;
        }
        if (manual.contains(packageName)) {
            return true;
        }
        return autoDetect && game;
    }
}
