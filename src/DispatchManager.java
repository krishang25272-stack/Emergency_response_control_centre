import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class DispatchManager {
    private ResponseUnit[] units;
    private Incident[] incidents;
    private int unitCount;
    private int incidentCount;
    private DispatchPolicy policy;

    public DispatchManager() { this(50, 100, new DispatchPolicy()); }

    public DispatchManager(int unitCapacity, int incidentCapacity, DispatchPolicy policy) {
        if (unitCapacity <= 0 || incidentCapacity <= 0) throw new InvalidOperationException("Array capacities must be positive.");
        if (policy == null) throw new InvalidOperationException("Dispatch policy cannot be null.");
        units = new ResponseUnit[unitCapacity];
        incidents = new Incident[incidentCapacity];
        unitCount = 0;
        incidentCount = 0;
        this.policy = policy;
    }

    public void addUnit(ResponseUnit unit) {
        if (unit == null) throw new InvalidOperationException("Cannot add a null response unit.");
        if (unitCount >= units.length) throw new InvalidOperationException("Response-unit array is full.");
        if (findUnit(unit.getId()) != null) throw new DuplicateIdException("Duplicate response-unit ID: " + unit.getId());
        units[unitCount++] = unit;
    }

    public void addIncident(Incident incident) {
        if (incident == null) throw new InvalidOperationException("Cannot add a null incident.");
        if (incidentCount >= incidents.length) throw new InvalidOperationException("Incident array is full.");
        if (findIncident(incident.getId()) != null) throw new DuplicateIdException("Duplicate incident ID: " + incident.getId());
        incidents[incidentCount++] = incident;
    }

    public ResponseUnit findUnit(String id) {
        if (id == null) return null;
        for (int i = 0; i < unitCount; i++) if (units[i].getId().equals(id)) return units[i];
        return null;
    }

    public Incident findIncident(String id) {
        if (id == null) return null;
        for (int i = 0; i < incidentCount; i++) if (incidents[i].getId().equals(id)) return incidents[i];
        return null;
    }

    public void removeUnit(String id) {
        int index = indexOfUnit(id);
        if (index < 0) throw new InvalidOperationException("Response unit not found: " + id);
        ResponseUnit unit = units[index];
        if (!unit.isAvailable() || unit.getAssignedIncidentId() != null) throw new InvalidOperationException("Assigned response units cannot be removed.");
        for (int i = index; i < unitCount - 1; i++) units[i] = units[i + 1];
        units[--unitCount] = null;
    }

    public void removeIncident(String id) {
        int index = indexOfIncident(id);
        if (index < 0) throw new InvalidOperationException("Incident not found: " + id);
        if ("ASSIGNED".equals(incidents[index].getStatus())) throw new InvalidOperationException("Assigned incidents cannot be removed.");
        for (int i = index; i < incidentCount - 1; i++) incidents[i] = incidents[i + 1];
        incidents[--incidentCount] = null;
    }

    private int indexOfUnit(String id) {
        if (id == null) return -1;
        for (int i = 0; i < unitCount; i++) if (units[i].getId().equals(id)) return i;
        return -1;
    }

    private int indexOfIncident(String id) {
        if (id == null) return -1;
        for (int i = 0; i < incidentCount; i++) if (incidents[i].getId().equals(id)) return i;
        return -1;
    }

    public ResponseUnit dispatchBestUnit(String incidentId) {
        Incident incident = findIncident(incidentId);
        if (incident == null) throw new InvalidOperationException("Incident not found: " + incidentId);
        if (!"OPEN".equals(incident.getStatus())) throw new InvalidOperationException("Only OPEN incidents can be dispatched.");

        ResponseUnit best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
            if (!unit.isAvailable()) continue;
            if (!unit.canHandle(incident)) continue;
            if (!unit.hasResourcesFor(incident)) continue;
            double score = unit.calculateDispatchScore(incident, policy);
            if (best == null || score < bestScore ||
                    (score == bestScore && unit.getId().compareTo(best.getId()) < 0)) {
                best = unit;
                bestScore = score;
            }
        }
        if (best == null) throw new NoSuitableUnitException("No suitable available response unit for incident " + incidentId);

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
        System.out.println("Dispatch candidates for incident " + incidentId + ":");
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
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

    public void refuelAll(double amount) {
        for (int i = 0; i < unitCount; i++) {
            if (units[i] instanceof FuelPowered) ((FuelPowered) units[i]).refuel(amount);
        }
    }

    public void rechargeAll(double amount) {
        for (int i = 0; i < unitCount; i++) {
            if (units[i] instanceof BatteryPowered) ((BatteryPowered) units[i]).recharge(amount);
        }
    }

    public void refillAllWater(double amount) {
        for (int i = 0; i < unitCount; i++) {
            if (units[i] instanceof WaterCarrier) ((WaterCarrier) units[i]).refillWater(amount);
        }
    }

    public void restockAllSupplies(int amount) {
        for (int i = 0; i < unitCount; i++) {
            if (units[i] instanceof SupplyCarrier) ((SupplyCarrier) units[i]).loadSupplies(amount);
        }
    }

    public String generateReport() {
        int available = 0, busy = 0;
        double totalDistance = 0;
        int totalCompleted = 0;
        ResponseUnit mostCompletedUnit = null;
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
            if (unit.isAvailable()) available++; else busy++;
            totalDistance += unit.getTotalDistanceTravelled();
            totalCompleted += unit.getCompletedIncidents();
            if (mostCompletedUnit == null || unit.getCompletedIncidents() > mostCompletedUnit.getCompletedIncidents()) mostCompletedUnit = unit;
        }

        int open = 0, assigned = 0, resolved = 0, unresolvedHigh = 0;
        Incident highestPriorityOpen = null;
        for (int i = 0; i < incidentCount; i++) {
            Incident incident = incidents[i];
            if ("OPEN".equals(incident.getStatus())) {
                open++;
                if (highestPriorityOpen == null || incident.getPriorityWeight() > highestPriorityOpen.getPriorityWeight()) highestPriorityOpen = incident;
            } else if ("ASSIGNED".equals(incident.getStatus())) {
                assigned++;
            } else if ("RESOLVED".equals(incident.getStatus())) {
                resolved++;
            }
            if (!"RESOLVED".equals(incident.getStatus()) && incident.getSeverity() >= 4) unresolvedHigh++;
        }
        int unserviceable = countUnserviceableIncidents();

        StringBuilder report = new StringBuilder();
        report.append("\n========== SYSTEM REPORT ==========\n");
        report.append("Total response units: ").append(unitCount).append('\n');
        report.append("Available response units: ").append(available).append('\n');
        report.append("Busy response units: ").append(busy).append('\n');
        report.append(String.format("Total distance travelled: %.2f km%n", totalDistance));
        report.append("Total incidents completed: ").append(totalCompleted).append('\n');
        report.append("OPEN incidents: ").append(open).append('\n');
        report.append("ASSIGNED incidents: ").append(assigned).append('\n');
        report.append("RESOLVED incidents: ").append(resolved).append('\n');
        report.append("Unresolved severity-4/5 incidents: ").append(unresolvedHigh).append('\n');
        report.append("Unit with greatest completed incidents: ")
                .append(mostCompletedUnit == null ? "NONE" : mostCompletedUnit.getId() + " (" + mostCompletedUnit.getCompletedIncidents() + ")").append('\n');
        report.append("OPEN incident with greatest priority weight: ")
                .append(highestPriorityOpen == null ? "NONE" : highestPriorityOpen.getId() + " (" + String.format("%.2f", highestPriorityOpen.getPriorityWeight()) + ")").append('\n');
        report.append("Currently unserviceable incidents: ").append(unserviceable).append('\n');
        report.append("===================================\n");
        return report.toString();
    }

    public void displayUnserviceableIncidents() {
        boolean found = false;
        System.out.println("\nCurrently Unserviceable Incidents");
        for (int i = 0; i < incidentCount; i++) {
            Incident incident = incidents[i];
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
        for (int i = 0; i < incidentCount; i++) if ("OPEN".equals(incidents[i].getStatus()) && !hasCurrentlyServiceableUnit(incidents[i])) count++;
        return count;
    }

    private boolean hasCurrentlyServiceableUnit(Incident incident) {
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
            if (unit.isAvailable() && unit.canHandle(incident) && unit.hasResourcesFor(incident)) return true;
        }
        return false;
    }

    private String reasonForUnserviceable(Incident incident) {
        boolean capabilityExists = false;
        boolean resourceExists = false;
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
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

    public void listAllUnits() {
        if (unitCount == 0) { System.out.println("No response units."); return; }
        for (int i = 0; i < unitCount; i++) units[i].displayInfo();
    }

    public void listAllIncidents() {
        if (incidentCount == 0) { System.out.println("No incidents."); return; }
        for (int i = 0; i < incidentCount; i++) incidents[i].displayInfo();
    }

    public DispatchPolicy getPolicy() { return policy; }
    public int getUnitCount() { return unitCount; }
    public int getIncidentCount() { return incidentCount; }

    public void saveState(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) throw new InvalidOperationException("File prefix cannot be empty.");
        String unitFile = prefix + "_units.csv";
        String incidentFile = prefix + "_incidents.csv";
        String policyFile = prefix + "_policy.csv";
        try (BufferedWriter uw = new BufferedWriter(new FileWriter(unitFile));
             BufferedWriter iw = new BufferedWriter(new FileWriter(incidentFile));
             BufferedWriter pw = new BufferedWriter(new FileWriter(policyFile))) {
            uw.write("type,id,name,maxSpeed,trafficFactor,totalDistanceTravelled,available,assignedIncidentId,completedIncidents,fuelLevel,batteryLevel,waterLevel,supplyLevel,currentPatients,equipmentUnits"); uw.newLine();
            for (int i = 0; i < unitCount; i++) uw.write(unitRecord(units[i]) + "\n");
            iw.write("type,id,description,distanceFromBase,severity,status,assignedUnitId,field1,field2"); iw.newLine();
            for (int i = 0; i < incidentCount; i++) iw.write(incidentRecord(incidents[i]) + "\n");
            pw.write("lowFuelThreshold,lowFuelPenalty,lowBatteryThreshold,lowBatteryPenalty,lowWaterThreshold,lowWaterPenalty,lowSupplyThreshold,lowSupplyPenalty"); pw.newLine();
            pw.write(policy.getLowFuelThreshold()+","+policy.getLowFuelPenalty()+","+policy.getLowBatteryThreshold()+","+policy.getLowBatteryPenalty()+","+policy.getLowWaterThreshold()+","+policy.getLowWaterPenalty()+","+policy.getLowSupplyThreshold()+","+policy.getLowSupplyPenalty()); pw.newLine();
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

    public void loadState(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) throw new InvalidOperationException("File prefix cannot be empty.");
        clearState();
        File unitFile = new File(prefix + "_units.csv");
        File incidentFile = new File(prefix + "_incidents.csv");
        File policyFile = new File(prefix + "_policy.csv");
        if (!unitFile.isFile() || !incidentFile.isFile()) throw new InvalidOperationException("Required state files were not found.");
        if (!policyFile.isFile()) throw new InvalidOperationException("Required policy state file was not found.");
        try {
            loadPolicy(policyFile);
        } catch (IOException | RuntimeException e) {
            throw new InvalidOperationException("Could not load policy state: " + e.getMessage());
        }
        try (BufferedReader br = new BufferedReader(new FileReader(unitFile))) {
            String header = br.readLine();
            if (!"type,id,name,maxSpeed,trafficFactor,totalDistanceTravelled,available,assignedIncidentId,completedIncidents,fuelLevel,batteryLevel,waterLevel,supplyLevel,currentPatients,equipmentUnits".equals(header)) {
                throw new InvalidOperationException("Unexpected unit-file header.");
            }
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try { addUnit(parseUnit(parseCsv(line))); }
                catch (RuntimeException ex) { throw new InvalidOperationException("Malformed unit record: " + ex.getMessage()); }
            }
        } catch (IOException e) { throw new InvalidOperationException("Could not load unit state: " + e.getMessage()); }

        try (BufferedReader br = new BufferedReader(new FileReader(incidentFile))) {
            String header = br.readLine();
            if (!"type,id,description,distanceFromBase,severity,status,assignedUnitId,field1,field2".equals(header)) {
                throw new InvalidOperationException("Unexpected incident-file header.");
            }
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try { addIncident(parseIncident(parseCsv(line))); }
                catch (RuntimeException ex) { throw new InvalidOperationException("Malformed incident record: " + ex.getMessage()); }
            }
        } catch (IOException e) { throw new InvalidOperationException("Could not load incident state: " + e.getMessage()); }

        validateLoadedAssignments();
    }

    private void validateLoadedAssignments() {
        for (int i = 0; i < incidentCount; i++) {
            Incident incident = incidents[i];
            String assignedId = incident.getAssignedUnitId();
            if (assignedId == null) continue;
            ResponseUnit unit = findUnit(assignedId);
            if (unit == null) throw new InvalidOperationException("Incident " + incident.getId() + " references missing unit " + assignedId + ".");
            if ("ASSIGNED".equals(incident.getStatus())) {
                if (unit.isAvailable() || !incident.getId().equals(unit.getAssignedIncidentId())) {
                    throw new InvalidOperationException("Inconsistent ASSIGNED state for incident " + incident.getId() + ".");
                }
            }
        }
        for (int i = 0; i < unitCount; i++) {
            ResponseUnit unit = units[i];
            String assignedId = unit.getAssignedIncidentId();
            if (assignedId == null) continue;
            Incident incident = findIncident(assignedId);
            if (incident == null || !"ASSIGNED".equals(incident.getStatus()) || !unit.getId().equals(incident.getAssignedUnitId())) {
                throw new InvalidOperationException("Inconsistent assignment for unit " + unit.getId() + ".");
            }
        }
    }

    private void clearState() {
        for (int i = 0; i < unitCount; i++) units[i] = null;
        for (int i = 0; i < incidentCount; i++) incidents[i] = null;
        unitCount = 0; incidentCount = 0;
    }

    private void loadPolicy(File file) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String header = br.readLine();
            if (!"lowFuelThreshold,lowFuelPenalty,lowBatteryThreshold,lowBatteryPenalty,lowWaterThreshold,lowWaterPenalty,lowSupplyThreshold,lowSupplyPenalty".equals(header)) {
                throw new InvalidOperationException("Unexpected policy-file header.");
            }
            String line = br.readLine();
            if (line == null || line.trim().isEmpty()) throw new InvalidOperationException("Policy file contains no policy record.");
            String[] values = parseCsv(line);
            if (values.length != 8) throw new InvalidOperationException("Malformed policy record: expected 8 fields.");
            if (br.readLine() != null) throw new InvalidOperationException("Policy file contains extra records.");
            policy = new DispatchPolicy(Double.parseDouble(values[0]), Double.parseDouble(values[1]), Double.parseDouble(values[2]), Double.parseDouble(values[3]),
                    Double.parseDouble(values[4]), Double.parseDouble(values[5]), Double.parseDouble(values[6]), Double.parseDouble(values[7]));
        }
    }

    private ResponseUnit parseUnit(String[] v) {
        if (v.length != 15) throw new InvalidOperationException("Malformed unit record: expected 15 fields.");
        String type = v[0];
        double maxSpeed = Double.parseDouble(v[3]);
        ResponseUnit u;
        if ("Ambulance".equals(type)) u = new Ambulance(v[1], v[2], maxSpeed, Double.parseDouble(v[4]));
        else if ("FireEngine".equals(type)) u = new FireEngine(v[1], v[2], maxSpeed, Double.parseDouble(v[4]));
        else if ("RepairVan".equals(type)) u = new RepairVan(v[1], v[2], maxSpeed, Double.parseDouble(v[4]));
        else if ("SearchDrone".equals(type)) u = new SearchDrone(v[1], v[2], maxSpeed);
        else if ("SecurityResponseUnit".equals(type)) u = new SecurityResponseUnit(v[1], v[2], maxSpeed, Double.parseDouble(v[4]));
        else if ("GroundResponseUnit".equals(type)) u = new GroundResponseUnit(v[1], v[2], maxSpeed, Double.parseDouble(v[4]));
        else if ("ResponseUnit".equals(type)) u = new ResponseUnit(v[1], v[2], maxSpeed);
        else throw new InvalidOperationException("Unknown response-unit type: " + type);
        u.restoreCommonState(Double.parseDouble(v[5]), parseBooleanStrict(v[6], "available"), emptyToNull(v[7]), Integer.parseInt(v[8]));
        if (u instanceof Ambulance) ((Ambulance)u).restoreResources(requireDoubleField(v[9], "fuelLevel"), requireIntField(v[13], "currentPatients"));
        else if (u instanceof FireEngine) ((FireEngine)u).restoreResources(requireDoubleField(v[9], "fuelLevel"), requireDoubleField(v[11], "waterLevel"));
        else if (u instanceof RepairVan) ((RepairVan)u).restoreResources(requireDoubleField(v[9], "fuelLevel"), requireIntField(v[12], "supplyLevel"));
        else if (u instanceof SearchDrone) ((SearchDrone)u).restoreResources(requireDoubleField(v[10], "batteryLevel"));
        else if (u instanceof SecurityResponseUnit) ((SecurityResponseUnit)u).restoreResources(requireDoubleField(v[9], "fuelLevel"), requireIntField(v[14], "equipmentUnits"));
        return u;
    }

    private Incident parseIncident(String[] v) {
        if (v.length != 9) throw new InvalidOperationException("Malformed incident record: expected 9 fields.");
        String type = v[0];
        Incident in;
        double distance = Double.parseDouble(v[3]);
        int severity = Integer.parseInt(v[4]);
        if ("MedicalIncident".equals(type)) in = new MedicalIncident(v[1], v[2], distance, severity, Integer.parseInt(v[7]), Integer.parseInt(v[8]));
        else if ("FireIncident".equals(type)) in = new FireIncident(v[1], v[2], distance, severity, Double.parseDouble(v[7]), parseBooleanStrict(v[8], "hazardousMaterial"));
        else if ("InfrastructureIncident".equals(type)) in = new InfrastructureIncident(v[1], v[2], distance, severity, Integer.parseInt(v[7]), parseBooleanStrict(v[8], "criticalService"));
        else if ("SearchIncident".equals(type)) in = new SearchIncident(v[1], v[2], distance, severity, Integer.parseInt(v[7]), Double.parseDouble(v[8]));
        else if ("SecurityIncident".equals(type)) in = new SecurityIncident(v[1], v[2], distance, severity, Integer.parseInt(v[7]), parseBooleanStrict(v[8], "highRisk"));
        else if ("Incident".equals(type)) in = new Incident(v[1], v[2], distance, severity);
        else throw new InvalidOperationException("Unknown incident type: " + type);
        in.restoreState(v[5], emptyToNull(v[6]));
        return in;
    }

    private static String emptyToNull(String s) { return s == null || s.isEmpty() ? null : s; }
    private static boolean parseBooleanStrict(String s, String fieldName) {
        if ("true".equalsIgnoreCase(s)) return true;
        if ("false".equalsIgnoreCase(s)) return false;
        throw new InvalidOperationException("Invalid boolean value for " + fieldName + ": " + s);
    }

    private static double requireDoubleField(String s, String fieldName) {
        if (s == null || s.trim().isEmpty()) throw new InvalidOperationException("Missing saved field: " + fieldName);
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ex) {
            throw new InvalidOperationException("Invalid saved number for " + fieldName + ": " + s);
        }
    }

    private static int requireIntField(String s, String fieldName) {
        if (s == null || s.trim().isEmpty()) throw new InvalidOperationException("Missing saved field: " + fieldName);
        return Integer.parseInt(s);
    }

    private static String[] parseCsv(String line) {
        String[] temp = new String[32]; int count = 0; StringBuilder current = new StringBuilder(); boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { current.append('"'); i++; }
                else quoted = !quoted;
            } else if (c == ',' && !quoted) {
                if (count >= temp.length) throw new InvalidOperationException("CSV record contains too many fields.");
                temp[count++] = current.toString();
                current.setLength(0);
            }
            else current.append(c);
        }
        if (quoted) throw new InvalidOperationException("Malformed CSV record: unmatched quote.");
        if (count >= temp.length) throw new InvalidOperationException("CSV record contains too many fields.");
        temp[count++] = current.toString();
        String[] result = new String[count];
        for (int i = 0; i < count; i++) result[i] = temp[i];
        return result;
    }
}
