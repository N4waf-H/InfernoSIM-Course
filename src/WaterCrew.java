import java.util.ArrayList;

// A ground crew with a hose: 2 water, sprays one flame per minute, refills in 2 minutes.
public class WaterCrew extends Unit {
    public WaterCrew(int id, int row, int col) {
        super(id, "WaterCrew", row, col, 2, 2);
    }

    public Action turn(Forest f, Weather w, ArrayList<Cell> threats, boolean[][] reserved) {
        return getWater() < 1 ? refill() : waterTurn(f, threats, reserved);
    }
}
