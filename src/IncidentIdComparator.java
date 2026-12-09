import java.util.Comparator;

/** Plain ID order for incidents (stable listings and saved files). */
public class IncidentIdComparator implements Comparator<Incident> {
    @Override
    public int compare(Incident a, Incident b) {
        return a.getId().compareTo(b.getId());
    }
}
