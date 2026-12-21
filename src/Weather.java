import java.util.Random;

// Weather for one minute: temperature, humidity, rain, wind, and sometimes a tornado
// that drifts east across the map, swirls the wind and grounds aircraft.
public class Weather {
    public static final String[] DIRECTIONS = {"N", "E", "S", "W"};
    private static final double STORM_RADIUS = 2, STORM_STRENGTH = 8, FLIGHT_LIMIT = 12;
    private static final int STORM_MINUTES = 4, TEST_STORM_MINUTE = 4;

    private final Random rng;
    private final int rows, cols, fireRow, fireCol;
    private final String stormMode; // OFF, AUTO or TEST
    private double temperature = 30, humidity = 40, rain = 0, windSpeed = 5;
    private int windDir = 1; // starts blowing east
    private boolean stormOn, testStormUsed;
    private int stormRow, stormCol, stormStart;

    public Weather(long seed, int rows, int cols, String stormMode, int fireRow, int fireCol) {
        rng = new Random(seed + 3); // weather dice
        this.rows = rows;
        this.cols = cols;
        this.stormMode = stormMode;
        this.fireRow = fireRow;
        this.fireCol = fireCol;
    }

    // Moves the weather on by one minute (8 dice every minute, used or not).
    public void next(int minute) {
        int dT = rng.nextInt(5) - 2, dH = rng.nextInt(11) - 5, dV = rng.nextInt(5) - 2;
        double turn = rng.nextDouble(), wet = rng.nextDouble(), birth = rng.nextDouble();
        int newRow = rng.nextInt(rows), newCol = rng.nextInt(cols);
        temperature = clamp(temperature + dT, 10, 45);
        humidity = clamp(humidity + dH, 0, 100);
        windSpeed = clamp(windSpeed + dV, 0, 16);
        if (turn < 0.05) {
            windDir = (windDir + 3) % 4; // turns left
        } else if (turn < 0.10) {
            windDir = (windDir + 1) % 4; // turns right
        }
        rain = wet < 0.15 ? 1 : 0;
        if (stormOn) {
            stormCol++; // drifts one cell east
            stormOn = minute - stormStart < STORM_MINUTES && stormCol < cols;
        }
        if (!stormOn && stormMode.equals("AUTO") && birth < 0.02) {
            startStorm(minute, newRow, newCol);
        } else if (!stormOn && stormMode.equals("TEST") && !testStormUsed && minute == TEST_STORM_MINUTE) {
            testStormUsed = true;
            startStorm(minute, fireRow, fireCol); // a test storm right over the fire
        }
    }

    private void startStorm(int minute, int row, int col) {
        stormOn = true;
        stormStart = minute;
        stormRow = row;
        stormCol = col;
    }

    // Wind at a cell as {east, south}: the background wind plus the tornado's swirl.
    public double[] windAt(int r, int c) {
        double[] east = {0, windSpeed, 0, -windSpeed};
        double[] south = {-windSpeed, 0, windSpeed, 0};
        double[] wind = {east[windDir], south[windDir]};
        double x = c - stormCol, y = r - stormRow, d = Math.sqrt(x * x + y * y);
        if (stormOn && d > 0 && d < STORM_RADIUS) {
            double k = STORM_STRENGTH * (1 - d / STORM_RADIUS);
            wind[0] += -k * y / d;
            wind[1] += k * x / d;
        }
        return wind;
    }

    // Fire spreading from (r, c) one step (dr, dc): x1.5 with the wind, x0.5 against it.
    public double windFactor(int r, int c, int dr, int dc) {
        double[] wind = windAt(r, c);
        return clamp(1 + 0.10 * (wind[0] * dc + wind[1] * dr), 0.5, 1.5);
    }

    public double moistureChange() { // per minute: rain and humidity wet, heat dries
        return 0.12 * rain + 0.001 * (humidity - 50) - 0.002 * (temperature - 20);
    }

    public boolean inStorm(int r, int c) {
        double x = c - stormCol, y = r - stormRow;
        return stormOn && Math.sqrt(x * x + y * y) < STORM_RADIUS;
    }

    public boolean canFly(int r, int c) {
        double[] wind = windAt(r, c);
        double speed = Math.sqrt(wind[0] * wind[0] + wind[1] * wind[1]);
        return !inStorm(r, c) && speed < FLIGHT_LIMIT;
    }

    public boolean isStormOn() {
        return stormOn;
    }

    public String toString() {
        return String.format("%.0fC %.0f%% rain %.0f wind %.0f %s%s", temperature, humidity, rain, windSpeed,
                DIRECTIONS[windDir], stormOn ? " storm (" + stormRow + "," + stormCol + ")" : "");
    }

    private static double clamp(double v, double low, double high) {
        return Math.max(low, Math.min(high, v));
    }
}
