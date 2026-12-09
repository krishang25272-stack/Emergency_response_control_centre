public class GroundResponseUnit extends ResponseUnit {
    private double trafficFactor;

    public GroundResponseUnit(String id, String name, double maxSpeed, double trafficFactor) {
        super(id, name, maxSpeed);
        if (!Double.isFinite(trafficFactor) || trafficFactor < 1.0) throw new InvalidOperationException("Traffic factor must be at least 1.0.");
        this.trafficFactor = trafficFactor;
    }

    @Override
    public double estimateArrivalTime(double distance) {
        return super.estimateArrivalTime(distance) * trafficFactor;
    }

    @Override
    public void move(double distance) {
        if (distance < 0) throw new InvalidOperationException("Distance cannot be negative.");
        super.move(distance);
        System.out.printf("Ground unit %s moving by road with traffic factor %.2f.%n", getId(), trafficFactor);
    }

    public double getTrafficFactor() { return trafficFactor; }
}
