import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import static javax.swing.SwingUtilities.invokeAndWait;
import static java.awt.event.MouseEvent.*;

public class Smoke {
    static Shtrih app;
    static void event(int type, Point p) {
        app.board.dispatchEvent(new MouseEvent(app.board, type, System.currentTimeMillis(),
                0, p.x, p.y, 1, false, type == MOUSE_DRAGGED ? 0 : BUTTON1));
    }
    static void waitForReply() throws Exception {
        boolean[] ready = {false};
        for (int i=0; i<300; i++) {
            Thread.sleep(50);
            invokeAndWait(() -> ready[0] = !app.busy);
            if (ready[0]) return;
        }
        throw new AssertionError("timeout");
    }
    static void layout(Container c) {
        c.invalidate();
        c.doLayout();
        for (Component child : c.getComponents())
            if (child instanceof Container cont) layout(cont);
    }
    static void snapshot() {
        var image = new BufferedImage(app.getWidth(),app.getHeight(),BufferedImage.TYPE_INT_RGB);
        layout(app);
        if (app.score.getWidth() < app.score.getPreferredSize().width ||
                app.message.getWidth() < app.message.getPreferredSize().width)
            throw new AssertionError("feedback clipped");
        app.printAll(image.createGraphics());
        try { ImageIO.write(image,"png",new File("build/"+app.exercise.key()+".png")); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    static void drawCube(Perspective cube) {
        event(MOUSE_PRESSED,cube.v[0]);
        event(MOUSE_RELEASED,cube.v[4]);
        if(app.next.isEnabled())throw new AssertionError("partial cube");
        app.undo.doClick();
        if(!cube.strokes.isEmpty())throw new AssertionError("undo");
        for(int i=8;i>=cube.fixed;i--){
            int[] edge=Perspective.EDGES[i];
            event(MOUSE_PRESSED,cube.v[edge[1]]);
            event(MOUSE_RELEASED,cube.v[edge[0]]);
        }
        app.next.doClick();
    }
    public static void main(String[] args) throws Exception {
        if (new File("shtrih.sqlite").exists()) throw new AssertionError("Use a fresh clone");
        invokeAndWait(() -> {
            app = new Shtrih();
            app.setSize(app.getPreferredSize());
            layout(app);
            app.play.doClick();
            event(MOUSE_PRESSED,new Point(5,5));
            if (app.board.timer.isRunning()) throw new AssertionError("example interrupted");
            event(MOUSE_RELEASED,new Point(5,5));
        });
        waitForReply();
        if (new File("shtrih.sqlite").exists()) throw new AssertionError("click saved");
        for (int mode=0; mode<4; mode++) {
            final int m = mode;
            invokeAndWait(() -> app.mode.setSelectedIndex(m));
            for (int i=0; i<5; i++) {
                invokeAndWait(() -> {
                    BaseExercise ex = (BaseExercise)app.exercise;
                    if (ex instanceof Perspective cube) {drawCube(cube);} else if (ex instanceof Circle) {
                        event(MOUSE_PRESSED,ex.b);
                        int r = ex.b.x-ex.a.x;
                        for (double t=.05; t<Math.PI*2; t+=.05)
                            event(MOUSE_DRAGGED,new Point(ex.a.x+(int)(r*Math.cos(t)),
                                    ex.a.y+(int)(r*Math.sin(t))));
                        event(MOUSE_RELEASED,ex.b);
                    } else {
                        event(MOUSE_PRESSED,ex.a);
                        Point mid = new Point((ex.a.x+ex.b.x)/2,(ex.a.y+ex.b.y)/2);
                        if (ex instanceof Straight) event(MOUSE_DRAGGED,new Point(mid.x,mid.y-15));
                        event(MOUSE_RELEASED,ex instanceof Straight ? ex.b : mid);
                    }
                });
                waitForReply();
                invokeAndWait(() -> {
                    if (app.result == null || Integer.parseInt(app.result[1])<70)
                        throw new AssertionError(app.message.getText());
                    if (app.task==1) {
                        app.play.doClick();
                        if (!app.board.timer.isRunning()) throw new AssertionError("playback");
                        app.play.doClick();
                        snapshot();
                    }
                    app.next.doClick();
                });
                waitForReply();
            }
            invokeAndWait(() -> {
                if (!app.done) throw new AssertionError("round incomplete");
                System.out.println(app.exercise.key()+" "+app.score.getText());
            });
        }
        String[] data = Engine.call("""
                {"action":"history","kind":"cube","level":1}
                """);
        invokeAndWait(() -> {
            History history = new History(data);
            if (history.rounds.size()!=1 || history.attempts.size()!=5 ||
                    history.best != history.rounds.getFirst().score())
                throw new AssertionError("history");
            history.setSize(history.getPreferredSize());
            layout(history);
            var image = new BufferedImage(history.getWidth(),history.getHeight(),BufferedImage.TYPE_INT_RGB);
            history.printAll(image.createGraphics());
            try { ImageIO.write(image,"png",new File("build/history.png")); }
            catch (Exception e) { throw new RuntimeException(e); }
        });
    }
}
