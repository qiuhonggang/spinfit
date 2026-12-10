package com.spinfit.bike.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.core.ProgramLibrary;
import com.spinfit.bike.core.Segment;
import com.spinfit.bike.core.TrainingProgram;

public final class ProgramDetailActivity extends Activity {
    private TrainingProgram program;
    private Button start;

    public static void open(Activity activity, String id) {
        activity.startActivity(new Intent(activity, ProgramDetailActivity.class).putExtra("id", id));
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        BikeSession.get().init(this);
        program = ProgramLibrary.byId(getIntent().getStringExtra("id"));

        LinearLayout root = Ui.root(this);
        root.addView(Ui.topBar(this, "课程详情", this::finish));
        root.addView(courseOverview(state == null));
        if (!program.freeRide) {
            root.addView(Ui.section(this, "训练阶段", null, null));
            for (int index = 0; index < program.segments.length; index++) {
                Ui.add(this, root, stageRow(index), 8);
            }
        }
        Ui.gap(this, root, 12);
        root.addView(Ui.sub(this, resistanceGuide()));

        LinearLayout footer = Ui.col(this);
        int pad = Ui.dp(this, Ui.gutter(this));
        footer.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));
        footer.setBackgroundColor(Ui.BG);
        start = Ui.primary(this, "开始骑行");
        start.setOnClickListener(v -> begin());
        footer.addView(start);
        Ui.screen(this, root, footer);
    }

    private LinearLayout courseOverview(boolean animate) {
        LinearLayout card = Ui.card(this);
        Ui.surface(card, Ui.HERO, 28);
        int accent = ProgramsActivity.accent(program.category);
        card.addView(Ui.pill(this, program.freeRide ? "不限时" : program.category.label + " · "
                + ProgramLibrary.effort(program), accent));
        Ui.gap(this, card, 12);
        card.addView(Ui.tv(this, program.name, 32, Ui.TEXT, true));
        Ui.gap(this, card, 6);
        card.addView(Ui.sub(this, program.subtitle));
        if (!program.freeRide) {
            Ui.gap(this, card, 18);
            Visuals.Profile profile = new Visuals.Profile(this, program);
            card.addView(profile, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));
            if (animate) profile.post(profile::revealBars);
            Ui.gap(this, card, 8);
            LinearLayout meta = Ui.row(this);
            Ui.weight(meta, Ui.tv(this, program.segments.length + " 段", 13, Ui.DIM, true));
            meta.addView(Ui.tv(this, program.totalSeconds() / 60 + " 分钟", 15, accent, true));
            card.addView(meta);
        }
        Ui.gap(this, card, 16);
        card.addView(Ui.sub(this, program.science));
        return card;
    }

    private LinearLayout stageRow(int index) {
        Segment segment = program.segments[index];
        LinearLayout card = Ui.card(this);
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout row = Ui.row(this);
        row.setGravity(Gravity.TOP);
        TextView position = Ui.timer(this, String.valueOf(index + 1), 22, Ui.zoneColor(segment.zone));
        position.setGravity(Gravity.CENTER);
        Ui.surface(position, Ui.CARD2, 12);
        row.addView(position, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 40)));
        LinearLayout text = Ui.col(this);
        text.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 6), 0);
        text.addView(Ui.tv(this, segment.phase.label, 12, Ui.zoneColor(segment.zone), true));
        Ui.gap(this, text, 4);
        text.addView(Ui.tv(this, segment.name, 16, Ui.TEXT, true));
        Ui.weight(row, text);
        row.addView(Ui.timer(this, Ui.time(segment.durationSec), 18, Ui.TEXT));
        card.addView(row);
        Ui.gap(this, card, 8);
        card.addView(Ui.sub(this, segment.hint));
        Ui.gap(this, card, 4);
        card.addView(Ui.tv(this, "参考踏频 " + segment.targetCadence + " rpm · "
                + Math.round(segment.targetPowerPct) + "% FTP", 12, Ui.DIM, false));
        return card;
    }

    private String resistanceGuide() {
        switch (program.resistanceMode()) {
            case STAGED: return "支持控阻的单车会按阶段调整参考阻力，骑行中可手动接管。";
            case FIXED: return "开始时设置课程阻力，骑行中可手动调整。";
            default: return "自由骑行保留单车当前阻力。";
        }
    }

    @Override protected void onResume() {
        super.onResume();
        BikeSession session = BikeSession.get();
        start.setText(session.active() ? "继续当前训练"
                : session.isConnected() ? "开始骑行" : "连接单车后开始");
    }

    private void begin() {
        BikeSession session = BikeSession.get();
        if (session.active()) {
            startActivity(new Intent(this, RideActivity.class));
        } else if (!session.isConnected()) {
            startActivity(new Intent(this, ScanActivity.class));
        } else if (ProgramLibrary.advanced(program)) {
            new AlertDialog.Builder(this).setTitle("开始进阶课程？")
                    .setMessage("这节课包括较高强度的输出。以动作稳定和自身体感为准，骑行中可以降低阻力。")
                    .setNegativeButton("再看看", null).setPositiveButton("开始训练", (d, w) -> launch()).show();
        } else {
            launch();
        }
    }

    private void launch() {
        try {
            BikeSession session = BikeSession.get();
            session.startProgram(program);
            if (session.active()) startActivity(new Intent(this, RideActivity.class));
            else Ui.dialog(this, "未连接单车", "请重新连接单车后开始骑行。");
        } catch (RuntimeException error) {
            Ui.dialog(this, "暂时无法开始", "请检查手机剩余空间和蓝牙连接后重试。");
        }
    }
}
