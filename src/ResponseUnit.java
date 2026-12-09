public class ResponseUnit {
    private String id;
    private String name;
    private double maxSpeed;
    private double totalDistanceTravelled;
    private boolean available;
    private String assignedIncidentId;
    private int completedIncidents;

    public ResponseUnit(String id, String name, double maxSpeed) {
        if (id == null || id.trim().isEmpty()) throw new InvalidOperationException("Unit ID cannot be null or empty.");
        if (name == null || name.trim().isEmpty()) throw new InvalidOperationException("Unit name cannot be null or empty.");
        if (!Double.isFinite(maxSpeed) || maxSpeed <= 0) throw new InvalidOperationException("Maximum speed must be a finite value greater than 0.");
        this.id = id.trim();
        this.name = name.trim();
        this.maxSpeed = maxSpeed;
        this.totalDistanceTravelled = 0.0;
        this.available = true;
        this.assignedIncidentId = null;
        this.completedIncidents = 0;
    }

    public void move(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        totalDistanceTravelled += distance;
        System.out.printf("Unit %s travelling %.2f km.%n", id, distance);
    }

    public double estimateArrivalTime(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        return distance / maxSpeed;
    }

    public String getCapability() { return "GENERAL"; }
    public String getResourceSummary() { return "no consumable resources"; }

    public boolean canHandle(Incident incident) {
        if (incident == null) return false;
        return "GENERAL".equals(incident.getRequiredCapability()) || getCapability().equals(incident.getRequiredCapability());
    }

    public boolean hasResourcesFor(Incident incident) {
        return true;
    }

    // Dispatch needs a round trip. An already assigned unit only has to return.
    protected boolean hasResourcesFor(Incident incident, int travelLegs) {
        return hasResourcesFor(incident);
    }

    public void performWork(Incident incident) {
        if (incident == null) throw new InvalidOperationException("Incident is required.");
    }

    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        if (incident == null || policy == null) throw new InvalidOperationException("Incident and policy are required.");
        return (estimateArrivalTime(incident.getDistanceFromBase()) * 60.0) - incident.getPriorityWeight();
    }

    public void assignIncident(String incidentId) {
        if (!available || assignedIncidentId != null) {
            throw new InvalidOperationException("Unit " + id + " is already assigned.");
        }
        if (incidentId == null || incidentId.trim().isEmpty()) {
            throw new InvalidOperationException("Assigned incident ID cannot be empty.");
        }
        available = false;
        assignedIncidentId = incidentId;
    }

    public void releaseIncident() {
        assignedIncidentId = null;
        available = true;
    }

    public void incrementCompletedIncidents() {
        if (completedIncidents == Integer.MAX_VALUE) {
            throw new InvalidOperationException("Completed-incident count cannot exceed integer range.");
        }
        completedIncidents++;
    }

    public void displayInfo() {
        System.out.printf("%s | %s | Type=%s | Capability=%s | Speed=%.2f | Distance=%.2f | Available=%s | Assigned=%s | Completed=%d%n",
                id, name, getClass().getSimpleName(), getCapability(), maxSpeed, totalDistanceTravelled,
                available, assignedIncidentId == null ? "-" : assignedIncidentId, completedIncidents);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getMaxSpeed() { return maxSpeed; }
    public double getTotalDistanceTravelled() { return totalDistanceTravelled; }
    public boolean isAvailable() { return available; }
    public String getAssignedIncidentId() { return assignedIncidentId; }
    public int getCompletedIncidents() { return completedIncidents; }

    public void restoreCommonState(double distance, boolean available, String assignedIncidentId, int completedIncidents) {
        if (!Double.isFinite(distance) || distance < 0 || completedIncidents < 0) throw new InvalidOperationException("Invalid saved unit state.");
        String normalizedAssignment = (assignedIncidentId == null || assignedIncidentId.isEmpty()) ? null : assignedIncidentId;
        if (available && normalizedAssignment != null) throw new InvalidOperationException("Available unit cannot have an assigned incident.");
        if (!available && normalizedAssignment == null) throw new InvalidOperationException("Unavailable unit must have an assigned incident.");
        this.totalDistanceTravelled = distance;
        this.available = available;
        this.assignedIncidentId = normalizedAssignment;
        this.completedIncidents = completedIncidents;
    }
}
