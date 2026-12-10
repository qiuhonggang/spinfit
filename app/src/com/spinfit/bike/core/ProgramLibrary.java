package com.spinfit.bike.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.spinfit.bike.core.Segment.Phase.COOLDOWN;
import static com.spinfit.bike.core.Segment.Phase.MAIN;
import static com.spinfit.bike.core.Segment.Phase.RECOVERY;
import static com.spinfit.bike.core.Segment.Phase.WARMUP;
import static com.spinfit.bike.core.TrainingProgram.Category.*;

/** Built-in indoor cycling sessions. IDs stay stable for existing training records. */
public final class ProgramLibrary {
    private static final List<TrainingProgram> ALL = build();

    private ProgramLibrary() {}

    public static List<TrainingProgram> all() { return ALL; }

    public static TrainingProgram byId(String id) {
        for (TrainingProgram program : ALL) {
            if (program.id.equals(id)) return program;
        }
        return ALL.get(0);
    }

    private static Segment segment(Segment.Phase phase, String name, int minutes,
                                   int power, int resistance, int cadence, String hint) {
        return segment(phase, name, minutes, power, resistance, cadence, hint, 0);
    }

    private static Segment segment(Segment.Phase phase, String name, int minutes,
                                   int power, int resistance, int cadence, String hint, int rampSec) {
        int zone = power < 55 ? 1 : power < 75 ? 2 : power < 90 ? 3 : power < 105 ? 4 : 5;
        return new Segment(phase, name, hint, minutes * 60, power, resistance, cadence, zone, rampSec);
    }

    private static Segment warmup(int minutes, int power, int resistance, int cadence) {
        return segment(WARMUP, "渐进热身", minutes, power, resistance, cadence, "轻踩起步，逐渐加快踏频");
    }

    private static Segment cooldown(int minutes) {
        return segment(COOLDOWN, "慢踩放松", minutes, 35, 10, 65, "放松双肩，逐步降低输出");
    }

    private static TrainingProgram course(String id, String name, TrainingProgram.Category category,
                                          String subtitle, String guidance, Segment... segments) {
        return new TrainingProgram(id, name, subtitle, guidance, category, segments);
    }

    private static List<TrainingProgram> build() {
        List<TrainingProgram> courses = new ArrayList<>();
        courses.add(course("free", "自由骑行", TrainingProgram.Category.FREE,
                "不限时，自己掌握节奏", "按自己的节奏骑行，开始后保留单车当前阻力，可随时手动调整。",
                segment(Segment.Phase.FREE, "自由骑行", 30, 0, 15, 80, "保持顺畅踩踏")));

        courses.add(course("beginner", "轻松入门", EASY,
                "5 分钟热身 / 10 分钟轻踩 / 5 分钟放松", "适合第一次骑行或久未运动。坐稳后找一个能轻松说话的节奏。",
                warmup(5, 40, 12, 70),
                segment(MAIN, "轻松稳踩", 10, 55, 22, 75, "均匀踩踏，保持可以对话"),
                cooldown(5)));
        courses.add(course("recovery", "舒缓恢复", EASY,
                "5 分钟起步 / 5 分钟轻踩 / 5 分钟放松", "适合想轻松转动双腿的时候。全程留有余力，体感约 2–3 / 10。",
                warmup(5, 35, 10, 65),
                segment(RECOVERY, "低阻轻踩", 5, 45, 17, 72, "保持轻松呼吸，放松双腿"),
                cooldown(5)));

        courses.add(course("endurance", "日常有氧", ENDURANCE,
                "两段 8 分钟稳踩，中间轻松骑 4 分钟", "适合日常骑行。主段保持能说完整句子的强度，中间主动放轻。",
                warmup(5, 45, 15, 75),
                segment(MAIN, "有氧稳态 1/2", 8, 62, 27, 80, "找到可以持续的踏频"),
                segment(RECOVERY, "过渡轻踩", 4, 48, 18, 75, "降低阻力，放松肩膀"),
                segment(MAIN, "有氧稳态 2/2", 8, 65, 30, 82, "稳定呼吸，保持均匀踩踏"),
                cooldown(5)));
        courses.add(course("zone2", "长程耐力", ENDURANCE,
                "35 分钟连续稳态巡航", "适合已能舒适完成 30 分钟骑行的人。主段保持坐姿稳定、能够对话。",
                warmup(5, 45, 15, 75),
                segment(MAIN, "耐力巡航", 35, 65, 30, 85, "控制强度，保持稳定的输出"),
                cooldown(5)));

        courses.add(course("tempo", "双段节奏", INTENSITY,
                "两段 9 分钟节奏骑，中间恢复 5 分钟", "主段体感约 6 / 10，尽量均匀地完成两段输出。",
                warmup(7, 45, 15, 75),
                segment(MAIN, "节奏骑行 1/2", 9, 80, 38, 85, "稳定输出，给下一段留余力"),
                segment(RECOVERY, "组间恢复", 5, 45, 15, 75, "放轻阻力，让呼吸平稳"),
                segment(MAIN, "节奏骑行 2/2", 9, 80, 38, 85, "保持坐姿和踏频"),
                cooldown(5)));
        courses.add(intervals("interval", "短间歇", 4, 8, 3, 6, 95, 42,
                "4 组 1 分钟提速 / 3 分钟恢复", "适合想练习可控提速的人。主段体感约 7 / 10。"));
        courses.add(course("sweetspot", "持续输出", INTENSITY,
                "两段 8 分钟持续输出，中间恢复 4 分钟", "适合已知个人 FTP 且有训练基础的人。主段参考 88% FTP。",
                warmup(10, 50, 18, 80),
                segment(MAIN, "持续输出 1/2", 8, 88, 40, 85, "均匀输出，避免追求峰值"),
                segment(RECOVERY, "组间恢复", 4, 45, 15, 75, "轻踏并调整呼吸"),
                segment(MAIN, "持续输出 2/2", 8, 88, 40, 85, "维持同样的动作与节奏"),
                cooldown(10)));
        courses.add(intervals("hiit30", "HIIT 30 分钟", 6, 7, 2, 5, 115, 45,
                "6 组 1 分钟高强度 / 2 分钟恢复", "适合已有稳定骑行基础的人。高强度段体感约 8–9 / 10，保持坐姿和动作可控。"));
        return Collections.unmodifiableList(courses);
    }

    private static TrainingProgram intervals(String id, String name, int rounds, int warmupMinutes,
                                             int recoveryMinutes, int cooldownMinutes, int power,
                                             int resistance, String subtitle, String guidance) {
        List<Segment> stages = new ArrayList<>();
        stages.add(warmup(warmupMinutes, 45, 15, 75));
        for (int i = 1; i <= rounds; i++) {
            String round = " " + i + "/" + rounds;
            stages.add(segment(MAIN, (power > 100 ? "高强度" : "提速") + round, 1, power, resistance,
                    90, "前 8 秒逐步升阻，保持平稳踩踏", 8));
            stages.add(segment(RECOVERY, "主动恢复" + round, recoveryMinutes, 45, 15,
                    72, "放轻阻力，恢复舒适的呼吸"));
        }
        stages.add(cooldown(cooldownMinutes));
        return course(id, name, INTENSITY, subtitle, guidance, stages.toArray(new Segment[0]));
    }

    public static boolean advanced(TrainingProgram program) { return program.category == INTENSITY; }

    public static String effort(TrainingProgram program) {
        switch (program.category) {
            case FREE: return "自主强度";
            case EASY: return "轻松";
            case ENDURANCE: return "中等";
            default: return program.id.equals("hiit30") ? "高强度" : "中高强度";
        }
    }
}
