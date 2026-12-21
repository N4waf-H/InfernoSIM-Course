import java.util.ArrayList;

// M1. Who can take a turn this minute? M5 still checks each job and pays for it.
public class Response {
    // Set the water crew's spray price in credits.
    public static final int WATER_CREW_COST = 1;

    // Set the helicopter count to zero to disable helicopters.
    public static final int HELICOPTERS = 1;
    // Increase the tanker count to send more airplanes.
    public static final int TANKERS = 1;
    // Allow this many minutes for crew preparation after the smoke report.
    public static final int MOBILIZE = 2;

    public final Dispatcher dispatcher;
    public final ArrayList<String> messages = new ArrayList<>();
    public final int groundMinute;
    public final double pondDistance;

    private final Forest forest;
    private final int detectionMinute;
    private final Roster team;
    private final ArrayList<Flight> flights = new ArrayList<>();
    private final ArrayList<String> events = new ArrayList<>();
    private int minute;

    // A zero detection minute selects the fixed dispatch time in Simulation for batch runs.
    public Response(Forest forest, int startRow, int startCol, int detectionMinute) {
        this.forest = forest;
        this.detectionMinute = detectionMinute;
        boolean batch = detectionMinute == 0;
        groundMinute = batch ? Simulation.RESPONSE_MINUTE : detectionMinute + MOBILIZE;
        dispatcher = new Dispatcher(forest, Simulation.WATER, Simulation.CREDITS);
        team = new Roster(forest);
        restoreRoster();

        // Measure the initial pond distance from the first flame to the nearest water.
        Cell fire = forest.get(startRow, startCol);
        Cell pond = batch ? null : Flight.nearestWater(forest, fire);
        pondDistance = pond == null ? -1 : Flight.distance(fire, pond);
        if (pondDistance == 1) messages.add("POND 1 cell from ignition");
        if (pondDistance > 1) messages.add(String.format("POND %.1f cells from ignition", pondDistance));

        for (Unit unit : team.units) {
            if (!batch && unit instanceof Aircraft) {
                flights.add(new Flight(unit, fire, pond, groundMinute));
            }
        }
    }

    // Only units on the ready list can take a turn this minute.
    public ArrayList<Action> step(int minute, Weather weather, String kind, int id, int row, int col) {
        this.minute = minute;
        messages.clear();
        events.clear();
        // Keep ALERT and DISPATCH first so RunScreen recognizes the dispatch notices.
        if (minute == detectionMinute) messages.add("ALERT Smoke reported. Ground crews mobilizing.");
        if (minute < groundMinute) return new ArrayList<>();
        if (minute == groundMinute && detectionMinute > 0) events.add("DISPATCH Ground crews deployed.");

        Order order = new Order(kind, id, row, col);
        ArrayList<Unit> ready = dispatcher.getUnits();
        ready.clear();
        int reserve = dispatcher.getWaterSupply();
        int credits = dispatcher.getBudget();
        for (Unit unit : team.units) {
            Flight flight = findFlight(unit);
            // A volunteer break lasts one turn, even if a player gives an order.
            if (unit instanceof Volunteer && ((Volunteer) unit).isResting()) {
                ((Volunteer) unit).rest();
                messages.add("REST U" + unit.getId() + " volunteer rests this minute");
            } else if (flight == null || flight.ready(minute, reserve, order, events)) {
                ready.add(unit);
            }
        }

        team.manual = order.choose(team.find(order.id), ready, forest, weather, credits, messages);
        ArrayList<Action> approved = dispatcher.allocate(forest, weather);
        for (Action job : approved) finish(job);
        DecisionLog.write(messages, dispatcher, approved, order, credits, reserve, forest.getCols());
        messages.addAll(events);
        restoreRoster();
        return approved;
    }

    // An approved refill takes one full turn, even for a large tank.
    private void finish(Action job) {
        Unit unit = team.find(job.unitId);
        if (job.kind.equals("REFILL")) {
            while (unit.isRefilling()) unit.tick();
        }
        if (unit instanceof Aircraft) {
            // Flight tracks the picture while M5 keeps the aircraft parked between jobs.
            unit.moveTo(-1, -1);
            Flight flight = findFlight(unit);
            if (flight != null) flight.finish(minute, job, forest, events);
        }
    }

    // Restore the full team so resting and traveling units stay on the list.
    private void restoreRoster() {
        team.manual = null;
        dispatcher.getUnits().clear();
        dispatcher.getUnits().addAll(team.units);
    }

    private Flight findFlight(Unit unit) {
        for (Flight flight : flights) {
            if (flight.plane == unit) return flight;
        }
        return null;
    }

    // Allow advance orders one minute before the ground crews arrive.
    public boolean canOrder(Unit unit) {
        if (minute + 1 < groundMinute) return false;
        Flight flight = findFlight(unit);
        return flight == null || flight.canOrder(minute);
    }

    // The crew status changes from standby to coordinates at dispatch.
    public String status(Unit unit) {
        Flight flight = findFlight(unit);
        if (flight != null) return flight.status(minute, detectionMinute);
        if (minute < groundMinute || unit instanceof Aircraft) return "standby";
        return "(" + unit.getRow() + "," + unit.getCol() + ")";
    }

    // A negative row hides the crew until dispatch.
    public double row(Unit unit) {
        if (minute < groundMinute) return -1;
        Flight flight = findFlight(unit);
        return flight == null ? unit.getRow() : flight.position(minute, true);
    }

    public double col(Unit unit) {
        if (minute < groundMinute) return -1;
        Flight flight = findFlight(unit);
        return flight == null ? unit.getCol() : flight.position(minute, false);
    }
}
