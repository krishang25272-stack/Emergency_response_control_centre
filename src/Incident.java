public class Incident {
    private String id;
    private String description;
    private double distanceFromBase;
    private int severity;
    private String status;
    private String assignedUnitId;

    public Incident(String id, String description, double distanceFromBase, int severity) {
        if (id == null || id.trim().isEmpty()) throw new InvalidOperationException("Incident ID cannot be null or empty.");
        if (description == null || description.trim().isEmpty()) throw new InvalidOperationException("Incident description cannot be null or empty.");
        if (!Double.isFinite(distanceFromBase) || distanceFromBase < 0) throw new InvalidOperationException("Incident distance must be a finite non-negative value.");
        if (severity < 1 || severity > 5) throw new InvalidOperationException("Severity must be between 1 and 5.");
        this.id = id.trim();
        this.description = description.trim();
        this.distanceFromBase = distanceFromBase;
        this.severity = severity;
        this.status = "OPEN";
        this.assignedUnitId = null;
    }

    public String getRequiredCapability() { return "GENERAL"; }
    public double getPriorityWeight() { return severity * 5.0; }
    public double getWorkload() { return severity; }

    public void assignUnit(String unitId) {
        if (!"OPEN".equals(status)) throw new InvalidOperationException("Only OPEN incidents can be assigned.");
        if (unitId == null || unitId.trim().isEmpty()) throw new InvalidOperationException("Assigned unit ID cannot be empty.");
        assignedUnitId = unitId;
        status = "ASSIGNED";
    }

    public void resolve() {
        if (!"ASSIGNED".equals(status)) throw new InvalidOperationException("Only ASSIGNED incidents can be resolved.");
        status = "RESOLVED";
    }

    public void displayInfo() {
        System.out.printf("%s | %s | Type=%s | Capability=%s | Distance=%.2f | Severity=%d | Priority=%.2f | Workload=%.2f | Status=%s | AssignedUnit=%s%n",
                id, description, getClass().getSimpleName(), getRequiredCapability(), distanceFromBase, severity,
                getPriorityWeight(), getWorkload(), status, assignedUnitId == null ? "-" : assignedUnitId);
    }

    public String getId() { return id; }
    public String getDescription() { return description; }
    public double getDistanceFromBase() { return distanceFromBase; }
    public int getSeverity() { return severity; }
    public String getStatus() { return status; }
    public String getAssignedUnitId() { return assignedUnitId; }

    public void restoreState(String status, String assignedUnitId) {
        if (!"OPEN".equals(status) && !"ASSIGNED".equals(status) && !"RESOLVED".equals(status)) {
            throw new InvalidOperationException("Invalid saved incident status.");
        }
        String normalizedUnit = (assignedUnitId == null || assignedUnitId.trim().isEmpty()) ? null : assignedUnitId.trim();
        if ("OPEN".equals(status) && normalizedUnit != null) {
            throw new InvalidOperationException("OPEN incident cannot have an assigned unit.");
        }
        if (("ASSIGNED".equals(status) || "RESOLVED".equals(status)) && normalizedUnit == null) {
            throw new InvalidOperationException(status + " incident must have an assigned unit.");
        }
        this.status = status;
        this.assignedUnitId = normalizedUnit;
    }
}
