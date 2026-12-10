package com.spinfit.bike.ui;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.spinfit.bike.app.BikeSession;
import com.spinfit.bike.core.ProgramLibrary;
import com.spinfit.bike.core.TrainingProgram;
import java.util.function.IntConsumer;

public final class ProgramsActivity extends Activity {
    private static final TrainingProgram.Category[] GROUPS = TrainingProgram.Category.values();
    private static final String[] FILTERS = {"全部", "恢复入门", "有氧耐力", "节奏间歇"};

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        BikeSession.get().init(this);
        LinearLayout root = Ui.root(this);
        populate(this, root, 0, n -> {});
        Ui.screen(this, root, Ui.nav(this, 1, n -> Ui.goTab(this, n)));
    }

    public static void populate(Activity activity, LinearLayout root, int filter, IntConsumer onFilter) {
        root.addView(Ui.title(activity, "骑行课程"));
        root.addView(Ui.sub(activity, "自由骑行与 " + (ProgramLibrary.all().size() - 1) + " 节分段课"));
        Ui.gap(activity, root, 18);

        LinearLayout controls = Ui.col(activity);
        LinearLayout row = Ui.row(activity);
        LinearLayout list = Ui.col(activity);
        Button[] buttons = new Button[FILTERS.length];
        boolean wrap = activity.getResources().getConfiguration().fontScale > 1.25f
                || activity.getResources().getConfiguration().screenWidthDp < 360;
        for (int index = 0; index < FILTERS.length; index++) {
            if (wrap && index == 2) {
                Ui.add(activity, controls, row, 8);
                row = Ui.row(activity);
            }
            final int choice = index;
            Button button = Ui.button(activity, FILTERS[index], Ui.CARD, Ui.DIM);
            button.setTextSize(13);
            button.setPadding(Ui.dp(activity, 4), Ui.dp(activity, 8), Ui.dp(activity, 4), Ui.dp(activity, 8));
            LinearLayout.LayoutParams placement = new LinearLayout.LayoutParams(0, -1, 1);
            if (row.getChildCount() > 0) placement.leftMargin = Ui.dp(activity, 8);
            row.addView(button, placement);
            buttons[index] = button;
            button.setOnClickListener(v -> {
                if (v.isSelected()) return;
                onFilter.accept(choice);
                select(activity, buttons, list, choice);
                Ui.reveal(list, 8, 220);
            });
        }
        controls.addView(row);
        root.addView(controls);
        root.addView(list);
        select(activity, buttons, list, filter);
    }

    private static void select(Activity activity, Button[] buttons, LinearLayout list, int filter) {
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setSelected(i == filter);
            Ui.touch(buttons[i], i == filter ? Ui.VIOLET : Ui.CARD, 24);
            buttons[i].setTextColor(i == filter ? Ui.INK : Ui.TEXT);
        }
        list.removeAllViews();
        for (TrainingProgram.Category group : GROUPS) {
            if (filter != 0 && GROUPS[filter] != group) continue;
            if (group != TrainingProgram.Category.FREE) list.addView(Ui.section(activity, group.label, null, null));
            else Ui.gap(activity, list, 16);
            for (TrainingProgram program : ProgramLibrary.all()) {
                if (program.category == group) programCard(activity, list, program);
            }
        }
    }

    static void programCard(Activity activity, LinearLayout parent, TrainingProgram program) {
        LinearLayout card = Ui.card(activity);
        card.setTag(program.id);
        int accent = accent(program.category);
        LinearLayout header = Ui.row(activity);
        TextView name = Ui.tv(activity, program.name, 21, Ui.TEXT, true);
        name.setPadding(0, 0, Ui.dp(activity, 8), 0);
        Ui.weight(header, name);
        header.addView(Ui.pill(activity, program.freeRide ? "不限时" : program.totalSeconds() / 60 + " 分钟", accent));
        card.addView(header);
        Ui.gap(activity, card, 8);
        card.addView(Ui.sub(activity, program.subtitle));
        if (!program.freeRide) {
            Ui.gap(activity, card, 12);
            card.addView(new Visuals.Profile(activity, program), new LinearLayout.LayoutParams(-1, Ui.dp(activity, 31)));
        }
        Ui.gap(activity, card, 8);
        LinearLayout footer = Ui.row(activity);
        TextView status = Ui.tv(activity, program.freeRide ? "手动调阻" :
                ProgramLibrary.effort(program) + " · " + program.segments.length + " 段", 13, accent, true);
        Ui.weight(footer, status);
        footer.addView(new Visuals.Icon(activity, "arrow", accent),
                new LinearLayout.LayoutParams(Ui.dp(activity, 24), Ui.dp(activity, 24)));
        card.addView(footer);
        Ui.touch(card, Ui.CARD, 22);
        card.setContentDescription(program.name + "，" + (program.freeRide ? "不限时" :
                program.totalSeconds() / 60 + "分钟，" + program.segments.length + "段")
                + "，" + program.subtitle + "，查看课程");
        card.setOnClickListener(v -> ProgramDetailActivity.open(activity, program.id));
        Ui.add(activity, parent, card, 12);
    }

    static int accent(TrainingProgram.Category category) {
        switch (category) {
            case EASY: return Ui.BLUE;
            case ENDURANCE: return Ui.VIOLET;
            case INTENSITY: return Ui.PINK;
            default: return Ui.ACCENT;
        }
    }
}
