import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import javax.swing.JOptionPane;

public class ControlCentreController implements IncidentResponseTask.Listener {
    private final DispatchManager manager;
    private final ControlCentrePanel view;
    private final ConsoleCapture console = new ConsoleCapture();
    // The start button adds the ID. Swing removes it when the response ends.
    private final LinkedHashSet<String> activeResponses = new LinkedHashSet<>();
    private Runnable displayedQuery;
    private boolean showPopups = true;

    public ControlCentreController(DispatchManager manager, ControlCentreFrame frame) {
        this(manager, frame.panel);
    }

    ControlCentreController(DispatchManager manager, ControlCentrePanel view) {
        this.manager = manager;
        this.view = view;
        attachListeners();
        onUnitTypeChanged();
        onIncidentTypeChanged();
        onSeverityChanged();
        appendText("Welcome. Add units and incidents with the forms on the left, or use File > Load\n"
                + "(file name prefix \"sample\") to load the sample data that comes with the project.");
    }

    public void setShowPopups(boolean showPopups) {
        this.showPopups = showPopups;
    }

    private void attachListeners() {
        view.unitForm.typeCombo.addActionListener(e -> onUnitTypeChanged());
        view.unitForm.addButton.addActionListener(e -> guarded(this::onAddUnit));
        view.unitForm.clearButton.addActionListener(e -> view.unitForm.clearFields());

        view.incidentForm.typeCombo.addActionListener(e -> onIncidentTypeChanged());
        view.incidentForm.severitySlider.addChangeListener(e -> onSeverityChanged());
        view.incidentForm.reportButton.addActionListener(e -> guarded(this::onReportIncident));
        view.incidentForm.clearButton.addActionListener(e -> view.incidentForm.clearFields());

        OperationsPanel ops = view.operations;
        ops.allUnitsButton.addActionListener(e -> showQuery(this::onShowAllUnits));
        ops.availableUnitsButton.addActionListener(e -> showQuery(this::onShowAvailableUnits));
        ops.allIncidentsButton.addActionListener(e -> showQuery(this::onShowAllIncidents));
        ops.openRadio.addActionListener(e -> onStatusRadioChosen());
        ops.assignedRadio.addActionListener(e -> onStatusRadioChosen());
        ops.resolvedRadio.addActionListener(e -> onStatusRadioChosen());
        ops.showByStatusButton.addActionListener(e -> {
            String status = ops.getSelectedStatus();
            showQuery(() -> onShowIncidentsByStatus(status));
        });

        ops.previewButton.addActionListener(e -> guarded(this::onPreviewDispatch));
        ops.dispatchButton.addActionListener(e -> guarded(this::onDispatch));
        ops.startResponseButton.addActionListener(e -> guarded(this::onStartResponse));
        ops.resolveButton.addActionListener(e -> guarded(this::onResolve));

        ops.reportButton.addActionListener(e -> showQuery(this::onSystemReport));
        ops.unitsByDistanceButton.addActionListener(e -> showQuery(this::onUnitsByDistance));
        ops.incidentsByPriorityButton.addActionListener(e -> showQuery(this::onIncidentsByPriority));
        ops.capabilitiesButton.addActionListener(e -> showQuery(this::onDistinctCapabilities));
        ops.unserviceableButton.addActionListener(e -> showQuery(this::onUnserviceable));
        ops.clearDisplayButton.addActionListener(e -> {
            displayedQuery = null;
            view.outputArea.setText("");
        });

        view.loadItem.addActionListener(e -> onLoadMenu());
        view.saveItem.addActionListener(e -> onSaveMenu());
        view.exitItem.addActionListener(e -> onExit());
    }

    private void guarded(Runnable handler) {
        try {
            // These lists contain the actual units. A unit could finish
            // halfway through printing the list unless we use the same lock.
            synchronized (manager) {
                handler.run();
            }
        } catch (RuntimeException ex) {
            String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
            showError(message);
        }
    }

    private void showQuery(Runnable query) {
        guarded(() -> {
            query.run();
            displayedQuery = query;
        });
    }

