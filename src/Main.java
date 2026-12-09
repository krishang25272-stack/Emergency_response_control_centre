import java.util.Scanner;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static DispatchManager manager = new DispatchManager();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = nextLine().trim();
            try {
                switch (choice) {
                    case "1": addUnit(); break;
                    case "2": manager.removeUnit(read("Unit ID to remove: ")); System.out.println("Unit removed."); break;
                    case "3": findUnit(); break;
                    case "4": addIncident(); break;
                    case "5": manager.removeIncident(read("Incident ID to remove: ")); System.out.println("Incident removed."); break;
                    case "6": findIncident(); break;
                    case "7": manager.listAllUnits(); break;
                    case "8": manager.listAvailableUnits(); break;
                    case "9": manager.listAllIncidents(); break;
                    case "10": listIncidentsByStatus(); break;
                    case "11": manager.displayDispatchCandidates(read("Incident ID: ")); break;
                    case "12": System.out.println("Selected unit: " + manager.dispatchBestUnit(read("Incident ID: ")).getId()); break;
                    case "13": manager.resolveIncident(read("Incident ID: ")); System.out.println("Incident resolved."); break;
                    case "14": manager.displayUnitsSortedByDistance(); break;
                    case "15": manager.displayIncidentsSortedByPriority(); break;
                    case "16": manager.displayDistinctCapabilities(); break;
                    case "17": System.out.print(manager.generateReport()); break;
                    case "18": manager.saveState(read("File prefix: ")); System.out.println("State saved."); break;
                    case "19": manager.loadState(read("File prefix: ")); System.out.println("State loaded."); break;
                    case "20": running = false; break;
                    case "21": manager.refuelAll(readDouble("Amount to refuel: ")); break;
                    case "22": manager.rechargeAll(readDouble("Battery amount to recharge: ")); break;
                    case "23": manager.refillAllWater(readDouble("Water amount to refill: ")); break;
                    case "24": manager.restockAllSupplies(readInt("Supply units to restock: ")); break;
                    case "25": manager.displayUnserviceableIncidents(); break;
                    default: System.out.println("Invalid menu option. Please enter 1-25.");
                }
            } catch (RuntimeException ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
            if (running) System.out.println("\nPress Enter to continue...");
            if (running) nextLine();
        }
        System.out.println("Goodbye, Krishang.");
    }

    private static void printMenu() {
        System.out.println("\n================ EMERGENCY DISPATCH SYSTEM ================");
        System.out.println("1.  Add Response Unit");
        System.out.println("2.  Remove Response Unit");
        System.out.println("3.  Find Response Unit");
        System.out.println("4.  Report Incident");
        System.out.println("5.  Remove Incident");
        System.out.println("6.  Find Incident");
        System.out.println("7.  List All Response Units");
        System.out.println("8.  List Available Response Units");
        System.out.println("9.  List All Incidents");
        System.out.println("10. List Incidents by Status");
        System.out.println("11. Preview Dispatch Candidates");
        System.out.println("12. Dispatch Incident");
        System.out.println("13. Resolve Incident");
        System.out.println("14. Display Units Sorted by Distance");
        System.out.println("15. Display Incidents Sorted by Priority");
        System.out.println("16. Display Distinct Capabilities");
        System.out.println("17. Generate System Report");
        System.out.println("18. Save State");
        System.out.println("19. Load State");
        System.out.println("20. Exit");
        System.out.println("--- extra (from Assignment 1) ---");
        System.out.println("21. Refuel Fuel-Powered Units");
        System.out.println("22. Recharge Battery-Powered Units");
        System.out.println("23. Refill Water Carriers");
        System.out.println("24. Restock Supply Carriers");
        System.out.println("25. Display Unserviceable Incidents");
        System.out.println("============================================================");
    }

    private static void addUnit() {
        String type = read("Unit type (AMBULANCE/FIRE_ENGINE/REPAIR_VAN/SEARCH_DRONE/SECURITY): ").toUpperCase();
        String id = read("ID: "); String name = read("Name: "); double speed = readDouble("Max speed: ");
        ResponseUnit unit;
        switch (type) {
            case "AMBULANCE": unit = new Ambulance(id, name, speed, readDouble("Traffic factor: ")); break;
            case "FIRE_ENGINE": unit = new FireEngine(id, name, speed, readDouble("Traffic factor: ")); break;
            case "REPAIR_VAN": unit = new RepairVan(id, name, speed, readDouble("Traffic factor: ")); break;
            case "SEARCH_DRONE": unit = new SearchDrone(id, name, speed); break;
            case "SECURITY": case "SECURITY_RESPONSE_UNIT": unit = new SecurityResponseUnit(id, name, speed, readDouble("Traffic factor: ")); break;
            default: throw new InvalidOperationException("Unsupported unit type.");
        }
        manager.addUnit(unit); System.out.println("Unit added.");
    }

    private static void addIncident() {
        String type = read("Incident type (MEDICAL/FIRE/INFRASTRUCTURE/SEARCH/SECURITY): ").toUpperCase();
        String id = read("ID: "); String description = read("Description: "); double distance = readDouble("Distance from base: "); int severity = readInt("Severity (1-5): ");
        Incident incident;
        switch (type) {
            case "MEDICAL": incident = new MedicalIncident(id, description, distance, severity, readInt("Patient count: "), readInt("Critical patients: ")); break;
            case "FIRE": incident = new FireIncident(id, description, distance, severity, readDouble("Affected area: "), readBoolean("Hazardous material? (y/n): ")); break;
            case "INFRASTRUCTURE": incident = new InfrastructureIncident(id, description, distance, severity, readInt("Affected users: "), readBoolean("Critical service? (y/n): ")); break;
            case "SEARCH": incident = new SearchIncident(id, description, distance, severity, readInt("Missing persons: "), readDouble("Search area: ")); break;
            case "SECURITY": incident = new SecurityIncident(id, description, distance, severity, readInt("Threats: "), readBoolean("High risk? (y/n): ")); break;
            default: throw new InvalidOperationException("Unsupported incident type.");
        }
        manager.addIncident(incident); System.out.println("Incident added.");
    }

    private static void findUnit() { ResponseUnit u = manager.findUnit(read("Unit ID: ")); if (u == null) System.out.println("Unit not found."); else u.displayInfo(); }
    private static void findIncident() { Incident i = manager.findIncident(read("Incident ID: ")); if (i == null) System.out.println("Incident not found."); else i.displayInfo(); }
    private static String read(String prompt) { System.out.print(prompt); return nextLine().trim(); }

    // ends the program quietly if the input stream is closed (instead of crashing)
    private static String nextLine() {
        if (!SCANNER.hasNextLine()) {
            System.out.println("\nInput ended. Goodbye, Krishang.");
            System.exit(0);
        }
        return SCANNER.nextLine();
    }

    private static void listIncidentsByStatus() {
        String status = read("Status (OPEN/ASSIGNED/RESOLVED): ").toUpperCase();
        if (!status.equals("OPEN") && !status.equals("ASSIGNED") && !status.equals("RESOLVED")) {
            throw new InvalidOperationException("Status must be OPEN, ASSIGNED or RESOLVED.");
        }
        manager.listIncidentsByStatus(status);
    }
    private static int readInt(String prompt) {
        String raw = read(prompt);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new InvalidOperationException("Enter a valid integer number.");
        }
    }

    private static double readDouble(String prompt) {
        String raw = read(prompt);
        try {
            double v = Double.parseDouble(raw);
            if (!Double.isFinite(v)) throw new InvalidOperationException("Enter a finite numeric value.");
            return v;
        } catch (NumberFormatException ex) {
            throw new InvalidOperationException("Enter a valid decimal number.");
        }
    }
    private static boolean readBoolean(String prompt) { String s = read(prompt).toLowerCase(); if (!s.equals("y") && !s.equals("n") && !s.equals("yes") && !s.equals("no")) throw new InvalidOperationException("Enter y/yes or n/no."); return s.equals("y") || s.equals("yes"); }
}
