import java.util.Random;

// M1. The menu fills in the choices for a window run.
public class Settings {
    public int phase = 2;
    public int terrain = 0;
    public String storm = "AUTO";
    public long seed;
    // These fields set the batch map dimensions. Menu sets the defaults shown on screen.
    public int rows = 30;
    public int cols = 30;
    // Two blank coordinates use -1 because row zero and column zero are valid.
    public int row = -1;
    public int col = -1;

    // Keep both map limits and the warning below in agreement.
    public void check() {
        if (rows < 1 || cols < 1 || rows > 80 || cols > 80) {
            throw new IllegalArgumentException("Choose a map between 1 and 80 rows and columns.");
        }
        if (row == -1 && col == -1) return;
        // Check the ignition bounds with row and column numbers that start at zero.
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IllegalArgumentException("Choose an ignition inside the map or leave both boxes empty.");
        }
    }

    // Carry over each setting so a replay keeps the same starting conditions.
    public Settings copy() {
        Settings other = new Settings();
        other.phase = phase;
        other.terrain = terrain;
        other.storm = storm;
        other.seed = seed;
        other.rows = rows;
        other.cols = cols;
        other.row = row;
        other.col = col;
        return other;
    }

    // New Run keeps every choice except the seed.
    public Settings fresh() {
        Settings other = copy();
        Random dice = new Random();
        do {
            // The random seed range starts at zero and stops just below this number.
            other.seed = dice.nextInt(1000000);
        } while (other.seed == seed);
        return other;
    }
}
