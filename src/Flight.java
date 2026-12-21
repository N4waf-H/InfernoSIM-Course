import java.util.ArrayList;

// M1. One aircraft travels between its last drop and the nearest part of the pond.
public class Flight {
    // Set a positive helicopter speed in cells per minute.
    private static final int HELICOPTER_SPEED = 4;
    // Set a positive tanker flight speed in cells per minute.
    private static final int TANKER_SPEED = 5;
    // Wait this many minutes after ground dispatch for the helicopter launch.
    private static final int HELICOPTER_DELAY = 2;
    // The tanker launch delay also counts minutes from ground dispatch.
    private static final int TANKER_DELAY = 5;
    // Set the minutes between drops when the tank holds enough water for another pass.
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

    // Use the straight line between two cells, including diagonal travel.
    public static double distance(Cell a, Cell b) {
        int rows = a.getRow() - b.getRow();
        int cols = a.getCol() - b.getCol();
        return Math.sqrt(rows * rows + cols * cols);
    }

    // For equally close water pickup points, take the first in row order.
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

    // Round the trip duration up to a whole minute, with a minimum of one.
    private int travelTime() {
        return Math.max(1, (int) Math.ceil(distance(fire, pond) / speed));
    }

    // Announce the pond arrival time as soon as the aircraft turns back.
    private void returnToPond(int minute, ArrayList<String> events) {
        route = "To pond";
        depart = minute;
        arrive = depart + travelTime();
        events.add("RETURN U" + plane.getId() + " heading to pond, ETA minute " + arrive);
    }

    // Schedule the next departure one minute after the pond stop.
    private void leavePond(int minute) {
        route = "To fire";
        depart = minute + 1;
        arrive = depart + travelTime();
    }

    // A plane in transit cannot drop or refill.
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

        // A partial top-up waits for a free order if the tank still holds enough for a drop.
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

    // After a successful drop, turn for another pass or return to the nearest water.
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

    // Allow a drop request when the aircraft can reach the fire by next minute.
    public boolean canOrder(int minute) {
        return pond != null && !route.equals("To pond") && minute + 1 >= arrive;
    }

    // Show the flight status and minutes left in the response panel.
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

    // Move the picture along the flight path by the fraction of the trip completed.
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
