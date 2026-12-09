public class DispatchPolicy {
    private double lowFuelThreshold;
    private double lowFuelPenalty;
    private double lowBatteryThreshold;
    private double lowBatteryPenalty;
    private double lowWaterThreshold;
    private double lowWaterPenalty;
    private double lowSupplyThreshold;
    private double lowSupplyPenalty;

    public DispatchPolicy() {
        this(0.25, 12, 0.30, 15, 0.40, 20, 0.25, 10);
    }

    public DispatchPolicy(double lowFuelThreshold, double lowFuelPenalty,
                          double lowBatteryThreshold, double lowBatteryPenalty,
                          double lowWaterThreshold, double lowWaterPenalty,
                          double lowSupplyThreshold, double lowSupplyPenalty) {
        setThreshold(lowFuelThreshold, "lowFuelThreshold");
        setThreshold(lowBatteryThreshold, "lowBatteryThreshold");
        setThreshold(lowWaterThreshold, "lowWaterThreshold");
        setThreshold(lowSupplyThreshold, "lowSupplyThreshold");
        if (!Double.isFinite(lowFuelPenalty) || !Double.isFinite(lowBatteryPenalty) || !Double.isFinite(lowWaterPenalty) || !Double.isFinite(lowSupplyPenalty) || lowFuelPenalty < 0 || lowBatteryPenalty < 0 || lowWaterPenalty < 0 || lowSupplyPenalty < 0) {
            throw new InvalidOperationException("Dispatch penalties cannot be negative.");
        }
        this.lowFuelThreshold = lowFuelThreshold;
        this.lowFuelPenalty = lowFuelPenalty;
        this.lowBatteryThreshold = lowBatteryThreshold;
        this.lowBatteryPenalty = lowBatteryPenalty;
        this.lowWaterThreshold = lowWaterThreshold;
        this.lowWaterPenalty = lowWaterPenalty;
        this.lowSupplyThreshold = lowSupplyThreshold;
        this.lowSupplyPenalty = lowSupplyPenalty;
    }

    private static void setThreshold(double value, String name) {
        if (!Double.isFinite(value) || value < 0 || value > 1) {
            throw new InvalidOperationException(name + " must be between 0 and 1.");
        }
    }

    public double getLowFuelThreshold() { return lowFuelThreshold; }
    public double getLowFuelPenalty() { return lowFuelPenalty; }
    public double getLowBatteryThreshold() { return lowBatteryThreshold; }
    public double getLowBatteryPenalty() { return lowBatteryPenalty; }
    public double getLowWaterThreshold() { return lowWaterThreshold; }
    public double getLowWaterPenalty() { return lowWaterPenalty; }
    public double getLowSupplyThreshold() { return lowSupplyThreshold; }
    public double getLowSupplyPenalty() { return lowSupplyPenalty; }

    public void setLowFuelThreshold(double value) { setThreshold(value, "lowFuelThreshold"); this.lowFuelThreshold = value; }
    public void setLowFuelPenalty(double value) { if (!Double.isFinite(value) || value < 0) throw new InvalidOperationException("Penalty must be a finite non-negative value."); this.lowFuelPenalty = value; }
    public void setLowBatteryThreshold(double value) { setThreshold(value, "lowBatteryThreshold"); this.lowBatteryThreshold = value; }
    public void setLowBatteryPenalty(double value) { if (!Double.isFinite(value) || value < 0) throw new InvalidOperationException("Penalty must be a finite non-negative value."); this.lowBatteryPenalty = value; }
    public void setLowWaterThreshold(double value) { setThreshold(value, "lowWaterThreshold"); this.lowWaterThreshold = value; }
    public void setLowWaterPenalty(double value) { if (!Double.isFinite(value) || value < 0) throw new InvalidOperationException("Penalty must be a finite non-negative value."); this.lowWaterPenalty = value; }
    public void setLowSupplyThreshold(double value) { setThreshold(value, "lowSupplyThreshold"); this.lowSupplyThreshold = value; }
    public void setLowSupplyPenalty(double value) { if (!Double.isFinite(value) || value < 0) throw new InvalidOperationException("Penalty must be a finite non-negative value."); this.lowSupplyPenalty = value; }

    public boolean isLowFuel(FuelPowered unit) {
        return unit.getFuelLevel() < unit.getFuelCapacity() * lowFuelThreshold;
    }

    public boolean isLowBattery(BatteryPowered unit) {
        return unit.getBatteryLevel() < unit.getBatteryCapacity() * lowBatteryThreshold;
    }

    public boolean isLowWater(WaterCarrier unit) {
        return unit.getWaterLevel() < unit.getWaterCapacity() * lowWaterThreshold;
    }

    public boolean isLowSupply(SupplyCarrier unit) {
        return unit.getSupplyLevel() < unit.getSupplyCapacity() * lowSupplyThreshold;
    }
}
