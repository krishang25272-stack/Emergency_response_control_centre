import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;

public class OperationsPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    final JButton allUnitsButton = new JButton("All Units");
    final JButton availableUnitsButton = new JButton("Available Units");
    final JButton allIncidentsButton = new JButton("All Incidents");

    final JRadioButton openRadio = new JRadioButton("OPEN", true);
    final JRadioButton assignedRadio = new JRadioButton("ASSIGNED");
    final JRadioButton resolvedRadio = new JRadioButton("RESOLVED");
    final ButtonGroup statusGroup = new ButtonGroup();
    final JButton showByStatusButton = new JButton("Show Incidents");

    final JTextField incidentIdField = new JTextField(10);
    final JButton previewButton = new JButton("Preview Dispatch");
    final JButton dispatchButton = new JButton("Dispatch Incident");
    final JButton startResponseButton = new JButton("Start Response");
    final JButton resolveButton = new JButton("Resolve Incident");
    final JLabel activeResponsesLabel = new JLabel("Active responses: 0");

    final JButton reportButton = new JButton("System Report");
    final JButton unitsByDistanceButton = new JButton("Units by Distance");
    final JButton incidentsByPriorityButton = new JButton("Incidents by Priority");
    final JButton capabilitiesButton = new JButton("Distinct Capabilities");
    final JButton unserviceableButton = new JButton("Unserviceable Incidents");
    final JButton clearDisplayButton = new JButton("Clear Display");

    public OperationsPanel() {
        setLayout(new GridLayout(0, 1, 0, 6));

        openRadio.setActionCommand("OPEN");
        assignedRadio.setActionCommand("ASSIGNED");
        resolvedRadio.setActionCommand("RESOLVED");
        statusGroup.add(openRadio);
        statusGroup.add(assignedRadio);
        statusGroup.add(resolvedRadio);

        JPanel view = new JPanel(new GridLayout(1, 3, 6, 6));
        view.setBorder(BorderFactory.createTitledBorder("View current state"));
        view.add(allUnitsButton);
        view.add(availableUnitsButton);
        view.add(allIncidentsButton);

        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        radios.add(new JLabel("Status:"));
        radios.add(openRadio);
        radios.add(assignedRadio);
        radios.add(resolvedRadio);
        JPanel status = new JPanel(new BorderLayout(6, 0));
        status.setBorder(BorderFactory.createTitledBorder("Incidents by status"));
        status.add(radios, BorderLayout.CENTER);
        status.add(showByStatusButton, BorderLayout.EAST);

        JPanel idRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        idRow.add(new JLabel("Incident ID:"));
        idRow.add(incidentIdField);
        idRow.add(activeResponsesLabel);
        JPanel dispatchButtons = new JPanel(new GridLayout(1, 4, 6, 6));
        dispatchButtons.add(previewButton);
        dispatchButtons.add(dispatchButton);
        dispatchButtons.add(startResponseButton);
        dispatchButtons.add(resolveButton);
        JPanel dispatch = new JPanel(new BorderLayout(0, 4));
        dispatch.setBorder(BorderFactory.createTitledBorder("Dispatch and resolution"));
        dispatch.add(idRow, BorderLayout.NORTH);
        dispatch.add(dispatchButtons, BorderLayout.CENTER);

        JPanel reports = new JPanel(new GridLayout(2, 3, 6, 6));
        reports.setBorder(BorderFactory.createTitledBorder("Reports"));
        reports.add(reportButton);
        reports.add(unitsByDistanceButton);
        reports.add(incidentsByPriorityButton);
        reports.add(capabilitiesButton);
        reports.add(unserviceableButton);
        reports.add(clearDisplayButton);

        add(view);
        add(status);
        add(dispatch);
        add(reports);
    }

    public String getIncidentId() { return incidentIdField.getText(); }

    public String getSelectedStatus() {
        return statusGroup.getSelection().getActionCommand();
    }
}
