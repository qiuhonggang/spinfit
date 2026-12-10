package com.spinfit.bike.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.app.WorkoutStore;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class SummaryActivity extends Activity {
    private static final String[] LABELS = {"速度", "里程", "功率", "踏频"};
    private static final String[] FIELDS = {"speed", "distance", "power", "cadence"};
    private static final String[] UNITS = {"km/h", "km", "W", "rpm"};
    private static final int[] COLORS = {Ui.ACCENT, Ui.BLUE, Ui.PINK, Ui.VIOLET};

    private final Button[] tabs = new Button[LABELS.length];
    private WorkoutStore.Ride ride;
    private Visuals.Chart chart;
    private TextView chartNote;
    private int selectedTab=-1;

    public static void open(Activity activity, long id, boolean fresh) {
        activity.startActivity(new Intent(activity, SummaryActivity.class).putExtra("record", id).putExtra("fresh", fresh));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        BikeSession session = BikeSession.get();
        session.init(this);
        ride = session.store().get(getIntent().getLongExtra("record", -1));
        if (ride == null || (ride.demo && !session.isDemo())) {
            finish();
            return;
        }

        LinearLayout root = Ui.root(this);
        boolean fresh = getIntent().getBooleanExtra("fresh", false);
        root.addView(Ui.topBar(this, fresh ? "骑行总结" : "记录详情", this::finish));
        root.addView(Ui.title(this, ride.name));
        String time = new SimpleDateFormat("M 月 d 日 HH:mm", Locale.CHINA).format(new Date(ride.started));
        Ui.add(this, root, Ui.sub(this, time + " · " + HistoryActivity.status(ride.status)), 12);
        if ("interrupted".equals(ride.status)) {
            Ui.add(this, root, Ui.sub(this, "训练意外中断，已保留最近一次保存的数据。"), 12);
        }

        LinearLayout hero = Ui.card(this);
        Ui.surface(hero, Ui.HERO, 28);
        hero.addView(Ui.tv(this, "骑行时长", 14, Ui.DIM, true));
        hero.addView(Ui.timer(this, Ui.time(ride.seconds), 56, Ui.ACCENT));
        Ui.gap(this, hero, 12);
        hero.addView(metricRow("里程 / km", Ui.val(ride.distance, 2), "均速 / km/h", Ui.val(ride.avgSpeed, 1)));
        Ui.gap(this, hero, 16);
        hero.addView(metricRow("最高速度 / km/h", Ui.val(ride.maxSpeed, 1), "消耗 / kcal", Ui.val(ride.calories, 0)));
        root.addView(hero);
        if ("legacy_samples".equals(ride.speedBasis)) {
            Ui.gap(this, root, 8);
            root.addView(Ui.sub(this, "历史记录的均速根据已保存采样回补。"));
        }

        root.addView(Ui.section(this, "训练曲线", null, null));
        LinearLayout chartCard = Ui.card(this);
        chartCard.addView(chartTabs());
        chart = new Visuals.Chart(this);
        Ui.add(this, chartCard, chart, 8);
        chart.getLayoutParams().height = Ui.dp(this, 196);
        chartNote = Ui.tv(this, "", 12, Ui.DIM, false);
        chartCard.addView(chartNote);
        root.addView(chartCard);
        select(0);

        root.addView(Ui.section(this, "功率与踏频", null, null));
        LinearLayout data = Ui.card(this);
        data.addView(metricRow("平均功率 / W", Ui.val(ride.avgPower, 0), "最高功率 / W", Ui.val(ride.maxPower, 0)));
        Ui.gap(this, data, 16);
        data.addView(Ui.metric(this, "平均踏频 / rpm", Ui.val(ride.avgCad, 0), ""));
        Ui.add(this, root, data, 12);
        root.addView(Ui.sub(this, "设备：" + ride.device + " · 均值按有效采样统计。"));

        LinearLayout footer = Ui.row(this);
        footer.setPadding(Ui.dp(this, Ui.gutter(this)), Ui.dp(this, 8), Ui.dp(this, Ui.gutter(this)), Ui.dp(this, 8));
        footer.setBackgroundColor(Ui.BG);
        Button browse = Ui.primary(this, fresh ? "再骑一节" : "返回记录");
        browse.setOnClickListener(v -> Ui.goTab(this, fresh ? 1 : 2));
        Ui.weight(footer, browse);
        Ui.screen(this, root, footer);
    }

    private LinearLayout metricRow(String left, String leftValue, String right, String rightValue) {
        LinearLayout row = Ui.row(this);
        Ui.weight(row, Ui.metric(this, left, leftValue, ""));
        Ui.weight(row, Ui.metric(this, right, rightValue, ""));
        return row;
    }

    private LinearLayout chartTabs() {
        LinearLayout group = Ui.col(this);
        boolean wrap = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout row = Ui.row(this);
        for (int i = 0; i < LABELS.length; i++) {
            if (wrap && i == 2) {
                Ui.add(this, group, row, 6);
                row = Ui.row(this);
            }
            final int choice = i;
            Button button = Ui.button(this, LABELS[i], Ui.CARD2, Ui.TEXT);
            button.setPadding(0, 0, 0, 0);
            button.setTextSize(13);
            LinearLayout.LayoutParams place = new LinearLayout.LayoutParams(0, -2, 1);
            if (row.getChildCount() > 0) place.leftMargin = Ui.dp(this, 6);
            row.addView(button, place);
            button.setOnClickListener(v -> select(choice));
            tabs[i] = button;
        }
        group.addView(row);
        return group;
    }

    private void select(int index) {
        if (selectedTab == index) return;
        boolean switching = selectedTab >= 0;
        selectedTab = index;
        for (int i = 0; i < tabs.length; i++) {
            boolean selected = i == index;
            Ui.touch(tabs[i], selected ? Ui.VIOLET : Ui.CARD2, 18);
            tabs[i].setTextColor(selected ? Ui.INK : Ui.TEXT);
            tabs[i].setSelected(selected);
        }
        List<float[]> points = BikeSession.get().store().points(ride.id, FIELDS[index]);
        chart.data(points, COLORS[index], UNITS[index]);
        if (switching) Ui.reveal(chart, 5, 210);
        boolean valid = false;
        for (float[] point : points) {
            if (point[1] >= 0) { valid = true; break; }
        }
        chartNote.setText(valid ? "横向滑动查看具体时刻的数据"
                : index == 1 && "legacy_samples".equals(ride.speedBasis) ? "这次训练只保存了总里程。"
                : "这次训练没有收到该项数据。");
    }
}
