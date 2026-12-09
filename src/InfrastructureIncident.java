public class InfrastructureIncident extends Incident {
    private int affectedUsers;
    private boolean criticalService;

    public InfrastructureIncident(String id, String description, double distanceFromBase, int severity, int affectedUsers, boolean criticalService) {
        super(id, description, distanceFromBase, severity);
        if (affectedUsers < 0) throw new InvalidOperationException("Affected users cannot be negative.");
        this.affectedUsers = affectedUsers;
        this.criticalService = criticalService;
    }
    @Override public String getRequiredCapability() { return "REPAIR"; }
    @Override public double getPriorityWeight() {
        return 5.0 * getSeverity() + (criticalService ? 10.0 : 0.0) + Math.min(affectedUsers / 100.0, 10.0);
    }
    @Override public double getWorkload() { return Math.ceil(getSeverity() + affectedUsers / 500.0); }
    public int getAffectedUsers() { return affectedUsers; }
    public boolean isCriticalService() { return criticalService; }
}
