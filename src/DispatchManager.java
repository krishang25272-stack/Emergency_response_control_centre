import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Assignment 2 version: all primary storage is in generic collections.
 *
 *   HashMap<String, ResponseUnit>  units      key = unit ID
 *   HashMap<String, Incident>      incidents  key = incident ID
 *
 * There are no arrays or counters for the main storage any more. Every figure
 * (counts, report values, query results) is worked out from the maps when it is
 * asked for. The maps are private and never handed out; callers get copies of
 * the lists (holding the same object references) instead.
 */
public class DispatchManager {
    private static final String UNIT_HEADER = "type,id,name,maxSpeed,trafficFactor,totalDistanceTravelled,available,assignedIncidentId,completedIncidents,fuelLevel,batteryLevel,waterLevel,supplyLevel,currentPatients,equipmentUnits";
    private static final String INCIDENT_HEADER = "type,id,description,distanceFromBase,severity,status,assignedUnitId,field1,field2";
    private static final String POLICY_HEADER = "lowFuelThreshold,lowFuelPenalty,lowBatteryThreshold,lowBatteryPenalty,lowWaterThreshold,lowWaterPenalty,lowSupplyThreshold,lowSupplyPenalty";

    private HashMap<String, ResponseUnit> units;
    private HashMap<String, Incident> incidents;
    private DispatchPolicy policy;

    public DispatchManager() { this(new DispatchPolicy()); }

    public DispatchManager(DispatchPolicy policy) {
        if (policy == null) throw new InvalidOperationException("Dispatch policy cannot be null.");
        this.units = new HashMap<>();
        this.incidents = new HashMap<>();
        this.policy = policy;
    }

    // ------------------------------------------------------------------
    // 4.1 adding
    // ------------------------------------------------------------------

    public void addUnit(ResponseUnit unit) {
        if (unit == null) throw new InvalidOperationException("Cannot add a null response unit.");
        if (units.containsKey(unit.getId())) throw new DuplicateIdException("Duplicate response-unit ID: " + unit.getId());
        units.put(unit.getId(), unit);
    }

    public void addIncident(Incident incident) {
        if (incident == null) throw new InvalidOperationException("Cannot add a null incident.");
        if (incidents.containsKey(incident.getId())) throw new DuplicateIdException("Duplicate incident ID: " + incident.getId());
        incidents.put(incident.getId(), incident);
    }

    // ------------------------------------------------------------------
    // 4.2 searching (direct map lookup, no traversal)
    // ------------------------------------------------------------------

    public ResponseUnit findUnit(String id) {
        if (id == null) return null;
        return units.get(id.trim());
    }

    public Incident findIncident(String id) {
        if (id == null) return null;
        return incidents.get(id.trim());
    }

    // ------------------------------------------------------------------
    // 4.3 removing (no shifting needed with a map)
    // ------------------------------------------------------------------

    public void removeUnit(String id) {
        ResponseUnit unit = findUnit(id);
        if (unit == null) throw new InvalidOperationException("Response unit not found: " + id);
        if (!unit.isAvailable() || unit.getAssignedIncidentId() != null) throw new InvalidOperationException("Assigned response units cannot be removed.");
        units.remove(unit.getId());
    }

