import java.awt.*;
import java.util.concurrent.ThreadLocalRandom;

interface Exercise {
    String key();
    String instruction();
    String target();
    Point example(double t);
    void guide(Graphics2D g, int level, String[] result);
}

abstract class BaseExercise implements Exercise {
    static final Color GREEN = new Color(0x00846F), RED = new Color(0xD54E33);
    final Point a, b;
    BaseExercise(Point a, Point b) {
        this.a = a;
        this.b = b;
    }
    static int pick(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max);
    }
    public String target() {
        return "[[" + a.x + "," + a.y + "],[" + b.x + "," + b.y + "]]";
    }
    public Point example(double t) {
        return new Point((int)Math.round(a.x + t*(b.x-a.x)), (int)Math.round(a.y + t*(b.y-a.y)));
    }
    static void dot(Graphics2D g, Point p, String label) {
        g.setColor(GREEN);
        g.fillOval(p.x-6, p.y-6, 12, 12);
        g.setStroke(new BasicStroke(1.5f));
        g.drawOval(p.x-11, p.y-11, 22, 22);
        g.drawString(label, p.x+14, p.y-10);
    }
    static void dash(Graphics2D g, Color color) {
        g.setColor(color);
        g.setStroke(new BasicStroke(2, 0, 0, 1, new float[]{7, 6}, 0));
    }
    static int number(String value) {
        return (int)Math.round(Double.parseDouble(value));
    }
}

class Straight extends BaseExercise {
    Straight() {
        super(new Point(pick(65, 340), pick(65, 435)), new Point(pick(560, 835), pick(65, 435)));
    }
    public String key() { return "line"; }
    public String instruction() { return "Соедини A и B одним движением."; }
    public void guide(Graphics2D g, int level, String[] result) {
        if (level == 1 || result != null) {
            dash(g, GREEN);
            g.drawLine(a.x, a.y, b.x, b.y);
        }
        dot(g, a, "A");
        dot(g, b, "B");
    }
}

class Circle extends BaseExercise {
    final boolean free;
    Circle(boolean free) {
        this(free, new Point(pick(270, 630), pick(210, 290)), pick(95, 180));
    }
    private Circle(boolean free, Point c, int radius) {
        super(c, new Point(c.x + radius, c.y));
        this.free = free;
    }
    public Point example(double t) {
        double angle = 2*Math.PI*t;
        int r = b.x-a.x;
        return new Point(a.x+(int)Math.round(r*Math.cos(angle)), a.y+(int)Math.round(r*Math.sin(angle)));
    }
    public String key() { return free ? "free" : "circle"; }
    public String instruction() {
        return free ? "Нарисуй окружность любого размера за один оборот."
                    : "Начни в A и опиши окружность вокруг центра.";
    }
    public void guide(Graphics2D g, int level, String[] result) {
        if (result != null || (!free && level == 1)) {
            int x = result == null ? a.x : number(result[5]);
            int y = result == null ? a.y : number(result[6]);
            int r = result == null ? b.x-a.x : number(result[7]);
            dash(g, GREEN);
            g.drawOval(x-r, y-r, 2*r, 2*r);
        }
        if (!free) {
            if (level == 2) {
                dash(g, GREEN);
                g.drawLine(a.x, a.y, b.x, b.y);
            }
            dot(g, a, "");
            dot(g, b, "A");
        }
    }
}
