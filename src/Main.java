import java.util.Scanner;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static DispatchManager manager = new DispatchManager();

    public static void main(String[] args) {
        boolean running = true;
        while (running) {
            printMenu();
            String choice = SCANNER.nextLine().trim();
            try {
                switch (choice) {
                    case "1": addUnit(); break;
                    case "2": manager.removeUnit(read("Unit ID to remove: ")); break;
                    case "3": addIncident(); break;
                    case "4": manager.removeIncident(read("Incident ID to remove: ")); break;
                    case "5": findUnit(); break;
                    case "6": findIncident(); break;
                    case "7": manager.listAllUnits(); break;
                    case "8": manager.listAllIncidents(); break;
                    case "9": manager.displayDispatchCandidates(read("Incident ID: ")); break;
                    case "10": System.out.println("Selected unit: " + manager.dispatchBestUnit(read("Incident ID: ")).getId()); break;
                    case "11": manager.resolveIncident(read("Incident ID: ")); break;
                    case "12": manager.refuelAll(readDouble("Amount to refuel: ")); break;
                    case "13": manager.rechargeAll(readDouble("Battery amount to recharge: ")); break;
                    case "14": manager.refillAllWater(readDouble("Water amount to refill: ")); break;
                    case "15": manager.restockAllSupplies(readInt("Supply units to restock: ")); break;
                    case "16": System.out.print(manager.generateReport()); break;
                    case "17": manager.displayUnserviceableIncidents(); break;
                    case "18": manager.saveState(read("File prefix: ")); System.out.println("State saved."); break;
                    case "19": manager.loadState(read("File prefix: ")); System.out.println("State loaded."); break;
                    case "20": running = false; break;
                    default: System.out.println("Invalid menu option. Please enter 1-20.");
                }
            } catch (RuntimeException ex) {
                System.out.println("ERROR: " + ex.getMessage());
            }
            if (running) System.out.println("\nPress Enter to continue...");
            if (running) SCANNER.nextLine();
        }
        System.out.println("Goodbye, Krishang.");
    }

    private static void printMenu() {
        System.out.println("\n================ EMERGENCY DISPATCH SYSTEM ================");
        System.out.println("1.  Add Response Unit");
        System.out.println("2.  Remove Response Unit");
        System.out.println("3.  Report New Incident");
        System.out.println("4.  Remove Incident");
        System.out.println("5.  Find Response Unit");
        System.out.println("6.  Find Incident");
        System.out.println("7.  List All Response Units");
        System.out.println("8.  List All Incidents");
        System.out.println("9.  Preview Dispatch Candidates");
        System.out.println("10. Dispatch Best Unit");
        System.out.println("11. Resolve Incident");
        System.out.println("12. Refuel Fuel-Powered Units");
        System.out.println("13. Recharge Battery-Powered Units");
        System.out.println("14. Refill Water Carriers");
        System.out.println("15. Restock Supply Carriers");
        System.out.println("16. Generate System Report");
        System.out.println("17. Display Unserviceable Incidents");
        System.out.println("18. Save State");
        System.out.println("19. Load State");
        System.out.println("20. Exit");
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
    private static String read(String prompt) { System.out.print(prompt); return SCANNER.nextLine().trim(); }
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