    private void showError(String message) {
        view.setStatus("Error: " + message, true);
        appendText("ERROR: " + message);
        if (showPopups) {
            JOptionPane.showMessageDialog(view, message, "Problem", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String capture(Runnable modelCall) {
        console.begin();
        String text;
        try {
            modelCall.run();
        } finally {
            text = console.end();
        }
        return text;
    }

    private void display(String title, String body) {
        displayedQuery = null;
        StringBuilder sb = new StringBuilder();
        sb.append(title).append('\n');
        for (int i = 0; i < title.length(); i++) sb.append('=');
        sb.append("\n\n").append(body);
        view.outputArea.setText(sb.toString());
        view.outputArea.setCaretPosition(0);
    }

    private void appendText(String text) {
        view.outputArea.append(text + "\n");
        view.outputArea.setCaretPosition(view.outputArea.getDocument().getLength());
    }

    private void afterStateChange(String message) {
        view.chart.repaint();
        view.setStatus(message, false);
    }

    private String unitText(ResponseUnit unit) {
        return capture(() -> {
            unit.displayInfo();
            System.out.println("      resources: " + unit.getResourceSummary());
        });
    }

    private String incidentText(Incident incident) {
        return capture(incident::displayInfo);
    }

    private String unitListText(ArrayList<ResponseUnit> list, String emptyMessage) {
        if (list.isEmpty()) return emptyMessage + "\n";
        StringBuilder sb = new StringBuilder();
        for (ResponseUnit unit : list) sb.append(unitText(unit));
        return sb.toString();
    }

    private String incidentListText(ArrayList<Incident> list, String emptyMessage) {
        if (list.isEmpty()) return emptyMessage + "\n";
        StringBuilder sb = new StringBuilder();
        for (Incident incident : list) sb.append(incidentText(incident));
        return sb.toString();
    }

    private String requireText(String text, String fieldName) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) throw new IllegalArgumentException(fieldName + " cannot be empty.");
        return trimmed;
    }

    private double parseNumber(String text, String fieldName) {
        String trimmed = requireText(text, fieldName);
        try {
            double value = Double.parseDouble(trimmed);
            if (Double.isNaN(value) || Double.isInfinite(value)) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number (you typed \"" + trimmed + "\").");
        }
    }

    private int parseWhole(String text, String fieldName) {
        String trimmed = requireText(text, fieldName);
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a whole number (you typed \"" + trimmed + "\").");
        }
    }

    private ResponseUnit createUnit(String type, String id, String name, double speed, double traffic) {
        switch (type) {
            case UnitFormPanel.TYPE_AMBULANCE: return new Ambulance(id, name, speed, traffic);
            case UnitFormPanel.TYPE_FIRE_ENGINE: return new FireEngine(id, name, speed, traffic);
            case UnitFormPanel.TYPE_REPAIR_VAN: return new RepairVan(id, name, speed, traffic);
            case UnitFormPanel.TYPE_DRONE: return new SearchDrone(id, name, speed);
            case UnitFormPanel.TYPE_SECURITY: return new SecurityResponseUnit(id, name, speed, traffic);
            default: throw new IllegalArgumentException("Unknown unit type: " + type);
        }
    }

    private Incident createIncident(String type, String id, String description, double distance, int severity,
                                    String field1, String field2, boolean flag) {
        switch (type) {
            case IncidentFormPanel.TYPE_MEDICAL:
                return new MedicalIncident(id, description, distance, severity,
                        parseWhole(field1, "Patients"), parseWhole(field2, "Critical patients"));
            case IncidentFormPanel.TYPE_FIRE:
                return new FireIncident(id, description, distance, severity, parseNumber(field1, "Affected area"), flag);
            case IncidentFormPanel.TYPE_INFRASTRUCTURE:
                return new InfrastructureIncident(id, description, distance, severity, parseWhole(field1, "Affected users"), flag);
            case IncidentFormPanel.TYPE_SEARCH:
                return new SearchIncident(id, description, distance, severity,
                        parseWhole(field1, "Missing persons"), parseNumber(field2, "Search area"));
            case IncidentFormPanel.TYPE_SECURITY:
                return new SecurityIncident(id, description, distance, severity, parseWhole(field1, "Threats"), flag);
            default:
                throw new IllegalArgumentException("Unknown incident type: " + type);
        }
    }

