package parser.gui;

import javax.swing.*;
import java.awt.*;

public class StatusBar extends JPanel {
    private final JLabel label;

    public StatusBar() {
        setLayout(new FlowLayout(FlowLayout.LEFT, 10, 2));
        setBorder(BorderFactory.createEtchedBorder());
        label = new JLabel("Готово");
        add(label);
    }

    public void setPosition(int line, int col) {
        label.setText(String.format("Строка: %d, Столбец: %d", line, col));
    }

    public void setMessage(String msg) {
        label.setText(msg);
    }
}