import javax.swing.SwingUtilities;

public class IncidentResponseTask implements Runnable {
    static final int HANDLING_TIME_MS = 8000;

    interface Listener {
        void responseStarted(String incidentId);
        void responseFinished(String incidentId, String problem);
    }

    private final DispatchManager manager;
    private final String incidentId;
    private final Listener listener;

    public IncidentResponseTask(DispatchManager manager, String incidentId, Listener listener) {
        this.manager = manager;
        this.incidentId = incidentId;
        this.listener = listener;
    }

    @Override
    public void run() {
        SwingUtilities.invokeLater(() -> listener.responseStarted(incidentId));
        try {
            // The unit is already at the incident. Only this response waits.
            Thread.sleep(HANDLING_TIME_MS);
            manager.resolveIncident(incidentId);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            showResult("Response interrupted. The incident is still ASSIGNED and can be restarted.");
            return;
        } catch (RuntimeException ex) {
            showResult("Could not complete the response: " + ex.getMessage());
            return;
        }
        showResult(null);
    }

    private void showResult(String problem) {
        SwingUtilities.invokeLater(() -> listener.responseFinished(incidentId, problem));
    }
}
