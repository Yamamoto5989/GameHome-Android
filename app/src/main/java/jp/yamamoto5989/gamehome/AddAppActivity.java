package jp.yamamoto5989.gamehome;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** アプリ追加画面。ホーム画面に表示中のアプリは選択できない。 */
public class AddAppActivity extends BaseActivity {
    private Prefs prefs;
    private AppAdapter adapter;
    private View progress;
    private Set<String> manual = new HashSet<String>();
    private Set<String> hidden = new HashSet<String>();
    private boolean autoDetect;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list);
        prefs = new Prefs(this);
        progress = findViewById(R.id.progress);
        adapter = new AppAdapter(this, R.layout.item_add) {
            @Override
            public boolean areAllItemsEnabled() {
                return false;
            }

            @Override
            public boolean isEnabled(int position) {
                return !isAdded(getItem(position));
            }

            @Override
            void bindExtra(View view, AppEntry app) {
                TextView status = (TextView) view.findViewById(R.id.status);
                boolean added = isAdded(app);
                if (added) {
                    status.setText(R.string.status_added);
                } else if (hidden.contains(app.packageName)) {
                    status.setText(R.string.status_hidden);
                } else {
                    status.setText("");
                }
                view.setAlpha(added ? 0.4f : 1f);
            }
        };
        ListView list = (ListView) findViewById(R.id.list);
        findViewById(R.id.empty).setVisibility(View.GONE);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                AppEntry app = adapter.getItem(position);
                if (isAdded(app)) {
                    return;
                }
                prefs.add(app.packageName);
                readPrefs();
                adapter.notifyDataSetChanged();
                Toast.makeText(AddAppActivity.this,
                        getString(R.string.added_toast, app.label), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        readPrefs();
        show(AppRepository.cached());
        AppRepository.load(this, new AppRepository.Callback() {
            @Override
            public void onLoaded(List<AppEntry> apps) {
                if (!isFinishing()) {
                    readPrefs();
                    show(apps);
                }
            }
        });
    }

    private void show(List<AppEntry> apps) {
        progress.setVisibility(apps == null ? View.VISIBLE : View.GONE);
        if (apps != null) {
            adapter.setItems(apps);
            findViewById(R.id.empty).setVisibility(apps.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void readPrefs() {
        manual = prefs.manual();
        hidden = prefs.hidden();
        autoDetect = prefs.autoDetect();
    }

    private boolean isAdded(AppEntry app) {
        return VisibilityRules.isVisible(app.packageName, app.game, manual, hidden, autoDetect);
    }
}
