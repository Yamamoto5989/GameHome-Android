package jp.yamamoto5989.gamehome;

import android.os.Bundle;
import android.view.View;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** 非表示アプリ管理画面。 */
public class HiddenAppsActivity extends BaseActivity {
    private Prefs prefs;
    private AppAdapter adapter;
    private View progress;
    private TextView empty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        prefs = new Prefs(this);
        progress = findViewById(R.id.progress);
        empty = (TextView) findViewById(R.id.empty);
        empty.setText(R.string.no_hidden);
        empty.setVisibility(View.GONE);
        adapter = new AppAdapter(this, R.layout.item_hidden) {
            @Override
            void bindExtra(View view, final AppEntry app) {
                view.findViewById(R.id.button_restore).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        prefs.unhide(app.packageName);
                        show(AppRepository.cached());
                    }
                });
            }
        };
        ((ListView) findViewById(R.id.list)).setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        show(AppRepository.cached());
        AppRepository.load(this, new AppRepository.Callback() {
            @Override
            public void onLoaded(List<AppEntry> apps) {
                if (!isFinishing()) {
                    show(apps);
                }
            }
        });
    }

    private void show(List<AppEntry> apps) {
        if (apps == null) {
            progress.setVisibility(View.VISIBLE);
            return;
        }
        Set<String> hidden = prefs.hidden();
        List<AppEntry> result = new ArrayList<AppEntry>();
        for (AppEntry app : apps) {
            if (hidden.remove(app.packageName)) {
                result.add(app);
            }
        }
        // 無効化中などで起動できないアプリも、再表示できるようにパッケージ名で出す
        for (String pkg : hidden) {
            result.add(new AppEntry(pkg, pkg, false));
        }
        adapter.setItems(result);
        progress.setVisibility(View.GONE);
        empty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