    public void removeIncident(String id) {
        Incident incident = findIncident(id);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + id);
        if ("ASSIGNED".equals(incident.getStatus())) throw new InvalidOperationException("Assigned incidents cannot be removed.");
        incidents.remove(incident.getId());
    }

    // ------------------------------------------------------------------
    // 5. ArrayList queries - built fresh every time they are asked for
    // ------------------------------------------------------------------

    public ArrayList<ResponseUnit> getAvailableUnits() {
        ArrayList<ResponseUnit> result = new ArrayList<>();
        for (ResponseUnit unit : units.values()) {
            if (unit.isAvailable()) result.add(unit);
        }
        Collections.sort(result, new UnitIdComparator()); // only so the output order is stable
        return result;
    }

    public ArrayList<Incident> getIncidentsByStatus(String status) {
        if (status == null) throw new InvalidOperationException("Status is required.");
        String wanted = status.trim();
        ArrayList<Incident> result = new ArrayList<>();
        for (Incident incident : incidents.values()) {
            if (incident.getStatus().equalsIgnoreCase(wanted)) result.add(incident);
        }
        Collections.sort(result, new IncidentIdComparator());
        return result;
    }

    /** Copy of all units (same objects) in ID order. Changing this list does not change the manager. */
    public ArrayList<ResponseUnit> getAllUnits() {
        ArrayList<ResponseUnit> result = new ArrayList<>(units.values());
        Collections.sort(result, new UnitIdComparator());
        return result;
    }

    /** Copy of all incidents (same objects) in ID order. */
    public ArrayList<Incident> getAllIncidents() {
        ArrayList<Incident> result = new ArrayList<>(incidents.values());
        Collections.sort(result, new IncidentIdComparator());
        return result;
    }

    // ------------------------------------------------------------------
    // 6. HashSet of distinct capabilities (names come from the objects)
    // ------------------------------------------------------------------

    public HashSet<String> getDistinctCapabilities() {
        HashSet<String> capabilities = new HashSet<>();
        for (ResponseUnit unit : units.values()) {
            capabilities.add(unit.getCapability());
        }
        return capabilities;
    }

    // ------------------------------------------------------------------
    // 7. sorted views - a new ArrayList is sorted, the HashMap is never touched
    // ------------------------------------------------------------------

    public ArrayList<ResponseUnit> getUnitsSortedByDistance() {
        ArrayList<ResponseUnit> sorted = new ArrayList<>(units.values());
        Collections.sort(sorted, new UnitDistanceComparator());
        return sorted;
    }

    public ArrayList<Incident> getIncidentsSortedByPriority() {
        ArrayList<Incident> sorted = new ArrayList<>(incidents.values());
        Collections.sort(sorted, new IncidentPriorityComparator());
        return sorted;
    }

    // ------------------------------------------------------------------
    // 8. dispatch - same polymorphic calls as Assignment 1
    // ------------------------------------------------------------------

    public ResponseUnit dispatchBestUnit(String incidentId) {
        Incident incident = findIncident(incidentId);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!"OPEN".equals(incident.getStatus())) throw new InvalidOperationException("Only OPEN incidents can be dispatched.");

        ResponseUnit best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (ResponseUnit unit : units.values()) {
            if (!unit.isAvailable()) continue;
            if (!unit.canHandle(incident)) continue;
            if (!unit.hasResourcesFor(incident)) continue;
            double score = unit.calculateDispatchScore(incident, policy);
            // lowest score wins; an exact tie goes to the smaller ID, so the result
            // does not depend on the order in which the HashMap hands units out
            if (best == null || score < bestScore ||
                    (score == bestScore && unit.getId().compareTo(best.getId()) < 0)) {
                best = unit;
                bestScore = score;
            }
        }
        if (best == null) throw new NoSuitableUnitException("No suitable available response unit for incident " + incident.getId());

        best.assignIncident(incident.getId());
        incident.assignUnit(best.getId());
        best.move(incident.getDistanceFromBase());
        return best;
    }

    public void displayDispatchCandidates(String incidentId) {
        Incident incident = findIncident(incidentId);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + incidentId);
        ResponseUnit best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        System.out.println("\nIncident: " + incident.getId());
        System.out.println("Description: " + incident.getDescription());
        System.out.println("Severity: " + incident.getSeverity());
        System.out.println("Dispatch candidates for incident " + incident.getId() + ":");
        for (ResponseUnit unit : getAllUnits()) { // ID order, so the trace reads the same every run
            if (!unit.isAvailable()) {
                System.out.println(unit.getId() + " REJECTED Currently assigned");
                continue;
            }
            if (!unit.canHandle(incident)) {
                System.out.println(unit.getId() + " REJECTED Capability mismatch");
                continue;
            }
            if (!unit.hasResourcesFor(incident)) {
                System.out.println(unit.getId() + " REJECTED Insufficient resources");
                continue;
            }
            double score = unit.calculateDispatchScore(incident, policy);
            System.out.printf("%s ELIGIBLE Score = %.2f%n", unit.getId(), score);
            if (best == null || score < bestScore ||
                    (score == bestScore && unit.getId().compareTo(best.getId()) < 0)) {
                best = unit;
                bestScore = score;
            }
        }
        System.out.println(best == null ? "Best candidate: NONE" : String.format("Best candidate: %s (Score = %.2f)", best.getId(), bestScore));
    }

    public void resolveIncident(String incidentId) {
        Incident incident = findIncident(incidentId);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!"ASSIGNED".equals(incident.getStatus())) throw new InvalidOperationException("Only ASSIGNED incidents can be resolved.");
        ResponseUnit unit = findUnit(incident.getAssignedUnitId());
        if (unit == null) throw new InvalidOperationException("Assigned response unit cannot be found.");

        unit.performWork(incident);
        unit.move(incident.getDistanceFromBase());
        unit.releaseIncident();
        unit.incrementCompletedIncidents();
        incident.resolve();
    }

    // ------------------------------------------------------------------
    // resource operations (capability interfaces, as in Assignment 1)
    // ------------------------------------------------------------------

    public void refuelAll(double amount) {
        for (ResponseUnit unit : units.values()) {
            if (unit instanceof FuelPowered) ((FuelPowered) unit).refuel(amount);
        }
    }

    public void rechargeAll(double amount) {
        for (ResponseUnit unit : units.values()) {
            if (unit instanceof BatteryPowered) ((BatteryPowered) unit).recharge(amount);
        }
    }

    public void refillAllWater(double amount) {
        for (ResponseUnit unit : units.values()) {
            if (unit instanceof WaterCarrier) ((WaterCarrier) unit).refillWater(amount);
        }
    }

    public void restockAllSupplies(int amount) {
        for (ResponseUnit unit : units.values()) {
            if (unit instanceof SupplyCarrier) ((SupplyCarrier) unit).loadSupplies(amount);
        }
    }

    // ------------------------------------------------------------------
    // 9. report - every number comes from the maps at the moment of asking
    // ------------------------------------------------------------------

    public String generateReport() {
        int available = 0, busy = 0;
        double totalDistance = 0;
        int totalCompleted = 0;
        ResponseUnit mostCompletedUnit = null;
        ResponseUnit farthestUnit = null;
        UnitDistanceComparator distanceOrder = new UnitDistanceComparator();
        for (ResponseUnit unit : units.values()) {
            if (unit.isAvailable()) available++; else busy++;
            totalDistance += unit.getTotalDistanceTravelled();
            totalCompleted += unit.getCompletedIncidents();
            if (mostCompletedUnit == null
                    || unit.getCompletedIncidents() > mostCompletedUnit.getCompletedIncidents()
                    || (unit.getCompletedIncidents() == mostCompletedUnit.getCompletedIncidents()
                        && unit.getId().compareTo(mostCompletedUnit.getId()) < 0)) {
                mostCompletedUnit = unit;
            }
            // the comparator already encodes "greatest distance, then smaller ID"
            if (farthestUnit == null || distanceOrder.compare(unit, farthestUnit) < 0) farthestUnit = unit;
        }

        int open = 0, assigned = 0, resolved = 0, unresolvedHigh = 0;
        Incident highestPriorityOpen = null;
        IncidentPriorityComparator priorityOrder = new IncidentPriorityComparator();
        for (Incident incident : incidents.values()) {
            if ("OPEN".equals(incident.getStatus())) {
                open++;
                if (highestPriorityOpen == null || priorityOrder.compare(incident, highestPriorityOpen) < 0) highestPriorityOpen = incident;
            } else if ("ASSIGNED".equals(incident.getStatus())) {
                assigned++;
            } else if ("RESOLVED".equals(incident.getStatus())) {
                resolved++;
            }
            if (!"RESOLVED".equals(incident.getStatus()) && incident.getSeverity() >= 4) unresolvedHigh++;
        }
        int unserviceable = countUnserviceableIncidents();

        ArrayList<String> capabilityNames = new ArrayList<>(getDistinctCapabilities());
        Collections.sort(capabilityNames);

        StringBuilder report = new StringBuilder();
        report.append("\n========== SYSTEM REPORT ==========\n");
        report.append("Total response units: ").append(units.size()).append('\n');
        report.append("Available response units: ").append(available).append('\n');
        report.append("Busy response units: ").append(busy).append('\n');
        report.append("Total incidents: ").append(incidents.size()).append('\n');
        report.append("OPEN incidents: ").append(open).append('\n');
        report.append("ASSIGNED incidents: ").append(assigned).append('\n');
        report.append("RESOLVED incidents: ").append(resolved).append('\n');
        report.append("Distinct response-unit capabilities: ").append(capabilityNames.size()).append(" ").append(capabilityNames).append('\n');
        report.append("Highest-priority OPEN incident: ")
                .append(highestPriorityOpen == null ? "NONE" : highestPriorityOpen.getId() + " (priority " + String.format("%.2f", highestPriorityOpen.getPriorityWeight()) + ")").append('\n');
        report.append("Response unit with greatest distance travelled: ")
                .append(farthestUnit == null ? "NONE" : farthestUnit.getId() + " (" + String.format("%.2f", farthestUnit.getTotalDistanceTravelled()) + " km)").append('\n');
        report.append(String.format("Total distance travelled: %.2f km%n", totalDistance));
        report.append("Total incidents completed: ").append(totalCompleted).append('\n');
        report.append("Unresolved severity-4/5 incidents: ").append(unresolvedHigh).append('\n');
        report.append("Unit with greatest completed incidents: ")
                .append(mostCompletedUnit == null ? "NONE" : mostCompletedUnit.getId() + " (" + mostCompletedUnit.getCompletedIncidents() + ")").append('\n');
        report.append("Currently unserviceable incidents: ").append(unserviceable).append('\n');
        report.append("===================================\n");
        return report.toString();
    }

    public void displayUnserviceableIncidents() {
        boolean found = false;
        System.out.println("\nCurrently Unserviceable Incidents");
        for (Incident incident : getAllIncidents()) {
            if (!"OPEN".equals(incident.getStatus())) continue;
            if (!hasCurrentlyServiceableUnit(incident)) {
                found = true;
                System.out.println(incident.getId() + " " + incident.getRequiredCapability() + " " + reasonForUnserviceable(incident));
            }
        }
        if (!found) System.out.println("None");
    }

    private int countUnserviceableIncidents() {
        int count = 0;
        for (Incident incident : incidents.values()) {
            if ("OPEN".equals(incident.getStatus()) && !hasCurrentlyServiceableUnit(incident)) count++;
        }
        return count;
    }

    private boolean hasCurrentlyServiceableUnit(Incident incident) {
        for (ResponseUnit unit : units.values()) {
            if (unit.isAvailable() && unit.canHandle(incident) && unit.hasResourcesFor(incident)) return true;
        }
        return false;
    }

    private String reasonForUnserviceable(Incident incident) {
        boolean capabilityExists = false;
        boolean resourceExists = false;
        for (ResponseUnit unit : units.values()) {
            if (!unit.isAvailable()) continue;
            if (unit.canHandle(incident)) {
                capabilityExists = true;
                if (unit.hasResourcesFor(incident)) resourceExists = true;
            }
        }
        if (!capabilityExists) return "No suitable available unit";
        if (!resourceExists) return "Insufficient resources";
        return "No suitable available unit";
    }

    // ------------------------------------------------------------------
    // listing / display helpers used by the CLI
    // ------------------------------------------------------------------

    public void listAllUnits() { printUnits(getAllUnits(), "No response units."); }

    public void listAvailableUnits() { printUnits(getAvailableUnits(), "No available response units."); }

    public void listAllIncidents() { printIncidents(getAllIncidents(), "No incidents."); }

    public void listIncidentsByStatus(String status) {
        printIncidents(getIncidentsByStatus(status), "No incidents with status " + status.trim().toUpperCase() + ".");
    }

    public void displayUnitsSortedByDistance() {
        System.out.println("Units by distance travelled (highest first, ties by ID):");
        printUnits(getUnitsSortedByDistance(), "No response units.");
    }

    public void displayIncidentsSortedByPriority() {
        System.out.println("Incidents by priority (highest first, then closer to base, then ID):");
        printIncidents(getIncidentsSortedByPriority(), "No incidents.");
    }

    public void displayDistinctCapabilities() {
        ArrayList<String> names = new ArrayList<>(getDistinctCapabilities());
        Collections.sort(names);
        System.out.println("Distinct capabilities (" + names.size() + "): " + (names.isEmpty() ? "none" : names.toString()));
    }

    private void printUnits(ArrayList<ResponseUnit> list, String emptyMessage) {
        if (list.isEmpty()) { System.out.println(emptyMessage); return; }
        for (ResponseUnit unit : list) unit.displayInfo();
    }

    private void printIncidents(ArrayList<Incident> list, String emptyMessage) {
        if (list.isEmpty()) { System.out.println(emptyMessage); return; }
        for (Incident incident : list) incident.displayInfo();
    }

    public DispatchPolicy getPolicy() { return policy; }
    public int getUnitCount() { return units.size(); }
    public int getIncidentCount() { return incidents.size(); }

    // ------------------------------------------------------------------
    // 10. persistence
    // ------------------------------------------------------------------

    public void saveState(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) throw new InvalidOperationException("File prefix cannot be empty.");
        prefix = prefix.trim();
        String unitFile = prefix + "_units.csv";
        String incidentFile = prefix + "_incidents.csv";
        String policyFile = prefix + "_policy.csv";
        try (BufferedWriter uw = new BufferedWriter(new FileWriter(unitFile));
             BufferedWriter iw = new BufferedWriter(new FileWriter(incidentFile));
             BufferedWriter pw = new BufferedWriter(new FileWriter(policyFile))) {
            uw.write(UNIT_HEADER); uw.newLine();
            // ID order only to make the files tidy; loading does not rely on it
            for (ResponseUnit unit : getAllUnits()) { uw.write(unitRecord(unit)); uw.newLine(); }
            iw.write(INCIDENT_HEADER); iw.newLine();
            for (Incident incident : getAllIncidents()) { iw.write(incidentRecord(incident)); iw.newLine(); }
            pw.write(POLICY_HEADER); pw.newLine();
            pw.write(policy.getLowFuelThreshold()+","+policy.getLowFuelPenalty()+","+policy.getLowBatteryThreshold()+","+policy.getLowBatteryPenalty()+","+policy.getLowWaterThreshold()+","+policy.getLowWaterPenalty()+","+policy.getLowSupplyThreshold()+","+policy.getLowSupplyPenalty());
            pw.newLine();
        } catch (IOException e) {
            throw new InvalidOperationException("Could not save state: " + e.getMessage());
        }
    }

    private String unitRecord(ResponseUnit u) {
        String fuel = "", battery = "", water = "", supplies = "", patients = "", equipment = "", traffic = "";
        if (u instanceof GroundResponseUnit) traffic = Double.toString(((GroundResponseUnit)u).getTrafficFactor());
        if (u instanceof FuelPowered) fuel = Double.toString(((FuelPowered)u).getFuelLevel());
        if (u instanceof BatteryPowered) battery = Double.toString(((BatteryPowered)u).getBatteryLevel());
        if (u instanceof WaterCarrier) water = Double.toString(((WaterCarrier)u).getWaterLevel());
        if (u instanceof SupplyCarrier) supplies = Integer.toString(((SupplyCarrier)u).getSupplyLevel());
        if (u instanceof PatientCarrier) patients = Integer.toString(((PatientCarrier)u).getCurrentPatients());
        if (u instanceof SecurityResponseUnit) equipment = Integer.toString(((SecurityResponseUnit)u).getEquipmentUnits());
        return csv(u.getClass().getSimpleName(), u.getId(), u.getName(), Double.toString(u.getMaxSpeed()), traffic,
                Double.toString(u.getTotalDistanceTravelled()), Boolean.toString(u.isAvailable()), nullToEmpty(u.getAssignedIncidentId()), Integer.toString(u.getCompletedIncidents()),
                fuel, battery, water, supplies, patients, equipment);
    }

    private String incidentRecord(Incident in) {
        String field1 = "", field2 = "";
        if (in instanceof MedicalIncident) { field1 = Integer.toString(((MedicalIncident)in).getPatientCount()); field2 = Integer.toString(((MedicalIncident)in).getCriticalPatients()); }
        else if (in instanceof FireIncident) { field1 = Double.toString(((FireIncident)in).getAffectedArea()); field2 = Boolean.toString(((FireIncident)in).hasHazardousMaterial()); }
        else if (in instanceof InfrastructureIncident) { field1 = Integer.toString(((InfrastructureIncident)in).getAffectedUsers()); field2 = Boolean.toString(((InfrastructureIncident)in).isCriticalService()); }
        else if (in instanceof SearchIncident) { field1 = Integer.toString(((SearchIncident)in).getMissingPersons()); field2 = Double.toString(((SearchIncident)in).getSearchArea()); }
        else if (in instanceof SecurityIncident) { field1 = Integer.toString(((SecurityIncident)in).getThreats()); field2 = Boolean.toString(((SecurityIncident)in).isHighRisk()); }
        return csv(in.getClass().getSimpleName(), in.getId(), in.getDescription(), Double.toString(in.getDistanceFromBase()), Integer.toString(in.getSeverity()), in.getStatus(), nullToEmpty(in.getAssignedUnitId()), field1, field2);
    }

    private static String csv(String... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) sb.append(',');
            String v = values[i] == null ? "" : values[i];
            sb.append('"').append(v.replace("\"", "\"\"")).append('"');
        }
        return sb.toString();
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }

    /**
     * Everything is read into NEW maps first. The live maps and the live policy are
     * replaced only if all three files were read and checked successfully, so a
     * missing file or a bad record leaves the running system exactly as it was.
     */
    public void loadState(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) throw new InvalidOperationException("File prefix cannot be empty.");
        prefix = prefix.trim();
        File unitFile = new File(prefix + "_units.csv");
        File incidentFile = new File(prefix + "_incidents.csv");
        File policyFile = new File(prefix + "_policy.csv");
        if (!unitFile.isFile()) throw new InvalidOperationException("State file not found: " + unitFile.getName());
        if (!incidentFile.isFile()) throw new InvalidOperationException("State file not found: " + incidentFile.getName());
        if (!policyFile.isFile()) throw new InvalidOperationException("State file not found: " + policyFile.getName());

        HashMap<String, ResponseUnit> loadedUnits = new HashMap<>();
        HashMap<String, Incident> loadedIncidents = new HashMap<>();
        DispatchPolicy loadedPolicy = readPolicy(policyFile);
        readUnits(unitFile, loadedUnits);
        readIncidents(incidentFile, loadedIncidents);
        validateAssignments(loadedUnits, loadedIncidents);

        this.units = loadedUnits;
        this.incidents = loadedIncidents;
        this.policy = loadedPolicy;
    }

    private void readUnits(File file, HashMap<String, ResponseUnit> target) {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            if (!UNIT_HEADER.equals(br.readLine())) throw new InvalidOperationException("Unexpected header in " + file.getName() + ".");
            String line;
            int lineNo = 1;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                ResponseUnit unit;
                try { unit = parseUnit(parseCsv(line)); }
                catch (RuntimeException ex) { throw new InvalidOperationException("Malformed unit record (" + file.getName() + ", line " + lineNo + "): " + ex.getMessage()); }
                if (target.containsKey(unit.getId())) throw new DuplicateIdException("Duplicate response-unit ID " + unit.getId() + " (" + file.getName() + ", line " + lineNo + ").");
                target.put(unit.getId(), unit);
            }
        } catch (IOException e) {
            throw new InvalidOperationException("Could not read " + file.getName() + ": " + e.getMessage());
        }
    }

    private void readIncidents(File file, HashMap<String, Incident> target) {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            if (!INCIDENT_HEADER.equals(br.readLine())) throw new InvalidOperationException("Unexpected header in " + file.getName() + ".");
            String line;
            int lineNo = 1;
            while ((line = br.readLine()) != null) {
                lineNo++;
                if (line.trim().isEmpty()) continue;
                Incident incident;
                try { incident = parseIncident(parseCsv(line)); }
                catch (RuntimeException ex) { throw new InvalidOperationException("Malformed incident record (" + file.getName() + ", line " + lineNo + "): " + ex.getMessage()); }
                if (target.containsKey(incident.getId())) throw new DuplicateIdException("Duplicate incident ID " + incident.getId() + " (" + file.getName() + ", line " + lineNo + ").");
                target.put(incident.getId(), incident);
            }
        } catch (IOException e) {
            throw new InvalidOperationException("Could not read " + file.getName() + ": " + e.getMessage());
        }
    }

    private DispatchPolicy readPolicy(File file) {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            if (!POLICY_HEADER.equals(br.readLine())) throw new InvalidOperationException("Unexpected header in " + file.getName() + ".");
            String line = br.readLine();
            if (line == null || line.trim().isEmpty()) throw new InvalidOperationException("Policy file contains no policy record.");
            String[] v = parseCsv(line);
            if (v.length != 8) throw new InvalidOperationException("Malformed policy record: expected 8 fields.");
            if (br.readLine() != null) throw new InvalidOperationException("Policy file contains extra records.");
            try {
                return new DispatchPolicy(num(v[0], "lowFuelThreshold"), num(v[1], "lowFuelPenalty"), num(v[2], "lowBatteryThreshold"), num(v[3], "lowBatteryPenalty"),
                        num(v[4], "lowWaterThreshold"), num(v[5], "lowWaterPenalty"), num(v[6], "lowSupplyThreshold"), num(v[7], "lowSupplyPenalty"));
            } catch (RuntimeException ex) {
                throw new InvalidOperationException("Malformed policy record: " + ex.getMessage());
            }
        } catch (IOException e) {
            throw new InvalidOperationException("Could not read " + file.getName() + ": " + e.getMessage());
        }
    }

    /** Checks that unit and incident records agree with each other (looked up by ID in the new maps). */
    private void validateAssignments(HashMap<String, ResponseUnit> unitMap, HashMap<String, Incident> incidentMap) {
        for (Incident incident : incidentMap.values()) {
            String assignedId = incident.getAssignedUnitId();
            if (assignedId == null) continue;
            ResponseUnit unit = unitMap.get(assignedId);
            if (unit == null) throw new InvalidOperationException("Incident " + incident.getId() + " references missing unit " + assignedId + ".");
            if ("ASSIGNED".equals(incident.getStatus())) {
                if (unit.isAvailable() || !incident.getId().equals(unit.getAssignedIncidentId())) {
                    throw new InvalidOperationException("Inconsistent ASSIGNED state for incident " + incident.getId() + ".");
                }
            }
        }
        for (ResponseUnit unit : unitMap.values()) {
            String assignedId = unit.getAssignedIncidentId();
            if (assignedId == null) continue;
            Incident incident = incidentMap.get(assignedId);
            if (incident == null || !"ASSIGNED".equals(incident.getStatus()) || !unit.getId().equals(incident.getAssignedUnitId())) {
                throw new InvalidOperationException("Inconsistent assignment for unit " + unit.getId() + ".");
            }
        }
    }

    // The type tag in the file decides which class to build; this is object CREATION
    // from text, not dispatch behaviour.
    private ResponseUnit parseUnit(String[] v) {
        if (v.length != 15) throw new InvalidOperationException("expected 15 fields but found " + v.length);
        String type = v[0];
        double maxSpeed = num(v[3], "maxSpeed");
        ResponseUnit u;
        if ("Ambulance".equals(type)) u = new Ambulance(v[1], v[2], maxSpeed, num(v[4], "trafficFactor"));
        else if ("FireEngine".equals(type)) u = new FireEngine(v[1], v[2], maxSpeed, num(v[4], "trafficFactor"));
        else if ("RepairVan".equals(type)) u = new RepairVan(v[1], v[2], maxSpeed, num(v[4], "trafficFactor"));
        else if ("SearchDrone".equals(type)) u = new SearchDrone(v[1], v[2], maxSpeed);
        else if ("SecurityResponseUnit".equals(type)) u = new SecurityResponseUnit(v[1], v[2], maxSpeed, num(v[4], "trafficFactor"));
        else if ("GroundResponseUnit".equals(type)) u = new GroundResponseUnit(v[1], v[2], maxSpeed, num(v[4], "trafficFactor"));
        else if ("ResponseUnit".equals(type)) u = new ResponseUnit(v[1], v[2], maxSpeed);
        else throw new InvalidOperationException("unknown response-unit type: " + type);
        u.restoreCommonState(num(v[5], "totalDistanceTravelled"), parseBooleanStrict(v[6], "available"), emptyToNull(v[7]), whole(v[8], "completedIncidents"));
        if (u instanceof Ambulance) ((Ambulance)u).restoreResources(num(v[9], "fuelLevel"), whole(v[13], "currentPatients"));
        else if (u instanceof FireEngine) ((FireEngine)u).restoreResources(num(v[9], "fuelLevel"), num(v[11], "waterLevel"));
        else if (u instanceof RepairVan) ((RepairVan)u).restoreResources(num(v[9], "fuelLevel"), whole(v[12], "supplyLevel"));
        else if (u instanceof SearchDrone) ((SearchDrone)u).restoreResources(num(v[10], "batteryLevel"));
        else if (u instanceof SecurityResponseUnit) ((SecurityResponseUnit)u).restoreResources(num(v[9], "fuelLevel"), whole(v[14], "equipmentUnits"));
        return u;
    }

    private Incident parseIncident(String[] v) {
        if (v.length != 9) throw new InvalidOperationException("expected 9 fields but found " + v.length);
        String type = v[0];
        Incident in;
        double distance = num(v[3], "distanceFromBase");
        int severity = whole(v[4], "severity");
        if ("MedicalIncident".equals(type)) in = new MedicalIncident(v[1], v[2], distance, severity, whole(v[7], "patientCount"), whole(v[8], "criticalPatients"));
        else if ("FireIncident".equals(type)) in = new FireIncident(v[1], v[2], distance, severity, num(v[7], "affectedArea"), parseBooleanStrict(v[8], "hazardousMaterial"));
        else if ("InfrastructureIncident".equals(type)) in = new InfrastructureIncident(v[1], v[2], distance, severity, whole(v[7], "affectedUsers"), parseBooleanStrict(v[8], "criticalService"));
        else if ("SearchIncident".equals(type)) in = new SearchIncident(v[1], v[2], distance, severity, whole(v[7], "missingPersons"), num(v[8], "searchArea"));
        else if ("SecurityIncident".equals(type)) in = new SecurityIncident(v[1], v[2], distance, severity, whole(v[7], "threats"), parseBooleanStrict(v[8], "highRisk"));
        else if ("Incident".equals(type)) in = new Incident(v[1], v[2], distance, severity);
        else throw new InvalidOperationException("unknown incident type: " + type);
        in.restoreState(v[5], emptyToNull(v[6]));
        return in;
    }

    private static String emptyToNull(String s) { return s == null || s.isEmpty() ? null : s; }

    private static boolean parseBooleanStrict(String s, String fieldName) {
        if ("true".equalsIgnoreCase(s)) return true;
        if ("false".equalsIgnoreCase(s)) return false;
        throw new InvalidOperationException("invalid boolean value for " + fieldName + ": \"" + s + "\"");
    }

    private static double num(String s, String fieldName) {
        if (s == null || s.trim().isEmpty()) throw new InvalidOperationException("missing value for " + fieldName);
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidOperationException("invalid number for " + fieldName + ": \"" + s + "\"");
        }
    }

    private static int whole(String s, String fieldName) {
        if (s == null || s.trim().isEmpty()) throw new InvalidOperationException("missing value for " + fieldName);
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidOperationException("invalid whole number for " + fieldName + ": \"" + s + "\"");
        }
    }

    private static String[] parseCsv(String line) {
        String[] temp = new String[32]; int count = 0; StringBuilder current = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { current.append('"'); i++; }
                else quoted = !quoted;
            } else if (c == ',' && !quoted) {
                if (count >= temp.length) throw new InvalidOperationException("record contains too many fields");
                temp[count++] = current.toString();
                current.setLength(0);
            }
            else current.append(c);
        }
        if (quoted) throw new InvalidOperationException("unmatched quote");
        if (count >= temp.length) throw new InvalidOperationException("record contains too many fields");
        temp[count++] = current.toString();
        String[] result = new String[count];
        for (int i = 0; i < count; i++) result[i] = temp[i];
        return result;
    }
}
