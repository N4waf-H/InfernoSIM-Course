import java.util.ArrayList;

// M1. One aircraft travels between its last drop and the nearest part of the pond.
public class Flight {
    // Flight speed in cells per minute, and delays in minutes after ground dispatch.
    private static final int HELICOPTER_SPEED = 4;
    private static final int TANKER_SPEED = 5;
    private static final int HELICOPTER_DELAY = 2;
    private static final int TANKER_DELAY = 5;
    private static final int TURN_TIME = 2;

    public final Unit plane;
    private final int speed;
    private Cell fire, pond;
    private String route = "To fire";
    private int depart, arrive;
    private int waterPerDrop;

    public Flight(Unit plane, Cell fire, Cell pond, int groundMinute) {
        this.plane = plane;
        this.fire = fire;
        this.pond = pond;
        boolean tanker = plane instanceof AirTanker;
        speed = tanker ? TANKER_SPEED : HELICOPTER_SPEED;
        depart = groundMinute + (tanker ? TANKER_DELAY : HELICOPTER_DELAY);
        if (pond != null) arrive = depart + travelTime();
    }

    public static double distance(Cell a, Cell b) {
        int rows = a.getRow() - b.getRow();
        int cols = a.getCol() - b.getCol();
        return Math.sqrt(rows * rows + cols * cols);
    }

    // Scan in row order so ties always give the same landing spot.
    public static Cell nearestWater(Forest forest, Cell fire) {
        Cell best = null;
        for (int r = 0; r < forest.getRows(); r++) {
            for (int c = 0; c < forest.getCols(); c++) {
                Cell cell = forest.get(r, c);
                if (cell.getGround() != Cell.WATER) continue;
                if (best == null || distance(fire, cell) < distance(fire, best)) best = cell;
            }
        }
        return best;
    }

    private int travelTime() {
        return Math.max(1, (int) Math.ceil(distance(fire, pond) / speed));
    }

    private void returnToPond(int minute, ArrayList<String> events) {
        route = "To pond";
        depart = minute;
        arrive = depart + travelTime();
        events.add("RETURN U" + plane.getId() + " heading to pond, ETA minute " + arrive);
    }

    private void leavePond(int minute) {
        route = "To fire";
        depart = minute + 1;
        arrive = depart + travelTime();
    }

    // Decide before M5 spends any credits. A plane in transit cannot drop or refill.
    public boolean ready(int minute, int reserve, Order order, ArrayList<String> events) {
        if (pond == null) return false;
        int id = plane.getId();
        if (route.equals("To fire") && minute == depart) {
            events.add("FLIGHT U" + id + " left pond, ETA minute " + arrive);
        }
        if (minute < arrive) return false;

        if (!route.equals("To pond")) {
            if (order.id == id && order.kind.equals("REFILL") && reserve > 0
                    && plane.getWater() < plane.getCapacity()) {
                returnToPond(minute, events);
                order.cancel();
                return false;
            }
            return true;
        }

        // M5 automatically fills an empty tank. A partial top-up needs the manual turn.
        if (order.id == id) order.cancel();
        if (reserve == 0) {
            if (plane.getWater() >= waterPerDrop) leavePond(minute);
            return false;
        }
        if (plane.getWater() < waterPerDrop) return true;
        if (!order.kind.isEmpty()) return false;
        order.refill(id);
        return true;
    }

    // Start the next trip only after the drop or refill succeeds.
    public void finish(int minute, Action job, Forest forest, ArrayList<String> events) {
        if (job.kind.equals("DROP")) {
            fire = forest.get(job.row, job.col);
            pond = nearestWater(forest, fire);
            waterPerDrop = job.water;
            if (plane.getWater() < waterPerDrop) {
                returnToPond(minute, events);
            } else {
                route = "Turning";
                depart = minute;
                arrive = minute + TURN_TIME;
            }
        } else if (job.kind.equals("REFILL") && plane.getWater() >= waterPerDrop) {
            leavePond(minute);
        }
    }

    // A click queues a job for the next minute.
    public boolean canOrder(int minute) {
        return pond != null && !route.equals("To pond") && minute + 1 >= arrive;
    }

    public String status(int minute, int detection) {
        if (pond == null) return "No pond on map";
        if (minute == depart - 1) return "At pond";
        if (minute < detection) return "Awaiting report";
        int left = arrive - minute;
        if (minute < depart) return "Standby · ETA " + left + " min";
        if (minute < arrive) return route + " · " + left + " min";
        if (route.equals("To pond")) return "At pond";
        return "On station";
    }

    // Move the picture the same fraction along the row and the column.
    public double position(int minute, boolean row) {
        if (pond == null || minute < depart - 1) return -1;
        if (minute < depart) return row ? pond.getRow() : pond.getCol();
        Cell start = route.equals("To fire") ? pond : fire;
        Cell end = route.equals("To pond") ? pond : fire;
        double progress = Math.min(1, (double) (minute - depart) / (arrive - depart));
        int from = row ? start.getRow() : start.getCol();
        int to = row ? end.getRow() : end.getCol();
        return from + progress * (to - from);
    }
}
