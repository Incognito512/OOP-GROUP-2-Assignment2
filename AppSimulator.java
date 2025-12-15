import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.atomic.AtomicInteger;

// =======================================================================
// Main Public Class (Entry Point)
// =======================================================================

public class AppSimulator {

    private final NetworkSimulator simulator;
    private final Scanner scanner;

    public AppSimulator() {
        this.simulator = new NetworkSimulator();
        this.scanner = new Scanner(System.in);
        // Initialize with default entities
        System.out.println("Initializing Mini 5G Network Simulator...");
        simulator.registerBaseStation(0, 0);
        simulator.registerBaseStation(50, 50);
        simulator.registerDevice("SmartPhone", 5, 5);
        simulator.registerDevice("IoT-Device", 45, 45);
        System.out.println("\nInitial setup complete. Ready for interaction.");
    }

    private void displayMenu() {
        System.out.println("\n" + "=".repeat(40));
        System.out.println("MINI 5G NETWORK SIMULATOR MENU");
        System.out.println("=".repeat(40));
        System.out.println("1. Register New Device (SmartPhone, IoT-Device, Drone)");
        System.out.println("2. Register New Base Station");
        System.out.println("3. Move Device (Trigger Handover)");
        System.out.println("4. Initiate Traffic (Data/Call Session)");
        System.out.println("5. Check Base Station Load");
        System.out.println("6. Display Full Network Status");
        System.out.println("7. Exit");
        System.out.println("-".repeat(40));
    }
    
    private double[] getLocationInput() {
        try {
            System.out.print("Enter location as 'x,y' (e.g., 10,25): ");
            String locStr = scanner.nextLine().trim();
            String[] parts = locStr.split(",");
            if (parts.length != 2) throw new NumberFormatException();
            double x = Double.parseDouble(parts[0].trim());
            double y = Double.parseDouble(parts[1].trim());
            return new double[]{x, y};
        } catch (NumberFormatException e) {
            System.out.println("Invalid location format. Please use 'x,y' with numbers.");
            return null;
        }
    }