    private void onUnitTypeChanged() {
        UnitFormPanel form = view.unitForm;
        String type = form.getSelectedType();
        ResponseUnit sample = createUnit(type, "SAMPLE", "sample", 1.0, 1.0);
        form.showTypeDetails(form.usesTrafficFactor(type), sample.getCapability(), sample.getResourceSummary());
    }

    private void onIncidentTypeChanged() {
        IncidentFormPanel form = view.incidentForm;
        switch (form.getSelectedType()) {
            case IncidentFormPanel.TYPE_MEDICAL:
                form.showFieldsFor("Patients:", "Critical patients:", null);
                break;
            case IncidentFormPanel.TYPE_FIRE:
                form.showFieldsFor("Affected area (sq m):", null, "Hazardous material present");
                break;
            case IncidentFormPanel.TYPE_INFRASTRUCTURE:
                form.showFieldsFor("Affected users:", null, "Critical service affected");
                break;
            case IncidentFormPanel.TYPE_SEARCH:
                form.showFieldsFor("Missing persons:", "Search area (sq km):", null);
                break;
            default:
                form.showFieldsFor("Threats:", null, "High risk");
                break;
        }
    }

    private void onSeverityChanged() {
        view.incidentForm.showSeverity(view.incidentForm.getSeverity());
    }

    private void onStatusRadioChosen() {
        view.setStatus("Status filter set to " + view.operations.getSelectedStatus()
                + ". Press \"Show Incidents\" to list them.", false);
    }

    private void onAddUnit() {
        UnitFormPanel form = view.unitForm;
        String type = form.getSelectedType();
        String id = requireText(form.getIdText(), "Unit ID");
        String name = requireText(form.getNameText(), "Unit name");
        double speed = parseNumber(form.getSpeedText(), "Maximum speed");
        double traffic = 1.0;
        if (form.usesTrafficFactor(type)) traffic = parseNumber(form.getTrafficText(), "Traffic factor");

        ResponseUnit unit = createUnit(type, id, name, speed, traffic);
        manager.addUnit(unit);

        display("RESPONSE UNIT ADDED", unitText(unit));
        form.clearIdAndName();
        afterStateChange("Added response unit " + id + " (" + unit.getCapability() + ").");
    }

    private void onReportIncident() {
        IncidentFormPanel form = view.incidentForm;
        String type = form.getSelectedType();
        String id = requireText(form.getIdText(), "Incident ID");
        String description = requireText(form.getDescriptionText(), "Description");
        double distance = parseNumber(form.getDistanceText(), "Distance from base");

        Incident incident = createIncident(type, id, description, distance, form.getSeverity(),
                form.getField1Text(), form.getField2Text(), form.isFlagChecked());
        manager.addIncident(incident);

        display("INCIDENT REPORTED", incidentText(incident));
        form.clearIdAndDescription();
        afterStateChange("Reported incident " + id + " (" + incident.getRequiredCapability() + ", status OPEN).");
    }

    private void onShowAllUnits() {
        ArrayList<ResponseUnit> units = manager.getAllUnits();
        display("ALL RESPONSE UNITS (" + units.size() + ")", unitListText(units, "No response units registered."));
        view.setStatus("Showing all " + units.size() + " response unit(s).", false);
    }

    private void onShowAvailableUnits() {
        ArrayList<ResponseUnit> units = manager.getAvailableUnits();
        display("AVAILABLE RESPONSE UNITS (" + units.size() + ")", unitListText(units, "No response units are available."));
        view.setStatus("Showing " + units.size() + " available unit(s).", false);
    }

