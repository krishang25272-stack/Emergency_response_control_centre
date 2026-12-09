import java.util.Locale;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            DispatchManager manager = new DispatchManager();
            ControlCentreFrame view = new ControlCentreFrame(manager);
            new ControlCentreController(manager, view);
            view.setVisible(true);
        });
    }
}
