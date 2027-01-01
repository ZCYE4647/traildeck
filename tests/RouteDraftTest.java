package org.traildeck.routebook;

/** Plain JVM tests for custom routes; no Android runtime needed. */
public final class RouteDraftTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void issue(RouteDraft draft, RouteDraft.Problem problem, int position) {
        RouteDraft.Issue issue = draft.validate();
        check(issue != null && issue.position == position && issue.problem == problem,
                "Expected " + problem + " at " + position);
    }

    private static RouteDraft loop() {
        RouteDraft draft = RouteDraft.blank();
        draft.name = "Canal loop";
        draft.points.get(0).name = "Gate";
        draft.points.get(1).name = "Gate";
        draft.points.get(1).meters = "550";
        return draft;
    }

    public static void main(String[] args) {
        RouteDraft draft = RouteDraft.blank();
        issue(draft, RouteDraft.Problem.ROUTE_NAME, -1);
        draft.name = "Canal loop";
        issue(draft, RouteDraft.Problem.POINT_NAME, 0);

        draft = loop();
        check(draft.validate() == null, "A loop can end at its starting landmark");
        check(draft.matches(loop()), "Identical route should not need a draft");
        draft.name = "Café trail";
        draft.points.get(0).instruction = "Follow the towpath.";
        check(!draft.matches(loop()), "Cue and title changes need a draft");
        check(draft.samePath(loop()), "Cue and title edits should retain progress");

        draft.points.get(0).meters = "1";
        issue(draft, RouteDraft.Problem.DISTANCE, 0);
        draft.points.get(0).meters = "0";
        draft.points.get(1).meters = "0";
        issue(draft, RouteDraft.Problem.ORDER, 1);
        for (String value : new String[] {"", "  ", "-1", "+4", "1.4", "700m", "1000000", "99999999999"}) {
            draft.points.get(1).meters = value;
            issue(draft, RouteDraft.Problem.DISTANCE, 1);
        }
        draft.points.get(1).meters = "999999";
        check(draft.validate() == null, "Maximum accepted distance");
        check(!draft.samePath(loop()), "A distance change should reset progress");
        draft.points.get(1).meters = "\uFF15\uFF15\uFF10";
        check(draft.samePath(loop()), "Unicode decimal digits should be accepted");
        draft.points.get(1).name = "Bridge";
        check(!draft.samePath(loop()), "A landmark change should reset progress");
        draft.points.add(1, new RouteDraft.Point("Bend", "550", "Continue"));
        issue(draft, RouteDraft.Problem.ORDER, 2);
        draft.points.get(1).meters = "551";
        issue(draft, RouteDraft.Problem.ORDER, 2);
        draft.points.get(1).meters = "300";
        check(draft.validate() == null, "An intermediate check-in should work");
        draft.points.get(1).name = " ";
        issue(draft, RouteDraft.Problem.POINT_NAME, 1);
        draft.points.clear();
        issue(draft, RouteDraft.Problem.POINT_COUNT, -1);
        for (int i = 0; i < RouteDraft.MAX_POINTS; i++) {
            draft.points.add(new RouteDraft.Point("Check " + i, Integer.toString(i), ""));
        }
        check(draft.validate() == null, "Maximum supported point count");
        draft.points.add(new RouteDraft.Point("Too far", "100", ""));
        issue(draft, RouteDraft.Problem.POINT_COUNT, -1);
        System.out.println("RouteDraftTest passed");
    }
}
