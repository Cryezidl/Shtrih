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

class Perspective extends BaseExercise {
    Perspective() {
        super(new Point(pick(240, 430), pick(230, 325)), new Point(pick(600, 830), pick(60, 145)));
    }
    public Point example(double t) { return super.example(t*.55); }
    public String key() { return "depth"; }
    public String instruction() { return "Веди из A к V. Остановись примерно на полпути."; }
    public void guide(Graphics2D g, int level, String[] result) {
        g.setColor(new Color(0x82919E));
        g.setStroke(new BasicStroke(2));
        g.drawLine(0, b.y, 900, b.y);
        g.drawRect(a.x-160, a.y, 160, 125);
        if (level == 1 || result != null) {
            dash(g, GREEN);
            g.drawLine(a.x, a.y, b.x, b.y);
        }
        dot(g, a, "");
        g.drawString("A", a.x-24, a.y-12);
        dot(g, b, "V");
        if (level == 1 || result != null) {
            Point stop = example(1);
            g.setColor(GREEN);
            g.drawOval(stop.x-9, stop.y-9, 18, 18);
            g.drawString("Стоп", stop.x+12, stop.y+22);
        }
    }
    void extension(Graphics2D g, Point start, Point end) {
        double dy = end.y - start.y;
        if (dy == 0) return;
        double t = (b.y - start.y) / dy;
        if (t <= 1) return;
        int x = (int)Math.round(start.x + t * (end.x - start.x));
        dash(g, Math.abs(x-b.x) < 6 ? GREEN : RED);
        g.drawLine(end.x, end.y, x, b.y);
        g.drawLine(x, b.y, b.x, b.y);
        g.fillOval(x-4, b.y-4, 8, 8);
    }
}
