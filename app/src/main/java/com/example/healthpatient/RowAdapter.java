package com.example.healthpatient;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** One adapter for every list. Columns: title, line1-4, badge, avatar. */
public class RowAdapter extends RecyclerView.Adapter<RowAdapter.Holder> {

    public interface OnRowClickListener {
        void onRowClick(Row row);
    }

    /** A single database row, read by column name. */
    public static final class Row {
        private final Map<String, String> values = new HashMap<>();

        public String get(String column) {
            String value = values.get(column);
            return value == null ? "" : value;
        }

        public long getLong(String column) {
            try {
                return Long.parseLong(get(column));
            } catch (NumberFormatException e) {
                return -1;
            }
        }
    }

    private static final int[] VIEW_IDS = {
            R.id.rowTitle, R.id.rowLine1, R.id.rowLine2, R.id.rowLine3, R.id.rowLine4, R.id.rowBadge};
    private static final String[] COLUMNS = {"title", "line1", "line2", "line3", "line4", "badge"};
    private static final int BADGE = 5; // where the badge sits in the two arrays above

    /** Avatar colours (background, text). */
    private static final int[][] AVATAR_COLORS = {
            {R.color.tint_blue_bg, R.color.tint_blue_fg},
            {R.color.tint_teal_bg, R.color.tint_teal_fg},
            {R.color.tint_purple_bg, R.color.tint_purple_fg},
            {R.color.tint_orange_bg, R.color.tint_orange_fg},
            {R.color.tint_pink_bg, R.color.tint_pink_fg},
            {R.color.tint_green_bg, R.color.tint_green_fg},
    };

    @Nullable
    private final OnRowClickListener clickListener;
    private final List<Row> rows = new ArrayList<>();

    public RowAdapter(@Nullable OnRowClickListener clickListener) {
        this.clickListener = clickListener;
    }

    /** Loads rows and closes the cursor. Returns the count. */
    @SuppressLint("NotifyDataSetChanged")
    public int load(Cursor cursor) {
        rows.clear();
        try {
            String[] names = cursor.getColumnNames();
            while (cursor.moveToNext()) {
                Row row = new Row();
                for (int i = 0; i < names.length; i++) {
                    row.values.put(names[i], cursor.isNull(i) ? null : cursor.getString(i));
                }
                rows.add(row);
            }
        } finally {
            cursor.close();
        }
        notifyDataSetChanged();
        return rows.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.list_row, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Row row = rows.get(position);
        for (int i = 0; i < COLUMNS.length; i++) {
            String value = row.get(COLUMNS[i]);
            holder.views[i].setText(value);
            holder.views[i].setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE);
        }

        Context context = holder.itemView.getContext();
        String title = row.get("title");
        int[] avatar = AVATAR_COLORS[Math.abs(title.hashCode() % AVATAR_COLORS.length)];
        // Optional "avatar" column, otherwise the title.
        String avatarName = row.get("avatar").isEmpty() ? title : row.get("avatar");
        holder.avatar.setText(FormUtils.initials(avatarName));
        paint(holder.avatar, context, avatar[0], avatar[1]);

        int[] badge = badgeColors(row.get("badge"));
        paint(holder.views[BADGE], context, badge[0], badge[1]);

        holder.chevron.setVisibility(clickListener == null ? View.GONE : View.VISIBLE);
        if (clickListener == null) {
            holder.itemView.setOnClickListener(null);
            holder.itemView.setClickable(false);
        } else {
            holder.itemView.setOnClickListener(v -> {
                int pos = holder.getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION) {
                    clickListener.onRowClick(rows.get(pos));
                }
            });
        }
    }

    /** Badge colour by status. */
    private static int[] badgeColors(String badge) {
        switch (badge) {
            case "Today":
            case "Result in":
            case "You":
                return new int[]{R.color.tint_green_bg, R.color.tint_green_fg};
            case "Pending":
                return new int[]{R.color.tint_orange_bg, R.color.tint_orange_fg};
            case "Past":
                return new int[]{R.color.tint_grey_bg, R.color.tint_grey_fg};
            default:
                return new int[]{R.color.tint_blue_bg, R.color.tint_blue_fg};
        }
    }

    private static void paint(TextView view, Context context, int background, int text) {
        view.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, background)));
        view.setTextColor(ContextCompat.getColor(context, text));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView[] views = new TextView[VIEW_IDS.length];
        final TextView avatar;
        final View chevron;

        Holder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.rowAvatar);
            chevron = itemView.findViewById(R.id.rowChevron);
            for (int i = 0; i < VIEW_IDS.length; i++) {
                views[i] = itemView.findViewById(VIEW_IDS[i]);
            }
        }
    }
}
