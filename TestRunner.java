import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

/**
 * Assignment 2 test scenarios. Tests 1-10 are the ten cases required by the
 * assignment; tests 11-16 are extra checks (removal rules, resolution, load
 * errors, report values, and a few Assignment 1 behaviours).
 *
 * Run:  java -cp out TestRunner
 */
public class TestRunner {
    private static int passed = 0;
    private static int total = 0;

    public static void main(String[] args) {
        test01HashMapLookup();
        test02DuplicateId();
        test03DynamicStorage();
        test04ArrayListQuery();
        test05HashSet();
        test06UnitSorting();
        test07IncidentSorting();
        test08Dispatch();
        test09SaveAndLoad();
        test10SecurityExtension();
        test11RemovalRules();
        test12ResolveAndRedispatch();
        test13LoadErrors();
        test14PreviewDoesNotDispatch();
        test15ReportValues();
        test16AssignmentOneBehaviours();
        System.out.println("\nRESULT: " + passed + "/" + total + " checks passed.");
        if (passed != total) System.exit(1);
    }

    private static void header(String title) { System.out.println("\n=== " + title + " ==="); }

    private static void check(boolean condition, String name) {
        total++;
        if (condition) { passed++; System.out.println("PASS: " + name); }
        else System.out.println("FAIL: " + name);
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 1e-9; }

    private static ArrayList<String> ids(ArrayList<? extends Object> list) {
        ArrayList<String> out = new ArrayList<>();
        for (Object o : list) {
            if (o instanceof ResponseUnit) out.add(((ResponseUnit) o).getId());
            else out.add(((Incident) o).getId());
        }
        return out;
    }

    private static void setDistance(ResponseUnit u, double distance) {
        u.restoreCommonState(distance, true, null, 0);
    }

    private static void deleteState(String prefix) {
        new File(prefix + "_units.csv").delete();
        new File(prefix + "_incidents.csv").delete();
        new File(prefix + "_policy.csv").delete();
    }

    // ------------------------------------------------------------------
    // Test 1 - HashMap lookup
    // ------------------------------------------------------------------
    private static void test01HashMapLookup() {
        header("Test 1 - HashMap lookup by ID");
        DispatchManager m = new DispatchManager();
        Ambulance amb = new Ambulance("U101", "Central Ambulance", 80, 1.1);
        FireEngine fe = new FireEngine("U102", "City Fire", 60, 1.2);
        SearchDrone sd = new SearchDrone("U103", "Falcon Drone", 50);
        RepairVan rv = new RepairVan("U104", "Utility Van", 70, 1.1);
        SecurityResponseUnit sec = new SecurityResponseUnit("U105", "Patrol", 75, 1.1);
        m.addUnit(amb); m.addUnit(fe); m.addUnit(sd); m.addUnit(rv); m.addUnit(sec);
        MedicalIncident mi = new MedicalIncident("I201", "Accident", 10, 3, 2, 1);
        FireIncident fi = new FireIncident("I202", "Warehouse fire", 8, 4, 100, false);
        m.addIncident(mi); m.addIncident(fi);

        check(m.findUnit("U103") == sd, "findUnit(\"U103\") returns the SearchDrone object that was stored");
        check(m.findUnit("U103") instanceof SearchDrone && m.findUnit("U101") instanceof Ambulance, "the stored objects keep their concrete types");
        check(m.findUnit("U999") == null && m.findUnit(null) == null, "missing / null ID gives null");
        check(m.findIncident("I201") == mi && m.findIncident("I202") == fi, "findIncident returns the stored incident objects");
        check(m.findIncident("I999") == null, "missing incident ID gives null");
        check(m.getUnitCount() == 5 && m.getIncidentCount() == 2, "counts come from the maps (5 units, 2 incidents)");
    }

    // ------------------------------------------------------------------
    // Test 2 - duplicate ID
    // ------------------------------------------------------------------
    private static void test02DuplicateId() {
        header("Test 2 - Duplicate ID rejected");
        DispatchManager m = new DispatchManager();
        Ambulance first = new Ambulance("U01", "First", 80, 1.0);
        m.addUnit(first);
        boolean unitRejected = false;
        try { m.addUnit(new FireEngine("U01", "Clash", 60, 1.0)); } catch (DuplicateIdException e) { unitRejected = true; }
        MedicalIncident firstIncident = new MedicalIncident("I01", "First", 5, 2, 1, 0);
        m.addIncident(firstIncident);
        boolean incidentRejected = false;
        try { m.addIncident(new FireIncident("I01", "Clash", 5, 2, 10, false)); } catch (DuplicateIdException e) { incidentRejected = true; }
        boolean nullUnit = false, nullIncident = false;
        try { m.addUnit(null); } catch (InvalidOperationException e) { nullUnit = true; }
        try { m.addIncident(null); } catch (InvalidOperationException e) { nullIncident = true; }

        check(unitRejected, "second unit with ID U01 rejected with DuplicateIdException");
        check(incidentRejected, "second incident with ID I01 rejected with DuplicateIdException");
        check(m.findUnit("U01") == first && m.findIncident("I01") == firstIncident, "the original objects were not overwritten");
        check(m.getUnitCount() == 1 && m.getIncidentCount() == 1, "counts unchanged after the duplicates");
        check(nullUnit && nullIncident, "null unit / null incident rejected");
    }

