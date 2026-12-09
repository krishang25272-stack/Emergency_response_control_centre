public class TestRunner {
    private static int passed = 0;
    private static int total = 0;

    public static void main(String[] args) {
        test1HeterogeneousAndPolymorphism();
        test2DuplicateId();
        test3FullArray();
        test4MiddleRemoval();
        test5Search();
        test6LowestScore();
        test7TieBreak();
        test8InsufficientTravelResource();
        test9InsufficientOperationalResource();
        test10BusyUnitIgnored();
        test11Unserviceable();
        test12Resolution();
        test13Redispatch();
        test14Persistence();
        test15SecurityExtension();
        test16SearchDroneResolution();
        test17InvalidNonFiniteNumber();
        test18PreviewDoesNotDispatch();
        test19ThresholdIsStrictlyBelow();
        System.out.println("\nRESULT: " + passed + "/" + total + " tests passed.");
    }

    private static void check(boolean condition, String name) {
        total++;
        if (condition) { passed++; System.out.println("PASS: " + name); }
        else System.out.println("FAIL: " + name);
    }

    private static void test1HeterogeneousAndPolymorphism() {
        DispatchManager m = new DispatchManager(10, 10, new DispatchPolicy());
        m.addUnit(new Ambulance("A01", "Ambulance", 80, 1.1));
        m.addUnit(new FireEngine("F01", "Fire Engine", 60, 1.2));
        m.addUnit(new RepairVan("R01", "Repair Van", 70, 1.1));
        m.addUnit(new SearchDrone("S01", "Drone", 50));
        ResponseUnit[] refs = new ResponseUnit[] {
            m.findUnit("A01"), m.findUnit("F01"), m.findUnit("R01"), m.findUnit("S01")
        };
        double t1 = refs[0].estimateArrivalTime(10);
        double t4 = refs[3].estimateArrivalTime(10);
        check(t1 > 0 && t4 > 0 && refs[0].getCapability().equals("MEDICAL") && refs[3].getCapability().equals("SEARCH"), "1. Heterogeneous array + polymorphism");
    }

    private static void test2DuplicateId() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        m.addUnit(new Ambulance("U01", "One", 80, 1.0));
        boolean thrown = false;
        try { m.addUnit(new FireEngine("U01", "Duplicate", 60, 1.0)); }
        catch (DuplicateIdException e) { thrown = true; }
        check(thrown, "2. Duplicate ID rejected");
    }

    private static void test3FullArray() {
        DispatchManager m = new DispatchManager(1, 1, new DispatchPolicy());
        m.addUnit(new Ambulance("U01", "One", 80, 1.0));
        boolean thrown = false;
        try { m.addUnit(new FireEngine("U02", "Two", 60, 1.0)); }
        catch (InvalidOperationException e) { thrown = true; }
        check(thrown, "3. Full array rejected");
    }

    private static void test4MiddleRemoval() {
        DispatchManager m = new DispatchManager(5, 5, new DispatchPolicy());
        m.addUnit(new Ambulance("U01", "One", 80, 1.0));
        m.addUnit(new FireEngine("U02", "Two", 60, 1.0));
        m.addUnit(new RepairVan("U03", "Three", 70, 1.0));
        m.removeUnit("U02");
        check(m.getUnitCount() == 2 && m.findUnit("U03") != null, "4. Middle removal shifts elements");
    }

    private static void test5Search() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        m.addUnit(new Ambulance("U01", "One", 80, 1.0));
        check(m.findUnit("U01") != null && m.findUnit("U99") == null, "5. Search existing/non-existing ID");
    }

    private static void test6LowestScore() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        m.addUnit(new Ambulance("A1", "Fast", 120, 1.0));
        m.addUnit(new Ambulance("A2", "Slow", 40, 1.0));
        m.addIncident(new MedicalIncident("M1", "Medical", 20, 3, 1, 0));
        ResponseUnit selected = m.dispatchBestUnit("M1");
        check(selected.getId().equals("A1"), "6. Lowest dispatch score selected");
    }

    private static void test7TieBreak() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        m.addUnit(new Ambulance("A02", "One", 100, 1.0));
        m.addUnit(new Ambulance("A01", "Two", 100, 1.0));
        m.addIncident(new MedicalIncident("M1", "Medical", 10, 1, 1, 0));
        ResponseUnit selected = m.dispatchBestUnit("M1");
        check(selected.getId().equals("A01"), "7. Tie breaks by lexicographically smaller ID");
    }

    private static void test8InsufficientTravelResource() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        Ambulance a = new Ambulance("A1", "Low Fuel", 80, 1.0);
        a.restoreResources(1.0, 0);
        m.addUnit(a);
        m.addIncident(new MedicalIncident("M1", "Far medical", 20, 2, 1, 0));
        boolean thrown = false;
        try { m.dispatchBestUnit("M1"); } catch (NoSuitableUnitException e) { thrown = true; }
        check(thrown, "8. Insufficient travel fuel rejected");
    }

    private static void test9InsufficientOperationalResource() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        FireEngine f = new FireEngine("F1", "Low Water", 60, 1.0);
        f.restoreResources(150, 10);
        m.addUnit(f);
        m.addIncident(new FireIncident("FINT", "Huge fire", 5, 5, 1000, false));
        boolean thrown = false;
        try { m.dispatchBestUnit("FINT"); } catch (NoSuitableUnitException e) { thrown = true; }
        check(thrown, "9. Insufficient operational resource rejected");
    }

    private static void test10BusyUnitIgnored() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        Ambulance busy = new Ambulance("A1", "Busy", 100, 1.0);
        Ambulance free = new Ambulance("A2", "Free", 60, 1.0);
        m.addUnit(busy); m.addUnit(free);
        m.addIncident(new MedicalIncident("M1", "First", 5, 2, 1, 0));
        m.addIncident(new MedicalIncident("M2", "Second", 5, 2, 1, 0));
        m.dispatchBestUnit("M1");
        ResponseUnit second = m.dispatchBestUnit("M2");
        check(second.getId().equals("A2"), "10. Busy unit ignored");
    }

    private static void test11Unserviceable() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        Ambulance a = new Ambulance("A1", "Busy", 80, 1.0);
        a.assignIncident("OTHER");
        m.addUnit(a);
        m.addIncident(new MedicalIncident("M1", "No unit", 5, 2, 1, 0));
        String report = m.generateReport();
        check(report.contains("Currently unserviceable incidents: 1"), "11. Unserviceable OPEN incident detected");
    }

    private static void test12Resolution() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        FireEngine f = new FireEngine("F1", "Fire", 60, 1.0);
        m.addUnit(f);
        m.addIncident(new FireIncident("FI1", "Fire", 10, 2, 50, false));
        m.dispatchBestUnit("FI1");
        double distanceAfterDispatch = f.getTotalDistanceTravelled();
        double waterBeforeResolve = f.getWaterLevel();
        m.resolveIncident("FI1");
        boolean stateOk = f.isAvailable() && f.getAssignedIncidentId() == null && f.getCompletedIncidents() == 1
                && m.findIncident("FI1").getStatus().equals("RESOLVED")
                && "F1".equals(m.findIncident("FI1").getAssignedUnitId());
        boolean returnTravelOk = Math.abs(f.getTotalDistanceTravelled() - 2.0 * distanceAfterDispatch) < 1e-9;
        boolean waterConsumed = f.getWaterLevel() < waterBeforeResolve;
        check(stateOk && returnTravelOk && waterConsumed, "12. Resolution updates state, consumes resources, returns unit");
    }

    private static void test13Redispatch() {
        DispatchManager m = new DispatchManager(3, 4, new DispatchPolicy());
        Ambulance a = new Ambulance("A1", "Reusable", 80, 1.0);
        m.addUnit(a);
        m.addIncident(new MedicalIncident("M1", "First", 5, 2, 1, 0));
        m.addIncident(new MedicalIncident("M2", "Second", 5, 2, 1, 0));
        m.dispatchBestUnit("M1"); m.resolveIncident("M1");
        ResponseUnit again = m.dispatchBestUnit("M2");
        check(again.getId().equals("A1"), "13. Resolved unit can be redispatched");
    }

    private static void test14Persistence() {
        DispatchPolicy originalPolicy = new DispatchPolicy();
        originalPolicy.setLowFuelThreshold(0.10);
        originalPolicy.setLowFuelPenalty(99);
        DispatchManager m = new DispatchManager(5, 5, originalPolicy);
        SecurityResponseUnit sec = new SecurityResponseUnit("SEC1", "Security", 75, 1.1);
        sec.restoreResources(60, 7);
        sec.move(12);
        m.addUnit(sec);
        m.addIncident(new SecurityIncident("SI1", "Security alert", 10, 3, 2, true));
        m.saveState("test_state");
        DispatchManager loaded = new DispatchManager(5, 5, new DispatchPolicy());
        loaded.loadState("test_state");
        SecurityResponseUnit restored = (SecurityResponseUnit) loaded.findUnit("SEC1");
        boolean sameState = restored != null && loaded.findIncident("SI1") instanceof SecurityIncident
                && Math.abs(restored.getFuelLevel() - sec.getFuelLevel()) < 1e-9
                && restored.getEquipmentUnits() == sec.getEquipmentUnits()
                && Math.abs(restored.getTotalDistanceTravelled() - sec.getTotalDistanceTravelled()) < 1e-9
                && Math.abs(loaded.getPolicy().getLowFuelPenalty() - 99.0) < 1e-9
                && Math.abs(loaded.getPolicy().getLowFuelThreshold() - 0.10) < 1e-9;
        check(sameState, "14. Persistence restores concrete types and non-trivial state");
    }

    private static void test15SecurityExtension() {
        DispatchManager success = new DispatchManager(3, 3, new DispatchPolicy());
        success.addUnit(new SecurityResponseUnit("SEC1", "Patrol", 75, 1.0));
        success.addIncident(new SecurityIncident("SI1", "Threat", 5, 3, 2, false));
        ResponseUnit selected = success.dispatchBestUnit("SI1");
        boolean successful = selected instanceof SecurityResponseUnit;

        DispatchManager failure = new DispatchManager(3, 3, new DispatchPolicy());
        SecurityResponseUnit lowEquip = new SecurityResponseUnit("SEC2", "Low Equipment", 75, 1.0);
        lowEquip.restoreResources(120, 1);
        failure.addUnit(lowEquip);
        failure.addIncident(new SecurityIncident("SI2", "High risk", 5, 4, 3, true));
        boolean rejected = false;
        try { failure.dispatchBestUnit("SI2"); } catch (NoSuitableUnitException e) { rejected = true; }
        check(successful && rejected, "15. Security extension successful + unsuccessful dispatch");
    }
    private static void test16SearchDroneResolution() {
        DispatchManager m = new DispatchManager(3, 3, new DispatchPolicy());
        SearchDrone d = new SearchDrone("S1", "Drone", 50);
        m.addUnit(d);
        m.addIncident(new SearchIncident("SI1", "Search", 10, 2, 3, 10)); // workload = 15
        m.dispatchBestUnit("SI1");
        double afterOutbound = d.getBatteryLevel();
        m.resolveIncident("SI1");
        double expected = 100.0 - (10 * 0.6) - 15.0 - (10 * 0.6);
        boolean ok = Math.abs(d.getBatteryLevel() - expected) < 1e-9
                && d.isAvailable() && d.getAssignedIncidentId() == null
                && m.findIncident("SI1").getStatus().equals("RESOLVED");
        check(ok && afterOutbound < 100.0, "16. Search drone consumes outbound, workload, and return battery");
    }

    private static void test17InvalidNonFiniteNumber() {
        boolean unitRejected = false;
        boolean incidentRejected = false;
        try { new Ambulance("A", "A", Double.NaN, 1.0); } catch (InvalidOperationException e) { unitRejected = true; }
        try { new Incident("I", "I", Double.POSITIVE_INFINITY, 1); } catch (InvalidOperationException e) { incidentRejected = true; }
        check(unitRejected && incidentRejected, "17. Non-finite numeric values rejected");
    }

    private static void test18PreviewDoesNotDispatch() {
        DispatchManager m = new DispatchManager(2, 2, new DispatchPolicy());
        m.addUnit(new Ambulance("A1", "Preview", 80, 1.0));
        m.addIncident(new MedicalIncident("M1", "Preview incident", 5, 2, 1, 0));
        ResponseUnit u = m.findUnit("A1");
        Incident in = m.findIncident("M1");
        m.displayDispatchCandidates("M1");
        check(u.isAvailable() && u.getAssignedIncidentId() == null && in.getStatus().equals("OPEN") && in.getAssignedUnitId() == null,
                "18. Preview does not dispatch or mutate state");
    }

    private static void test19ThresholdIsStrictlyBelow() {
        DispatchPolicy p = new DispatchPolicy();
        Ambulance a = new Ambulance("A1", "Policy", 80, 1.0);
        a.restoreResources(20.0, 0);
        boolean exactlyThreshold = !p.isLowFuel(a); // 20/80 = 0.25
        a.restoreResources(19.999, 0);
        boolean belowThreshold = p.isLowFuel(a);
        check(exactlyThreshold && belowThreshold, "19. Low-resource threshold is strictly below");
    }

}
