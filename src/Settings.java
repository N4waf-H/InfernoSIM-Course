import java.util.Random;

// M1. All the choices on the start screen. A blank ignition uses -1 for both coordinates.
public class Settings {
    public int phase = 2;
    public int terrain = 0;
    public String storm = "AUTO";
    public long seed;
    public int rows = 30;
    public int cols = 30;
    public int row = -1;
    public int col = -1;

    // Forest size limit and ignition checks. Rows and columns start at zero.
    public void check() {
        if (rows < 1 || cols < 1 || rows > 80 || cols > 80) {
            throw new IllegalArgumentException("Choose a map between 1 and 80 rows and columns.");
        }
        if (row == -1 && col == -1) return;
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IllegalArgumentException("Choose an ignition inside the map or leave both boxes empty.");
        }
    }

    // Keep the original choices for a comparison, replay or a fresh seed.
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

    // NEW RUN keeps the settings. Only the seed changes.
    public Settings fresh() {
        Settings other = copy();
        Random dice = new Random();
        do {
            other.seed = dice.nextInt(1000000);
        } while (other.seed == seed);
        return other;
    }
}
