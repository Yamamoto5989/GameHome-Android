package jp.yamamoto5989.gamehome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.GridView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** ホーム画面。 */
public class MainActivity extends Activity {
    private Prefs prefs;
    private AppAdapter adapter;
    private GridView grid;
    private View emptyView;
    private View progress;
    private GlowBackgroundView background;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        prefs = new Prefs(this);
        adapter = new AppAdapter(this, R.layout.item_grid);
        grid = (GridView) findViewById(R.id.grid);
        emptyView = findViewById(R.id.empty);
        progress = findViewById(R.id.progress);
        background = (GlowBackgroundView) findViewById(R.id.background);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                launch(adapter.getItem(position));
            }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                showMenu(adapter.getItem(position));
                return true;
            }
        });
        View.OnClickListener openAdd = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, AddAppActivity.class));
            }
        };
        findViewById(R.id.button_add).setOnClickListener(openAdd);
        findViewById(R.id.button_empty_add).setOnClickListener(openAdd);
        findViewById(R.id.button_settings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        background.setAnimating(prefs.backgroundAnimation());
        render(AppRepository.cached());
        AppRepository.load(this, new AppRepository.Callback() {
            @Override
            public void onLoaded(List<AppEntry> apps) {
                if (!isFinishing()) {
                    render(apps);
                }
            }
        });
    }

    @Override
    protected void onPause() {
        background.setAnimating(false);
        super.onPause();
    }

    private void render(List<AppEntry> apps) {
        if (apps == null) {
            progress.setVisibility(View.VISIBLE);
            emptyView.setVisibility(View.GONE);
            return;
        }
        Set<String> manual = prefs.manual();
        Set<String> hidden = prefs.hidden();
        boolean autoDetect = prefs.autoDetect();
        List<AppEntry> visible = new ArrayList<AppEntry>();
        for (AppEntry app : apps) {
            if (VisibilityRules.isVisible(app.packageName, app.game, manual, hidden, autoDetect)) {
                visible.add(app);
            }
        }
        adapter.setItems(visible);
        progress.setVisibility(View.GONE);
        emptyView.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        grid.setVisibility(visible.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void launch(AppEntry app) {
        try {
            Intent intent = getPackageManager().getLaunchIntentForPackage(app.packageName);
            if (intent != null) {
                startActivity(intent);
                return;
            }
        } catch (RuntimeException e) {
            // ActivityNotFoundException / SecurityException など
        }
        Toast.makeText(this, getString(R.string.launch_failed, app.label), Toast.LENGTH_LONG).show();
    }

    private void showMenu(final AppEntry app) {
        CharSequence[] items = {getString(R.string.menu_hide), getString(R.string.menu_info)};
        new AlertDialog.Builder(this)
                .setTitle(app.label)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (which == 0) {
                            prefs.hide(app.packageName);
                            render(AppRepository.cached());
                        } else {
                            showInfo(app);
                        }
                    }
                })
                .show();
    }

    private void showInfo(AppEntry app) {
        try {
            startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", app.packageName, null)));
        } catch (RuntimeException e) {
            Toast.makeText(this, R.string.info_failed, Toast.LENGTH_LONG).show();
        }
    }
}
