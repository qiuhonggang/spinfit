package com.spinfit.bike.ui;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.ble.BikeSource;
import com.spinfit.bike.core.Metrics;
import com.spinfit.bike.core.ResistanceScale;
import com.spinfit.bike.core.Segment;
import com.spinfit.bike.core.TelemetryStats;
import com.spinfit.bike.core.TrainingProgram;

/** Course progress and controls for a single active ride. */
public final class RideActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            render();
            if (visible && !opening) handler.postDelayed(this, 500);
        }
    };

    private BikeSession session;
    private TrainingProgram program;
    private LinearLayout phaseHeader;
    private TextView connection, phasePosition, phaseName, phaseClock, elapsed, guidance, next;
    private TextView power, cadence, speed, distance, calories, actual, control, resistanceNote, warning;
    private Button pause, auto, minus, plus, reconnect;
    private Visuals.Profile profile;
    private AlertDialog endConfirmation;
    private GradientDrawable phaseSurface, nextSurface;
    private ValueAnimator phaseTint;
    private int highlightedStage = -1;
    private boolean nextHighlighted;
    private int displayedStage = -1;
    private boolean visible, opening;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        session = BikeSession.get();
        session.init(this);
        program = session.program();
        if (session.engine() == null || program == null) {
            finish();
            return;
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = Ui.root(this);
        root.addView(header());
        Ui.gap(this, root, 8);
        root.addView(warnings());
        if (Ui.wide(this)) {
            LinearLayout columns = Ui.row(this);
            columns.setGravity(Gravity.TOP);
            Ui.weight(columns, phaseCard());
            LinearLayout right = Ui.col(this);
            Ui.add(this, right, resistanceCard(), 12);
            right.addView(dataCard());
            LinearLayout.LayoutParams side = new LinearLayout.LayoutParams(0, -2, 1);
            side.leftMargin = Ui.dp(this, 16);
            columns.addView(right, side);
            root.addView(columns);
        } else {
            Ui.add(this, root, phaseCard(), 12);
            Ui.add(this, root, resistanceCard(), 12);
            root.addView(dataCard());
        }
        Ui.screen(this, root, footer());
        render();
        if (!opening && state != null && state.getBoolean("end_confirmation")) confirmEnd();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putBoolean("end_confirmation", endConfirmation != null && endConfirmation.isShowing());
        super.onSaveInstanceState(state);
    }

    private LinearLayout header() {
        LinearLayout row = Ui.row(this);
        row.addView(Ui.iconButton(this, "back", "返回骑行首页", () -> Ui.goTab(this, 0)),
                new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        TextView title = Ui.tv(this, program.name, 17, Ui.TEXT, true);
        title.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 8), 0);
        Ui.weight(row, title);
        connection = Ui.pill(this, "", Ui.VIOLET);
        row.addView(connection);
        return row;
    }

    private LinearLayout warnings() {
        LinearLayout column = Ui.col(this);
        warning = Ui.tv(this, "", 14, Ui.WARN, true);
        warning.setPadding(0, 0, 0, Ui.dp(this, 8));
        warning.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        warning.setVisibility(View.GONE);
        column.addView(warning);
        reconnect = Ui.button(this, "重新连接单车", Ui.CARD2, Ui.TEXT);
        reconnect.setVisibility(View.GONE);
        reconnect.setOnClickListener(v -> {
            if (session.reconnectCurrentBike()) {
                Toast.makeText(this, "正在重新连接原单车", Toast.LENGTH_SHORT).show();
            }
        });
        Ui.add(this, column, reconnect, 8);
        return column;
    }

    private LinearLayout phaseCard() {
        LinearLayout card = Ui.card(this);
        card.setTag("ride-phase");
        Ui.surface(card, Ui.HERO, 28);
        phaseSurface = (GradientDrawable) card.getBackground();
        boolean compact = Ui.wide(this) && getResources().getConfiguration().screenHeightDp < 440;
        int pad = Ui.dp(this, 16);
        int vertical = Ui.dp(this, compact ? 12 : 16);
        card.setPadding(pad, vertical, pad, vertical);

        phaseHeader = Ui.col(this);
        phasePosition = Ui.tv(this, "", 13, Ui.VIOLET, true);
        phasePosition.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        phaseHeader.addView(phasePosition);
        Ui.gap(this, phaseHeader, compact ? 4 : 6);
        phaseName = Ui.tv(this, "", 24, Ui.TEXT, true);
        phaseHeader.addView(phaseName);
        card.addView(phaseHeader);

        boolean stacked = getResources().getConfiguration().fontScale > 1.25f;
        LinearLayout timeRow = stacked ? Ui.col(this) : Ui.row(this);
        phaseClock = Ui.timer(this, "00:00", 52, Ui.ACCENT);
        phaseClock.setSingleLine(true);
        phaseClock.setAutoSizeTextTypeUniformWithConfiguration(32, 52, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        int clockWidth = Ui.dp(this, 136);
        int clockHeight = Ui.dp(this, stacked ? 60 : compact ? 47 : 58);
        timeRow.addView(phaseClock, new LinearLayout.LayoutParams(stacked ? -1 : clockWidth, clockHeight));
        LinearLayout timeInfo = Ui.col(this);
        timeInfo.addView(Ui.tv(this, program.freeRide ? "骑行用时" : "本段剩余", 14, Ui.TEXT, true));
        Ui.gap(this, timeInfo, 3);
        elapsed = Ui.tv(this, "", 12, Ui.DIM, false);
        timeInfo.addView(elapsed);
        if (stacked) timeRow.addView(timeInfo);
        else Ui.weight(timeRow, timeInfo);
        card.addView(timeRow);

        if (!program.freeRide) {
            profile = new Visuals.Profile(this, program, true);
            card.addView(profile, new LinearLayout.LayoutParams(-1, Ui.dp(this, compact ? 28 : 42)));
        }
        guidance = Ui.tv(this, "", 13, Ui.DIM, false);
        next = Ui.tv(this, "", 13, Ui.TEXT, true);
        next.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
        Ui.surface(next, Ui.CARD2, 12);
        nextSurface = (GradientDrawable) next.getBackground();
        Ui.gap(this, card, 8);
        Ui.add(this, card, compact ? next : guidance, 8);
        Ui.add(this, card, compact ? guidance : next, 0);
        return card;
    }

    private LinearLayout resistanceCard() {
        LinearLayout card = Ui.card(this);
        int pad = Ui.dp(this, 12);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout heading = Ui.row(this);
        Ui.weight(heading, Ui.tv(this, "阻力控制", 16, Ui.TEXT, true));
        auto = Ui.button(this, "恢复自动", Ui.CARD2, Ui.DIM);
        auto.setTextSize(12);
        auto.setMinHeight(Ui.dp(this, 48));
        auto.setMinimumHeight(Ui.dp(this, 48));
        auto.setOnClickListener(v -> {
            session.setAuto(!session.engine().isAutoResistance());
            render();
        });
        if (program.freeRide) auto.setVisibility(View.GONE);
        heading.addView(auto);
        card.addView(heading);
        Ui.gap(this, card, 4);

        LinearLayout controls = Ui.row(this);
        minus = Ui.circleButton(this, "−", Ui.CARD2, Ui.TEXT);
        minus.setContentDescription("降低一档阻力");
        minus.setOnClickListener(v -> adjust(-1));
        controls.addView(minus, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout value = Ui.col(this);
        value.setGravity(Gravity.CENTER);
        actual = Ui.timer(this, "—", 32, Ui.TEXT);
        value.addView(actual);
        control = Ui.tv(this, "单车实测", 12, Ui.DIM, false);
        control.setGravity(Gravity.CENTER);
        value.addView(control);
        Ui.weight(controls, value);
        plus = Ui.circleButton(this, "+", Ui.CARD2, Ui.TEXT);
        plus.setContentDescription("增加一档阻力");
        plus.setOnClickListener(v -> adjust(1));
        controls.addView(plus, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        card.addView(controls);
        resistanceNote = Ui.tv(this, "", 12, Ui.DIM, false);
        resistanceNote.setPadding(0, Ui.dp(this, 8), 0, 0);
        resistanceNote.setVisibility(View.GONE);
        card.addView(resistanceNote);
        return card;
    }

    private LinearLayout dataCard() {
        LinearLayout card = Ui.card(this);
        card.addView(Ui.tv(this, "骑行数据", 16, Ui.TEXT, true));
        Ui.gap(this, card, 12);
        LinearLayout primary = Ui.row(this);
        power = metric(primary, "功率 / W");
        cadence = metric(primary, "踏频 / rpm");
        card.addView(primary);
        Ui.gap(this, card, 12);
        card.addView(Ui.divider(this), new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));
        Ui.gap(this, card, 12);
        LinearLayout secondary = Ui.row(this);
        speed = metric(secondary, "速度 km/h");
        distance = metric(secondary, "里程 km");
        calories = metric(secondary, "消耗 kcal");
        card.addView(secondary);
        return card;
    }

    private TextView metric(LinearLayout row, String label) {
        LinearLayout item = Ui.col(this);
        TextView value = Ui.timer(this, "—", 28, Ui.TEXT);
        value.setSingleLine(true);
        value.setAutoSizeTextTypeUniformWithConfiguration(14, 28, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        item.addView(value, new LinearLayout.LayoutParams(-1, Ui.dp(this, 38)));
        item.addView(Ui.tv(this, label, 12, Ui.DIM, false));
        Ui.weight(row, item);
        return value;
    }

    private LinearLayout footer() {
        LinearLayout row = Ui.row(this);
        int pad = Ui.dp(this, Ui.gutter(this));
        row.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));
        row.setBackgroundColor(Ui.BG);
        pause = Ui.primary(this, "暂停训练");
        pause.setOnClickListener(v -> {
            if (!session.engine().isPaused()) session.pause();
            else if (!session.resume()) {
                Ui.dialog(this, "等待单车数据", "请确认单车电源与蓝牙连接，并踩动踏板。数据恢复后再点击继续。");
            }
            render();
        });
        Ui.weight(row, pause);
        Button end = Ui.button(this, "结束", Ui.CARD2, Ui.TEXT);
        end.setSingleLine(true);
        end.setAutoSizeTextTypeUniformWithConfiguration(12, 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        end.setOnClickListener(v -> confirmEnd());
        LinearLayout.LayoutParams action = new LinearLayout.LayoutParams(Ui.dp(this, 88), -2);
        action.leftMargin = Ui.dp(this, 10);
        row.addView(end, action);
        return row;
    }

    private void render() {
        if (session.engine() == null || opening) return;
        Metrics metrics = session.engine().snapshot();
        if (metrics.finished) {
            showSaved();
            return;
        }
        boolean paused = session.engine().isPaused();
        BikeSource.Sample sample = session.fresh() ? session.lastSample() : null;
        update(connection, !session.isConnected() ? "连接已断开" : sample != null ? "单车已连接" : "等待数据");
        connection.setTextColor(sample == null ? Ui.WARN : Ui.VIOLET);

        renderPhase(metrics, paused);
        update(power, sample != null && sample.powerValid ? Ui.val(sample.powerW, 0) : "—");
        update(cadence, sample != null && sample.cadenceValid ? Ui.val(sample.cadenceRpm, 0) : "—");
        update(speed, sample != null && sample.speedValid ? Ui.val(sample.speedKph, 1) : "—");
        TelemetryStats stats = session.stats();
        update(distance, stats != null && stats.distanceSeen ? Ui.val(stats.distance, 2) : "—");
        update(calories, stats != null && stats.caloriesSeen ? Ui.val(stats.calories, 0) : "—");

        String message = session.saveError();
        if (message.isEmpty() && session.dataPaused()) message = "数据中断，训练已暂停";
        update(warning, message);
        warning.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
        reconnect.setVisibility(session.dataPaused() && !session.isDemo() ? View.VISIBLE : View.GONE);
        renderResistance(metrics, sample, paused);
        String action = paused ? "继续训练" : "暂停训练";
        if (!action.contentEquals(pause.getText())) {
            pause.setText(action);
            Ui.reveal(pause, 0, 190);
        }
    }

    private void renderPhase(Metrics metrics, boolean paused) {
        if (program.freeRide) {
            update(phasePosition, "自由骑行");
            update(phaseName, paused ? "已暂停" : "进行中");
            update(phaseClock, Ui.time(metrics.elapsedSec));
            update(elapsed, "不限时");
            update(guidance, "保持顺畅踩踏，按体感调节阻力。");
            update(next, "随时可以结束并保存");
            return;
        }
        int index = metrics.stageIndex;
        Segment segment = program.segments[index];
        if (index != displayedStage) {
            int tint = Ui.zoneColor(segment.zone);
            phasePosition.setTextColor(tint);
            phaseClock.setTextColor(tint);
            update(phaseName, segment.name);
            boolean changed = displayedStage >= 0;
            displayedStage = index;
            tintPhase(tint, changed && !paused);
            if (changed && !paused) {
                Ui.reveal(phaseHeader, 7, 260);
                Ui.reveal(phaseClock, 4, 210);
            }
        }
        update(phasePosition, "第 " + (index + 1) + " / " + program.segments.length + " 段 · " + segment.phase.label
                + (paused ? " · 已暂停" : ""));
        int secondsLeft = metrics.stageRemainingSec;
        update(phaseClock, Ui.time(secondsLeft));
        update(elapsed, "全程 " + Ui.time(metrics.elapsedSec) + " / " + Ui.time(program.totalSeconds()));
        String reference = "参考 " + segment.targetCadence + " rpm";
        if (metrics.targetPowerW > 0) reference += " / " + Math.round(metrics.targetPowerW) + " W";
        update(guidance, reference + "  ·  " + segment.hint);
        Segment upcoming = index + 1 < program.segments.length ? program.segments[index + 1] : null;
        update(next, upcoming == null ? "最后一段 · 结束后自动保存"
                : (secondsLeft <= 10 ? "即将进入  " : "下一段  ") + upcoming.name + " · " + Ui.time(upcoming.durationSec));
        boolean upcomingSoon = upcoming != null && secondsLeft <= 10 && !paused;
        if (upcomingSoon != nextHighlighted) {
            nextHighlighted = upcomingSoon;
            next.setTextColor(upcomingSoon ? Ui.ACCENT : Ui.TEXT);
            nextSurface.setColor(upcomingSoon ? Ui.mix(Ui.CARD2, Ui.ACCENT, .11f) : Ui.CARD2);
            nextSurface.setStroke(upcomingSoon ? Ui.dp(this, 1) : 0, Ui.ACCENT);
        }
        if (upcomingSoon && highlightedStage != index) {
            highlightedStage = index;
            Ui.pop(next, .979f, 310);
        }
        profile.position(index, metrics.elapsedSec, !paused);
    }

    private void tintPhase(int accent, boolean animate) {
        if (phaseTint != null) phaseTint.cancel();
        if (!animate || !Ui.motionEnabled()) {
            phaseSurface.setColor(Ui.mix(Ui.HERO, accent, .045f));
            return;
        }
        phaseTint = ValueAnimator.ofFloat(.18f, .045f);
        phaseTint.setDuration(490);
        phaseTint.setInterpolator(Ui.motionCurve());
        phaseTint.addUpdateListener(a -> phaseSurface.setColor(Ui.mix(Ui.HERO, accent, (float) a.getAnimatedValue())));
        phaseTint.start();
    }

    private void renderResistance(Metrics metrics, BikeSource.Sample sample, boolean paused) {
        update(actual, sample != null && sample.resistanceValid ? ResistanceScale.format(sample.resistance) : "—");
        update(control, metrics.autoResistance ? "实测 / 目标 " + ResistanceScale.format(metrics.targetResistance) + " 档" : "单车实测");
        update(auto, metrics.autoResistance ? "自动调阻 · 开" : "恢复自动");
        auto.setTextColor(metrics.autoResistance ? Ui.VIOLET : Ui.DIM);
        auto.setEnabled(!paused);
        auto.setAlpha(paused ? .45f : 1f);
        BikeSource source = session.source();
        boolean manualKnob = source != null && !source.supportsResistanceTarget() && !session.isDemo();
        boolean controllable = !paused && !manualKnob;
        minus.setEnabled(controllable);
        plus.setEnabled(controllable);
        minus.setAlpha(controllable ? 1f : .45f);
        plus.setAlpha(controllable ? 1f : .45f);
        String message = "";
        BikeSource.WriteResult write = session.lastWrite();
        if (manualKnob) message = "请使用车上旋钮调节阻力";
        else if (!session.isDemo() && write != null) {
            if (!write.sent) message = write.message;
            else if (session.ble() != null && !session.ble().resistanceControlVerified()) {
                message = session.ble().controlStatus();
            }
        }
        update(resistanceNote, message);
        resistanceNote.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void adjust(int delta) { session.adjustBy(delta); render(); }

    private static void update(TextView view, String value) {
        if (!value.contentEquals(view.getText())) view.setText(value);
    }

    private void confirmEnd() {
        if (opening || endConfirmation != null) return;
        endConfirmation = new AlertDialog.Builder(this).setTitle("结束这次骑行？")
                .setMessage("当前训练与有效数据将保存在本地记录中。")
                .setNegativeButton("返回", null).setPositiveButton("结束并保存", (d, w) -> finishRide()).create();
        endConfirmation.setOnDismissListener(dialog -> endConfirmation = null);
        endConfirmation.show();
    }

    private void finishRide() {
        session.finishWorkout();
        if (!session.saveError().isEmpty()) {
            Ui.dialog(this, "未能保存", session.saveError());
            return;
        }
        showSaved();
    }

    private void showSaved() {
        if (opening) return;
        opening = true;
        SummaryActivity.open(this, session.recordId(), true);
        finish();
    }

    @Override protected void onResume() {
        super.onResume();
        if (program != null && !isFinishing()) {
            visible = true;
            handler.post(refresh);
        }
    }

    @Override protected void onPause() {
        visible = false;
        handler.removeCallbacks(refresh);
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (phaseTint != null) phaseTint.cancel();
        if (endConfirmation != null) endConfirmation.dismiss();
        super.onDestroy();
    }

    @Override public void onBackPressed() { Ui.goTab(this, 0); }
}
