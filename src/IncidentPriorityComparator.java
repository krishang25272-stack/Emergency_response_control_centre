import java.util.Comparator;

public class IncidentPriorityComparator implements Comparator<Incident> {
    @Override
    public int compare(Incident a, Incident b) {
        int byPriority = Double.compare(b.getPriorityWeight(), a.getPriorityWeight());
        if (byPriority != 0) return byPriority;
        int byDistance = Double.compare(a.getDistanceFromBase(), b.getDistanceFromBase());
        if (byDistance != 0) return byDistance;
        return a.getId().compareTo(b.getId());
    }
}
