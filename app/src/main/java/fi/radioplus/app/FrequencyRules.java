package fi.radioplus.app;

final class FrequencyRules {
    static final int FM_MIN = 87_500;
    static final int FM_MAX = 108_000;
    static final int FM_STEP = 100;
    static final int AM_MIN = 522;
    static final int AM_MAX = 1_620;
    static final int AM_STEP = 9;
    static final int AM_MIN_10 = 530;
    static final int AM_MAX_10 = 1_710;
    static final int AM_STEP_10 = 10;

    private FrequencyRules() {
    }

    static boolean isFm(int band) {
        return band >= 0 && band < 3;
    }

    static boolean isAm(int band) {
        return band >= 3;
    }

    private static int amStep = AM_STEP;

    static boolean isValid(int band, int frequency) {
        return isValid(band, frequency, amStep);
    }

    static boolean isValid(int band, int frequency, int step) {
        if (isFm(band)) {
            return frequency >= FM_MIN
                    && frequency <= FM_MAX
                    && (frequency - FM_MIN) % FM_STEP == 0;
        }
        return isAm(band) && isValidAm(frequency, step);
    }

    static boolean isValidAm(int frequency, int step) {
        int minimum = step == AM_STEP_10 ? AM_MIN_10 : AM_MIN;
        int maximum = step == AM_STEP_10 ? AM_MAX_10 : AM_MAX;
        return frequency >= minimum && frequency <= maximum
                && (frequency - minimum) % step == 0;
    }

    static int amStep() {
        return amStep;
    }

    static void setAmStep(int step) {
        amStep = step == AM_STEP_10 ? AM_STEP_10 : AM_STEP;
    }

    // The stock radio's current AM frequency is the most reliable regional
    // signal. Keep the backend default for values that fit both grids.
    static void observeAmFrequency(int band, int frequency) {
        if (!isAm(band) || frequency <= 0) return;
        boolean nine = frequency >= AM_MIN && frequency <= AM_MAX
                && (frequency - AM_MIN) % AM_STEP == 0;
        boolean ten = frequency >= AM_MIN_10 && frequency <= AM_MAX_10
                && (frequency - AM_MIN_10) % AM_STEP_10 == 0;
        if (ten && !nine) amStep = AM_STEP_10;
        else if (nine && !ten) amStep = AM_STEP;
    }

    static int preferredAmStep(boolean atotoA5l) {
        return atotoA5l ? AM_STEP_10 : AM_STEP;
    }

    // Pick the grid that the current frequency already belongs to. 990 kHz is
    // on both grids, so the backend preference decides it.
    static int amStepFor(int frequency, int fallback) {
        boolean nine = frequency >= AM_MIN && frequency <= AM_MAX
                && (frequency - AM_MIN) % AM_STEP == 0;
        boolean ten = frequency >= AM_MIN_10 && frequency <= AM_MAX_10
                && (frequency - AM_MIN_10) % AM_STEP_10 == 0;
        if (ten && !nine) return AM_STEP_10;
        if (nine && !ten) return AM_STEP;
        return fallback == AM_STEP_10 ? AM_STEP_10 : AM_STEP;
    }

    // SYU and QF may report a 50 kHz FM channel. Tuning and saving still use isValid().
    static boolean isValidReadback(int band, int frequency, boolean halfSteps) {
        if (!halfSteps || !isFm(band)) return isValid(band, frequency);
        return frequency >= FM_MIN && frequency <= FM_MAX && (frequency - FM_MIN) % 50 == 0;
    }

    static int stepFrom(int band, int currentFrequency, int direction) {
        return stepFrom(band, currentFrequency, direction, amStep);
    }

    static int stepFrom(int band, int currentFrequency, int direction, int step) {
        boolean fm = isFm(band);
        int tuningStep = fm ? FM_STEP : step == AM_STEP_10 ? AM_STEP_10 : AM_STEP;
        int minimum = fm ? FM_MIN : tuningStep == AM_STEP_10 ? AM_MIN_10 : AM_MIN;
        int maximum = fm ? FM_MAX : tuningStep == AM_STEP_10 ? AM_MAX_10 : AM_MAX;
        int clamped = Math.max(minimum, Math.min(maximum, currentFrequency));
        int offset = clamped - minimum;
        int next;
        if (direction >= 0) {
            next = minimum + ((offset / tuningStep) + 1) * tuningStep;
            if (next > maximum) {
                return minimum;
            }
        } else {
            next = minimum + (((offset + tuningStep - 1) / tuningStep) - 1) * tuningStep;
            if (next < minimum) {
                return maximum;
            }
        }
        return next;
    }
}