    // ------------------------------------------------------------------
    // Test 3 - dynamic storage
    // ------------------------------------------------------------------
    private static void test03DynamicStorage() {
        header("Test 3 - Dynamic storage (far more than the 50 / 100 array limits)");
        DispatchManager m = new DispatchManager();
        for (int i = 0; i < 600; i++) {
            String id = String.format("U%04d", i);
            ResponseUnit u;
            switch (i % 5) {
                case 0: u = new Ambulance(id, "Amb " + i, 80, 1.1); break;
                case 1: u = new FireEngine(id, "Fire " + i, 60, 1.2); break;
                case 2: u = new RepairVan(id, "Van " + i, 70, 1.1); break;
                case 3: u = new SearchDrone(id, "Drone " + i, 50); break;
                default: u = new SecurityResponseUnit(id, "Sec " + i, 75, 1.1); break;
            }
            m.addUnit(u);
        }
        for (int i = 0; i < 1200; i++) {
            String id = String.format("I%04d", i);
            int sev = 1 + (i % 5);
            Incident in;
            switch (i % 5) {
                case 0: in = new MedicalIncident(id, "med", 5, sev, 1, 0); break;
                case 1: in = new FireIncident(id, "fire", 5, sev, 10, false); break;
                case 2: in = new InfrastructureIncident(id, "infra", 5, sev, 100, false); break;
                case 3: in = new SearchIncident(id, "search", 5, sev, 1, 10); break;
                default: in = new SecurityIncident(id, "sec", 5, sev, 1, false); break;
            }
            m.addIncident(in);
        }
        check(m.getUnitCount() == 600, "600 units stored (no array capacity error)");
        check(m.getIncidentCount() == 1200, "1200 incidents stored");
        check(m.findUnit("U0599") != null && m.findUnit("U0000") != null, "first and last unit found by ID");
        check(m.findIncident("I1199") != null, "last incident found by ID");
        check(m.getAvailableUnits().size() == 600 && m.getIncidentsByStatus("OPEN").size() == 1200, "queries see every stored object");
        check(m.getDistinctCapabilities().size() == 5, "600 units collapse to 5 distinct capabilities");
    }

    // ------------------------------------------------------------------
    // Test 4 - ArrayList query
    // ------------------------------------------------------------------
    private static void test04ArrayListQuery() {
        header("Test 4 - ArrayList queries");
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("A1", "Amb1", 100, 1.0));
        m.addUnit(new Ambulance("A2", "Amb2", 90, 1.0));
        m.addUnit(new Ambulance("A3", "Amb3", 80, 1.0));
        m.addUnit(new FireEngine("F1", "Fire1", 60, 1.0));
        m.addUnit(new SearchDrone("D1", "Drone1", 50));
        m.addUnit(new RepairVan("R1", "Van1", 70, 1.0));
        m.addIncident(new MedicalIncident("M1", "one", 5, 2, 1, 0));
        m.addIncident(new MedicalIncident("M2", "two", 5, 2, 1, 0));
        m.addIncident(new MedicalIncident("M3", "three", 5, 2, 1, 0));

        check(m.getAvailableUnits().size() == 6, "all 6 units available at the start");
        ResponseUnit u1 = m.dispatchBestUnit("M1");
        ResponseUnit u2 = m.dispatchBestUnit("M2");
        ArrayList<ResponseUnit> available = m.getAvailableUnits();
        check(available.size() == 4, "after 2 dispatches getAvailableUnits() has 4 units");
        check(!available.contains(u1) && !available.contains(u2), "the two busy ambulances are not in the list");
        boolean allAvailable = true, sameReferences = true;
        for (ResponseUnit u : available) {
            if (!u.isAvailable()) allAvailable = false;
            if (m.findUnit(u.getId()) != u) sameReferences = false;
        }
        check(allAvailable, "every returned unit is really available");
        check(sameReferences, "the list holds references to the objects already stored in the manager");
        available.clear();
        check(m.getAvailableUnits().size() == 4 && m.getUnitCount() == 6, "clearing the returned list does not change the manager");

