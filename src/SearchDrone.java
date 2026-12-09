public class SearchDrone extends ResponseUnit implements BatteryPowered {
    private static final double BATTERY_CAPACITY = 100.0;
    private static final double TRAVEL_CONSUMPTION_PER_KM = 0.6;
    private double batteryLevel;

    public SearchDrone(String id, String name, double maxSpeed) {
        super(id, name, maxSpeed);
        this.batteryLevel = BATTERY_CAPACITY;
    }

    @Override public String getCapability() { return "SEARCH"; }
    @Override public String getResourceSummary() {
        return String.format("battery %.1f/%.1f", batteryLevel, getBatteryCapacity());
    }

    @Override public double estimateArrivalTime(double distance) { return super.estimateArrivalTime(distance) * 0.85; }

    @Override public void move(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        consumeBattery(distance * TRAVEL_CONSUMPTION_PER_KM);
        super.move(distance);
    }

    @Override
    public void performWork(Incident incident) {
        if (incident == null || !canHandle(incident)) {
            throw new InvalidOperationException("Search drone cannot handle this incident.");
        }
        consumeBattery(incident.getWorkload());
    }

    @Override
    public boolean hasResourcesFor(Incident incident) {
        return hasResourcesFor(incident, 2);
    }

    @Override
    protected boolean hasResourcesFor(Incident incident, int travelLegs) {
        if (!canHandle(incident)) return false;
        double travelBattery = travelLegs * incident.getDistanceFromBase() * TRAVEL_CONSUMPTION_PER_KM;
        return hasBatteryFor(travelBattery + incident.getWorkload());
    }

    @Override public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        if (policy.isLowBattery(this)) score += policy.getLowBatteryPenalty();
        return score;
    }

    @Override public void recharge(double amount) { if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Recharge amount must be a finite positive value."); batteryLevel = Math.min(BATTERY_CAPACITY, batteryLevel + amount); }
    @Override public double getBatteryLevel() { return batteryLevel; }
    @Override public double getBatteryCapacity() { return BATTERY_CAPACITY; }
    @Override public double consumeBattery(double amount) {
        if (!Double.isFinite(amount) || amount < 0) throw new InvalidOperationException("Battery consumption must be a finite non-negative value.");
        if (amount > batteryLevel + 1e-9) throw new InsufficientResourceException("Search drone " + getId() + " has insufficient battery.");
        batteryLevel = Math.max(0.0, batteryLevel - amount);
        return amount;
    }
    @Override public boolean hasBatteryFor(double amount) { return amount >= 0 && batteryLevel + 1e-9 >= amount; }

    public void restoreResources(double battery) {
        if (!Double.isFinite(battery) || battery < 0 || battery > BATTERY_CAPACITY) throw new InvalidOperationException("Invalid search drone state.");
        batteryLevel = battery;
    }
}
