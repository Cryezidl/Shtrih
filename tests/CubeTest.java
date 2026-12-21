import java.awt.Point;
import javax.swing.SwingUtilities;
import static java.awt.event.MouseEvent.*;

public class CubeTest {
    public static void main(String[] args) throws Exception {
        for(int level=1;level<=3;level++)for(int task=1;task<=500;task++){
            Perspective cube=new Perspective(level,task);
            for(Point p:cube.v)if(p.x<0||p.x>900||p.y<0||p.y>500)throw new AssertionError(p);
            for(int x:cube.vanishing)if(x<12||x>888)throw new AssertionError(x);
        }
        SwingUtilities.invokeAndWait(()->{
            Shtrih game=Smoke.app=new Shtrih();
            game.setSize(game.getPreferredSize());
            game.mode.setSelectedIndex(3);
            game.difficulty.setSelectedIndex(1);
            Smoke.layout(game);
            Perspective cube=(Perspective)game.exercise;
            for(int i=1;i<9;i++){
                int[] edge=Perspective.EDGES[i];
                Point a=cube.v[edge[0]],b=cube.v[edge[1]];
                Smoke.event(MOUSE_PRESSED,a);
                Smoke.event(MOUSE_DRAGGED,new Point((a.x+b.x)/2,(a.y+b.y)/2+(i==3?32:1)));
                Smoke.event(MOUSE_RELEASED,b);
            }
            game.next.doClick();
        });
        Smoke.waitForReply();
        SwingUtilities.invokeAndWait(()->{
            if(Smoke.app.result==null || Smoke.app.scores[0]>=100 ||
                    Integer.parseInt(Smoke.app.result[7])>=75) throw new AssertionError("bend");
            Smoke.snapshot();
            Smoke.app.retry.doClick();
            if(Smoke.app.next.isEnabled() || Smoke.app.undo.isEnabled())throw new AssertionError();
        });
        System.out.println("1500 projections, two-point perspective, error feedback and retry passed");
    }
}
