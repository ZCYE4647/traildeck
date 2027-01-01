package org.traildeck.routebook;

import java.util.ArrayList;
import java.util.List;

/** Keep distances as entered until validation so partial edits can be restored. */
final class RouteDraft {
    static final int MAX_POINTS = 32;
    static final int MAX_METERS = 999999;
    static final int MAX_NAME = 60;
    static final int MAX_CUE = 280;

    static final class Point {
        String name;
        String meters;
        String instruction;

        Point(String name, String meters, String instruction) {
            this.name = name;
            this.meters = meters;
            this.instruction = instruction;
        }

        int distance() {
            String input = meters.trim();
            if (input.isEmpty() || input.length() > 6) return -1;
            int value = 0;
            for (int i = 0; i < input.length(); i++) {
                int digit = Character.digit(input.charAt(i), 10);
                if (digit < 0) return -1;
                value = value * 10 + digit;
            }
            return value;
        }
    }

    enum Problem { ROUTE_NAME, POINT_COUNT, POINT_NAME, DISTANCE, ORDER, CUE_LENGTH }

    static final class Issue {
        final int position;
        final Problem problem;

        Issue(int position, Problem problem) {
            this.position = position;
            this.problem = problem;
        }
    }

    String name = "";
    final List<Point> points = new ArrayList<>();

    static RouteDraft blank() {
        RouteDraft draft = new RouteDraft();
        draft.points.add(new Point("", "0", ""));
        draft.points.add(new Point("", "", ""));
        return draft;
    }

    Issue validate() {
        if (name.trim().isEmpty() || name.length() > MAX_NAME) return new Issue(-1, Problem.ROUTE_NAME);
        if (points.size() < 2 || points.size() > MAX_POINTS) return new Issue(-1, Problem.POINT_COUNT);
        int previous = -1;
        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            if (point.name.trim().isEmpty() || point.name.length() > MAX_NAME) {
                return new Issue(i, Problem.POINT_NAME);
            }
            int meters = point.distance();
            if (meters < 0 || meters > MAX_METERS || (i == 0 && meters != 0)) {
                return new Issue(i, Problem.DISTANCE);
            }
            if (meters <= previous) return new Issue(i, Problem.ORDER);
            if (point.instruction.length() > MAX_CUE) return new Issue(i, Problem.CUE_LENGTH);
            previous = meters;
        }
        return null;
    }

    boolean samePath(RouteDraft other) {
        if (other == null || points.size() != other.points.size()) return false;
        for (int i = 0; i < points.size(); i++) {
            Point a = points.get(i);
            Point b = other.points.get(i);
            if (!a.name.trim().equals(b.name.trim()) || a.distance() != b.distance()) return false;
        }
        return true;
    }

    boolean matches(RouteDraft other) {
        if (other == null || !name.equals(other.name) || points.size() != other.points.size()) return false;
        for (int i = 0; i < points.size(); i++) {
            Point a = points.get(i);
            Point b = other.points.get(i);
            if (!a.name.equals(b.name) || !a.meters.equals(b.meters) || !a.instruction.equals(b.instruction)) {
                return false;
            }
        }
        return true;
    }
}
