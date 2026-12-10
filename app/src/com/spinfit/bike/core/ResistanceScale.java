package com.spinfit.bike.core;

import java.util.Locale;

/** Maps course percentages to the bike's supported levels, using FTMS tenths. */
public final class ResistanceScale {
    public static final ResistanceScale DEFAULT = new ResistanceScale(0, 100, 1);

    private final int minimum, maximum, increment;

    public ResistanceScale(float min, float max, float step) {
        if (!Float.isFinite(min) || !Float.isFinite(max) || max < min) {
            min = 0;
            max = 100;
        }
        minimum = Math.round(min * 10);
        maximum = Math.round(max * 10);
        increment = Float.isFinite(step) && step > 0 ? Math.max(1, Math.round(step * 10)) : 10;
    }

    public float minimum() { return minimum / 10f; }
    public float maximum() { return maximum / 10f; }

    public float fromPercent(float percent) {
        double fraction = Float.isFinite(percent) ? Math.max(0, Math.min(100, percent)) / 100.0 : 0;
        return snapTenths(minimum + (maximum - minimum) * fraction);
    }

    public float snap(float level) {
        return snapTenths(Float.isFinite(level) ? (double) level * 10 : minimum);
    }

    public float adjust(float level, int steps) {
        return snapTenths(Math.round(snap(level) * 10) + (double) steps * increment);
    }

    private float snapTenths(double value) {
        double bounded = Math.max(minimum, Math.min(maximum, value));
        long stepIndex = Math.round((bounded - minimum) / increment);
        return (minimum + Math.min(stepIndex, (maximum - minimum) / increment) * increment) / 10f;
    }

    public static String format(float level) {
        return level == (int) level ? Integer.toString((int) level) : Float.toString(level);
    }

    public static boolean usesWholeLevelCommand(String name) {
        String upper = name == null ? "" : name.toUpperCase(Locale.ROOT);
        return upper.startsWith("YS_M2M_") || upper.equals("YS_M2M");
    }

    public static byte[] encode(String name, float target) {
        // The verified YS_M2M profile takes one whole-level byte.
        if (usesWholeLevelCommand(name)) {
            return new byte[]{4, (byte) Math.max(0, Math.min(100, Math.round(target)))};
        }
        int tenths = Math.round(target * 10);
        return new byte[]{4, (byte) tenths, (byte) (tenths >> 8)};
    }
}