        check(m.getIncidentsByStatus("OPEN").size() == 1 && m.getIncidentsByStatus("ASSIGNED").size() == 2
                && m.getIncidentsByStatus("RESOLVED").isEmpty(), "getIncidentsByStatus: 1 OPEN, 2 ASSIGNED, 0 RESOLVED");
        m.resolveIncident("M1");
        check(m.getIncidentsByStatus("RESOLVED").size() == 1 && m.getIncidentsByStatus("ASSIGNED").size() == 1,
                "the query reflects a status change straight away (built on request, no stored lists)");
        check(m.getIncidentsByStatus("OPEN").get(0) == m.findIncident("M3"), "returned incident is the stored M3 object");
    }

    // ------------------------------------------------------------------
    // Test 5 - HashSet
    // ------------------------------------------------------------------
    private static void test05HashSet() {
        header("Test 5 - HashSet of distinct capabilities");
        DispatchManager m = new DispatchManager();
        for (int i = 1; i <= 5; i++) m.addUnit(new Ambulance("A" + i, "Amb", 80, 1.0));
        for (int i = 1; i <= 3; i++) m.addUnit(new FireEngine("F" + i, "Fire", 60, 1.0));
        for (int i = 1; i <= 2; i++) m.addUnit(new SearchDrone("D" + i, "Drone", 50));
        for (int i = 1; i <= 4; i++) m.addUnit(new RepairVan("R" + i, "Van", 70, 1.0));
        HashSet<String> caps = m.getDistinctCapabilities();
        HashSet<String> expected = new HashSet<>();
        expected.add("MEDICAL"); expected.add("FIRE"); expected.add("SEARCH"); expected.add("REPAIR");
        check(m.getUnitCount() == 14, "14 units registered");
        check(caps.size() == 4 && caps.equals(expected), "14 units give exactly MEDICAL, FIRE, SEARCH, REPAIR (each once)");

        m.addUnit(new SecurityResponseUnit("S1", "Patrol", 75, 1.0));
        check(m.getDistinctCapabilities().contains("SECURITY") && m.getDistinctCapabilities().size() == 5,
                "the Security extension appears automatically (names come from getCapability())");

        m.removeUnit("D1"); m.removeUnit("D2");
        check(!m.getDistinctCapabilities().contains("SEARCH"), "after removing both drones SEARCH is gone (set is built on request)");
    }

    // ------------------------------------------------------------------
    // Test 6 - unit sorting
    // ------------------------------------------------------------------
    private static void test06UnitSorting() {
        header("Test 6 - Units sorted by distance travelled (with ties)");
        DispatchManager m = new DispatchManager();
        ResponseUnit u3 = new SecurityResponseUnit("U3", "Sec", 75, 1.0);  setDistance(u3, 50);
        ResponseUnit u5 = new FireEngine("U5", "Fire", 60, 1.0);           setDistance(u5, 120);
        ResponseUnit u1 = new RepairVan("U1", "Van", 70, 1.0);             setDistance(u1, 50);
        ResponseUnit u4 = new SearchDrone("U4", "Drone", 50);              setDistance(u4, 0);
        ResponseUnit u2 = new Ambulance("U2", "Amb", 80, 1.0);             setDistance(u2, 120);
        m.addUnit(u3); m.addUnit(u5); m.addUnit(u1); m.addUnit(u4); m.addUnit(u2); // scrambled insertion order

        ArrayList<ResponseUnit> sorted = m.getUnitsSortedByDistance();
        ArrayList<String> expected = new ArrayList<>();
        Collections.addAll(expected, "U2", "U5", "U1", "U3", "U4");
        System.out.println("sorted order: " + ids(sorted));
        check(ids(sorted).equals(expected), "order is U2,U5 (120, tie by ID) then U1,U3 (50, tie by ID) then U4 (0)");
        sorted.remove(0);
        check(m.getUnitCount() == 5 && m.getUnitsSortedByDistance().size() == 5, "sorting works on a copy; the manager's storage is untouched");
        check(new UnitDistanceComparator().compare(u2, u5) < 0 && new UnitDistanceComparator().compare(u5, u2) > 0, "comparator: equal distance falls back to ID");
    }

    // ------------------------------------------------------------------
    // Test 7 - incident sorting
    // ------------------------------------------------------------------
    private static void test07IncidentSorting() {
        header("Test 7 - Incidents sorted by priority (distance, then ID tie-breaks)");
        DispatchManager m = new DispatchManager();
        Incident i3 = new Incident("I3", "tie c", 10, 5);                              // priority 25, dist 10
        Incident i22 = new SearchIncident("I22", "search", 1, 2, 1, 5);               // 4*2+2*1 = 10
        Incident i1 = new Incident("I1", "tie b", 10, 5);                              // priority 25, dist 10
        Incident i20 = new FireIncident("I20", "fire", 30, 3, 10, true);              // 7*3+15 = 36
        Incident i2 = new Incident("I2", "tie a", 4, 5);                               // priority 25, dist 4
        Incident i21 = new MedicalIncident("I21", "medical", 7, 4, 2, 1);             // 6*4+3*1 = 27
        m.addIncident(i3); m.addIncident(i22); m.addIncident(i1); m.addIncident(i20); m.addIncident(i2); m.addIncident(i21);

        ArrayList<Incident> sorted = m.getIncidentsSortedByPriority();
        ArrayList<String> expected = new ArrayList<>();
        Collections.addAll(expected, "I20", "I21", "I2", "I1", "I3", "I22");
        System.out.println("sorted order: " + ids(sorted));
        check(near(i20.getPriorityWeight(), 36) && near(i21.getPriorityWeight(), 27) && near(i2.getPriorityWeight(), 25) && near(i22.getPriorityWeight(), 10),
                "priority weights are what the formulas give (36, 27, 25, 10)");
        check(ids(sorted).equals(expected), "order: 36, 27, then the three 25s, then 10");
        check(sorted.indexOf(i2) < sorted.indexOf(i1), "equal priority: the closer incident (I2, 4 km) comes before I1 (10 km)");
        check(sorted.indexOf(i1) < sorted.indexOf(i3), "equal priority and distance: smaller ID (I1) before I3 although I3 was added first");
        sorted.clear();
        check(m.getIncidentCount() == 6, "sorting a copy does not touch the manager");
    }

    // ------------------------------------------------------------------
    // Test 8 - dispatch still polymorphic
    // ------------------------------------------------------------------
    private static void test08Dispatch() {
        header("Test 8 - Dispatch still works over the collections");

        // (a) every incident type reaches a unit of the right kind
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("A", "Amb", 80, 1.0));
        m.addUnit(new FireEngine("F", "Fire", 60, 1.0));
        m.addUnit(new RepairVan("R", "Van", 70, 1.0));
        m.addUnit(new SearchDrone("S", "Drone", 50));
        m.addUnit(new SecurityResponseUnit("X", "Patrol", 75, 1.0));
        m.addIncident(new MedicalIncident("M", "med", 5, 2, 1, 0));
        m.addIncident(new FireIncident("FI", "fire", 5, 2, 10, false));
        m.addIncident(new InfrastructureIncident("IN", "infra", 5, 2, 100, false));
        m.addIncident(new SearchIncident("SE", "search", 5, 2, 1, 10));
        m.addIncident(new SecurityIncident("SC", "security", 5, 2, 1, false));
        check(m.dispatchBestUnit("M") instanceof Ambulance, "MEDICAL incident -> Ambulance");
        check(m.dispatchBestUnit("FI") instanceof FireEngine, "FIRE incident -> FireEngine");
        check(m.dispatchBestUnit("IN") instanceof RepairVan, "REPAIR incident -> RepairVan");
        check(m.dispatchBestUnit("SE") instanceof SearchDrone, "SEARCH incident -> SearchDrone");
        check(m.dispatchBestUnit("SC") instanceof SecurityResponseUnit, "SECURITY incident -> SecurityResponseUnit");
        check(m.getAvailableUnits().isEmpty() && m.getIncidentsByStatus("ASSIGNED").size() == 5, "all 5 units busy, all 5 incidents ASSIGNED");

        // (b) lowest score wins
        DispatchManager m2 = new DispatchManager();
        m2.addUnit(new Ambulance("A1", "Fast", 120, 1.0));
        m2.addUnit(new Ambulance("A2", "Slow", 40, 1.0));
        m2.addUnit(new FireEngine("F1", "Wrong type", 200, 1.0));
        m2.addIncident(new MedicalIncident("M1", "med", 20, 3, 1, 0));
        check(m2.dispatchBestUnit("M1").getId().equals("A1"), "lowest dispatch score wins (fast ambulance A1); wrong-capability unit ignored");

        // (c) tie -> smaller ID, independent of insertion / HashMap order
        DispatchManager m3 = new DispatchManager();
        for (int i = 30; i >= 1; i--) m3.addUnit(new Ambulance(String.format("U%02d", i), "Same", 100, 1.0));
        m3.addIncident(new MedicalIncident("M1", "med", 10, 1, 1, 0));
        check(m3.dispatchBestUnit("M1").getId().equals("U01"), "30 identical ambulances added in reverse: tie goes to U01");

        // (d) resource rejections
        DispatchManager m4 = new DispatchManager();
        Ambulance lowFuel = new Ambulance("A1", "Low fuel", 80, 1.0);
        lowFuel.restoreResources(1.0, 0);
        FireEngine lowWater = new FireEngine("F1", "Low water", 60, 1.0);
        lowWater.restoreResources(150, 10);
        m4.addUnit(lowFuel); m4.addUnit(lowWater);
        m4.addIncident(new MedicalIncident("M1", "far", 20, 2, 1, 0));
        m4.addIncident(new FireIncident("FI1", "big", 5, 5, 1000, false));
        boolean fuelRejected = false, waterRejected = false;
        try { m4.dispatchBestUnit("M1"); } catch (NoSuitableUnitException e) { fuelRejected = true; }
        try { m4.dispatchBestUnit("FI1"); } catch (NoSuitableUnitException e) { waterRejected = true; }
        check(fuelRejected && waterRejected, "insufficient fuel / water -> NoSuitableUnitException, incidents stay OPEN");
        check(m4.findIncident("M1").getStatus().equals("OPEN") && m4.findIncident("FI1").getStatus().equals("OPEN"), "rejected incidents are still OPEN");
    }

    // ------------------------------------------------------------------
    // Test 9 - save and load
    // ------------------------------------------------------------------
    private static DispatchManager buildNonTrivialState() {
        DispatchPolicy p = new DispatchPolicy();
        p.setLowFuelPenalty(77);
        p.setLowWaterThreshold(0.5);
        DispatchManager m = new DispatchManager(p);
        Ambulance a1 = new Ambulance("A1", "Central Ambulance", 80, 1.1);
        Ambulance a2 = new Ambulance("A2", "Spare Ambulance", 70, 1.2);  a2.restoreResources(30, 0);
        FireEngine f1 = new FireEngine("F1", "City Fire", 60, 1.2);      f1.restoreResources(100, 2000);
        RepairVan r1 = new RepairVan("R1", "Utility Van", 70, 1.15);     r1.restoreResources(50, 20);
        SearchDrone s1 = new SearchDrone("S1", "Falcon", 50);            s1.restoreResources(70);
        SecurityResponseUnit x1 = new SecurityResponseUnit("X1", "Patrol", 75, 1.1);  x1.restoreResources(90, 12);
        m.addUnit(a1); m.addUnit(a2); m.addUnit(f1); m.addUnit(r1); m.addUnit(s1); m.addUnit(x1);
        m.addIncident(new MedicalIncident("M1", "Road accident, two casualties", 10, 4, 2, 1));
        m.addIncident(new SearchIncident("SE1", "Missing hikers", 12, 3, 2, 8));
        m.addIncident(new SecurityIncident("SC1", "Disturbance \"downtown\"", 6, 3, 2, true));
        m.addIncident(new FireIncident("FI1", "Warehouse fire", 8, 5, 200, true));
        m.addIncident(new InfrastructureIncident("IN1", "Power failure", 6, 3, 700, true));
        m.dispatchBestUnit("SE1");      // drone out
        m.resolveIncident("SE1");       // ... and finished -> RESOLVED, distance + completed count
        m.dispatchBestUnit("M1");       // ambulance busy -> ASSIGNED
        m.dispatchBestUnit("SC1");      // security unit busy -> ASSIGNED
        return m;
    }

    private static boolean sameUnit(ResponseUnit a, ResponseUnit b) {
        if (b == null || a.getClass() != b.getClass()) return false;
        boolean ok = a.getId().equals(b.getId()) && a.getName().equals(b.getName()) && near(a.getMaxSpeed(), b.getMaxSpeed())
                && near(a.getTotalDistanceTravelled(), b.getTotalDistanceTravelled()) && a.isAvailable() == b.isAvailable()
                && a.getCompletedIncidents() == b.getCompletedIncidents();
        String x = a.getAssignedIncidentId(), y = b.getAssignedIncidentId();
        ok = ok && (x == null ? y == null : x.equals(y));
        if (a instanceof GroundResponseUnit) ok = ok && near(((GroundResponseUnit) a).getTrafficFactor(), ((GroundResponseUnit) b).getTrafficFactor());
        if (a instanceof FuelPowered) ok = ok && near(((FuelPowered) a).getFuelLevel(), ((FuelPowered) b).getFuelLevel());
        if (a instanceof BatteryPowered) ok = ok && near(((BatteryPowered) a).getBatteryLevel(), ((BatteryPowered) b).getBatteryLevel());
        if (a instanceof WaterCarrier) ok = ok && near(((WaterCarrier) a).getWaterLevel(), ((WaterCarrier) b).getWaterLevel());
        if (a instanceof SupplyCarrier) ok = ok && ((SupplyCarrier) a).getSupplyLevel() == ((SupplyCarrier) b).getSupplyLevel();
        if (a instanceof PatientCarrier) ok = ok && ((PatientCarrier) a).getCurrentPatients() == ((PatientCarrier) b).getCurrentPatients();
        if (a instanceof SecurityResponseUnit) ok = ok && ((SecurityResponseUnit) a).getEquipmentUnits() == ((SecurityResponseUnit) b).getEquipmentUnits();
        return ok;
    }

    private static boolean sameIncident(Incident a, Incident b) {
        if (b == null || a.getClass() != b.getClass()) return false;
        String x = a.getAssignedUnitId(), y = b.getAssignedUnitId();
        return a.getId().equals(b.getId()) && a.getDescription().equals(b.getDescription())
                && near(a.getDistanceFromBase(), b.getDistanceFromBase()) && a.getSeverity() == b.getSeverity()
                && a.getStatus().equals(b.getStatus()) && (x == null ? y == null : x.equals(y))
                && near(a.getPriorityWeight(), b.getPriorityWeight()) && near(a.getWorkload(), b.getWorkload())
                && a.getRequiredCapability().equals(b.getRequiredCapability());
    }

    private static boolean sameState(DispatchManager original, DispatchManager loaded) {
        if (original.getUnitCount() != loaded.getUnitCount() || original.getIncidentCount() != loaded.getIncidentCount()) return false;
        for (ResponseUnit u : original.getAllUnits()) if (!sameUnit(u, loaded.findUnit(u.getId()))) return false;
        for (Incident i : original.getAllIncidents()) if (!sameIncident(i, loaded.findIncident(i.getId()))) return false;
        return true;
    }

    private static void test09SaveAndLoad() {
        header("Test 9 - Save and load a non-trivial state");
        DispatchManager original = buildNonTrivialState();
        original.saveState("a2_test");
        DispatchManager loaded = new DispatchManager();
        loaded.loadState("a2_test");

        check(loaded.getUnitCount() == 6 && loaded.getIncidentCount() == 5, "6 units and 5 incidents were rebuilt in the new HashMaps");
        check(sameState(original, loaded), "every unit and incident matches: type, status, assignment, resource levels, subtype fields");
        check(loaded.findUnit("S1") instanceof SearchDrone && loaded.findUnit("X1") instanceof SecurityResponseUnit
                && loaded.findIncident("SC1") instanceof SecurityIncident, "concrete subclasses are restored (not plain ResponseUnit / Incident)");
        check(!loaded.findUnit("A1").isAvailable() && "M1".equals(loaded.findUnit("A1").getAssignedIncidentId())
                && "A1".equals(loaded.findIncident("M1").getAssignedUnitId()), "assignment links (unit <-> incident) survive");
        check(loaded.findIncident("SE1").getStatus().equals("RESOLVED") && loaded.findUnit("S1").getCompletedIncidents() == 1, "resolved incident and completed counter survive");
        check(near(loaded.getPolicy().getLowFuelPenalty(), 77) && near(loaded.getPolicy().getLowWaterThreshold(), 0.5), "the dispatch policy is restored too");
        check(loaded.findIncident("M1").getDescription().equals("Road accident, two casualties")
                && loaded.findIncident("SC1").getDescription().equals("Disturbance \"downtown\""), "commas and quotes inside text fields survive");

        // the file must not depend on HashMap order: write the data rows in REVERSE order and load that
        try {
            for (String kind : new String[] {"units", "incidents"}) {
                List<String> lines = Files.readAllLines(Paths.get("a2_test_" + kind + ".csv"));
                List<String> rows = new ArrayList<>(lines.subList(1, lines.size()));
                Collections.reverse(rows);
                List<String> rewritten = new ArrayList<>();
                rewritten.add(lines.get(0));
                rewritten.addAll(rows);
                Files.write(Paths.get("a2_rev_" + kind + ".csv"), rewritten);
            }
            Files.copy(Paths.get("a2_test_policy.csv"), Paths.get("a2_rev_policy.csv"));
            DispatchManager reversed = new DispatchManager();
            reversed.loadState("a2_rev");
            check(sameState(original, reversed), "records in reverse order load to the identical state (no dependence on order)");
        } catch (IOException e) {
            check(false, "could not rewrite test files: " + e.getMessage());
        }

        // the loaded system is a working system
        loaded.dispatchBestUnit("FI1");
        check(loaded.findIncident("FI1").getStatus().equals("ASSIGNED") && loaded.findUnit("F1").getAssignedIncidentId().equals("FI1"), "dispatch works on the loaded state");
        deleteState("a2_test");
        deleteState("a2_rev");
    }

    // ------------------------------------------------------------------
    // Test 10 - Security Response extension
    // ------------------------------------------------------------------
    private static void test10SecurityExtension() {
        header("Test 10 - Assignment 1 extension (Security Response)");
        DispatchManager m = new DispatchManager();
        SecurityResponseUnit x1 = new SecurityResponseUnit("X1", "Patrol One", 75, 1.0);
        SecurityResponseUnit x2 = new SecurityResponseUnit("X2", "Patrol Two", 75, 1.0);
        x2.restoreResources(60, 10);
        Ambulance a = new Ambulance("A1", "Amb", 80, 1.0);
        m.addUnit(x2); m.addUnit(a); m.addUnit(x1);
        SecurityIncident low = new SecurityIncident("SC1", "Threat", 5, 3, 2, false);       // 15 + 8 = 23
        SecurityIncident high = new SecurityIncident("SC2", "High risk", 5, 4, 3, true);    // 20 + 12 + 12 = 44
        m.addIncident(low); m.addIncident(high);
        m.addIncident(new MedicalIncident("M1", "med", 5, 2, 1, 0));                          // 12

        check(m.findUnit("X1") == x1 && m.findIncident("SC2") == high, "storage / lookup: security unit and incident found by ID");
        check(m.getDistinctCapabilities().contains("SECURITY"), "querying: SECURITY shows up in the capability set");
        check(m.getAvailableUnits().contains(x1) && m.getIncidentsByStatus("OPEN").contains(low), "querying: ArrayList results include the extension objects");
        check(near(high.getPriorityWeight(), 44) && near(low.getPriorityWeight(), 23), "priority formula 5*sev + 4*threats + 12 if high risk");
        ArrayList<String> priorityOrder = ids(m.getIncidentsSortedByPriority());
        check(priorityOrder.get(0).equals("SC2") && priorityOrder.get(1).equals("SC1") && priorityOrder.get(2).equals("M1"), "sorting: SC2 (44), SC1 (23), M1 (12)");
        setDistance(x1, 40); setDistance(x2, 40);
        check(ids(m.getUnitsSortedByDistance()).get(0).equals("X1") && ids(m.getUnitsSortedByDistance()).get(1).equals("X2"), "sorting: equal distance -> X1 before X2");

        ResponseUnit chosen = m.dispatchBestUnit("SC1");
        check(chosen instanceof SecurityResponseUnit && chosen.getId().equals("X1"), "dispatch: security incident goes to a security unit; tie -> X1");
        m.resolveIncident("SC1");
        check(((SecurityResponseUnit) m.findUnit("X1")).getEquipmentUnits() == 18, "resolving used 2 equipment units (20 -> 18)");

        // a dispatch that has to fail: equipment 1, incident needs 8
        DispatchManager fail = new DispatchManager();
        SecurityResponseUnit weak = new SecurityResponseUnit("X9", "Weak", 75, 1.0);
        weak.restoreResources(120, 1);
        fail.addUnit(weak);
        fail.addIncident(new SecurityIncident("SC9", "Big", 5, 4, 3, true));
        boolean rejected = false;
        try { fail.dispatchBestUnit("SC9"); } catch (NoSuitableUnitException e) { rejected = true; }
        check(rejected, "dispatch: not enough equipment -> NoSuitableUnitException");

        // persistence
        DispatchManager p = new DispatchManager();
        SecurityResponseUnit saved = new SecurityResponseUnit("X1", "Patrol", 75, 1.1);
        saved.restoreResources(60, 7);
        saved.move(12);
        p.addUnit(saved);
        p.addIncident(new SecurityIncident("SC1", "Alert", 10, 3, 2, true));
        p.saveState("a2_sec");
        DispatchManager back = new DispatchManager();
        back.loadState("a2_sec");
        SecurityResponseUnit restored = (SecurityResponseUnit) back.findUnit("X1");
        check(restored != null && restored.getEquipmentUnits() == 7 && near(restored.getFuelLevel(), saved.getFuelLevel())
                && near(restored.getTotalDistanceTravelled(), 12), "persistence: security unit fuel, equipment and distance restored");
        SecurityIncident savedIncident = (SecurityIncident) back.findIncident("SC1");
        check(savedIncident.getThreats() == 2 && savedIncident.isHighRisk(), "persistence: security incident threats / high-risk flag restored");
        deleteState("a2_sec");
    }

    // ------------------------------------------------------------------
    // Test 11 - removal rules
    // ------------------------------------------------------------------
    private static void test11RemovalRules() {
        header("Test 11 - Removal rules");
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("A1", "One", 80, 1.0));
        m.addUnit(new FireEngine("F1", "Two", 60, 1.0));
        m.addIncident(new MedicalIncident("M1", "med", 5, 2, 1, 0));
        m.addIncident(new MedicalIncident("M2", "med", 5, 2, 1, 0));
        m.dispatchBestUnit("M1");
        boolean unitBlocked = false, incidentBlocked = false, missingUnit = false, missingIncident = false;
        try { m.removeUnit("A1"); } catch (InvalidOperationException e) { unitBlocked = true; }
        try { m.removeIncident("M1"); } catch (InvalidOperationException e) { incidentBlocked = true; }
        try { m.removeUnit("NOPE"); } catch (InvalidOperationException e) { missingUnit = true; }
        try { m.removeIncident("NOPE"); } catch (InvalidOperationException e) { missingIncident = true; }
        check(unitBlocked && incidentBlocked, "an assigned unit and an ASSIGNED incident cannot be removed");
        check(missingUnit && missingIncident, "removing an unknown ID is an error");
        m.removeUnit("F1");
        m.removeIncident("M2");
        check(m.findUnit("F1") == null && m.findIncident("M2") == null && m.getUnitCount() == 1 && m.getIncidentCount() == 1, "available unit / OPEN incident removed straight from the map");
    }

    // ------------------------------------------------------------------
    // Test 12 - resolve and redispatch
    // ------------------------------------------------------------------
    private static void test12ResolveAndRedispatch() {
        header("Test 12 - Resolution and redispatch");
        DispatchManager m = new DispatchManager();
        FireEngine f = new FireEngine("F1", "Fire", 60, 1.0);
        m.addUnit(f);
        m.addIncident(new FireIncident("FI1", "Fire", 10, 2, 50, false));
        m.addIncident(new FireIncident("FI2", "Fire", 4, 2, 50, false));
        m.dispatchBestUnit("FI1");
        double afterOut = f.getTotalDistanceTravelled();
        double waterBefore = f.getWaterLevel();
        m.resolveIncident("FI1");
        check(f.isAvailable() && f.getAssignedIncidentId() == null && f.getCompletedIncidents() == 1, "unit is free again and counted the incident");
        check(m.findIncident("FI1").getStatus().equals("RESOLVED") && "F1".equals(m.findIncident("FI1").getAssignedUnitId()), "incident RESOLVED and still names its unit");
        check(near(f.getTotalDistanceTravelled(), 2 * afterOut) && f.getWaterLevel() < waterBefore, "return journey added and water consumed");
        check(m.dispatchBestUnit("FI2").getId().equals("F1"), "the same unit can be dispatched again");
    }

    // ------------------------------------------------------------------
    // Test 13 - load errors
    // ------------------------------------------------------------------
    private static String firstRow(List<String> lines, String startsWith) {
        for (String l : lines) if (l.startsWith(startsWith)) return l;
        return null;
    }

    private static void writeVariant(String kind, List<String> lines) throws IOException {
        Files.write(Paths.get("a2_bad_" + kind + ".csv"), lines);
    }

    private static boolean loadFails(DispatchManager target, String prefix) {
        try { target.loadState(prefix); return false; }
        catch (InvalidOperationException e) { System.out.println("   message: " + e.getMessage()); return true; }
        catch (DuplicateIdException e) { System.out.println("   message: " + e.getMessage()); return true; }
    }

    private static void test13LoadErrors() {
        header("Test 13 - Load errors are reported, state is kept");
        DispatchManager good = new DispatchManager();
        good.addUnit(new Ambulance("A1", "Central", 80, 1.1));
        good.addUnit(new FireEngine("F1", "Fire", 60, 1.2));
        good.addIncident(new MedicalIncident("M1", "Accident", 10, 4, 2, 1));
        good.saveState("a2_good");

        DispatchManager live = new DispatchManager();
        live.addUnit(new SearchDrone("L1", "Live drone", 50));
        live.addUnit(new SearchDrone("L2", "Live drone 2", 50));
        live.addIncident(new SearchIncident("LI1", "Live", 5, 2, 1, 5));

        check(loadFails(live, "a2_no_such_files"), "missing file -> error message");
        try {
            List<String> units = Files.readAllLines(Paths.get("a2_good_units.csv"));
            List<String> incidents = Files.readAllLines(Paths.get("a2_good_incidents.csv"));
            Files.copy(Paths.get("a2_good_policy.csv"), Paths.get("a2_bad_policy.csv"));
            String ambRow = firstRow(units, "\"Ambulance\"");
            String medRow = firstRow(incidents, "\"MedicalIncident\"");

            List<String> v = new ArrayList<>(units);
            v.set(v.indexOf(ambRow), ambRow.replace("\"80.0\"", "\"abc\""));
            writeVariant("units", v); writeVariant("incidents", incidents);
            check(loadFails(live, "a2_bad"), "invalid number in a unit record -> error message");

            v = new ArrayList<>(units);
            v.add(ambRow);
            writeVariant("units", v);
            check(loadFails(live, "a2_bad"), "duplicate unit ID in the file -> error message");

            v = new ArrayList<>(units);
            v.set(v.indexOf(ambRow), ambRow.replace("\"Ambulance\"", "\"Helicopter\""));
            writeVariant("units", v);
            check(loadFails(live, "a2_bad"), "unknown unit type -> error message");

            v = new ArrayList<>(units);
            v.set(v.indexOf(ambRow), ambRow + ",\"extra\"");
            writeVariant("units", v);
            check(loadFails(live, "a2_bad"), "wrong number of fields -> error message");

            writeVariant("units", units);
            List<String> w = new ArrayList<>(incidents);
            w.set(w.indexOf(medRow), medRow.replace("\"10.0\"", "\"far\""));
            writeVariant("incidents", w);
            check(loadFails(live, "a2_bad"), "invalid number in an incident record -> error message");

            w = new ArrayList<>(incidents);
            w.set(w.indexOf(medRow), medRow.replace("\"MedicalIncident\"", "\"AlienIncident\""));
            writeVariant("incidents", w);
            check(loadFails(live, "a2_bad"), "unknown incident type -> error message");
        } catch (IOException e) {
            check(false, "could not prepare corrupted files: " + e.getMessage());
        }
        check(live.getUnitCount() == 2 && live.getIncidentCount() == 1 && live.findUnit("L1") != null && live.findIncident("LI1") != null,
                "after every failed load the running state is exactly as before");
        deleteState("a2_good");
        deleteState("a2_bad");
    }

    // ------------------------------------------------------------------
    // Test 14 - preview does not dispatch
    // ------------------------------------------------------------------
    private static void test14PreviewDoesNotDispatch() {
        header("Test 14 - Dispatch preview changes nothing");
        DispatchManager m = new DispatchManager();
        m.addUnit(new Ambulance("A1", "Preview", 80, 1.0));
        m.addIncident(new MedicalIncident("M1", "Preview incident", 5, 2, 1, 0));
        m.displayDispatchCandidates("M1");
        check(m.findUnit("A1").isAvailable() && m.findIncident("M1").getStatus().equals("OPEN") && m.findIncident("M1").getAssignedUnitId() == null,
                "unit still available, incident still OPEN");
    }

    // ------------------------------------------------------------------
    // Test 15 - report
    // ------------------------------------------------------------------
    private static void test15ReportValues() {
        header("Test 15 - System report values");
        DispatchManager m = new DispatchManager();
        ResponseUnit a = new Ambulance("A1", "Amb", 80, 1.0);  setDistance(a, 10);
        ResponseUnit f = new FireEngine("F1", "Fire", 60, 1.0); setDistance(f, 90);
        ResponseUnit d = new SearchDrone("D1", "Drone", 50);    setDistance(d, 90);
        m.addUnit(a); m.addUnit(f); m.addUnit(d);
        m.addIncident(new MedicalIncident("M1", "open low", 5, 1, 1, 0));
        m.addIncident(new FireIncident("FI1", "open high", 5, 4, 10, true));
        m.addIncident(new MedicalIncident("M2", "to dispatch", 5, 2, 1, 0));
        m.dispatchBestUnit("M2");
        String r = m.generateReport();
        System.out.print(r);
        check(r.contains("Total response units: 3") && r.contains("Available response units: 2") && r.contains("Busy response units: 1"), "unit counts: 3 total, 2 available, 1 busy");
        check(r.contains("Total incidents: 3") && r.contains("OPEN incidents: 2") && r.contains("ASSIGNED incidents: 1") && r.contains("RESOLVED incidents: 0"), "incident counts: 3 total, 2 open, 1 assigned, 0 resolved");
        check(r.contains("Distinct response-unit capabilities: 3 [FIRE, MEDICAL, SEARCH]"), "3 distinct capabilities, listed");
        check(r.contains("Highest-priority OPEN incident: FI1 (priority 43.00)"), "highest-priority OPEN incident is FI1 (7*4 + 15 = 43)");
        check(r.contains("Response unit with greatest distance travelled: D1 (90.00 km)"), "greatest distance: tie between D1 and F1 at 90 km -> smaller ID D1");
    }

    // ------------------------------------------------------------------
    // Test 16 - a few Assignment 1 behaviours that must survive
    // ------------------------------------------------------------------
    private static void test16AssignmentOneBehaviours() {
        header("Test 16 - Assignment 1 behaviours still correct");
        DispatchManager m = new DispatchManager();
        SearchDrone d = new SearchDrone("S1", "Drone", 50);
        m.addUnit(d);
        m.addIncident(new SearchIncident("SI1", "Search", 10, 2, 3, 10)); // workload 15
        m.dispatchBestUnit("SI1");
        m.resolveIncident("SI1");
        check(near(d.getBatteryLevel(), 100.0 - 6 - 15 - 6) && d.isAvailable(), "drone battery: outbound + workload + return = 27 used");

        boolean unitRejected = false, incidentRejected = false;
        try { new Ambulance("A", "A", Double.NaN, 1.0); } catch (InvalidOperationException e) { unitRejected = true; }
        try { new Incident("I", "I", Double.POSITIVE_INFINITY, 1); } catch (InvalidOperationException e) { incidentRejected = true; }
        check(unitRejected && incidentRejected, "non-finite numbers rejected");

        DispatchPolicy p = new DispatchPolicy();
        Ambulance amb = new Ambulance("A1", "Policy", 80, 1.0);
        amb.restoreResources(20.0, 0);
        boolean exactly = !p.isLowFuel(amb);
        amb.restoreResources(19.999, 0);
        check(exactly && p.isLowFuel(amb), "low-resource threshold is strictly below");
    }
}
