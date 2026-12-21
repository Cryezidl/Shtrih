import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Arrays;

import static javax.swing.BorderFactory.createEmptyBorder;

class Studio extends JPanel {
    static final Color BG = new Color(0xF3F4EE), INK = Shtrih.INK, GREEN = BaseExercise.GREEN;
    static final Color[] PAPER = {new Color(0xD6EEE4), new Color(0xFFE7B4),
            new Color(0xE2DFFB), new Color(0xFBD9CA)};
    static final String[] CAPTIONS = {"Соедини две точки", "Сохрани заданный радиус",
            "Замкни контур без образца", "Дострой куб · 1 точка схода"};
    record Award(String title, String goal, int target) {}
    static final Award[] AWARDS = {
        new Award("Разминка", "Сделай 25 попыток", 25),
        new Award("Пять из пяти", "Заверши первый раунд", 1),
        new Award("В яблочко", "Набери 100 за одну попытку", 100),
        new Award("Универсал", "Пройди все четыре режима", 4),
        new Award("Чистый лист", "Заверши раунд без сетки", 1),
        new Award("Точная рука", "Набери 450 за раунд", 450)
    };
    final CardLayout screens = new CardLayout();
    final Shtrih game = new Shtrih();
    final JPanel home = page(), awards = page();
    final JButton resume = Shtrih.button("Продолжить", true);
    final JButton collection = Shtrih.button("Достижения", false);
    final JButton back = Shtrih.button("←  Меню", false);
    final JButton[] choices = new JButton[4], levels = new JButton[3];
    final JLabel summary = Shtrih.label("Загрузка истории…", 15);
    final JLabel count = Shtrih.label("", 18);
    final JPanel medals = grid(2,3);
    int level;
    int[] stats;
    boolean active;