    private void onShowAllIncidents() {
        ArrayList<Incident> incidents = manager.getAllIncidents();
        display("ALL INCIDENTS (" + incidents.size() + ")", incidentListText(incidents, "No incidents recorded."));
        view.setStatus("Showing all " + incidents.size() + " incident(s).", false);
    }

    private void onShowIncidentsByStatus(String status) {
        ArrayList<Incident> incidents = manager.getIncidentsByStatus(status);
        display("INCIDENTS WITH STATUS " + status + " (" + incidents.size() + ")",
                incidentListText(incidents, "No incidents with status " + status + "."));
        view.setStatus("Showing " + incidents.size() + " incident(s) with status " + status + ".", false);
    }

    private void onPreviewDispatch() {
        String id = requireText(view.operations.getIncidentId(), "Incident ID");
        String trace = capture(() -> manager.displayDispatchCandidates(id));
        display("DISPATCH PREVIEW - incident " + id + " (nothing is changed)", trace);
        view.setStatus("Preview shown for incident " + id + ".", false);
    }

    private void onDispatch() {
        String id = requireText(view.operations.getIncidentId(), "Incident ID");
        ResponseUnit[] chosen = new ResponseUnit[1];
        String log = capture(() -> chosen[0] = manager.dispatchBestUnit(id));

        StringBuilder text = new StringBuilder();
        text.append(log);
        text.append("\nSelected unit: ").append(chosen[0].getId()).append("\n\n");
        text.append("Updated incident:\n").append(incidentText(manager.findIncident(id)));
        text.append("\nUpdated unit:\n").append(unitText(chosen[0]));
        display("DISPATCH RESULT - incident " + id, text.toString());
        afterStateChange("Incident " + id + " dispatched to unit " + chosen[0].getId() + ".");
    }

    private void onResolve() {
        String id = requireText(view.operations.getIncidentId(), "Incident ID");
        if (activeResponses.contains(id)) {
            throw new InvalidOperationException("A response is already running for " + id + ". It will resolve automatically.");
        }
        Incident before = manager.findIncident(id);
        String unitId = before == null ? null : before.getAssignedUnitId();
        String log = capture(() -> manager.resolveIncident(id));

        StringBuilder text = new StringBuilder();
        text.append(log);
        text.append("\nUpdated incident:\n").append(incidentText(manager.findIncident(id)));
        ResponseUnit unit = manager.findUnit(unitId);
        if (unit != null) text.append("\nUpdated unit:\n").append(unitText(unit));
        display("RESOLVE RESULT - incident " + id, text.toString());
        afterStateChange("Incident " + id + " resolved.");
    }

    private void onStartResponse() {
        String id = requireText(view.operations.getIncidentId(), "Incident ID");
        Incident incident = manager.findIncident(id);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + id);
        if (activeResponses.contains(id)) {
            throw new InvalidOperationException("A response is already running for " + id + ".");
        }
        if (!"ASSIGNED".equals(incident.getStatus())) {
            throw new InvalidOperationException(id + " is " + incident.getStatus() + ". Only ASSIGNED incidents can start a response.");
        }

