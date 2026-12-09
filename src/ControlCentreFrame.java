import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.KeyEvent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;

public class ControlCentreFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    final UnitFormPanel unitForm = new UnitFormPanel();
    final IncidentFormPanel incidentForm = new IncidentFormPanel();
    final OperationsPanel operations = new OperationsPanel();
    final StatusChartPanel chart;
    final JTextArea outputArea = new JTextArea(18, 70);
    final JLabel statusBar = new JLabel(" Ready.");

    final JMenuItem loadItem = new JMenuItem("Load...", KeyEvent.VK_L);
    final JMenuItem saveItem = new JMenuItem("Save...", KeyEvent.VK_S);
    final JMenuItem exitItem = new JMenuItem("Exit", KeyEvent.VK_X);

    public ControlCentreFrame(DispatchManager manager) {
        super("Emergency Response Control Centre");
        this.chart = new StatusChartPanel(manager);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        setJMenuBar(buildMenuBar());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Add Response Unit", unitForm);
        tabs.addTab("Report Incident", incidentForm);
        JPanel west = new JPanel(new BorderLayout(0, 8));
        west.add(tabs, BorderLayout.CENTER);
        west.add(chart, BorderLayout.SOUTH);
        west.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 0));
        add(west, BorderLayout.WEST);

        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(outputArea);
        scroll.setBorder(BorderFactory.createTitledBorder("Output"));

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.add(operations, BorderLayout.NORTH);
        center.add(scroll, BorderLayout.CENTER);
        center.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 8));
        add(center, BorderLayout.CENTER);

        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 10, 6, 10));
        add(statusBar, BorderLayout.SOUTH);

        pack();
        setSize(Math.max(getWidth(), 1100), Math.max(getHeight(), 700));
        setMinimumSize(new Dimension(950, 650));
        setLocationRelativeTo(null);
    }

    private JMenuBar buildMenuBar() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");
        file.setMnemonic(KeyEvent.VK_F);
        file.add(loadItem);
        file.add(saveItem);
        file.addSeparator();
        file.add(exitItem);
        bar.add(file);
        return bar;
    }

    public void setStatus(String message, boolean error) {
        statusBar.setForeground(error ? new Color(190, 30, 30) : new Color(20, 100, 40));
        statusBar.setText(" " + message);
    }
}
