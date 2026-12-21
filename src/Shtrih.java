import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.Consumer;
import static javax.swing.SwingUtilities.*;

public class Shtrih extends JPanel {
    static final Color INK = new Color(0x20344C), PAPER = new Color(0xFFFEFA);
    final JComboBox<String> mode = new JComboBox<>(new String[]{
            "Прямая", "Окружность", "Свободный круг", "Перспектива"});
    final JComboBox<String> difficulty = new JComboBox<>(new String[]{
            "С подсказками", "Самостоятельно", "Без сетки"});
    final JButton history = button("История", false), retry = button("Повторить", false),
            next = button("Дальше  →", true);
    final JLabel progress = label("", 16), message = label("", 16), score = label("", 21);
    final JButton undo=button("Отменить ребро",false);
    final JButton play = button("Пример", false);
    final JLabel tally = label("", 15);
    final JLabel[] marks = new JLabel[5];
    final int[] scores = new int[5];
    final Board board = new Board();
    UUID round;
    Exercise exercise;
    int task;
    boolean busy, done, hasAttempt;
    final JButton menu = button("←  Меню",false);
    final JLabel title = label("",21), subtitle = label("",14);
    Consumer<String> onProgress = data -> {};
    final Timer notice = new Timer(5500,e -> updateTitle());
    void updateTitle() {
        title.setText(mode.getSelectedItem().toString());
        subtitle.setText(difficulty.getSelectedItem().toString());
        subtitle.setForeground(BaseExercise.GREEN);
    }
    void announce(String names) {
        subtitle.setText("Достижение     " + names);
        notice.setRepeats(false);
        notice.restart();
    }
    String[] result;