    static JPanel grid(int rows, int cols) {
        JPanel p = new JPanel(new GridLayout(rows,cols,16,16));
        p.setOpaque(false);
        return p;
    }
    static JPanel page() {
        JPanel p = new JPanel(new BorderLayout(0,20));
        p.setBackground(BG);
        p.setBorder(createEmptyBorder(24,30,26,30));
        return p;
    }
    static JPanel stack(Component top, Component bottom) {
        JPanel p = new JPanel(new BorderLayout(0,14));
        p.setOpaque(false);
        p.add(top, BorderLayout.NORTH);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }
    Studio() {
        setLayout(screens);
        add(home,"home");
        add(game,"game");
        add(awards,"awards");
        resume.setVisible(false);
        home.add(stack(Shtrih.row(Shtrih.label("Штрих",32), Box.createHorizontalGlue(),
                summary, Box.createHorizontalStrut(10), resume, collection),
                Shtrih.row(Shtrih.label("Выбери упражнение",24), Box.createHorizontalGlue(),
                        Shtrih.label("5 заданий   /   500 очков",15))), BorderLayout.NORTH);
        JPanel exercises = grid(2,2);
        for (int i=0; i<choices.length; i++) {
            int index=i;
            choices[i] = new Tile(i,game.mode.getItemAt(i));
            choices[i].addActionListener(e -> start(index));
            exercises.add(choices[i]);
        }
        home.add(exercises);
        JPanel settings = grid(1,3);
        for (int i=0; i<levels.length; i++) {
            int index=i;
            levels[i] = Shtrih.button(game.difficulty.getItemAt(i),false);
            levels[i].addActionListener(e -> select(index));
            settings.add(levels[i]);
        }
        select(0);
        home.add(stack(Shtrih.label("Уровень подсказок",16), settings), BorderLayout.SOUTH);
        awards.add(Shtrih.row(back, Box.createHorizontalGlue(), Shtrih.label("Достижения",28),
                Box.createHorizontalGlue(), count), BorderLayout.NORTH);
        awards.add(medals);
        awards.add(Shtrih.label("Прогресс учитывает все сохранённые тренировки на этом устройстве.",15),
                BorderLayout.SOUTH);
        game.menu.addActionListener(e -> {
            game.board.stopPlayback();
            select(game.level()-1);
            resume.setVisible(active && !game.done);
            screens.show(this,"home");
        });
        resume.addActionListener(e -> screens.show(this,"game"));
        collection.addActionListener(e -> screens.show(this,"awards"));
        back.addActionListener(e -> screens.show(this,"home"));
        game.onProgress = this::updateProgress;
        collection.setEnabled(false);
        Thread.startVirtualThread(() -> {
            try {
                String[] reply = Engine.call("{\"action\":\"progress\"}");
                SwingUtilities.invokeLater(() -> {
                    if (stats == null) updateProgress(reply[1]);
                });
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> {
                    if (stats == null) summary.setText("История недоступна");
                });
            }
        });
    }
    void select(int index) {
        level=index;
        CAPTIONS[3]=new String[]{"Дострой куб · 1 точка схода","Построй куб · 2 точки схода","Построй куб · 3 точки схода"}[index];
        choices[3].repaint();
        for (int i=0;i<levels.length;i++) {
            levels[i].setBackground(i==index ? INK : Color.WHITE);
            levels[i].setForeground(i==index ? Color.WHITE : INK);
        }
    }
    void start(int index) {
        if (active && !game.done && (game.result!=null || game.task>1 || game.hasAttempt || game.exercise instanceof Perspective p && !p.strokes.isEmpty())) {
            if (JOptionPane.showConfirmDialog(this,
                    "Начать новый раунд? Попытки сохранятся, текущий раунд прервётся.",
                    "Смена упражнения", JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        }
        game.mode.setSelectedIndex(index);
        game.difficulty.setSelectedIndex(level);
        active=true;
        screens.show(this,"game");
    }
    void updateProgress(String data) {
        int[] previous=stats;
        stats=Arrays.stream(data.substring(2).split("[|]")).mapToInt(Integer::parseInt).toArray();
        summary.setText("Попыток  " + stats[0] + "      Раундов  " + stats[1]);
        collection.setEnabled(true);
        medals.removeAll();
        int earned=0;
        var names=new java.util.ArrayList<String>();
        for (int i=0;i<AWARDS.length;i++) {
            Award a=AWARDS[i];
            int value=Math.min(stats[i],a.target);
            if (value==a.target) {
                earned++;
                if (previous!=null && previous[i]<a.target) names.add(a.title);
            }
            medals.add(new Medal(a,value,i));
        }
        count.setText(earned+" из "+AWARDS.length);
        collection.setText("Достижения   "+earned+" / "+AWARDS.length);
        if (!names.isEmpty()) game.announce(String.join("  •  ",names));
        medals.revalidate();
        medals.repaint();
    }
    static Graphics2D smooth(Graphics src) {
        Graphics2D g=(Graphics2D)src.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        return g;
    }
    static void text(Graphics2D g, String title, int size, int x, int y) {
        g.setFont(new Font("Segoe UI",Font.BOLD,size));
        g.drawString(title,x,y);
    }
    static class Tile extends JButton {
        final int index;
        Tile(int index,String title) {
            super(title);
            this.index=index;
            setOpaque(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(400,165));
        }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g=smooth(graphics);
            int w=getWidth(), h=getHeight();
            g.setColor(PAPER[index]);
            g.fillRoundRect(0,0,w,h,32,32);
            g.setColor(INK);
            if (hasFocus() || getModel().isRollover()) g.drawRoundRect(2,2,w-5,h-5,30,30);
            text(g,"0"+(index+1)+"     /",14,24,34);
            text(g,getText(),23,24,h/2+6);
            text(g,CAPTIONS[index],14,24,h/2+32);
            text(g,"→",26,24,h-18);
            g.translate(w-92,h/2);
            g.setColor(new Color(255,255,255,125));
            g.fillOval(-65,-65,130,130);
            g.setColor(INK);
            switch (index) {
                case 0 -> {
                    g.drawLine(-51,34,51,-34);
                    for(int i : new int[]{-1,1}) {
                        g.drawOval(i*51-8,-i*34-8,16,16);
                        g.fillOval(i*51-4,-i*34-4,8,8);
                    }
                }
                case 1 -> {
                    g.drawOval(-49,-49,98,98);
                    g.fillOval(-4,-4,8,8);
                    g.drawLine(0,0,39,-30);
                    g.fillOval(33,-36,12,12);
                }
                case 2 -> {
                    var path=new Path2D.Double();
                    path.moveTo(37,-34);
                    path.curveTo(-24,-79,-75,-4,-34,36);
                    path.curveTo(15,83,82,9,28,-42);
                    path.curveTo(20,-49,8,-52,-2,-51);
                    g.draw(path);
                }
                case 3 -> {
                    g.drawRect(-49,-6,57,51);
                    g.drawLine(-49,-6,0,-36);
                    g.drawLine(0,-36,43,-36);
                    g.drawLine(8,-6,43,-36);
                    g.drawLine(43,-36,43,3);
                    g.drawLine(8,45,43,3);
                }
            }
            g.dispose();
        }
    }
    static class Medal extends JComponent {
        final Award award;
        final int value, index;
        Medal(Award award,int value,int index) {
            this.award=award;
            this.value=value;
            this.index=index;
            setToolTipText(award.goal+" — "+value+" / "+award.target);
        }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g=smooth(graphics);
            int w=getWidth(),h=getHeight();
            boolean earned=value==award.target;
            g.setColor(earned ? PAPER[index%4] : Color.WHITE);
            g.fillRoundRect(0,0,w,h,28,28);
            g.setColor(earned ? INK : new Color(0x65727F));
            g.drawOval(22,20,50,50);
            Path2D star=new Path2D.Double();
            for(int i=0;i<10;i++) {
                double a=i*Math.PI/5, r=i%2==0?17:8;
                double x=47+Math.sin(a)*r, y=45-Math.cos(a)*r;
                if(i==0) star.moveTo(x,y); else star.lineTo(x,y);
            }
            star.closePath();
            if (earned) g.fill(star); else g.draw(star);
            text(g,earned?"Получено":"В процессе",14,86,51);
            g.setColor(INK);
            text(g,award.title,22,22,106);
            text(g,award.goal,14,22,132);
            text(g,value+" / "+award.target,15,22,h-42);
            g.setColor(new Color(0xDBE2E4));
            g.fillRoundRect(22,h-29,w-44,7,7,7);
            g.setColor(GREEN);
            g.fillRoundRect(22,h-29,(w-44)*value/award.target,7,7,7);
            g.dispose();
        }
    }
}
