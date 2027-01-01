package org.traildeck.routebook;

public final class RouteTextTest {
    public static void main(String[] args) {
        RouteDraft d = new RouteDraft();
        d.name = "Woodland · Ridge loop";
        d.points.add(new RouteDraft.Point("Gate", "0", "Cross the path.\n\n> Follow blue."));
        d.points.add(new RouteDraft.Point("Hillside café", "780", ""));
        d.points.add(new RouteDraft.Point("Gate", "1037", "100 m · Finish"));
        String text = RouteText.write(d);
        assert d.matches(RouteText.read(text));
        assert d.matches(RouteText.read(text.replace("\n", "\r\n")));
        assert RouteText.read(text.replace("1037 m", "20 m")) == null;
        assert RouteText.read(text.replace("780 m", "1000000 m")) == null;
        assert RouteText.read(text.replace("0 m · Gate", "1 m · Gate")) == null;
        assert RouteText.read(text + "Unexpected line") == null;
        assert RouteText.read("TrailDeck · Only\n0 m · Start") == null;
        assert RouteText.read("TrailDeck · Invalid\n> Direction\n0 m · A\n1 m · B") == null;
        assert RouteText.read("") == null;
        System.out.println("Route sharing round trips and invalid input checks passed");
    }
}
