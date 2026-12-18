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
    final Board board = new Board();
    UUID round;
    Exercise exercise;
    int task;
    boolean busy, done;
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
        JButton b = new JButton(text);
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
        super(new BorderLayout(0, 14));
        setBackground(new Color(0xEDF1EF));
        setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        for (var box : new JComboBox[]{mode, difficulty}) {
            box.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            box.setMaximumSize(new Dimension(190, 38));
        }
        add(row(label("Штрих", 28), Box.createHorizontalGlue(), mode, difficulty,
                history, Box.createHorizontalGlue(), progress), BorderLayout.NORTH);
        add(board);
        add(row(score, message, Box.createHorizontalGlue(), retry, next), BorderLayout.SOUTH);
        mode.addActionListener(e -> reset());
        difficulty.addActionListener(e -> reset());
        retry.addActionListener(e -> clear());
        next.addActionListener(e -> {
            if (done) reset();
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
                reply.length == 1 ? "Попыток пока нет." :
                String.join("\n", Arrays.copyOfRange(reply, 1, reply.length)),
                mode.getSelectedItem() + "  /  " + difficulty.getSelectedItem(), JOptionPane.PLAIN_MESSAGE)));
        reset();
    }
    int level() { return difficulty.getSelectedIndex()+1; }
    void reset() {
        round = UUID.randomUUID();
        task = 1;
        done = false;
        generate();
    }
    void generate() {
        exercise = switch (mode.getSelectedIndex()) {
            case 0 -> new Straight();
            case 1, 2 -> new Circle(mode.getSelectedIndex()==2);
            default -> new Perspective();
        };
        progress.setText("Задание  " + task + " / 5");
        next.setText(task == 5 ? "Итоги" : "Дальше  →");
        clear();
    }
    void clear() {
        result = null;
        board.stroke.clear();
        score.setText("");
        message.setText(exercise.instruction());
        controls();
        board.repaint();
    }
    void controls() {
        history.setEnabled(!busy);
        mode.setEnabled(!busy);
        difficulty.setEnabled(!busy);
        retry.setEnabled(!busy && !done && result != null);
        next.setEnabled(!busy && result != null);
    }
    void send(String action, Consumer<String[]> accept) {
        String request = """
                {"action":"%s","kind":"%s","level":%d,"round":"%s","task":%d,
                 "target":%s,"stroke":%s}
                """.formatted(action, exercise.key(), level(), round, task, exercise.target(),
                        action.equals("draw") ? board.stroke.stream().map(Sample::json).toList() : "[]");
        busy = true;
        controls();
        Thread.startVirtualThread(() -> {
            try {
                String[] reply = Engine.call(request);
                invokeLater(() -> {
                    busy = false;
                    accept.accept(reply);
                    controls();
                    revalidate();
                    board.repaint();
                });
            } catch (Exception e) {
                invokeLater(() -> {
                    busy = false;
                    if (action.equals("draw")) {
                        clear();
                        message.setText(e.getMessage());
                    } else JOptionPane.showMessageDialog(this, e.getMessage());
                    controls();
                });
            }
        });
    }

    record Sample(Point point, long time) {
        String json() { return "[" + point.x + "," + point.y + "," + time + "]"; }
    }
    class Board extends JPanel {
        final ArrayList<Sample> stroke = new ArrayList<>();
        Board() {
            setPreferredSize(new Dimension(900, 500));
            setBackground(PAPER);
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
                    drawing = true;
                    stroke.clear();
                    record(e);
                }
                public void mouseDragged(MouseEvent e) { if (drawing) record(e); }
                public void mouseReleased(MouseEvent e) {
                    if (!drawing || !isLeftMouseButton(e)) return;
                    drawing = false;
                    record(e);
                    message.setText("Проверяем штрих…");
                    send("draw", reply -> {
                        result = reply;
                        score.setText(reply[1] + " / 100");
                        message.setText(reply[4]);
                    });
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
            for (int i=1; i<stroke.size(); i++) {
                Point p = stroke.get(i-1).point, q = stroke.get(i).point;
                g.drawLine(p.x,p.y,q.x,q.y);
            }
            exercise.guide(g, level(), result);
            if (result != null) {
                if (exercise instanceof Perspective p)
                    p.extension(g, stroke.getFirst().point, stroke.getLast().point);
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
            window.setContentPane(new Shtrih());
            window.pack();
            window.setResizable(false);
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}

