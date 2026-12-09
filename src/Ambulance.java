public class Ambulance extends GroundResponseUnit implements FuelPowered, PatientCarrier {
    private static final double FUEL_CAPACITY = 80.0;
    private static final double FUEL_EFFICIENCY = 12.0;
    private static final int PATIENT_CAPACITY = 4;
    private double fuelLevel;
    private int currentPatients;

    public Ambulance(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelLevel = FUEL_CAPACITY;
        this.currentPatients = 0;
    }

    @Override public String getCapability() { return "MEDICAL"; }
    @Override public String getResourceSummary() {
        return String.format("fuel %.1f/%.1f L, patients %d/%d", fuelLevel, getFuelCapacity(), currentPatients, getPatientCapacity());
    }

    @Override
    public void move(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        consumeFuel(distance);
        super.move(distance);
    }

    @Override
    public boolean hasResourcesFor(Incident incident) {
        return hasResourcesFor(incident, 2);
    }

    @Override
    protected boolean hasResourcesFor(Incident incident, int travelLegs) {
        if (!canHandle(incident)) return false;
        double patientNeed = incident.getWorkload();
        return patientNeed <= (PATIENT_CAPACITY - currentPatients) && hasFuelFor(travelLegs * incident.getDistanceFromBase());
    }

    @Override
    public void performWork(Incident incident) {
        if (!canHandle(incident)) throw new InvalidOperationException("Ambulance cannot handle this incident.");
        int patients = (int)Math.round(incident.getWorkload());
        if (patients > 0) {
            boardPatients(patients);
            releasePatients(patients);
        }
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        score += 3.0 * currentPatients;
        if (policy.isLowFuel(this)) score += policy.getLowFuelPenalty();
        return score;
    }

    @Override public void refuel(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Refuel amount must be a finite positive value.");
        fuelLevel = Math.min(FUEL_CAPACITY, fuelLevel + amount);
    }

    @Override public double getFuelLevel() { return fuelLevel; }
    @Override public double getFuelCapacity() { return FUEL_CAPACITY; }

    @Override public double consumeFuel(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        double required = distance / FUEL_EFFICIENCY;
        if (required > fuelLevel + 1e-9) throw new InsufficientResourceException("Ambulance " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }

    @Override public boolean hasFuelFor(double distance) {
        if (distance < 0) return false;
        return fuelLevel + 1e-9 >= distance / FUEL_EFFICIENCY;
    }

    @Override public void boardPatients(int number) {
        if (number <= 0) throw new InvalidOperationException("Number of patients must be positive.");
        if (currentPatients + number > PATIENT_CAPACITY) throw new InsufficientResourceException("Ambulance patient capacity exceeded.");
        currentPatients += number;
    }

    @Override public void releasePatients(int number) {
        if (number <= 0) throw new InvalidOperationException("Number of patients must be positive.");
        if (number > currentPatients) throw new InvalidOperationException("Cannot release more patients than currently carried.");
        currentPatients -= number;
    }

    @Override public int getPatientCapacity() { return PATIENT_CAPACITY; }
    @Override public int getCurrentPatients() { return currentPatients; }

    public void restoreResources(double fuel, int patients) {
        if (!Double.isFinite(fuel) || fuel < 0 || fuel > FUEL_CAPACITY || patients < 0 || patients > PATIENT_CAPACITY) throw new InvalidOperationException("Invalid ambulance state.");
        fuelLevel = fuel;
        currentPatients = patients;
    }
}
