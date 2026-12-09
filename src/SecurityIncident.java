/**
 * Individual extension for roll numbers ending in 2 or 3.
 * Workload represents the number of equipment units needed for a security response.
 */
public class SecurityIncident extends Incident {
    private int threats;
    private boolean highRisk;

    public SecurityIncident(String id, String description, double distanceFromBase, int severity, int threats, boolean highRisk) {
        super(id, description, distanceFromBase, severity);
        if (threats < 0) throw new InvalidOperationException("Threat count cannot be negative.");
        this.threats = threats;
        this.highRisk = highRisk;
    }

    @Override public String getRequiredCapability() { return "SECURITY"; }
    @Override public double getPriorityWeight() { return 5.0 * getSeverity() + 4.0 * threats + (highRisk ? 12.0 : 0.0); }
    @Override public double getWorkload() { return threats + (highRisk ? 5.0 : 0.0); }

    public int getThreats() { return threats; }
    public boolean isHighRisk() { return highRisk; }
}