    static JLabel label(String text, int size) {
        JLabel l = new JLabel(text) {
            public Dimension getMaximumSize() { return getPreferredSize(); }
        };
        l.setFont(new Font("Segoe UI", Font.BOLD, size));
        l.setForeground(INK);

        return l;
    }
    static JButton button(String text, boolean primary) {
        JButton b = new JButton(text) {
            protected void paintComponent(Graphics graphics) {
                Graphics2D g=Studio.smooth(graphics);
                Color color=getBackground();
                if (getModel().isPressed()) color=color.darker();
                else if (getModel().isRollover()) color=color.equals(Color.WHITE)
                        ? new Color(0xDBE9E5) : color.brighter();
                g.setColor(isEnabled()?color:new Color(0xE2E6E3));
                g.fillRoundRect(0,0,getWidth(),getHeight(),18,18);
                if (hasFocus()) {
                    g.setColor(getForeground());
                    g.drawRoundRect(3,3,getWidth()-7,getHeight()-7,14,14);
                }
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        b.setOpaque(false);
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(primary ? BaseExercise.GREEN : Color.WHITE);
        b.setForeground(primary ? Color.WHITE : INK);
        b.setFont(new Font("Segoe UI", Font.BOLD, 15));
        b.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        return b;
    }
    static JPanel row(Component... parts) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        for (Component part : parts) {
            panel.add(Box.createHorizontalStrut(8));
            panel.add(part);
        }
        return panel;
    }
    Shtrih() {
        super(new BorderLayout(0, 10));
        setBackground(Studio.BG);
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JPanel heading = new JPanel(new GridLayout(2,1));
        heading.setOpaque(false);
        heading.add(title);
        heading.add(subtitle);
        add(row(menu,heading, Box.createHorizontalGlue(),progress,
                Box.createHorizontalStrut(12), undo, play, history), BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.add(board);
        JPanel strip = row(label("Раунд",15));
        strip.setBorder(BorderFactory.createEmptyBorder(8,0,0,0));
        for (int i=0;i<marks.length;i++) {
            JLabel mark = new JLabel("",SwingConstants.CENTER);
            mark.setFont(new Font("Segoe UI",Font.BOLD,14));
            mark.setOpaque(true);
            mark.setPreferredSize(new Dimension(56,24));
            mark.setMaximumSize(mark.getPreferredSize());
            marks[i] = mark;
            strip.add(Box.createHorizontalStrut(7));
            strip.add(mark);
        }
        strip.add(Box.createHorizontalGlue());
        strip.add(tally);
        center.add(strip, BorderLayout.SOUTH);
        add(center);
        undo.addActionListener(e -> {
            if (exercise instanceof Perspective p && !p.strokes.isEmpty()) {
                board.stopPlayback();
                p.strokes.removeLast();
                message.setText(p.instruction());
                controls();
                board.repaint();
            }
        });
        play.addActionListener(e -> board.togglePlayback());
        add(row(score, message, Box.createHorizontalGlue(), retry, next), BorderLayout.SOUTH);
        mode.addActionListener(e -> reset());
        difficulty.addActionListener(e -> reset());
        retry.addActionListener(e -> clear());
        next.addActionListener(e -> {
            if (exercise instanceof Perspective && result==null) submit();
            else if (done) reset();
            else if (task < 5) { task++; generate(); }
            else send("finish", reply -> {
                done = true;
                int total = Integer.parseInt(reply[1]), last = Integer.parseInt(reply[2]);
                score.setText(total + " / 500");
                message.setText(last < 0 ? "Первый раунд завершён!" :
                        "Прошлый раунд — " + last + ". Изменение " + String.format("%+d", total-last));
                next.setText("Новый раунд");
            });
        });
        history.addActionListener(e -> send("history", reply -> JOptionPane.showMessageDialog(this,
                reply.length == 1 ? "Попыток пока нет." : new History(reply),
                mode.getSelectedItem() + "  /  " + difficulty.getSelectedItem(), JOptionPane.PLAIN_MESSAGE)));
        reset();
    }
    int level() { return difficulty.getSelectedIndex()+1; }
    void reset() {
        round = UUID.randomUUID();
        Arrays.fill(scores, -1);
        task = 1;
        done = false;
        hasAttempt = false;
        notice.stop();
        updateTitle();
        generate();
    }
    void generate() {
        exercise = switch (mode.getSelectedIndex()) {
            case 0 -> new Straight();
            case 1, 2 -> new Circle(mode.getSelectedIndex()==2);
            default -> new Perspective(level(),task);
        };
        progress.setText("Задание  " + task + " / 5");
        next.setText(task == 5 ? "Итоги" : "Дальше  →");
        clear();
    }
    void clear() {
        board.stopPlayback();
        result = null;
        scores[task-1] = -1;
        board.stroke.clear();
        if(exercise instanceof Perspective p)p.strokes.clear();
        score.setText("");
        message.setText(exercise.instruction());
        controls();
        board.repaint();
    }
    void controls() {
        int sum = Arrays.stream(scores).filter(n -> n >= 0).sum();
        for(int i=0; i<marks.length; i++) {
            boolean current = i==task-1 && !done;
            marks[i].setText(scores[i]<0 ? "—" : Integer.toString(scores[i]));
            marks[i].setBackground(current ? INK : scores[i]<0 ? Color.WHITE : Studio.PAPER[0]);
            marks[i].setForeground(current ? Color.WHITE : INK);
        }
        tally.setText(sum+" из 500");
        menu.setEnabled(!busy);
        play.setEnabled(!busy);
        play.setText(board.timer.isRunning() ? "Стоп" : result == null ? "Пример" : exercise instanceof Perspective ? "Мой куб" : "Мой штрих");
        history.setEnabled(!busy);
        mode.setEnabled(!busy);
        difficulty.setEnabled(!busy);
        boolean partial=exercise instanceof Perspective p && !p.strokes.isEmpty();
        undo.setVisible(exercise instanceof Perspective);
        undo.setEnabled(!busy && result==null && partial);
        retry.setEnabled(!busy && !done && (result!=null || partial));
        next.setText(done ? "Новый раунд" : exercise instanceof Perspective && result==null ?
                "Проверить" : task==5 ? "Итоги" : "Дальше  →");
        next.setEnabled(!busy && (result != null || exercise instanceof Perspective p && p.full()));
    }
    void send(String action, Consumer<String[]> accept) {
        board.stopPlayback();
        String request = """
                {"action":"%s","kind":"%s","level":%d,"round":"%s","task":%d,
                 "target":%s,"stroke":%s}
                """.formatted(action, exercise.key(), level(), round, task, exercise.target(),
                        !action.equals("draw") ? "[]" : exercise instanceof Perspective p
                        ? p.strokes.stream().map(path->path.stream().map(Sample::json).toList()).toList()
                        : board.stroke.stream().map(Sample::json).toList());
        busy = true;
        controls();
        Thread.startVirtualThread(() -> {
            try {
                String[] reply = Engine.call(request);
                invokeLater(() -> {
                    busy = false;
                    accept.accept(reply);
                    if (reply[reply.length-1].startsWith("P|"))
                        onProgress.accept(reply[reply.length-1]);
                    controls();
                    revalidate();
                    board.repaint();
                });
            } catch (Exception e) {
                invokeLater(() -> {
                    busy = false;
                    if (action.equals("draw")) {
                        if(!(exercise instanceof Perspective))clear();
                        message.setText(e.getMessage());
                    } else JOptionPane.showMessageDialog(this, e.getMessage());
                    controls();
                });
            }
        });
    }

    void submit(){
        message.setText("Проверяем…");
        send("draw", reply -> {
            hasAttempt = true;
            result = reply;
            scores[task-1] = Integer.parseInt(reply[1]);
            score.setText(reply[1] + " / 100");
            message.setText(reply[4]);
        });
    }
    record Sample(Point point, long time) {
        String json() { return "[" + point.x + "," + point.y + "," + time + "]"; }
    }
    class Board extends JPanel {
        final ArrayList<Sample> stroke = new ArrayList<>();
        long started;
        final Timer timer = new Timer(16, e -> {
            if (fraction() >= 1.15) stopPlayback();
            repaint();
        });
        double fraction() {
            return (System.nanoTime() - started) / (exercise instanceof Perspective ? 5_000_000_000.0 : 1_800_000_000.0);
        }
        void stopPlayback() {
            timer.stop();
            play.setText(result == null ? "Пример" : exercise instanceof Perspective ? "Мой куб" : "Мой штрих");
            repaint();
        }
        void togglePlayback() {
            if (timer.isRunning()) stopPlayback();
            else {
                started = System.nanoTime();
                play.setText("Стоп");
                timer.start();
            }
        }
        void showExample(Graphics2D g, double t) {
            g.setColor(INK);
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Point tip = exercise.example(0);
            for (int i=1; i<=180*t; i++) {
                Point p = exercise.example(i/180.0);
                g.drawLine(tip.x, tip.y, p.x, p.y);
                tip = p;
            }
            g.fillOval(tip.x-6, tip.y-6, 12, 12);
        }
        Board() {
            setPreferredSize(new Dimension(900, 500));
            setBackground(PAPER);
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            MouseAdapter pen = new MouseAdapter() {
                boolean drawing;
                void record(MouseEvent e) {
                    Point p = new Point(Math.clamp(Math.round(e.getX()*900.0/getWidth()),0,900),
                            Math.clamp(Math.round(e.getY()*500.0/getHeight()),0,500));
                    stroke.add(new Sample(p, e.getWhen()));
                    repaint();
                }
                public void mousePressed(MouseEvent e) {
                    if (busy || result != null || !isLeftMouseButton(e)) return;
                    if(exercise instanceof Perspective p && p.full())return;
                    board.stopPlayback();
                    drawing = true;
                    stroke.clear();
                    record(e);
                }
                public void mouseDragged(MouseEvent e) { if (drawing) record(e); }
                public void mouseReleased(MouseEvent e) {
                    if (!drawing || !isLeftMouseButton(e)) return;
                    drawing = false;
                    record(e);
                    if(exercise instanceof Perspective p){
                        if(stroke.getFirst().point.distance(stroke.getLast().point)<5)
                            message.setText("Проведи ребро от одной вершины до другой.");
                        else {
                            p.strokes.add(java.util.List.copyOf(stroke));
                            message.setText(p.instruction());
                        }
                        stroke.clear();
                        controls();
                        repaint();
                    } else submit();
                }
            };
            addMouseListener(pen);
            addMouseMotionListener(pen);
        }
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D)graphics.create();
            g.scale(getWidth()/900.0, getHeight()/500.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font("Segoe UI", Font.BOLD, 16));
            if (level() < 3) {
                g.setColor(new Color(0xDCE2E3));
                for (int x=10; x<900; x+=20)
                    for (int y=10; y<500; y+=20) g.fillOval(x,y,2,2);
            }
            g.setColor(INK);
            g.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            boolean playing = timer.isRunning();
            double t = playing ? Math.min(1, fraction()) : 1;
            if(exercise instanceof Perspective p){
                p.paint(g,result,playing,t);
                g.setColor(p.coral);
                g.setStroke(new BasicStroke(3,1,1));
                p.ink(g,stroke,1);
                g.dispose();
                return;
            }
            long cutoff = Long.MAX_VALUE;
            if (playing && result != null) {
                long first = stroke.getFirst().time;
                cutoff = first + Math.round((stroke.getLast().time-first)*t);
            }
            for (int i=1; i<stroke.size() && stroke.get(i).time <= cutoff; i++) {
                Point p = stroke.get(i-1).point, q = stroke.get(i).point;
                g.drawLine(p.x,p.y,q.x,q.y);
            }
            exercise.guide(g, level(), result);
            if (playing && result == null) showExample(g, t);
            if (!playing && result != null) {
                if (!result[1].equals("100")) {
                    g.setColor(BaseExercise.RED);
                    g.setStroke(new BasicStroke(3));
                    g.drawOval(BaseExercise.number(result[2])-10, BaseExercise.number(result[3])-10,20,20);
                }
            }
            g.dispose();
        }
    }
    public static void main(String[] args) {
        invokeLater(() -> {
            var window = new JFrame("Штрих  /  Тренажёр рисунка");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setContentPane(new Studio());
            window.pack();
            window.setResizable(false);
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
