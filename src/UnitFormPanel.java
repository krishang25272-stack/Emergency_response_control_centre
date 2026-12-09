import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

public class UnitFormPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_AMBULANCE = "Ambulance";
    public static final String TYPE_FIRE_ENGINE = "Fire Engine";
    public static final String TYPE_REPAIR_VAN = "Repair Van";
    public static final String TYPE_DRONE = "Search Drone";
    public static final String TYPE_SECURITY = "Security Response Unit";
    public static final String[] TYPES = {TYPE_AMBULANCE, TYPE_FIRE_ENGINE, TYPE_REPAIR_VAN, TYPE_DRONE, TYPE_SECURITY};

    final JComboBox<String> typeCombo = new JComboBox<>(TYPES);
    final JTextField idField = new JTextField(12);
    final JTextField nameField = new JTextField(12);
    final JTextField speedField = new JTextField(12);
    final JLabel trafficLabel = new JLabel("Traffic factor (>= 1.0):");
    final JTextField trafficField = new JTextField("1.0", 12);
    final JLabel typeInfoLabel = new JLabel(" ");
    final JButton addButton = new JButton("Add Unit");
    final JButton clearButton = new JButton("Clear");

    public UnitFormPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel fields = new JPanel(new GridLayout(0, 2, 6, 8));
        fields.add(new JLabel("Unit type:"));
        fields.add(typeCombo);
        fields.add(new JLabel("Unit ID:"));
        fields.add(idField);
        fields.add(new JLabel("Name:"));
        fields.add(nameField);
        fields.add(new JLabel("Max speed (km/h):"));
        fields.add(speedField);
        fields.add(trafficLabel);
        fields.add(trafficField);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(fields, BorderLayout.NORTH);
        top.add(typeInfoLabel, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttons.add(addButton);
        buttons.add(clearButton);
        add(buttons, BorderLayout.SOUTH);
    }

    public String getSelectedType() { return (String) typeCombo.getSelectedItem(); }
    public String getIdText() { return idField.getText(); }
    public String getNameText() { return nameField.getText(); }
    public String getSpeedText() { return speedField.getText(); }
    public String getTrafficText() { return trafficField.getText(); }

    public boolean usesTrafficFactor(String type) { return !TYPE_DRONE.equals(type); }

    public void showTypeDetails(boolean trafficNeeded, String capability, String startingResources) {
        trafficLabel.setEnabled(trafficNeeded);
        trafficField.setEnabled(trafficNeeded);
        typeInfoLabel.setText("<html>Capability: <b>" + capability + "</b><br>New unit starts with: "
                + startingResources + "</html>");
    }

    public void clearFields() {
        idField.setText("");
        nameField.setText("");
        speedField.setText("");
        trafficField.setText("1.0");
    }

    public void clearIdAndName() {
        idField.setText("");
        nameField.setText("");
        idField.requestFocusInWindow();
    }
}