        IncidentResponseTask task = new IncidentResponseTask(manager, id, this);
        Thread responseThread = new Thread(task, "Response-" + id);
        responseThread.start();
        // Swing finishes this click before it handles another Start Response.
        activeResponses.add(id);
        updateResponseControls();
    }

    private void updateResponseControls() {
        boolean allFinished = activeResponses.isEmpty();
        view.operations.activeResponsesLabel.setText("Active responses: " + activeResponses.size());
        view.operations.activeResponsesLabel.setToolTipText(allFinished ? null : String.join(", ", activeResponses));
        view.saveItem.setEnabled(allFinished);
        view.loadItem.setEnabled(allFinished);
    }

    @Override
    public void responseStarted(String id) {
        String message = "Response started for " + id + ". Handling the incident...";
        if (displayedQuery == null) appendText(message);
        view.setStatus(message, false);
    }

    @Override
    public void responseFinished(String id, String problem) {
        activeResponses.remove(id);
        updateResponseControls();
        if (displayedQuery != null) showQuery(displayedQuery);
        guarded(() -> {
            String message = problem == null ? "Incident " + id + " resolved." : id + ": " + problem;
            if (displayedQuery == null) {
                appendText(message);
                Incident incident = manager.findIncident(id);
                if (incident != null) {
                    appendText(incidentText(incident));
                    ResponseUnit unit = manager.findUnit(incident.getAssignedUnitId());
                    if (unit != null) appendText(unitText(unit));
                }
            }
            view.chart.repaint();
            view.setStatus(message, problem != null);
        });
    }

    private void onSystemReport() {
        display("SYSTEM REPORT", manager.generateReport());
        view.setStatus("System report generated.", false);
    }

    private void onUnitsByDistance() {
        ArrayList<ResponseUnit> units = manager.getUnitsSortedByDistance();
        display("UNITS BY DISTANCE TRAVELLED (highest first, ties by ID)",
                unitListText(units, "No response units registered."));
        view.setStatus("Units sorted by distance travelled.", false);
    }

    private void onIncidentsByPriority() {
        ArrayList<Incident> incidents = manager.getIncidentsSortedByPriority();
        display("INCIDENTS BY PRIORITY (highest first, then closer to base, then ID)",
                incidentListText(incidents, "No incidents recorded."));
        view.setStatus("Incidents sorted by priority.", false);
    }

    private void onDistinctCapabilities() {
        ArrayList<String> names = new ArrayList<>(manager.getDistinctCapabilities());
        Collections.sort(names);
        display("DISTINCT CAPABILITIES", names.size() + " distinct capabilities among the registered units:\n" + names + "\n");
        view.setStatus("Showing distinct capabilities.", false);
    }

    private void onUnserviceable() {
        display("UNSERVICEABLE INCIDENTS", capture(manager::displayUnserviceableIncidents));
        view.setStatus("Unserviceable incidents shown.", false);
    }

    private String askPrefix(String title, String question, String suggestion) {
        Object answer = JOptionPane.showInputDialog(view, question, title,
                JOptionPane.QUESTION_MESSAGE, null, null, suggestion);
        return answer == null ? null : answer.toString().trim();
    }

    private void onSaveMenu() {
        String prefix = askPrefix("Save State",
                "File name prefix to save to\n(creates <prefix>_units.csv, <prefix>_incidents.csv, <prefix>_policy.csv):", "state");
        if (prefix != null) save(prefix);
    }

    private void onLoadMenu() {
        String prefix = askPrefix("Load State",
                "File name prefix to load from\n(for example sample loads sample_units.csv, sample_incidents.csv, sample_policy.csv):", "sample");
        if (prefix != null) load(prefix);
    }

    public void save(String prefix) {
        guarded(() -> {
            requireIdleForFiles();
            manager.saveState(prefix);
            display("STATE SAVED", "Saved " + manager.getUnitCount() + " unit(s) and " + manager.getIncidentCount()
                    + " incident(s) using the prefix \"" + prefix + "\".\n");
            view.setStatus("State saved with prefix \"" + prefix + "\".", false);
        });
    }

    public void load(String prefix) {
        guarded(() -> {
            requireIdleForFiles();
            manager.loadState(prefix);
            display("STATE LOADED - prefix \"" + prefix + "\"",
                    "Response units (" + manager.getUnitCount() + "):\n"
                            + unitListText(manager.getAllUnits(), "none")
                            + "\nIncidents (" + manager.getIncidentCount() + "):\n"
                            + incidentListText(manager.getAllIncidents(), "none"));
            afterStateChange("Loaded " + manager.getUnitCount() + " unit(s) and " + manager.getIncidentCount()
                    + " incident(s) from \"" + prefix + "\".");
        });
    }

    private void requireIdleForFiles() {
        if (!activeResponses.isEmpty()) {
            throw new InvalidOperationException("Wait for all active responses to finish before saving or loading.");
        }
    }

    private void onExit() {
        System.exit(0);
    }
}
