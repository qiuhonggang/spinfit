package com.spinfit.bike.ui;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.app.WorkoutStore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class HistoryActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        BikeSession.get().init(this);
        LinearLayout root = Ui.root(this);
        populate(this, root);
        Ui.screen(this, root, Ui.nav(this, 2, tab -> Ui.goTab(this, tab)));
    }

    public static void populate(Activity activity, LinearLayout root) {
        root.addView(Ui.title(activity, "骑行记录"));
        root.addView(Ui.sub(activity, "训练记录保存在这台手机，随时回看"));
        Ui.gap(activity, root, 22);

        List<WorkoutStore.Ride> rides = BikeSession.get().store().list(false);
        int seconds = 0;
        for (WorkoutStore.Ride ride : rides) seconds += ride.seconds;
        LinearLayout stats = Ui.row(activity);
        Ui.weight(stats, Ui.metric(activity, "累计训练", String.valueOf(rides.size()), "次"));
        Ui.weight(stats, Ui.metric(activity, "累计时长", String.valueOf(seconds / 60), "分钟"));
        Ui.add(activity, root, stats, 26);

        if (rides.isEmpty()) {
            root.addView(emptyState(activity));
            return;
        }
        String previous = "";
        SimpleDateFormat month = new SimpleDateFormat("yyyy 年 M 月", Locale.CHINA);
        SimpleDateFormat date = new SimpleDateFormat("MM.dd  HH:mm", Locale.CHINA);
        for (WorkoutStore.Ride ride : rides) {
            Date started = new Date(ride.started);
            String currentMonth = month.format(started);
            if (!currentMonth.equals(previous)) {
                Ui.add(activity, root, Ui.tv(activity, currentMonth, 14, Ui.DIM, true), 14);
                previous = currentMonth;
            }
            Ui.add(activity, root, rideCard(activity, ride, date.format(started)), 14);
        }
    }

    private static LinearLayout emptyState(Activity activity) {
        LinearLayout card = Ui.card(activity);
        card.addView(new Visuals.Icon(activity, "chart", Ui.ACCENT),
                new LinearLayout.LayoutParams(Ui.dp(activity, 48), Ui.dp(activity, 48)));
        Ui.gap(activity, card, 20);
        card.addView(Ui.number(activity, "暂无骑行记录", 21, Ui.TEXT));
        Ui.gap(activity, card, 12);
        card.addView(Ui.sub(activity, "完成一次骑行后，可在这里查看时长、课程和数据曲线。"));
        Ui.gap(activity, card, 22);
        Button browse = Ui.primary(activity, "浏览课程");
        browse.setOnClickListener(v -> Ui.goTab(activity, 1));
        card.addView(browse);
        return card;
    }

    private static LinearLayout rideCard(Activity activity, WorkoutStore.Ride ride, String date) {
        LinearLayout card = Ui.card(activity);
        LinearLayout heading = Ui.row(activity);
        Ui.weight(heading, Ui.tv(activity, date, 12, Ui.DIM, false));
        int tint = "interrupted".equals(ride.status) ? Ui.WARN : Ui.ACCENT;
        heading.addView(Ui.pill(activity, status(ride.status), tint));
        Ui.add(activity, card, heading, 14);
        Ui.add(activity, card, Ui.tv(activity, ride.name, 20, Ui.TEXT, true), 16);
        LinearLayout details = Ui.row(activity);
        Ui.weight(details, Ui.metric(activity, "骑行时间", Ui.time(ride.seconds), ""));
        Ui.weight(details, Ui.metric(activity, "里程", Ui.val(ride.distance, 2), "km"));
        Ui.add(activity, card, details, 14);
        card.addView(Ui.sub(activity, "均速 " + Ui.val(ride.avgSpeed, 1) + " km/h   ·   查看详情  →"));
        Ui.touch(card, Ui.CARD, 22);
        card.setOnClickListener(v -> SummaryActivity.open(activity, ride.id, false));
        return card;
    }

    public static String status(String value) {
        if ("completed".equals(value)) return "已完成";
        if ("interrupted".equals(value)) return "意外中断";
        if ("active".equals(value)) return "进行中";
        return "已保存";
    }
}
