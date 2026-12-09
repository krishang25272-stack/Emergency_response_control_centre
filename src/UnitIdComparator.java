import java.util.Comparator;

/** Plain ID order. Used only so that listings and saved files come out in a stable order. */
public class UnitIdComparator implements Comparator<ResponseUnit> {
    @Override
    public int compare(ResponseUnit a, ResponseUnit b) {
        return a.getId().compareTo(b.getId());
    }
}
