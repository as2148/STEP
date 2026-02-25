import java.util.*;

public class ParkingLotOpenAddressing {

    private static class Spot {
        String licensePlate;
        long entryTime;
        Status status;

        Spot() {
            this.status = Status.EMPTY;
        }
    }

    private enum Status {
        EMPTY, OCCUPIED, DELETED
    }

    private final Spot[] table;
    private final int capacity;
    private int size = 0;
    private long totalProbes = 0;
    private long totalParks = 0;
    private final Map<Integer, Integer> hourlyEntries = new HashMap<>();

    public ParkingLotOpenAddressing(int capacity) {
        this.capacity = capacity;
        this.table = new Spot[capacity];
        for (int i = 0; i < capacity; i++) {
            table[i] = new Spot();
        }
    }

    private int hash(String licensePlate) {
        return Math.abs(licensePlate.hashCode()) % capacity;
    }

    public String parkVehicle(String licensePlate) {
        if (size >= capacity) return "Parking Full";

        int index = hash(licensePlate);
        int probes = 0;

        while (table[index].status == Status.OCCUPIED) {
            index = (index + 1) % capacity;
            probes++;
        }

        table[index].licensePlate = licensePlate;
        table[index].entryTime = System.currentTimeMillis();
        table[index].status = Status.OCCUPIED;

        size++;
        totalProbes += probes;
        totalParks++;

        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        hourlyEntries.put(hour, hourlyEntries.getOrDefault(hour, 0) + 1);

        return "Assigned spot #" + index + " (" + probes + " probes)";
    }

    public String exitVehicle(String licensePlate) {
        int index = hash(licensePlate);
        int probes = 0;

        while (table[index].status != Status.EMPTY) {
            if (table[index].status == Status.OCCUPIED &&
                    table[index].licensePlate.equals(licensePlate)) {

                long durationMillis = System.currentTimeMillis() - table[index].entryTime;
                double hours = durationMillis / (1000.0 * 60 * 60);
                double fee = Math.ceil(hours) * 5.0;

                table[index].status = Status.DELETED;
                table[index].licensePlate = null;
                size--;

                long mins = (long)(durationMillis / (1000 * 60));
                long h = mins / 60;
                long m = mins % 60;

                return "Spot #" + index + " freed, Duration: " +
                        h + "h " + m + "m, Fee: $" + String.format("%.2f", fee);
            }
            index = (index + 1) % capacity;
            probes++;
        }

        return "Vehicle not found";
    }

    public int findNearestAvailable() {
        for (int i = 0; i < capacity; i++) {
            if (table[i].status != Status.OCCUPIED) return i;
        }
        return -1;
    }

    public String getStatistics() {
        double occupancy = (size * 100.0) / capacity;
        double avgProbes = totalParks == 0 ? 0 : (double) totalProbes / totalParks;

        int peakHour = -1;
        int maxEntries = 0;
        for (Map.Entry<Integer, Integer> entry : hourlyEntries.entrySet()) {
            if (entry.getValue() > maxEntries) {
                maxEntries = entry.getValue();
                peakHour = entry.getKey();
            }
        }

        return "Occupancy: " + String.format("%.1f", occupancy) +
                "%, Avg Probes: " + String.format("%.2f", avgProbes) +
                ", Peak Hour: " + peakHour + "-" + (peakHour + 1);
    }

    public static void main(String[] args) throws InterruptedException {
        ParkingLotOpenAddressing lot = new ParkingLotOpenAddressing(500);

        System.out.println(lot.parkVehicle("ABC-1234"));
        System.out.println(lot.parkVehicle("ABC-1235"));
        System.out.println(lot.parkVehicle("XYZ-9999"));

        Thread.sleep(2000);

        System.out.println(lot.exitVehicle("ABC-1234"));
        System.out.println(lot.getStatistics());
    }
}