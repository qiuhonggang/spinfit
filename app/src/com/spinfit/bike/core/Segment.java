package com.spinfit.bike.core;

/**
 * 训练方案中的单个阶段（不可变）。
 * zone 为课程强度区间，取值 1..5。
 * targetPowerPct 为 %FTP，0 表示该阶段无功率目标（如自由骑行）。
 * targetResistancePct 为单车可调范围内的相对百分比 0..100。
 */
public class Segment {
    public enum Phase {
        FREE("自由骑行"), WARMUP("热身"), MAIN("主训练"), RECOVERY("恢复"), COOLDOWN("放松");

        public final String label;

        Phase(String label) {
            this.label = label;
        }
    }

    public final Phase phase;
    public final String name, hint;
    public final int durationSec, targetCadence, zone;   // zone: 1..5
    public final float targetPowerPct;      // %FTP, 0 表示无目标
    public final float targetResistancePct;
    public final int resistanceRampSec;

    public Segment(String name, String hint, int durationSec, float targetPowerPct,
                   float targetResistancePct, int targetCadence, int zone) {
        this(Phase.MAIN, name, hint, durationSec, targetPowerPct, targetResistancePct, targetCadence, zone);
    }

    public Segment(Phase phase, String name, String hint, int durationSec, float targetPowerPct,
                   float targetResistancePct, int targetCadence, int zone) {
        this(phase, name, hint, durationSec, targetPowerPct, targetResistancePct, targetCadence, zone, 0);
    }

    Segment(Phase phase, String name, String hint, int durationSec, float targetPowerPct,
            float targetResistancePct, int targetCadence, int zone, int resistanceRampSec) {
        this.phase = phase;
        this.name = name;
        this.hint = hint;
        this.durationSec = durationSec;
        this.targetPowerPct = targetPowerPct;
        this.targetResistancePct = targetResistancePct;
        this.targetCadence = targetCadence;
        this.zone = zone;
        this.resistanceRampSec = resistanceRampSec;
    }
}
