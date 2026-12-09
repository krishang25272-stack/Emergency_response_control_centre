import java.util.Comparator;

public class UnitIdComparator implements Comparator<ResponseUnit> {
    @Override
    public int compare(ResponseUnit a, ResponseUnit b) {
        return a.getId().compareTo(b.getId());
    }
}
