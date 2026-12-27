package net.night.ipreforged.core;

/** Compares versions such as {@code 0.3.0-alpha.1}, in the order of semantic versioning. */
public final class ModVersion {

    private ModVersion() {
    }

    public static int compare(String a, String b) {
        String[] left = split(a);
        String[] right = split(b);
        int release = compareParts(left[0], right[0], true);
        if (release != 0) {
            return release;
        }
        if (left[1].isEmpty() || right[1].isEmpty()) {
            return Boolean.compare(left[1].isEmpty(), right[1].isEmpty());
        }
        return compareParts(left[1], right[1], false);
    }

    /** The numbers and the pre-release; what follows a plus sign does not count. */
    private static String[] split(String version) {
        int build = version.indexOf('+');
        String plain = build < 0 ? version : version.substring(0, build);
        int dash = plain.indexOf('-');
        String numbers = dash < 0 ? plain : plain.substring(0, dash);
        if (!numbers.matches("\\d{1,9}(\\.\\d{1,9})*")) {
            throw new IllegalArgumentException("not a version: " + version);
        }
        return new String[] {numbers, dash < 0 ? "" : plain.substring(dash + 1)};
    }

    private static int compareParts(String a, String b, boolean missingIsZero) {
        String[] left = a.split("\\.");
        String[] right = b.split("\\.");
        for (int i = 0; i < Math.max(left.length, right.length); i++) {
            if (!missingIsZero && (i >= left.length || i >= right.length)) {
                return Integer.compare(left.length, right.length);
            }
            int order = comparePart(i < left.length ? left[i] : "0", i < right.length ? right[i] : "0");
            if (order != 0) {
                return order;
            }
        }
        return 0;
    }

    private static int comparePart(String a, String b) {
        boolean leftNumber = a.matches("\\d{1,9}");
        boolean rightNumber = b.matches("\\d{1,9}");
        if (leftNumber && rightNumber) {
            return Integer.compare(Integer.parseInt(a), Integer.parseInt(b));
        }
        return leftNumber != rightNumber ? (leftNumber ? -1 : 1) : a.compareTo(b);
    }
}
