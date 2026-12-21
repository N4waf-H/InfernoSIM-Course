import java.util.ArrayList;

// A crew with saws: no water, clears one plant per minute so the fire has nothing to take.
public class FirebreakCrew extends Unit {
    public FirebreakCrew(int id, int row, int col) {
        super(id, "FirebreakCrew", row, col, 0, 0);
    }

    public Action turn(Forest f, Weather w, ArrayList<Cell> threats, boolean[][] reserved) {
        return breakTurn(f, threats, reserved);
    }
}
