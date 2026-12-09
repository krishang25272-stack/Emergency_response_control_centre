public class SearchIncident extends Incident {
    private int missingPersons;
    private double searchArea;

    public SearchIncident(String id, String description, double distanceFromBase, int severity, int missingPersons, double searchArea) {
        super(id, description, distanceFromBase, severity);
        if (missingPersons < 0 || !Double.isFinite(searchArea) || searchArea < 0) throw new InvalidOperationException("Search incident values cannot be negative.");
        this.missingPersons = missingPersons;
        this.searchArea = searchArea;
    }
    @Override public String getRequiredCapability() { return "SEARCH"; }
    @Override public double getPriorityWeight() { return 4.0 * getSeverity() + 2.0 * missingPersons; }
    @Override public double getWorkload() { return 1.5 * searchArea; }
    public int getMissingPersons() { return missingPersons; }
    public double getSearchArea() { return searchArea; }
}
