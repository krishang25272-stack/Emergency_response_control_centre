import java.util.Comparator;

public class UnitDistanceComparator implements Comparator<ResponseUnit> {
    @Override
    public int compare(ResponseUnit a, ResponseUnit b) {
        int byDistance = Double.compare(b.getTotalDistanceTravelled(), a.getTotalDistanceTravelled());
        if (byDistance != 0) return byDistance;
        return a.getId().compareTo(b.getId());
    }
}
