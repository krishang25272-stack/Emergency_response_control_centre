import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.SwingUtilities;

public class ResponseTest {
    private static final DispatchManager manager = new DispatchManager();
    private static ControlCentrePanel view;
    private static OperationsPanel ops;
    private static ControlCentreController controller;
    private static int passed;

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("response-test-");
        String prefix = folder.resolve("state").toString();
        try {
            SwingUtilities.invokeAndWait(ResponseTest::startFirst);
            Thread.sleep(2500);  // Give M01 a head start so we can check it finishes first.
            SwingUtilities.invokeAndWait(() -> startSecond(prefix));
            waitForActiveCount(1);
            SwingUtilities.invokeAndWait(ResponseTest::checkFirstFinished);
            waitForActiveCount(0);
            SwingUtilities.invokeAndWait(() -> checkBothFinished(prefix));
            testInterruption();
            testReturnResources();
            System.out.println("RESULT: " + passed + " response checks passed.");
        } finally {
            for (String suffix : new String[] {"_units.csv", "_incidents.csv", "_policy.csv"}) {
                Files.deleteIfExists(folder.resolve("state" + suffix));
            }
            Files.deleteIfExists(folder);
        }
    }

    private static void startFirst() {
        view = new ControlCentrePanel(manager);
        controller = new ControlCentreController(manager, view);
        controller.setShowPopups(false);
        ops = view.operations;
        controller.load("sample");

        ops.incidentIdField.setText("M01");
        ops.startResponseButton.doClick();
        check(view.statusBar.getText().contains("M01 is OPEN"), "undispatched incident rejected");

        ops.dispatchButton.doClick();
        check("A01".equals(manager.findIncident("M01").getAssignedUnitId()), "dispatch selected A01");
        ops.startResponseButton.doClick();
        ops.startResponseButton.doClick();
        check(view.statusBar.getText().contains("already running") && activeCountIs(1), "duplicate start rejected");
        ops.resolveButton.doClick();
        check("ASSIGNED".equals(manager.findIncident("M01").getStatus())
                && !manager.findUnit("A01").isAvailable(), "manual resolve cannot take over an active response");
    }

    private static void startSecond(String prefix) {
        ops.incidentIdField.setText("SC01");
        ops.dispatchButton.doClick();
        ops.startResponseButton.doClick();
        check(activeCountIs(2) && "SEC01".equals(manager.findIncident("SC01").getAssignedUnitId()),
                "an independent incident can be dispatched and started during M01");
        check(!view.loadItem.isEnabled() && !view.saveItem.isEnabled(), "file menu pauses during responses");
        controller.save(prefix);
        check(view.statusBar.getText().contains("Wait for all active responses")
                && !new java.io.File(prefix + "_units.csv").exists(), "active save creates no files");
        controller.load("sample");
        check(view.statusBar.getText().contains("Wait for all active responses")
                && "ASSIGNED".equals(manager.findIncident("SC01").getStatus()), "active load keeps the assignments");
        ops.reportButton.doClick();
        check(view.outputArea.getText().contains("Busy response units: 4"), "System Report works during both responses");
    }

    private static void checkFirstFinished() {
        check("RESOLVED".equals(manager.findIncident("M01").getStatus())
                && "ASSIGNED".equals(manager.findIncident("SC01").getStatus()), "one incident finishes independently");
        check(manager.findUnit("A01").isAvailable() && !manager.findUnit("SEC01").isAvailable(),
                "only the first unit has returned");
        check(view.outputArea.getText().contains("Busy response units: 3"), "open report refreshes after first response");
    }

    private static void checkBothFinished(String prefix) {
        Ambulance ambulance = (Ambulance) manager.findUnit("A01");
        SecurityResponseUnit patrol = (SecurityResponseUnit) manager.findUnit("SEC01");
        check("RESOLVED".equals(manager.findIncident("SC01").getStatus()) && patrol.isAvailable(),
                "second incident resolved and its unit available");
        check(ambulance.getAssignedIncidentId() == null && patrol.getAssignedIncidentId() == null
                && ambulance.getCompletedIncidents() == 1 && patrol.getCompletedIncidents() == 2,
                "unit assignments cleared and each count increased once");
        check(Math.abs(ambulance.getFuelLevel() - (80.0 - 20.0 / 12.0)) < 1e-8
                && ambulance.getCurrentPatients() == 0 && patrol.getFuelLevel() == 115.75
                && patrol.getEquipmentUnits() == 11, "return fuel, patient and equipment values");
        check(view.outputArea.getText().contains("RESOLVED incidents: 5") && view.loadItem.isEnabled()
                && view.saveItem.isEnabled(), "final report and file menu refresh automatically");
        ops.startResponseButton.doClick();
        check(view.statusBar.getText().contains("SC01 is RESOLVED"), "completed incident cannot restart");

        controller.save(prefix);
        controller.load("sample");
        check("OPEN".equals(manager.findIncident("SC01").getStatus()), "sample reloads when idle");
        controller.load(prefix);
        check("RESOLVED".equals(manager.findIncident("SC01").getStatus())
                && manager.findUnit("SEC01").getCompletedIncidents() == 2, "completed state survives a save and load");
    }

    private static void testInterruption() throws Exception {
        // The sample starts with F01 already handling FI02.
        final boolean[] callbackOnEdt = new boolean[2];
        IncidentResponseTask.Listener listener = new IncidentResponseTask.Listener() {
            public void responseStarted(String id) {
                callbackOnEdt[0] = SwingUtilities.isEventDispatchThread();
            }
            public void responseFinished(String id, String problem) {
                callbackOnEdt[1] = SwingUtilities.isEventDispatchThread() && problem != null && problem.contains("interrupted");
            }
        };
        Thread worker = new Thread(new IncidentResponseTask(manager, "FI02", listener));
        worker.start();
        worker.interrupt();
        worker.join(4000);
        check(!worker.isAlive(), "interrupted task exits promptly");
        SwingUtilities.invokeAndWait(() -> {
            check(callbackOnEdt[0] && callbackOnEdt[1], "start and interruption notifications arrive on the Swing thread");
            check("ASSIGNED".equals(manager.findIncident("FI02").getStatus())
                    && "FI02".equals(manager.findUnit("F01").getAssignedIncidentId())
                    && manager.findUnit("F01").getCompletedIncidents() == 0, "interrupted assignment is kept for retry");
        });
    }

    private static boolean activeCountIs(int count) {
        return ops.activeResponsesLabel.getText().equals("Active responses: " + count);
    }

    private static void testReturnResources() {
        DispatchManager other = new DispatchManager();
        FireEngine engine = new FireEngine("F", "Station", 60, 1.0);
        other.addUnit(engine);
        other.addIncident(new FireIncident("FIRE", "Shed fire", 5, 1, 10, false));
        other.dispatchBestUnit("FIRE");
        engine.restoreResources(0, 3000);  // The engine has water, but no fuel to get home.
        try {
            other.resolveIncident("FIRE");
            throw new AssertionError("Resolution should have failed");
        } catch (InsufficientResourceException expected) {
            check(engine.getWaterLevel() == 3000 && engine.getTotalDistanceTravelled() == 5
                    && !engine.isAvailable() && "ASSIGNED".equals(other.findIncident("FIRE").getStatus()),
                    "failed return keeps the water, assignment and distance intact");
        }
        engine.refuel(1);  // One litre is enough for the 5 km trip back.
        other.resolveIncident("FIRE");
        check(engine.getFuelLevel() == 0 && engine.getWaterLevel() == 2698 && engine.getCompletedIncidents() == 1,
                "retry charges only the remaining leg and one incident's work");

        other.addUnit(new Ambulance("A", "Central", 80, 1));
        other.addIncident(new MedicalIncident("M", "No patients found", 0, 1, 0, 0));
        other.dispatchBestUnit("M");
        other.resolveIncident("M");
        check("RESOLVED".equals(other.findIncident("M").getStatus()), "medical response with zero patients");
        other.addUnit(new SecurityResponseUnit("S", "Patrol", 70, 1));
        other.addIncident(new SecurityIncident("S1", "False alarm", 0, 1, 0, false));
        other.dispatchBestUnit("S1");
        other.resolveIncident("S1");
        check(((SecurityResponseUnit) other.findUnit("S")).getEquipmentUnits() == 20,
                "security response with zero threats uses no equipment");
    }

    private static void waitForActiveCount(int expected) throws Exception {
        long deadline = System.nanoTime() + 15_000_000_000L;
        boolean[] reached = new boolean[1];
        while (System.nanoTime() < deadline) {
            SwingUtilities.invokeAndWait(() -> reached[0] = activeCountIs(expected));
            if (reached[0]) return;
            Thread.sleep(25);
        }
        throw new AssertionError("Timed out waiting for " + expected + " active responses");
    }

    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        passed++;
        System.out.println("PASS: " + description);
    }
}
