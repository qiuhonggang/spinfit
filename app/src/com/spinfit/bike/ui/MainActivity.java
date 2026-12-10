package com.spinfit.bike.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.app.WorkoutStore;
import com.spinfit.bike.core.Metrics;
import com.spinfit.bike.core.ProgramLibrary;
import com.spinfit.bike.core.TrainingProgram;
import java.util.Calendar;
import java.util.List;

public final class MainActivity extends Activity implements BikeSession.StateListener {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            updateHome();
            handler.postDelayed(this, 1000);
        }
    };

    private BikeSession session;
    private CoursePicker coursePicker;
    private int selectedCourse, tab, courseFilter;
    private boolean restorePicker, homeActive, playedHomeIntro;
    private Visuals.Hero flywheel;
    private TextView device, deviceSub, rideContext;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = BikeSession.get();
        session.init(this);
        session.addStateListener(this);
        tab = getIntent().getIntExtra("tab", 0);
        if (state != null) {
            tab = state.getInt("tab");
            selectedCourse = state.getInt("selected_course");
            courseFilter = state.getInt("course_filter");
            restorePicker = state.getBoolean("course_picker");
            playedHomeIntro = state.getBoolean("played_home_intro");
        }
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tab = intent.getIntExtra("tab", 0);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        render();
        handler.post(refresh);
        if (restorePicker) {
            restorePicker = false;
            chooseCourse(true);
        }
    }

    @Override protected void onPause() {
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", tab);
        state.putInt("selected_course", selectedCourse);
        state.putInt("course_filter", courseFilter);
        state.putBoolean("played_home_intro", playedHomeIntro);
        state.putBoolean("course_picker", coursePicker != null && coursePicker.isShowing());
        super.onSaveInstanceState(state);
    }

    private void render() { render(false); }

    private void render(boolean tabChanged) {
        device = null;
        flywheel = null;
        rideContext = null;
        LinearLayout root = Ui.root(this);
        if (tab == 0) home(root);
        else if (tab == 1) ProgramsActivity.populate(this, root, courseFilter, n -> courseFilter = n);
        else HistoryActivity.populate(this, root);
        Ui.screen(this, root, Ui.nav(this, tab, tabChanged, this::showTab));
        if (tabChanged) Ui.reveal(root, 7, 240);
        if (flywheel != null && (!playedHomeIntro || tabChanged)) {
            playedHomeIntro = true;
            Visuals.Hero wheel = flywheel;
            wheel.post(wheel::spin);
        }
    }

    private void showTab(int value) {
        if (tab == value) return;
        tab = value;
        render(true);
    }

    private void home(LinearLayout root) {
        LinearLayout header = Ui.row(this);
        TextView title = Ui.title(this, "SpinFit");
        Ui.weight(header, title);
        header.addView(Ui.iconButton(this, "settings", "训练设置",
                        () -> startActivity(new Intent(this, SettingsActivity.class))),
                new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        Ui.add(this, root, header, 16);

        if (Ui.wide(this)) {
            LinearLayout columns = Ui.row(this);
            columns.setGravity(Gravity.TOP);
            Ui.weight(columns, hero());
            LinearLayout sidebar = Ui.col(this);
            sidebar.addView(deviceCard());
            sidebar.addView(weekStats());
            LinearLayout.LayoutParams side = new LinearLayout.LayoutParams(0, -2, 1);
            side.leftMargin = Ui.dp(this, 16);
            columns.addView(sidebar, side);
            root.addView(columns);
        } else {
            Ui.add(this, root, hero(), 14);
            root.addView(deviceCard());
        }
        root.addView(Ui.section(this, "日常骑行", "全部课程", () -> showTab(1)));
        ProgramsActivity.programCard(this, root, ProgramLibrary.byId("endurance"));
        if (!Ui.wide(this)) root.addView(weekStats());
        updateHome();
    }

    private FrameLayout hero() {
        homeActive = session.active();
        FrameLayout hero = new FrameLayout(this);
        Ui.surface(hero, Ui.HERO, 30);
        hero.setClipToOutline(true);
        Visuals.Hero wheel = new Visuals.Hero(this);
        flywheel = wheel;
        hero.addView(wheel, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout content = Ui.col(this);
        int pad = Ui.dp(this, 22);
        content.setPadding(pad, pad, Ui.dp(this, 12), pad);
        content.addView(Ui.pill(this, session.active() ? "训练进行中" : "动感单车", Ui.VIOLET));
        Ui.gap(this, content, 14);
        TextView heading = Ui.tv(this, session.active() ? session.program().name : "开始骑行", 34, Ui.TEXT, true);
        content.addView(heading);
        Ui.gap(this, content, 8);
        rideContext = Ui.tv(this, "自由骑行或跟课训练", 14, Ui.DIM, false);
        content.addView(rideContext);
        Ui.gap(this, content, 22);
        Button start = Ui.primary(this, session.active() ? "继续训练" : "选择课程");
        start.setOnClickListener(v -> {
            if (session.active()) startActivity(new Intent(this, RideActivity.class));
            else {
                wheel.spin();
                chooseCourse(false);
            }
        });
        content.addView(start, new LinearLayout.LayoutParams(-2, -2));
        hero.addView(content, new FrameLayout.LayoutParams(-1, -2));
        return hero;
    }

    private LinearLayout deviceCard() {
        LinearLayout card = Ui.row(this);
        Ui.touch(card, Ui.CARD, 22);
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, pad, pad, pad);
        Visuals.Icon icon = new Visuals.Icon(this, "bluetooth", Ui.BLUE);
        Ui.surface(icon, Ui.CARD2, 16);
        card.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        LinearLayout labels = Ui.col(this);
        labels.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        device = Ui.tv(this, "", 15, Ui.TEXT, true);
        deviceSub = Ui.tv(this, "", 13, Ui.DIM, false);
        labels.addView(device);
        Ui.gap(this, labels, 4);
        labels.addView(deviceSub);
        Ui.weight(card, labels);
        card.addView(new Visuals.Icon(this, "arrow", Ui.DIM),
                new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        card.setOnClickListener(v -> startActivity(new Intent(this, ScanActivity.class)));
        return card;
    }

    private LinearLayout weekStats() {
        LinearLayout group = Ui.col(this);
        group.addView(Ui.section(this, "本周骑行", "查看记录", () -> showTab(2)));
        Calendar start = Calendar.getInstance();
        int daysSinceMonday = (start.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        start.add(Calendar.DAY_OF_YEAR, -daysSinceMonday);
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        long monday = start.getTimeInMillis();
        int seconds = 0, count = 0;
        float distance = 0;
        boolean hasDistance = false;
        for (WorkoutStore.Ride ride : session.store().list(false)) {
            if (ride.started < monday) continue;
            seconds += ride.seconds;
            count++;
            if (ride.distance >= 0) {
                distance += ride.distance;
                hasDistance = true;
            }
        }
        LinearLayout stats = Ui.row(this);
        Ui.weight(stats, Ui.metric(this, "时长 / 分钟", String.valueOf(seconds / 60), ""));
        Ui.weight(stats, Ui.metric(this, "次数", String.valueOf(count), ""));
        Ui.weight(stats, Ui.metric(this, "里程 / km", hasDistance ? Ui.val(distance, 1) : "—", ""));
        group.addView(stats);
        return group;
    }

    private void chooseCourse(boolean restoring) {
        if (session.active()) {
            startActivity(new Intent(this, RideActivity.class));
            return;
        }
        List<TrainingProgram> courses = ProgramLibrary.all();
        if (!restoring || selectedCourse < 0 || selectedCourse >= courses.size()) selectedCourse = 0;
        coursePicker = new CoursePicker(this, courses, selectedCourse, index -> selectedCourse = index,
                index -> ProgramDetailActivity.open(this, courses.get(index).id));
        coursePicker.setOnDismissListener(dialog -> {
            if (coursePicker == dialog) coursePicker = null;
        });
        coursePicker.show();
    }

    private void updateHome() {
        if (device == null) return;
        if (session.active() != homeActive) {
            render();
            return;
        }
        update(device, session.isConnected() ? session.deviceName() : "连接单车");
        update(deviceSub, !session.isConnected() ? "打开单车蓝牙后搜索连接"
                : session.fresh() ? "数据同步中" : "等待踩踏唤醒");
        if (session.active() && rideContext != null) {
            Metrics metrics = session.engine().snapshot();
            String phase = session.program().freeRide ? "自由骑行" : "第 " + (metrics.stageIndex + 1)
                    + " / " + metrics.stageCount + " 段 · " + metrics.stageName;
            update(rideContext, phase + (metrics.paused ? " · 已暂停" : ""));
        }
    }

    private static void update(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    @Override public void onState(int state, String message) {
        if (state >= 0) runOnUiThread(this::updateHome);
    }

    @Override protected void onDestroy() {
        session.removeStateListener(this);
        handler.removeCallbacksAndMessages(null);
        if (coursePicker != null) coursePicker.dismiss();
        super.onDestroy();
    }
}
