package jp.yamamoto5989.gamehome;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** アイコンとアプリ名を並べる共通アダプター。 */
class AppAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final int layout;
    private final List<AppEntry> items = new ArrayList<AppEntry>();

    AppAdapter(Context context, int layout) {
        this.inflater = LayoutInflater.from(context);
        this.layout = layout;
    }

    void setItems(List<AppEntry> apps) {
        items.clear();
        items.addAll(apps);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View view = convertView != null ? convertView : inflater.inflate(layout, parent, false);
        AppEntry app = getItem(position);
        ((TextView) view.findViewById(R.id.label)).setText(app.label);
        IconLoader.load((ImageView) view.findViewById(R.id.icon), app.packageName);
        bindExtra(view, app);
        return view;
    }

    /** 画面固有の表示を追加する場合に上書きする。 */
    void bindExtra(View view, AppEntry app) {
    }
}
