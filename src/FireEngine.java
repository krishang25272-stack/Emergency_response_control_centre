public class FireEngine extends GroundResponseUnit implements FuelPowered, WaterCarrier {
    private static final double FUEL_CAPACITY = 150.0;
    private static final double FUEL_EFFICIENCY = 5.0;
    private static final double WATER_CAPACITY = 3000.0;
    private double fuelLevel;
    private double waterLevel;

    public FireEngine(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelLevel = FUEL_CAPACITY;
        this.waterLevel = WATER_CAPACITY;
    }

    @Override public String getCapability() { return "FIRE"; }
    @Override public String getResourceSummary() {
        return String.format("fuel %.1f/%.1f L, water %.0f/%.0f L", fuelLevel, getFuelCapacity(), waterLevel, getWaterCapacity());
    }

    @Override public void move(double distance) {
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
        return waterLevel + 1e-9 >= incident.getWorkload() && hasFuelFor(travelLegs * incident.getDistanceFromBase());
    }

    @Override
    public void performWork(Incident incident) {
        if (!canHandle(incident)) throw new InvalidOperationException("Fire engine cannot handle this incident.");
        useWater(incident.getWorkload());
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        if (policy.isLowFuel(this)) score += policy.getLowFuelPenalty();
        if (policy.isLowWater(this)) score += policy.getLowWaterPenalty();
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
        if (required > fuelLevel + 1e-9) throw new InsufficientResourceException("Fire engine " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }
    @Override public boolean hasFuelFor(double distance) { return distance >= 0 && fuelLevel + 1e-9 >= distance / FUEL_EFFICIENCY; }

    @Override public void refillWater(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Water refill amount must be a finite positive value.");
        waterLevel = Math.min(WATER_CAPACITY, waterLevel + amount);
    }
    @Override public void useWater(double amount) {
        if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Water usage amount must be a finite positive value.");
        if (amount > waterLevel + 1e-9) throw new InsufficientResourceException("Fire engine " + getId() + " has insufficient water.");
        waterLevel = Math.max(0.0, waterLevel - amount);
    }
    @Override public double getWaterLevel() { return waterLevel; }
    @Override public double getWaterCapacity() { return WATER_CAPACITY; }

    public void restoreResources(double fuel, double water) {
        if (!Double.isFinite(fuel) || !Double.isFinite(water) || fuel < 0 || fuel > FUEL_CAPACITY || water < 0 || water > WATER_CAPACITY) throw new InvalidOperationException("Invalid fire engine state.");
        fuelLevel = fuel;
        waterLevel = water;
    }
}
