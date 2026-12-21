import java.util.ArrayList;
import java.util.Random;

// M1. This is the only clock. The window and both reports call the same step method.
public class Simulation {
    // Starting resources include WATER for the shared reserve and CREDITS for the starting budget.
    // MAX_MINUTES sets the time cap. RESPONSE_MINUTE sets the batch dispatch minute.
    public static final int WATER = 30, CREDITS = 40, MAX_MINUTES = 120, RESPONSE_MINUTE = 4;
    public final Settings settings;
    public final Sky sky = new Sky();
    public final ArrayList<Minute> history = new ArrayList<>();
    private final Forest forest;
    private final Weather weather;
    private final Random fireDice;
    private final Cell start;
    private final Response response;
    private final Dispatcher dispatcher;
    private final ArrayList<String> log = new ArrayList<>();
    private ArrayList<Action> actions = new ArrayList<>();
    private int minute, newFlames, planted;
    private int affected = 1;

    // Interactive run. Both phases use the same seed for a fair comparison.
    public Simulation(Settings choices) {
        this(choices, "window");
    }

    // The map choice depends on the mode. Only the window uses the pond and a timed alarm.
    public Simulation(Settings choices, String mode) {
        choices.check();
        settings = choices.copy();
        int rows = settings.rows;
        int cols = settings.cols;
        long seed = settings.seed;
        int detection = 0;
        if (mode.equals("window")) {
            CourseForest map = new CourseForest(rows, cols, settings.terrain, seed);
            forest = map;
            start = map.chooseStart(settings.row, settings.col);
            detection = CourseForest.detectionMinute(seed);
        } else {
            forest = new Forest(rows, cols, settings.terrain, seed);
            start = firstBurnable();
        }

        start.ignite();
        weather = new Weather(seed, rows, cols, settings.storm, getStartRow(), getStartCol());
        fireDice = new Random(seed + 4);
        // The baseline phase has no crews. Simple mode sends jobs straight to Dispatcher.
        if (settings.phase == 1) {
            response = null;
            dispatcher = null;
        } else if (mode.equals("simple")) {
            response = null;
            dispatcher = new Dispatcher(forest, WATER, CREDITS);
        } else {
            response = new Response(forest, getStartRow(), getStartCol(), detection);
            dispatcher = response.dispatcher;
        }
        // The initial plant count includes the first burning plant.
        planted = forest.count(Cell.BURNING);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (forest.get(r, c).isBurnable()) planted++;
            }
        }
        saveMinute();
    }

    // Batch ignition starts at the first plant in row order.
    private Cell firstBurnable() {
        for (int r = 0; r < settings.rows; r++) {
            for (int c = 0; c < settings.cols; c++) {
                if (forest.get(r, c).isBurnable()) return forest.get(r, c);
            }
        }
        throw new IllegalArgumentException("No plants on this map.");
    }

    public void step() {
        step("", -1, -1, -1);
    }

    // Keep this order of events so crews can stop flames before they spread.
    public void step(String order, int id, int row, int col) {
        if (isFinished()) return;
        minute++;
        weather.next(minute);
        changeMoisture();
        if (response != null) {
            actions = response.step(minute, weather, order, id, row, col);
        } else if (dispatcher != null && minute >= RESPONSE_MINUTE) {
            actions = dispatcher.allocate(forest, weather);
        }
        spread();
        saveMinute();
    }

    // Only plants with fuel receive the moisture update from Weather.
    private void changeMoisture() {
        for (int r = 0; r < settings.rows; r++) {
            for (int c = 0; c < settings.cols; c++) {
                Plant plant = forest.get(r, c).getPlant();
                if (plant != null && plant.getFuel() > 0) {
                    plant.changeMoisture(weather.moistureChange());
                }
            }
        }
    }

    // Crews clear firebreaks or put out flames. Wet cells stay safe for this minute.
    private boolean[][] applyActions() {
        boolean[][] wet = new boolean[settings.rows][settings.cols];
        for (Action job : actions) {
            for (Cell cell : job.targets) {
                if (job.kind.equals("BREAK")) {
                    cell.clear();
                } else {
                    if (cell.getState() == Cell.BURNING) cell.extinguish();
                    wet[cell.getRow()][cell.getCol()] = true;
                }
            }
        }
        return wet;
    }

    // Keep four rolls per cell so both phases use the same numbers for each direction.
    private void spread() {
        boolean[][] wet = applyActions();
        boolean[][] catches = new boolean[settings.rows][settings.cols];
        ArrayList<Cell> flames = new ArrayList<>();
        for (int r = 0; r < settings.rows; r++) {
            for (int c = 0; c < settings.cols; c++) {
                Cell source = forest.get(r, c);
                boolean burning = source.getState() == Cell.BURNING;
                if (burning) flames.add(source);
                for (int d = 0; d < 4; d++) {
                    double roll = fireDice.nextDouble();
                    if (!burning) continue;
                    int row = r + Forest.DR[d];
                    int col = c + Forest.DC[d];
                    if (!forest.inBounds(row, col) || wet[row][col]) continue;
                    Cell next = forest.get(row, col);
                    if (next.isBurnable() && roll < chance(source, next, d)) {
                        catches[row][col] = true;
                    }
                }
            }
        }
        for (Cell flame : flames) flame.burn();
        lightNewFires(catches);
    }

    // Fresh flames start together and first use fuel in the next minute.
    private void lightNewFires(boolean[][] catches) {
        newFlames = 0;
        for (int r = 0; r < settings.rows; r++) {
            for (int c = 0; c < settings.cols; c++) {
                if (catches[r][c]) {
                    Cell cell = forest.get(r, c);
                    // Count each location once, even if it catches fire again.
                    if (!cell.isEverBurned()) affected++;
                    cell.ignite();
                    newFlames++;
                }
            }
        }
    }

    // The spread probability combines the next plant's chance with local wind and slope.
    public double chance(Cell from, Cell to, int direction) {
        double wind = weather.windFactor(from.getRow(), from.getCol(), Forest.DR[direction], Forest.DC[direction]);
        double chance = to.getPlant().ignitionChance() * wind * forest.slope(from, to);
        return Math.max(0, Math.min(1, chance));
    }

    // For the moisture reading on the plant card, reverse the formula in Plant.
    public double moisture(Cell cell) {
        Plant plant = cell.getPlant();
        if (plant == null || plant.baseChance() == 0) return 0;
        return 1 - plant.ignitionChance() / plant.baseChance();
    }

    // Save a history entry for the graph and report after each minute.
    private void saveMinute() {
        sky.read(weather);
        Minute sample = new Minute(this);
        history.add(sample);
        for (String line : sample.decisions) {
            // Skip waiting notices in the full decision log.
            if (!line.equals("WAIT") && !line.equals("NO_UNITS")) {
                log.add(String.format("%4d  %s", minute, line));
            }
        }
    }

    // Keep the stopping rules and stopReason in sync.
    public boolean isFinished() {
        return getActive() == 0 || minute >= MAX_MINUTES;
    }

    public String stopReason() {
        if (getActive() == 0) return "OUT";
        if (minute >= MAX_MINUTES) return "LIMIT";
        return "RUNNING";
    }

    public int getActive() { return forest.count(Cell.BURNING); }
    public int getAffected() { return affected; }
    public int getPlanted() { return planted; }
    public int getNewFlames() { return newFlames; }
    public int getMinute() { return minute; }
    public int getPhase() { return settings.phase; }
    public int getStartRow() { return start.getRow(); }
    public int getStartCol() { return start.getCol(); }
    public Forest getForest() { return forest; }
    public Weather getWeather() { return weather; }
    public Dispatcher getDispatcher() { return dispatcher; }
    public Response getResponse() { return response; }
    public ArrayList<String> getLog() { return log; }
    public ArrayList<Action> getActions() { return actions; }

    public String settings() {
        return "seed " + settings.seed + "  terrain " + Forest.TERRAINS[settings.terrain]
                + "  storm " + settings.storm + "  phase " + settings.phase
                + "  fire starts at (" + getStartRow() + "," + getStartCol() + ")";
    }
}
