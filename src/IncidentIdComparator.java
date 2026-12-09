import java.util.Comparator;

public class IncidentIdComparator implements Comparator<Incident> {
    @Override
    public int compare(Incident a, Incident b) {
        return a.getId().compareTo(b.getId());
    }
}
