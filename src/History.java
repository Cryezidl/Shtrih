import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

class History extends JPanel {
    record Entry(LocalDateTime date, int score) {
        String formatted(String pattern) {
            return date.format(DateTimeFormatter.ofPattern(pattern));
        }
    }
    final List<Entry> rounds = new ArrayList<>();
    final List<Entry> attempts = new ArrayList<>();
    int best = -1;

    History(String[] reply) {
        super(new BorderLayout(0, 12));
        for (int i=1; i<reply.length; i++) {
            String[] fields = reply[i].split("[|]");
            if (fields[0].equals("B")) best = Integer.parseInt(fields[1]);
            else {
                Entry entry = new Entry(LocalDateTime.parse(fields[1].replace(' ','T')), Integer.parseInt(fields[2]));
                if (fields[0].equals("R")) rounds.addFirst(entry);
                else attempts.add(entry);
            }
        }
        setBackground(Shtrih.PAPER);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        add(Shtrih.label(best < 0 ? "Заверши раунд, чтобы увидеть рекорд" :
                "Личный рекорд     " + best + " / 500", 21), BorderLayout.NORTH);
        if (!rounds.isEmpty()) add(new Chart());
        JPanel list = new JPanel(new GridLayout(0, 2, 20, 4));
        list.setOpaque(false);
        list.add(Shtrih.label("Последние попытки", 16));
        list.add(Shtrih.label("Баллы", 16));
        for (Entry entry : attempts) {
            list.add(new JLabel(entry.formatted("dd.MM.yyyy HH:mm:ss")));
            JProgressBar bar = new JProgressBar(0,100);
            bar.setForeground(BaseExercise.GREEN);
            bar.setValue(entry.score);
            bar.setStringPainted(true);
            bar.setString(entry.score+" / 100");
            list.add(bar);
        }
        add(list, BorderLayout.SOUTH);
    }

    class Chart extends JComponent {
        Chart() { setPreferredSize(new Dimension(460, 155)); }
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D)graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font("Segoe UI",Font.BOLD,14));
            g.setColor(Shtrih.INK);
            g.drawString("Последние раунды", 0, 15);
            int w = getWidth() / rounds.size();
            for (int i=0; i<rounds.size(); i++) {
                Entry entry = rounds.get(i);
                int x = i*w + w/2;
                int height = entry.score*78/500;
                g.setColor(i==rounds.size()-1 ? BaseExercise.GREEN : new Color(0x87BDB4));
                g.fillRoundRect(x-26,123-height,52,Math.max(2,height),6,6);
                g.setColor(Shtrih.INK);
                center(g,String.valueOf(entry.score),x,117-height);
                center(g,entry.formatted("dd.MM HH:mm"),x,145);
            }
            g.dispose();
        }
        void center(Graphics2D g, String text, int x, int y) {
            g.drawString(text,x-g.getFontMetrics().stringWidth(text)/2,y);
        }
    }
}
