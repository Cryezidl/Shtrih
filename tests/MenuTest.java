import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;
import static javax.swing.SwingUtilities.invokeAndWait;

public class MenuTest {
    static Studio studio;
    static void snapshot(String name) {
        Smoke.layout(studio);
        var image = new BufferedImage(studio.getWidth(),studio.getHeight(),BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        studio.printAll(g);
        g.dispose();
        try { ImageIO.write(image,"png",new File("build/"+name+".png")); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    public static void main(String[] args) throws Exception {
        invokeAndWait(() -> {
            studio=new Studio();
            studio.setSize(studio.getPreferredSize());
        });
        for (int i=0;i<200;i++) {
            Thread.sleep(40);
            boolean[] ready = {false};
            invokeAndWait(() -> ready[0]=studio.stats!=null);
            if(ready[0]) break;
        }
        invokeAndWait(() -> {
            if(studio.stats==null || studio.stats[0]!=20 || studio.stats[1]!=4 ||
                    studio.stats[3]!=4 || studio.stats[4]!=0)
                throw new AssertionError("saved progress");
            snapshot("menu");
            studio.collection.doClick();
            snapshot("awards");
            studio.back.doClick();
            studio.levels[2].doClick();
            studio.choices[3].doClick();
            Shtrih game=studio.game;
            if(game.level()!=3 || !(game.exercise instanceof Perspective)) throw new AssertionError();
            var round=game.round;
            game.play.doClick();
            game.menu.doClick();
            if(game.board.timer.isRunning() || !studio.resume.isVisible()) throw new AssertionError();
            studio.resume.doClick();
            if(!game.isVisible() || game.round!=round) throw new AssertionError();
            snapshot("training");
            Smoke.app=game;
        });
        for (int i=0; i<5; i++) {
            invokeAndWait(() -> {
                var ex=studio.game.exercise;
                Smoke.event(java.awt.event.MouseEvent.MOUSE_PRESSED,ex.example(0));
                Smoke.event(java.awt.event.MouseEvent.MOUSE_RELEASED,ex.example(1));
            });
            Smoke.waitForReply();
            invokeAndWait(() -> {
                Shtrih game=studio.game;
                if(game.result==null) throw new AssertionError(game.message.getText());
                if(game.task==1) {
                    var first=game.result;
                    game.menu.doClick();
                    studio.resume.doClick();
                    if(game.result!=first) throw new AssertionError("lost attempt");
                }
                if(game.task==5 && !game.subtitle.getText().contains("Разминка"))
                    throw new AssertionError(game.subtitle.getText());
                game.next.doClick();
            });
            Smoke.waitForReply();
        }
        invokeAndWait(() -> {
            if (!studio.game.done || !studio.game.subtitle.getText().contains("Чистый лист")
                    || !studio.count.getText().equals("6 из 6")) throw new AssertionError();
            studio.game.menu.doClick();
            if (studio.resume.isVisible()) throw new AssertionError("finished round");
            System.out.println("Menu, resume and all six awards passed");
        });
    }
}
