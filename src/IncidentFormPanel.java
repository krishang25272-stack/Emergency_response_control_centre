import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JTextField;

public class IncidentFormPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final String TYPE_MEDICAL = "Medical";
    public static final String TYPE_FIRE = "Fire";
    public static final String TYPE_INFRASTRUCTURE = "Infrastructure";
    public static final String TYPE_SEARCH = "Search";
    public static final String TYPE_SECURITY = "Security";
    public static final String[] TYPES = {TYPE_MEDICAL, TYPE_FIRE, TYPE_INFRASTRUCTURE, TYPE_SEARCH, TYPE_SECURITY};

    final JComboBox<String> typeCombo = new JComboBox<>(TYPES);
    final JTextField idField = new JTextField(12);
    final JTextField descriptionField = new JTextField(12);
    final JTextField distanceField = new JTextField(12);
    final JLabel severityLabel = new JLabel("Severity: 3");
    final JSlider severitySlider = new JSlider(1, 5, 3);

    final JLabel field1Label = new JLabel();
    final JTextField field1 = new JTextField(12);
    final JLabel field2Label = new JLabel();
    final JTextField field2 = new JTextField(12);
    final JCheckBox flagCheckBox = new JCheckBox();
    private final JPanel typeFields = new JPanel(new GridLayout(0, 2, 6, 8));

    final JButton reportButton = new JButton("Report Incident");
    final JButton clearButton = new JButton("Clear");

    public IncidentFormPanel() {
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel common = new JPanel(new GridLayout(0, 2, 6, 8));
        common.add(new JLabel("Incident type:"));
        common.add(typeCombo);
        common.add(new JLabel("Incident ID:"));
        common.add(idField);
        common.add(new JLabel("Description:"));
        common.add(descriptionField);
        common.add(new JLabel("Distance from base (km):"));
        common.add(distanceField);

        severitySlider.setMajorTickSpacing(1);
        severitySlider.setPaintTicks(true);
        severitySlider.setPaintLabels(true);
        severitySlider.setSnapToTicks(true);
        JPanel severityPanel = new JPanel(new BorderLayout());
        severityPanel.add(severityLabel, BorderLayout.NORTH);
        severityPanel.add(severitySlider, BorderLayout.CENTER);

        JPanel lower = new JPanel(new BorderLayout());
        lower.add(typeFields, BorderLayout.NORTH);

        JPanel rest = new JPanel(new BorderLayout(0, 8));
        rest.add(severityPanel, BorderLayout.NORTH);
        rest.add(lower, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.add(common, BorderLayout.NORTH);
        top.add(rest, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
        buttons.add(reportButton);
        buttons.add(clearButton);
        add(buttons, BorderLayout.SOUTH);
    }

    public void showFieldsFor(String label1, String label2, String flagText) {
        typeFields.removeAll();
        if (label1 != null) {
            field1Label.setText(label1);
            typeFields.add(field1Label);
            typeFields.add(field1);
        }
        if (label2 != null) {
            field2Label.setText(label2);
            typeFields.add(field2Label);
            typeFields.add(field2);
        }
        if (flagText != null) {
            flagCheckBox.setText(flagText);
            typeFields.add(new JLabel(""));
            typeFields.add(flagCheckBox);
        }
        typeFields.revalidate();
        typeFields.repaint();
    }

    public void showSeverity(int value) { severityLabel.setText("Severity: " + value); }

    public String getSelectedType() { return (String) typeCombo.getSelectedItem(); }
    public String getIdText() { return idField.getText(); }
    public String getDescriptionText() { return descriptionField.getText(); }
    public String getDistanceText() { return distanceField.getText(); }
    public int getSeverity() { return severitySlider.getValue(); }
    public String getField1Text() { return field1.getText(); }
    public String getField2Text() { return field2.getText(); }
    public boolean isFlagChecked() { return flagCheckBox.isSelected(); }

    public void clearFields() {
        idField.setText("");
        descriptionField.setText("");
        distanceField.setText("");
        field1.setText("");
        field2.setText("");
        flagCheckBox.setSelected(false);
        severitySlider.setValue(3);
    }

    public void clearIdAndDescription() {
        idField.setText("");
        descriptionField.setText("");
        idField.requestFocusInWindow();
    }
}
