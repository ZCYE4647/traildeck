package org.traildeck.routebook;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Active time uses the monotonic clock, including sleep. Wall time is for dates only. */
final class SessionClock {
    static final class Split {
        final String landmark;
        final long total;

        Split(String landmark, long total) {
            this.landmark = landmark;
            this.total = total;
        }
    }

    final String routeId;
    final String title;
    final long startedAt;
    final List<Split> splits = new ArrayList<>();
    private long anchor;
    private long accumulated;
    private boolean running;

    SessionClock(String routeId, String title, long startedAt, long now) {
        this.routeId = routeId;
        this.title = title;
        this.startedAt = startedAt;
        this.anchor = now;
        this.running = true;
    }

    long elapsed(long now) {
        return accumulated + (running ? Math.max(0, now - anchor) : 0);
    }

    boolean running() {
        return running;
    }

    void pause(long now) {
        accumulated = elapsed(now);
        running = false;
    }

    void resume(long now) {
        if (running) return;
        anchor = now;
        running = true;
    }

    void split(long now, String currentRouteId, String landmark) {
        if (running) {
            splits.add(new Split(routeId.equals(currentRouteId) ? landmark : "", elapsed(now)));
        }
    }

    long delta(int index) {
        return splits.get(index).total - (index == 0 ? 0 : splits.get(index - 1).total);
    }

    // An elapsedRealtime timestamp cannot be carried across a device reboot.
    // When BOOT_COUNT is unavailable, compare the two estimates of the boot date.
    boolean restore(long savedTime, boolean wasRunning, long savedAnchor, long now,
                    int savedBoot, int boot, long savedOrigin, long origin) {
        boolean sameBoot = savedBoot >= 0 && boot >= 0
                ? savedBoot == boot : Math.abs(savedOrigin - origin) < 120_000;
        accumulated = savedTime;
        anchor = savedAnchor;
        running = wasRunning && now >= savedAnchor && sameBoot;
        return wasRunning && !running;
    }

    static String format(long ms) {
        long sec = ms / 1000;
        return sec < 3600
                ? String.format(Locale.ROOT, "%02d:%02d", sec / 60, sec % 60)
                : String.format(Locale.ROOT, "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60);
    }

    static String precise(long ms) {
        return format(ms) + "." + ms / 100 % 10;
    }
}
