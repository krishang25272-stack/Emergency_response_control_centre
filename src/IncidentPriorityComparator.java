import java.util.Comparator;

/**
 * Orders incidents from the most urgent to the least urgent.
 *   1. higher priority weight first
 *   2. if equal, the incident closer to the base first
 *   3. if still equal, smaller ID first
 */
public class IncidentPriorityComparator implements Comparator<Incident> {
    @Override
    public int compare(Incident a, Incident b) {
        int byPriority = Double.compare(b.getPriorityWeight(), a.getPriorityWeight()); // descending
        if (byPriority != 0) return byPriority;
        int byDistance = Double.compare(a.getDistanceFromBase(), b.getDistanceFromBase()); // ascending
        if (byDistance != 0) return byDistance;
        return a.getId().compareTo(b.getId());
    }
}
