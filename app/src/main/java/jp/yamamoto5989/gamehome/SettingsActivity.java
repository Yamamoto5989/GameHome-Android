package jp.yamamoto5989.gamehome;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Switch;
import android.widget.Toast;

import java.util.List;

/** 設定画面。 */
public class SettingsActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        final Prefs prefs = new Prefs(this);

        Switch auto = (Switch) findViewById(R.id.switch_auto);
        auto.setChecked(prefs.autoDetect());
        auto.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                prefs.setAutoDetect(checked);
            }
        });

        Switch background = (Switch) findViewById(R.id.switch_background);
        background.setChecked(prefs.backgroundAnimation());
        background.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                prefs.setBackgroundAnimation(checked);
            }
        });

        findViewById(R.id.row_hidden).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, HiddenAppsActivity.class));
            }
        });
        findViewById(R.id.row_rescan).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                rescan(v);
            }
        });
        findViewById(R.id.row_about).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        });
    }

    private void rescan(final View row) {
        row.setEnabled(false);
        Toast.makeText(this, R.string.scanning, Toast.LENGTH_SHORT).show();
        IconLoader.clear();
        AppRepository.load(this, new AppRepository.Callback() {
            @Override
            public void onLoaded(List<AppEntry> apps) {
                row.setEnabled(true);
                if (isFinishing()) {
                    return;
                }
                int games = 0;
                for (AppEntry app : apps) {
                    if (app.game) {
                        games++;
                    }
                }
                Toast.makeText(SettingsActivity.this,
                        getString(R.string.scan_done, apps.size(), games),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showAbout() {
        String version = "";
        try {
            version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            // 自分自身なので起こらない
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.about)
                .setMessage(getString(R.string.about_message, version))
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }
}
