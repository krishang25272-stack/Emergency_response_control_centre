public class SecurityResponseUnit extends GroundResponseUnit implements FuelPowered {
    private static final double FUEL_CAPACITY = 120.0;
    private static final double FUEL_EFFICIENCY = 8.0;
    private static final int EQUIPMENT_CAPACITY = 20;
    private double fuelLevel;
    private int equipmentUnits;

    public SecurityResponseUnit(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelLevel = FUEL_CAPACITY;
        this.equipmentUnits = EQUIPMENT_CAPACITY;
    }

    @Override public String getCapability() { return "SECURITY"; }
    @Override public String getResourceSummary() {
        return String.format("fuel %.1f/%.1f L, equipment %d/%d", fuelLevel, getFuelCapacity(), equipmentUnits, getEquipmentCapacity());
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
        int requiredEquipment = (int)Math.ceil(incident.getWorkload());
        return equipmentUnits >= requiredEquipment && hasFuelFor(travelLegs * incident.getDistanceFromBase());
    }

    @Override public void performWork(Incident incident) {
        if (!canHandle(incident)) throw new InvalidOperationException("Security unit cannot handle this incident.");
        int needed = (int)Math.ceil(incident.getWorkload());
        if (needed > 0) useEquipment(needed);
    }

    @Override public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        if (policy.isLowFuel(this)) score += policy.getLowFuelPenalty();
        return score;
    }

    @Override public void refuel(double amount) { if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Refuel amount must be a finite positive value."); fuelLevel = Math.min(FUEL_CAPACITY, fuelLevel + amount); }
    @Override public double getFuelLevel() { return fuelLevel; }
    @Override public double getFuelCapacity() { return FUEL_CAPACITY; }
    @Override public double consumeFuel(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        double required = distance / FUEL_EFFICIENCY;
        if (required > fuelLevel + 1e-9) throw new InsufficientResourceException("Security unit " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }
    @Override public boolean hasFuelFor(double distance) { return distance >= 0 && fuelLevel + 1e-9 >= distance / FUEL_EFFICIENCY; }

    public void useEquipment(int amount) {
        if (amount <= 0) throw new InvalidOperationException("Equipment usage must be positive.");
        if (amount > equipmentUnits) throw new InsufficientResourceException("Security unit " + getId() + " has insufficient equipment.");
        equipmentUnits -= amount;
    }
    public void restockEquipment(int amount) {
        if (amount <= 0) throw new InvalidOperationException("Equipment restock must be positive.");
        equipmentUnits = Math.min(EQUIPMENT_CAPACITY, equipmentUnits + amount);
    }
    public int getEquipmentUnits() { return equipmentUnits; }
    public int getEquipmentCapacity() { return EQUIPMENT_CAPACITY; }

    public void restoreResources(double fuel, int equipment) {
        if (!Double.isFinite(fuel) || fuel < 0 || fuel > FUEL_CAPACITY || equipment < 0 || equipment > EQUIPMENT_CAPACITY) throw new InvalidOperationException("Invalid security unit state.");
        fuelLevel = fuel;
        equipmentUnits = equipment;
    }
}
