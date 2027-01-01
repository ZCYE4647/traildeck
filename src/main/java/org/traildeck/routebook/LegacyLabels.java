package org.traildeck.routebook;

/**
 * The original build 4 saved localized sample names in notes and timing records.
 * Keys are String.hashCode values of those built-in labels from commit 9e9f6d8.
 * User-entered note text and custom routes are never passed through this lookup.
 */
final class LegacyLabels {
    private LegacyLabels() {}

    static String title(String stored) {
        switch (stored.hashCode()) {
            case 0x3d74543f: return "Meadow Loop";
            case 0x3ad41dad: return "Practice loop";
            default: return stored;
        }
    }

    static String place(String stored) {
        switch (stored.hashCode()) {
            case 0x3300f830: return "Trailhead";
            case 0x27875c76: return "Split oak";
            case 0x01ced84a: return "Stone arch";
            case 0x01439c10: return "North ridge";
            case 0x013871d3: return "Footbridge";
            case 0x3d70026d: return "Meadow gate";
            case 0x022130dd: return "Start line";
            case 0xec5d79da: return "First bend";
            case 0x27b3b84a: return "Halfway marker";
            case 0x884a0abc: return "Last bend";
            case 0x01ea11ee: return "Finish line";
            default: return stored;
        }
    }
}
