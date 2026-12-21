import java.util.ArrayList;

// One job for one unit this minute: MOVE, FLY, REFILL, WATER, DROP or BREAK.
public class Action {
    public final String kind;
    public final int unitId, row, col, water, cost;
    public final ArrayList<Cell> targets; // cells the fire step must change (empty for MOVE, FLY, REFILL)

    public Action(String kind, int unitId, int row, int col, int water, int cost, ArrayList<Cell> targets) {
        this.kind = kind;
        this.unitId = unitId;
        this.row = row;
        this.col = col;
        this.water = water;
        this.cost = cost;
        this.targets = targets;
    }

    public static ArrayList<Cell> list(Cell cell) {
        ArrayList<Cell> one = new ArrayList<>();
        one.add(cell);
        return one;
    }
}
