import java.awt.*;
import java.util.ArrayList;
import java.util.Arrays;
import static java.lang.Math.*;

// Vertex bits select one step along each of three perpendicular axes.
// Vertex 7 and its incident edges are hidden behind the three visible faces.
class Perspective extends BaseExercise {
    static final int[][] EDGES={{0,2},{0,1},{1,3},{3,2},{0,4},{2,6},{4,6},{1,5},{5,4}};
    final Point[] v=new Point[7];
    final ArrayList<java.util.List<Shtrih.Sample>> strokes=new ArrayList<>();
    final int level, fixed, horizon;
    final int[] vanishing;
    final Color coral=new Color(0xBC522E);
    Perspective(int level, int task) {
        super(new Point(),new Point());
        this.level=level;
        fixed=level==1 ? 4 : 1;
        int flip=task%2==0 ? -1 : 1;
        int cx=pick(436,465);
        double yaw=pick(72,85)/100., c=cos(yaw), s=sin(yaw);
        double pitch=level==3 ? pick(43,65)/100. : 0;
        horizon=level==3 ? (int)round(250-540*tan(pitch)) : pick(65,99);
        vanishing=level==1 ? new int[]{450+flip*295}
                          : new int[]{(int)round(cx-350*c/s),(int)round(cx+350*s/c)};
        int side=pick(170,191);
        for(int i=0;i<7;i++){
            int u=i&1, h=i>>1&1, w=i>>2&1;
            double x,y;
            if(level==1){
                double k=1/(1+w*side/420.);
                x=vanishing[0]+k*(450+flip*(45-side*u)-vanishing[0]);
                y=horizon+k*(176+h*side-horizon);
            } else if(level==2){
                double z=350./side+u*s+w*c;
                x=cx+350*(-u*c+w*s)/z;
                y=horizon+350*(.86+h)/z;
            } else {
                double lateral=-(u-.5)*c+(w-.5)*s;
                double away=(u-.5)*s+(w-.5)*c;
                double z=3.25+away*cos(pitch)+(h-.5)*sin(pitch);
                x=cx+540*lateral/z;
                y=250+flip*540*((h-.5)*cos(pitch)-away*sin(pitch))/z;
            }
            v[i]=new Point((int)round(x),(int)round(y));
        }
    }
    int count(){return EDGES.length-fixed;}
    boolean full(){return strokes.size()==count();}
    public String key(){return "cube";}
    public String target(){
        return "["+Arrays.stream(v).map(p->"["+p.x+","+p.y+"]").toList()+","+fixed+"]";
    }
    public String instruction(){
        return full() ? "Все рёбра на месте? Нажми «Проверить»." :
            "Рёбра: "+strokes.size()+" / "+count()+"     Дострой куб. Одно ребро — один штрих.";
    }
    void edge(Graphics2D g,int i,double t){
        Point a=v[EDGES[i][0]], b=v[EDGES[i][1]];
        g.drawLine(a.x,a.y,(int)round(a.x+(b.x-a.x)*t),(int)round(a.y+(b.y-a.y)*t));
    }
    void ink(Graphics2D g,java.util.List<Shtrih.Sample> path,double t){
        for(int j=1;j<=t*(path.size()-1);j++){
            Point p=path.get(j-1).point(),q=path.get(j).point();
            g.drawLine(p.x,p.y,q.x,q.y);
        }
    }
    public void guide(Graphics2D g,int l,String[] result){}
    void paint(Graphics2D g, String[] result, boolean playing, double t){
        boolean review=result!=null && !playing;
        if(level<3){
            g.setColor(new Color(0xA6B7BA));
            g.setStroke(new BasicStroke(1.5f));
            g.drawLine(0,horizon,900,horizon);
            for(int x:vanishing){
                if(level==1){
                    dash(g,new Color(0xB6CFCA));
                    for(int i:new int[]{0,1,2})g.drawLine(v[i].x,v[i].y,x,horizon);
                }
                dot(g,new Point(x,horizon),"");
            }
        }
        g.setColor(Shtrih.INK);
        g.drawString(new String[]{"","Одна точка схода","Две точки схода","Три точки схода"}[level],22,31);
        // Scaled reference, with the supplied edges drawn in dark ink.
        Graphics2D mini=(Graphics2D)g.create();
        mini.setColor(new Color(0xE2F2EC));
        mini.fillRoundRect(724,325,158,158,22,22);
        mini.setColor(GREEN);
        mini.drawString("Образец",767,349);
        mini.translate(803,413);
        mini.scale(.34,.34);
        int minX=900,maxX=0,minY=500,maxY=0;
        for(Point p:v){minX=min(minX,p.x);maxX=max(maxX,p.x);minY=min(minY,p.y);maxY=max(maxY,p.y);}
        mini.translate(-(minX+maxX)/2.,-(minY+maxY)/2.);
        mini.setStroke(new BasicStroke(6,1,1));
        for(int i=0;i<9;i++){
            mini.setColor(i<fixed?Shtrih.INK:GREEN);
            edge(mini,i,1);
        }
        mini.dispose();
        if(!review && level==1 && !playing){
            dash(g,new Color(0x7AB6A9));
            for(int i=fixed;i<9;i++)edge(g,i,1);
        }
        g.setStroke(new BasicStroke(4,1,1));
        g.setColor(Shtrih.INK);
        for(int i=0;i<fixed;i++)edge(g,i,1);
        if(!review && level<3){
            for(Point p:v){g.setColor(GREEN);g.fillOval(p.x-5,p.y-5,10,10);}
        }
        g.setStroke(new BasicStroke(3,1,1));
        if(playing && result==null){
            g.setColor(GREEN);
            for(int i=0;i<count();i++)if(t*count()>i)edge(g,i+fixed,min(1,t*count()-i));
            return;
        }
        for(int i=0;i<strokes.size();i++){
            g.setColor(review ? (Integer.parseInt(result[5+i])<75 ? RED : Shtrih.INK) : coral);
            double f=playing ? t*count()-i : 1;
            if(f>0)ink(g,strokes.get(i),min(f,1));
        }
        if(review){
            dash(g,GREEN);
            for(int i=fixed;i<9;i++)edge(g,i,1);
            g.drawString("Пунктир — образец   ·   Красный — ошибка",22,474);
            if(!result[1].equals("100")){
                g.setColor(RED);
                g.setStroke(new BasicStroke(2));
                g.drawOval(number(result[2])-10,number(result[3])-10,20,20);
            }
        }
    }
}
