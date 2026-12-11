package parser.gui;

import javax.swing.Icon;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Vector icons stay sharp on HiDPI screens and need no external image files. */
enum EditorIcon implements Icon {
    NEW(0x3978B9), OPEN(0xB67A20), SAVE(0x3978B9),
    UNDO(0x507896), REDO(0x507896), COPY(0x3978B9),
    CUT(0x596B7C), PASTE(0x32877E), RUN(0x28874D),
    HELP(0x3978B9), ABOUT(0x596B7C), EXIT(0xAB554D),
    DELETE(0xAB554D), SELECT_ALL(0x596B7C);

    private static final int SIZE = 24;
    private final Color accent;

    EditorIcon(int rgb) { accent = new Color(rgb); }
    @Override public int getIconWidth() { return SIZE; }
    @Override public int getIconHeight() { return SIZE; }

    Icon atSize(int size) {
        if (size == SIZE) return this;
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                paint(c, g, x, y, size);
            }
        };
    }

    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        paint(c, g, x, y, SIZE);
    }

    private void paint(Component c, Graphics graphics, int x, int y, int size) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(x, y);
            g.scale(size / (double) SIZE, size / (double) SIZE);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            Color color = accent;
            if (c != null) {
                Color background = c.getBackground();
                if (background != null && background.getRed() + background.getGreen() + background.getBlue() < 300) {
                    color = color.brighter();
                }
                if (!c.isEnabled()) g.setComposite(AlphaComposite.SrcOver.derive(0.4f));
            }
            g.setColor(color);
            switch (this) {
                case NEW -> {
                    g.draw(path(5, 3, 14, 3, 19, 8, 19, 12));
                    g.draw(path(5, 3, 5, 21, 12, 21));
                    g.draw(path(14, 3, 14, 8, 19, 8));
                    g.drawLine(8, 12, 12, 12); g.drawLine(8, 16, 11, 16);
                    g.drawOval(13, 13, 9, 9);
                    g.drawLine(17, 15, 17, 20); g.drawLine(15, 17, 20, 17);
                }
                case OPEN -> {
                    g.draw(path(3, 18, 3, 6, 9, 6, 12, 9, 20, 9, 20, 11));
                    g.draw(path(3, 20, 6, 12, 22, 12, 19, 20, 3, 20));
                }
                case SAVE -> {
                    g.draw(new RoundRectangle2D.Double(4, 3, 16, 18, 2, 2));
                    g.draw(path(8, 3, 8, 9, 16, 9, 16, 3));
                    g.draw(path(8, 21, 8, 14, 16, 14, 16, 21)); g.drawLine(14, 5, 14, 7);
                }
                case UNDO, REDO -> {
                    if (this == REDO) { g.translate(24, 0); g.scale(-1, 1); }
                    Path2D curve = new Path2D.Double();
                    curve.moveTo(19, 19); curve.curveTo(23, 9, 13, 3, 5, 10);
                    g.draw(curve); g.draw(path(5, 5, 5, 10, 10, 10));
                }
                case COPY -> {
                    g.draw(path(9, 5, 9, 3, 20, 3, 20, 17, 18, 17));
                    g.draw(new RoundRectangle2D.Double(4, 7, 11, 14, 2, 2));
                    g.drawLine(7, 11, 12, 11); g.drawLine(7, 15, 12, 15);
                }
                case CUT -> {
                    g.drawOval(2, 15, 6, 6); g.drawOval(13, 15, 6, 6);
                    g.drawLine(7, 15, 18, 3); g.drawLine(14, 15, 5, 3);
                }
                case PASTE -> {
                    g.draw(path(7, 5, 5, 5, 5, 21, 20, 21, 20, 5, 17, 5));
                    g.draw(new RoundRectangle2D.Double(9, 3, 7, 5, 2, 2));
                    g.drawLine(9, 12, 16, 12); g.drawLine(9, 16, 16, 16);
                }
                case RUN -> g.fill(path(7, 4, 21, 12, 7, 20, 7, 4));
                case HELP -> {
                    g.drawOval(3, 3, 18, 18);
                    Path2D question = new Path2D.Double();
                    question.moveTo(9, 9); question.curveTo(9, 5, 17, 5, 15, 10);
                    question.curveTo(14, 12, 12, 11, 12, 14);
                    g.draw(question); g.fillOval(11, 16, 2, 2);
                }
                case ABOUT -> {
                    g.drawOval(3, 3, 18, 18); g.fillOval(11, 6, 2, 2);
                    g.draw(path(10, 11, 12, 11, 12, 17)); g.drawLine(10, 17, 14, 17);
                }
                case EXIT -> {
                    g.draw(path(10, 4, 4, 4, 4, 20, 10, 20));
                    g.drawLine(9, 12, 21, 12); g.draw(path(17, 8, 21, 12, 17, 16));
                }
                case DELETE -> {
                    g.draw(path(6, 9, 7, 21, 17, 21, 18, 9)); g.drawLine(4, 6, 20, 6);
                    g.draw(path(9, 6, 9, 3, 15, 3, 15, 6));
                    g.drawLine(10, 10, 10, 17); g.drawLine(14, 10, 14, 17);
                }
                case SELECT_ALL -> {
                    g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND,
                            10, new float[]{2, 2}, 0));
                    g.drawRect(3, 3, 18, 18);
                    g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.drawLine(7, 8, 17, 8); g.drawLine(7, 12, 14, 12); g.drawLine(7, 16, 17, 16);
                }
            }
        } finally { g.dispose(); }
    }

    private static Path2D path(double... coordinates) {
        Path2D result = new Path2D.Double();
        result.moveTo(coordinates[0], coordinates[1]);
        for (int i = 2; i < coordinates.length; i += 2) result.lineTo(coordinates[i], coordinates[i + 1]);
        return result;
    }
}
