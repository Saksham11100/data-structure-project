import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

public class BarChart extends JPanel {

    private String title = "";
    private String unit = "";
    private List<String> labels = new ArrayList<>();
    private List<Double> values = new ArrayList<>();
    private double fixedMax = 0;

    public BarChart() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(500, 300));
    }

    public void setData(String title, String unit, List<String> labels, List<Double> values, double fixedMax) {
        this.title = title;
        this.unit = unit;
        this.labels = labels;
        this.values = values;
        this.fixedMax = fixedMax;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        FontMetrics fm = g2.getFontMetrics();

        int w = getWidth();
        int h = getHeight();
        int left = 60;
        int right = 20;
        int top = 40;
        int bottom = 60;
        int plotW = w - left - right;
        int plotH = h - top - bottom;

        g2.setColor(Color.DARK_GRAY);
        g2.drawString(title, left, 22);

        if (values.isEmpty() || plotW <= 0 || plotH <= 0) {
            g2.drawString("No data to show", left, top + 30);
            return;
        }

        double max = fixedMax;
        if (max <= 0) {
            for (double v : values) {
                max = Math.max(max, v);
            }
            max = niceCeiling(max);
        }

        int ticks = 5;
        for (int i = 0; i <= ticks; i++) {
            int y = top + plotH - (int) Math.round(plotH * i / (double) ticks);
            g2.setColor(new Color(225, 225, 225));
            g2.drawLine(left, y, left + plotW, y);
            g2.setColor(Color.DARK_GRAY);
            String text = format(max * i / ticks);
            g2.drawString(text, left - 8 - fm.stringWidth(text), y + 4);
        }
        g2.setColor(Color.DARK_GRAY);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawLine(left, top, left, top + plotH);
        g2.drawLine(left, top + plotH, left + plotW, top + plotH);
        if (!unit.isEmpty()) {
            g2.drawString(unit, 6, top - 8);
        }

        int n = values.size();
        double slot = plotW / (double) n;
        int barW = (int) Math.max(6, slot * 0.6);
        for (int i = 0; i < n; i++) {
            int barH = (int) Math.round(plotH * Math.min(values.get(i), max) / max);
            int x = left + (int) (slot * i + (slot - barW) / 2);
            int y = top + plotH - barH;
            g2.setColor(new Color(70, 130, 180));
            g2.fillRect(x, y, barW, barH);

            g2.setColor(Color.DARK_GRAY);
            String value = format(values.get(i));
            g2.drawString(value, x + (barW - fm.stringWidth(value)) / 2, y - 4);

            String label = shorten(labels.get(i), fm, (int) slot - 4);
            g2.drawString(label, x + (barW - fm.stringWidth(label)) / 2, top + plotH + 18);
        }
    }

    private static double niceCeiling(double v) {
        if (v <= 0) {
            return 10;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(v)));
        double scaled = v / magnitude;
        double step = scaled <= 1 ? 1 : scaled <= 2 ? 2 : scaled <= 5 ? 5 : 10;
        return step * magnitude;
    }

    private static String format(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.2f", v);
    }

    private static String shorten(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String s = text;
        while (s.length() > 1 && fm.stringWidth(s + "..") > maxWidth) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "..";
    }
}