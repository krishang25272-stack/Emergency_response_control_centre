import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

public class StatusChartPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final String[] LABELS = {"Available Units", "Busy Units", "Open Incidents"};
    private static final Color[] COLOURS = {
            new Color(46, 160, 67),
            new Color(240, 150, 30),
            new Color(200, 50, 50)
    };

    private final transient DispatchManager manager;

    public StatusChartPanel(DispatchManager manager) {
        this.manager = manager;
        setPreferredSize(new Dimension(340, 200));
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createTitledBorder("System Status"));
    }

    // Read the latest counts from the model instead of storing another copy here.
    private int[] currentValues() {
        int available = manager.getAvailableUnits().size();
        int busy = manager.getUnitCount() - available;
        int open = manager.getIncidentsByStatus("OPEN").size();
        return new int[] {available, busy, open};
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawBars(g2);
        } finally {
            g2.dispose();
        }
    }

    private void drawBars(Graphics2D g2) {
        int[] values = currentValues();
        int max = 1;
        for (int v : values) max = Math.max(max, v);

        Insets in = getInsets();
        int left = in.left + 10;
        int width = getWidth() - in.left - in.right - 20;
        int top = in.top + 24;
        int labelHeight = 34;
        int baseY = getHeight() - in.bottom - labelHeight;
        int chartHeight = Math.max(10, baseY - top);

        int slot = width / 3;
        int barWidth = (int) (slot * 0.55);

        FontMetrics plain = g2.getFontMetrics(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        Font valueFont = new Font(Font.SANS_SERIF, Font.BOLD, 14);
        Font labelFont = new Font(Font.SANS_SERIF, Font.PLAIN, 11);

        for (int i = 0; i < values.length; i++) {
            int barHeight = (int) Math.round((double) chartHeight * values[i] / max);
            int x = left + i * slot + (slot - barWidth) / 2;
            int y = baseY - barHeight;

            g2.setColor(COLOURS[i]);
            g2.fillRoundRect(x, y, barWidth, Math.max(barHeight, 2), 8, 8);
            g2.setColor(COLOURS[i].darker());
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(x, y, barWidth, Math.max(barHeight, 2), 8, 8);

            g2.setFont(valueFont);
            String text = String.valueOf(values[i]);
            int tw = g2.getFontMetrics().stringWidth(text);
            g2.setColor(Color.DARK_GRAY);
            g2.drawString(text, x + (barWidth - tw) / 2, y - 5);

            g2.setFont(labelFont);
            String[] words = LABELS[i].split(" ");
            for (int line = 0; line < words.length; line++) {
                int lw = plain.stringWidth(words[line]);
                g2.drawString(words[line], left + i * slot + (slot - lw) / 2, baseY + 14 + line * 13);
            }
        }

        g2.setColor(Color.GRAY);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(left, baseY, left + width, baseY);
    }
}
