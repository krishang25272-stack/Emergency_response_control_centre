import java.awt.Dimension;
import javax.swing.JFrame;

public class ControlCentreFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    final ControlCentrePanel panel;

    public ControlCentreFrame(DispatchManager manager) {
        super("Emergency Response Control Centre");
        panel = new ControlCentrePanel(manager);
        setContentPane(panel);
        setJMenuBar(panel.buildMenuBar());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        pack();
        setSize(Math.max(getWidth(), 1100), Math.max(getHeight(), 700));
        setMinimumSize(new Dimension(950, 650));
        setLocationRelativeTo(null);
    }
}