    public void run() {
        while (true) {
            displayMenu();
            System.out.print("Enter your choice (1-7): ");
            String choice = scanner.nextLine().trim();
            
            try {
                switch (choice) {
                    case "1": 
                        System.out.print("Enter device type (SmartPhone/IoT-Device/Drone): ");
                        String devType = scanner.nextLine().trim();
                        double[] devLoc = getLocationInput();
                        if (devLoc != null) simulator.registerDevice(devType, devLoc[0], devLoc[1]);
                        break;
                        
                    case "2": 
                        double[] bsLoc = getLocationInput();
                        if (bsLoc != null) simulator.registerBaseStation(bsLoc[0], bsLoc[1]);
                        break;
                        
                    case "3": 
                        System.out.print("Enter Device ID to move (e.g., DEV-001): ");
                        String devIdMove = scanner.nextLine().trim().toUpperCase();
                        double[] newLoc = getLocationInput();
                        if (newLoc != null) simulator.moveDevice(devIdMove, newLoc[0], newLoc[1]);
                        break;
                        
                    case "4": 
                        System.out.print("Enter Device ID to initiate traffic: ");
                        String devIdTraffic = scanner.nextLine().trim().toUpperCase();
                        simulator.initiateTraffic(devIdTraffic);
                        break;
                        
                    case "5": 
                        System.out.print("Enter Base Station ID (e.g., BS-001) or leave blank for all: ");
                        String bsIdLoad = scanner.nextLine().trim().toUpperCase();
                        simulator.checkBsLoad(bsIdLoad.isEmpty() ? null : bsIdLoad);
                        break;
                        
                    case "6": 
                        simulator.listStatus();
                        break;
                        
                    case "7": 
                        System.out.println("\nShutting down Mini Network Simulator. Goodbye!");
                        scanner.close();
                        return;
                        
                    default:
                        System.out.println("Invalid choice. Please enter a number from 1 to 7.");
                }
            } catch (Exception e) {
                System.out.println("An unexpected error occurred: " + e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        new AppSimulator().run();
    }
}

// =======================================================================
// Network Entities (All supporting classes are non-public/package-private)
// =======================================================================

// Abstract Base Class
abstract class NetworkEntity {
    
    protected String id;
    protected double x;
    protected double y;

    public NetworkEntity(String id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public double getX() { return x; }
    public double getY() { return y; }

    public double calculateDistance(NetworkEntity other) {
        return Math.sqrt(Math.pow(this.x - other.x, 2) + Math.pow(this.y - other.y, 2));
    }

    public abstract void displayStatus();
}

// Base Station Implementation
class BaseStation extends NetworkEntity {

    private static final int MAX_CAPACITY = 10;
    private static final double MAX_RANGE = 20.0;
    private final Map<String, Device> connectedDevices;

    public BaseStation(String id, double x, double y) {
        super(id, x, y);
        this.connectedDevices = new HashMap<>();
    }

    public int getLoad() { return connectedDevices.size(); }
    public boolean isFull() { return getLoad() >= MAX_CAPACITY; }

    public boolean connectDevice(Device device) {
        if (isFull()) {
            System.out.printf("BS %s: Connection failed. Capacity reached (%d/%d).\n", id, getLoad(), MAX_CAPACITY);
            return false;
        }

        this.connectedDevices.put(device.getId(), device);
        System.out.printf("BS %s: Device %s connected. Load: %d/%d.\n", id, device.getId(), getLoad(), MAX_CAPACITY);
        return true;
    }

    public boolean disconnectDevice(String deviceId) {
        if (this.connectedDevices.containsKey(deviceId)) {
            this.connectedDevices.remove(deviceId);
            System.out.printf("BS %s: Device %s disconnected. Load: %d/%d.\n", id, deviceId, getLoad(), MAX_CAPACITY);
            return true;
        }
        return false;
    }

    public double calculateSignalStrength(Device device) {
        double distance = calculateDistance(device);

        if (distance > MAX_RANGE) return 0.0;

        double attenuation = distance * 2.0;
        double loadPenalty = ((double) getLoad() / MAX_CAPACITY) * 10.0;
        double baseSignal = 100.0;
        
        double signal = Math.max(0, baseSignal - attenuation - loadPenalty);
        return Math.round(signal * 100.0) / 100.0;
    }

    @Override
    public void displayStatus() {
        System.out.printf("--- Base Station %s ---\n", id);
        System.out.printf("  Location: (%.0f, %.0f)\n", x, y);
        System.out.printf("  Load: %d/%d (%.1f%%)\n", 
            getLoad(), MAX_CAPACITY, ((double) getLoad() / MAX_CAPACITY) * 100.0);
        System.out.print("  Connected Devices: ");
        if (connectedDevices.isEmpty()) {
            System.out.println("None");
        } else {
            System.out.println(String.join(", ", connectedDevices.keySet()));
        }
    }
}

// Abstract Device Class
abstract class Device extends NetworkEntity {

    private final String deviceType;
    private int batteryLevel;
    private String currentBsId;
    private double signalStrength;

    public Device(String id, double x, double y, String deviceType) {
        super(id, x, y);
        this.deviceType = deviceType;
        this.batteryLevel = 100;
        this.currentBsId = null;
        this.signalStrength = 0.0;
    }

    public String getDeviceType() { return deviceType; }
    public int getBatteryLevel() { return batteryLevel; }
    public String getCurrentBsId() { return currentBsId; }
    public double getSignalStrength() { return signalStrength; }

    public void setConnectionStatus(String bsId, double signal) {
        this.currentBsId = bsId;
        this.signalStrength = signal;
    }

    protected void consumeBattery(int amount) {
        this.batteryLevel = Math.max(0, this.batteryLevel - amount);
    }

    public void move(double newX, double newY) {
        this.x = newX;
        this.y = newY;
        consumeBattery(1);
        System.out.printf("Device %s moved to (%.0f, %.0f). Battery: %d%%\n", id, newX, newY, batteryLevel);
    }
    
    public abstract void connect(String bsId, double signal);
    public abstract String disconnect();
    public abstract void sendData();

    @Override
    public void displayStatus() {
        String status = (currentBsId != null) ? "Connected" : "Disconnected";
        String bsInfo = (currentBsId != null) ? 
            String.format("BS %s (Signal: %.2f%%)", currentBsId, signalStrength) : "None";

        System.out.printf("--- Device %s (%s) ---\n", id, deviceType);
        System.out.printf("  Location: (%.0f, %.0f)\n", x, y);
        System.out.printf("  Status: %s | Base Station: %s\n", status, bsInfo);
        System.out.printf("  Battery: %d%%\n", batteryLevel);
    }
}

// Concrete Device Subclasses
class SmartPhone extends Device {
    public SmartPhone(String id, double x, double y) { super(id, x, y, "SmartPhone"); }
    @Override public void connect(String bsId, double signal) {
        setConnectionStatus(bsId, signal);
        System.out.printf("SmartPhone %s successfully established an eMBB connection via BS %s.\n", id, bsId);
    }
    @Override public String disconnect() {
        String oldBs = getCurrentBsId();
        setConnectionStatus(null, 0.0);
        System.out.printf("SmartPhone %s disconnected from BS %s.\n", id, oldBs);
        return oldBs;
    }
    @Override public void sendData() {
        if (getBatteryLevel() <= 10) {
            System.out.printf("Error: SmartPhone %s cannot initiate transfer - Low battery (%d%%).\n", id, getBatteryLevel());
            return;
        }
        if (getCurrentBsId() == null) {
            System.out.printf("Error: SmartPhone %s cannot send data - Disconnected.\n", id);
            return;
        }
        consumeBattery(5);
        System.out.printf("SmartPhone %s initiating high-bandwidth 5G download/call. Battery: %d%%\n", id, getBatteryLevel());
    }
}

class IoTDevice extends Device {
    public IoTDevice(String id, double x, double y) { super(id, x, y, "IoT-Device"); }
    @Override public void connect(String bsId, double signal) {
        setConnectionStatus(bsId, signal);
        System.out.printf("🔌 IoT-Device %s established a mMTC connection via BS %s.\n", id, bsId);
    }
    @Override public String disconnect() {
        String oldBs = getCurrentBsId();
        setConnectionStatus(null, 0.0);
        System.out.printf("IoT-Device %s disconnected from BS %s.\n", id, oldBs);
        return oldBs;
    }
    @Override public void sendData() {
        if (getCurrentBsId() == null) {
            System.out.printf("Error: IoT-Device %s cannot send data - Disconnected.\n", id);
            return;
        }
        consumeBattery(1);
        System.out.printf("IoT-Device %s sending small status update (low power). Battery: %d%%\n", id, getBatteryLevel());
    }
}

class Drone extends Device {
    public Drone(String id, double x, double y) { super(id, x, y, "Drone"); }
    @Override public void connect(String bsId, double signal) {
        setConnectionStatus(bsId, signal);
        System.out.printf("Drone %s established a URLLC/aerial connection via BS %s.\n", id, bsId);
    }
    @Override public String disconnect() {
        String oldBs = getCurrentBsId();
        setConnectionStatus(null, 0.0);
        System.out.printf("Drone %s disconnected from BS %s.\n", id, oldBs);
        return oldBs;
    }
    @Override public void sendData() {
        if (getCurrentBsId() == null) {
            System.out.printf("Error: Drone %s cannot send data - Disconnected.\n", id);
            return;
        }
        consumeBattery(10);
        System.out.printf("Drone %s sending critical low-latency flight data. Battery: %d%%\n", id, getBatteryLevel());
    }
}

// =======================================================================
// Network Core / Simulator Logic
// =======================================================================

class NetworkSimulator {
    private final Map<String, Device> devices = new HashMap<>();
    private final Map<String, BaseStation> baseStations = new HashMap<>();
    private final AtomicInteger nextDeviceId = new AtomicInteger(1);
    private final AtomicInteger nextBsId = new AtomicInteger(1);
    private static final double MIN_SIGNAL_THRESHOLD = 20.0;

    public void registerBaseStation(double x, double y) {
        String bsId = String.format("BS-%03d", nextBsId.getAndIncrement());
        BaseStation newBs = new BaseStation(bsId, x, y);
        baseStations.put(bsId, newBs);
        System.out.printf("\nSuccessfully registered new Base Station: %s at (%.0f, %.0f).\n", bsId, x, y);
    }

    public void registerDevice(String deviceType, double x, double y) {
        Device newDevice = createDevice(deviceType, x, y);
        if (newDevice == null) return;
        
        devices.put(newDevice.getId(), newDevice);
        attemptConnectionOrHandover(newDevice);
        
        System.out.printf("\nSuccessfully registered new %s: %s at (%.0f, %.0f).\n", 
            deviceType, newDevice.getId(), x, y);
    }

    private Device createDevice(String type, double x, double y) {
        String id = String.format("DEV-%03d", nextDeviceId.getAndIncrement());
        switch (type.toLowerCase()) {
            case "smartphone": return new SmartPhone(id, x, y);
            case "iot-device": return new IoTDevice(id, x, y);
            case "drone": return new Drone(id, x, y);
            default:
                System.out.printf("Error: Invalid device type '%s'.\n", type);
                nextDeviceId.decrementAndGet();
                return null;
        }
    }

    private void attemptConnectionOrHandover(Device device) {
        if (device.getBatteryLevel() <= 0) {
            System.out.printf("Error Handling: Device %s is out of battery. Cannot connect/move.\n", device.getId());
            return;
        }

        BaseStation bestBs = null;
        double bestSignal = 0.0;

        for (BaseStation bs : baseStations.values()) {
            double signal = bs.calculateSignalStrength(device);
            if (signal > bestSignal) {
                if (bs.isFull() && !bs.getId().equals(device.getCurrentBsId())) {
                    System.out.printf("BS %s is full. Ignoring for initial connection/handover target.\n", bs.getId());
                    continue;
                }
                bestSignal = signal;
                bestBs = bs;
            }
        }
        
        if (bestBs != null && bestSignal >= MIN_SIGNAL_THRESHOLD) {
            if (bestBs.getId().equals(device.getCurrentBsId())) {
                device.setConnectionStatus(bestBs.getId(), bestSignal);
                return;
            }
            
            String oldBsId = device.getCurrentBsId();
            
            if (oldBsId != null) {
                // Handover
                System.out.printf("\nHANDOVER initiated for %s: %s -> %s!\n", device.getId(), oldBsId, bestBs.getId());
                BaseStation oldBs = baseStations.get(oldBsId);
                if (oldBs != null) {
                    oldBs.disconnectDevice(device.getId());
                }
            }
            
            bestBs.connectDevice(device);
            device.connect(bestBs.getId(), bestSignal);
            
        } else if (device.getCurrentBsId() != null) {
            // Forced DISCONNECTION
            System.out.printf("\nDevice %s: Signal dropped below threshold (%.2f%%). Forced disconnection.\n", 
                device.getId(), bestSignal);
            String oldBsId = device.disconnect();
            BaseStation oldBs = baseStations.get(oldBsId);
            if (oldBs != null) {
                oldBs.disconnectDevice(device.getId());
            }
        } else {
            // Out of range
            device.setConnectionStatus(null, 0.0);
            System.out.printf("Error Handling: Device %s is out of range of all base stations (Signal: %.2f%%).\n", 
                device.getId(), bestSignal);
        }
    }

    public void moveDevice(String deviceId, double newX, double newY) {
        Device device = devices.get(deviceId);
        if (device == null) {
            System.out.printf("Error: Device ID %s not found.\n", deviceId);
            return;
        }

        device.move(newX, newY);
        attemptConnectionOrHandover(device);
    }

    public void initiateTraffic(String deviceId) {
        Device device = devices.get(deviceId);
        if (device == null) {
            System.out.printf("Error: Device ID %s not found.\n", deviceId);
            return;
        }
        device.sendData(); 
    }
    
    public void checkBsLoad(String bsId) {
        if (bsId != null && !baseStations.containsKey(bsId)) {
            System.out.printf("Error: Base Station ID %s not found.\n", bsId);
            return;
        }
        
        System.out.println("\n--- Base Station Load Report ---");
        Map<String, BaseStation> stations = (bsId != null) ? 
            Map.of(bsId, baseStations.get(bsId)) : baseStations;

        for (BaseStation bs : stations.values()) {
            double loadPercent = ((double) bs.getLoad() / 10) * 100.0;
            System.out.printf("  %s @ (%.0f, %.0f): %d/10 (%.1f%%)\n", 
                bs.getId(), bs.getX(), bs.getY(), bs.getLoad(), loadPercent);
        }
        System.out.println("----------------------------------");
    }

    public void listStatus() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("         NETWORK WIDE STATUS REPORT");
        System.out.println("=".repeat(50));
        
        System.out.println("\n--- Base Stations ---");
        if (baseStations.isEmpty()) {
            System.out.println("No Base Stations registered.");
        } else {
            baseStations.values().forEach(BaseStation::displayStatus);
        }
            
        System.out.println("\n--- Devices ---");
        if (devices.isEmpty()) {
            System.out.println("No Devices registered.");
        } else {
            devices.values().forEach(Device::displayStatus);
        }
        System.out.println("=".repeat(50) + "\n");
    }
}