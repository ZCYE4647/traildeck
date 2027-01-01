package org.traildeck.routebook;

/** A readable text exchange format. Route names and landmarks occupy one line each. */
final class RouteText {
    private static final String TITLE = "TrailDeck · ";
    private static final String SEPARATOR = " m · ";
    static final int LIMIT = 40000;

    private RouteText() {}

    static String write(RouteDraft draft) {
        StringBuilder body = new StringBuilder(TITLE).append(draft.name.trim()).append('\n');
        for (RouteDraft.Point p : draft.points) {
            body.append('\n').append(p.distance()).append(SEPARATOR).append(p.name.trim()).append('\n');
            if (!p.instruction.isEmpty()) {
                for (String line : p.instruction.replace("\r", "").split("\n", -1)) {
                    body.append("> ").append(line).append('\n');
                }
            }
        }
        return body.toString();
    }

    static RouteDraft read(String text) {
        if (text.length() > LIMIT || text.indexOf('\0') >= 0) return null;
        String[] lines = text.trim().replace("\r\n", "\n").split("\n");
        if (!lines[0].startsWith(TITLE)) return null;
        RouteDraft draft = new RouteDraft();
        draft.name = lines[0].substring(TITLE.length()).trim();
        RouteDraft.Point point = null;
        boolean first = true;
        for (int i = 1; i < lines.length; i++) {
            String line = lines[i];
            if (line.trim().isEmpty()) continue;
            if (line.startsWith("> ") || line.equals(">")) {
                if (point == null) return null;
                if (!first) point.instruction += "\n";
                point.instruction += line.length() > 1 ? line.substring(2) : "";
                if (point.instruction.length() > RouteDraft.MAX_CUE) return null;
                first = false;
            } else {
                int cut = line.indexOf(SEPARATOR);
                if (cut < 1 || draft.points.size() >= RouteDraft.MAX_POINTS) return null;
                point = new RouteDraft.Point(line.substring(cut + SEPARATOR.length()).trim(),
                        line.substring(0, cut).trim(), "");
                draft.points.add(point);
                first = true;
            }
        }
        return draft.validate() == null ? draft : null;
    }
}
