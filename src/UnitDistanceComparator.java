import java.util.Comparator;

/**
 * Orders response units by total distance travelled, largest first.
 * If two units have travelled exactly the same distance, the one with the
 * lexicographically smaller ID comes first.
 */
public class UnitDistanceComparator implements Comparator<ResponseUnit> {
    @Override
    public int compare(ResponseUnit a, ResponseUnit b) {
        // b first, so the bigger distance sorts earlier (descending)
        int byDistance = Double.compare(b.getTotalDistanceTravelled(), a.getTotalDistanceTravelled());
        if (byDistance != 0) return byDistance;
        return a.getId().compareTo(b.getId());
    }
}
