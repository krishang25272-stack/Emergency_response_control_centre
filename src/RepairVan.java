public class RepairVan extends GroundResponseUnit implements FuelPowered, SupplyCarrier {
    private static final double FUEL_CAPACITY = 100.0;
    private static final double FUEL_EFFICIENCY = 10.0;
    private static final int SUPPLY_CAPACITY = 30;
    private double fuelLevel;
    private int supplyLevel;

    public RepairVan(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed, trafficFactor);
        this.fuelLevel = FUEL_CAPACITY;
        this.supplyLevel = SUPPLY_CAPACITY;
    }

    @Override public String getCapability() { return "REPAIR"; }
    @Override public String getResourceSummary() {
        return String.format("fuel %.1f/%.1f L, supplies %d/%d", fuelLevel, getFuelCapacity(), supplyLevel, getSupplyCapacity());
    }
    @Override public void move(double distance) { consumeFuel(distance); super.move(distance); }

    @Override
    public boolean hasResourcesFor(Incident incident) {
        return hasResourcesFor(incident, 2);
    }

    @Override
    protected boolean hasResourcesFor(Incident incident, int travelLegs) {
        if (!canHandle(incident)) return false;
        int required = (int)Math.ceil(incident.getWorkload());
        return supplyLevel >= required && hasFuelFor(travelLegs * incident.getDistanceFromBase());
    }

    @Override
    public void performWork(Incident incident) {
        if (!canHandle(incident)) throw new InvalidOperationException("Repair van cannot handle this incident.");
        useSupplies((int)Math.ceil(incident.getWorkload()));
    }

    @Override
    public double calculateDispatchScore(Incident incident, DispatchPolicy policy) {
        double score = super.calculateDispatchScore(incident, policy);
        if (policy.isLowFuel(this)) score += policy.getLowFuelPenalty();
        if (policy.isLowSupply(this)) score += policy.getLowSupplyPenalty();
        return score;
    }

    @Override public void refuel(double amount) { if (!Double.isFinite(amount) || amount <= 0) throw new InvalidOperationException("Refuel amount must be a finite positive value."); fuelLevel = Math.min(FUEL_CAPACITY, fuelLevel + amount); }
    @Override public double getFuelLevel() { return fuelLevel; }
    @Override public double getFuelCapacity() { return FUEL_CAPACITY; }
    @Override public double consumeFuel(double distance) {
        if (!Double.isFinite(distance) || distance < 0) throw new InvalidOperationException("Distance must be a finite non-negative value.");
        double required = distance / FUEL_EFFICIENCY;
        if (required > fuelLevel + 1e-9) throw new InsufficientResourceException("Repair van " + getId() + " has insufficient fuel.");
        fuelLevel = Math.max(0.0, fuelLevel - required);
        return required;
    }
    @Override public boolean hasFuelFor(double distance) { return distance >= 0 && fuelLevel + 1e-9 >= distance / FUEL_EFFICIENCY; }

    @Override public void loadSupplies(int number) {
        if (number <= 0) throw new InvalidOperationException("Supply amount must be positive.");
        supplyLevel = Math.min(SUPPLY_CAPACITY, supplyLevel + number);
    }
    @Override public void useSupplies(int number) {
        if (number <= 0) throw new InvalidOperationException("Supply usage must be positive.");
        if (number > supplyLevel) throw new InsufficientResourceException("Repair van " + getId() + " has insufficient supplies.");
        supplyLevel -= number;
    }
    @Override public int getSupplyLevel() { return supplyLevel; }
    @Override public int getSupplyCapacity() { return SUPPLY_CAPACITY; }

    public void restoreResources(double fuel, int supplies) {
        if (!Double.isFinite(fuel) || fuel < 0 || fuel > FUEL_CAPACITY || supplies < 0 || supplies > SUPPLY_CAPACITY) throw new InvalidOperationException("Invalid repair van state.");
        fuelLevel = fuel;
        supplyLevel = supplies;
    }
}
