package org.traildeck.routebook;

/** Plain JVM regression tests. Millisecond values are injected, never slept. */
public final class SessionClockTest {
    public static void main(String[] args) {
        SessionClock clock = new SessionClock("A", "Loop", 1_000_000, 7_000);
        check(clock.running() && clock.elapsed(7_000) == 0, "initial state");
        clock.split(9_100, "A", "Gate");
        clock.pause(10_500);
        clock.split(20_500, "A", "Should not exist");
        check(!clock.running() && clock.elapsed(20_500) == 3_500, "pause freezes time");
        check(clock.splits.size() == 1 && clock.delta(0) == 2_100, "first split");
        check("Gate".equals(clock.splits.get(0).landmark), "landmark captured");
        clock.resume(22_000);
        clock.resume(22_500);
        clock.split(22_750, "B", "Wrong route");
        check(clock.splits.get(1).total == 4_250 && clock.delta(1) == 2_150, "active intervals");
        check(clock.splits.get(1).landmark.isEmpty(), "no stale landmark after changing routes");

        SessionClock recovered = new SessionClock("A", "Loop", clock.startedAt, 42_000);
        check(!recovered.restore(4_250, true, 22_750, 42_000, 5, 5, 0, 999_999),
                "wall-clock adjustments ignored with known boot");
        check(recovered.elapsed(42_000) == 23_500, "background time included");
        check(!recovered.restore(4_250, false, 0, 42_000, -1, 5, 0, 0)
                && !recovered.running() && recovered.elapsed(90_000) == 4_250, "paused restore");
        check(recovered.restore(4_250, true, 22_750, 90_000, 5, 6, 0, 0)
                && !recovered.running() && recovered.elapsed(90_000) == 4_250, "device restarted");
        check(recovered.restore(4_250, true, 22_750, 5, -1, -1, 0, 1_000), "uptime reset");
        check(recovered.restore(4_250, true, 22_750, 90_000, -1, -1, 0, 200_000),
                "boot date changed on older devices");
        check(!recovered.restore(4_250, true, 22_750, 90_000, -1, -1, 0, 300)
                && recovered.elapsed(90_000) == 71_500, "legacy boot-date tolerance");

        check("00:00".equals(SessionClock.format(0)), "initial display");
        check("59:59.9".equals(SessionClock.precise(3_599_999)), "sub-hour display");
        check("1:00:00".equals(SessionClock.format(3_600_000)), "hours");
        check("25:02:03.4".equals(SessionClock.precise(90_123_456)), "multi-day session");
        System.out.println("SessionClockTest passed");
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
