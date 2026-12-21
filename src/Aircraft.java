import java.util.ArrayList;

// A water bomber. It waits at an airbase just off the map, flies a fixed number of cells per
// minute, drops only on flames within one minute of flight, and flies home to refill.
// While parked its position is (-1,-1) so the map does not draw it.
public abstract class Aircraft extends Unit {
    private final int speed, waterPerDrop, cost, radius; // radius 0 = one cell, 1 = a cross
    private int baseRow = -1, baseCol = -1;

    public Aircraft(int id, String name, int capacity, int refillTime, int speed, int waterPerDrop, int cost,
                    int radius) {
        super(id, name, -1, -1, capacity, refillTime);
        this.speed = speed;
        this.waterPerDrop = waterPerDrop;
        this.cost = cost;
        this.radius = radius;
    }

    public Action turn(Forest f, Weather w, ArrayList<Cell> threats, boolean[][] reserved) {
        if (getWater() < waterPerDrop) {
            return isParked() ? refill() : flyToward(f, baseRow, baseCol); // tanks fill only at the base
        }
        String firstReason = null;
        for (Cell cell : threats) { // most dangerous flame first
            String why = check(f, w, cell, reserved);
            if (why == null) {
                return canReach(cell) ? drop(f, w, cell, reserved) : flyToward(f, cell.getRow(), cell.getCol());
            }
            if (firstReason == null) {
                firstReason = why + " (" + cell.getRow() + "," + cell.getCol() + ")";
            }
        }
        reason = firstReason == null ? "HOLD" : firstReason;
        return null;
    }

    // The five checks, in order. Returns null when the drop is allowed.
    public String check(Forest f, Weather w, Cell cell, boolean[][] reserved) {
        if (cell.getState() != Cell.BURNING) {
            return "INVALID";
        } else if (reserved[cell.getRow()][cell.getCol()]) {
            return "RESERVED";
        } else if (!f.canDropAt(cell)) {
            return "TERRAIN";
        } else if (w.inStorm(cell.getRow(), cell.getCol())) {
            return "STORM";
        }
        return w.canFly(cell.getRow(), cell.getCol()) ? null : "WIND";
    }

    // The centre, plus (for a cross) each side neighbour that passes the same checks.
    private Action drop(Forest f, Weather w, Cell centre, boolean[][] reserved) {
        ArrayList<Cell> targets = Action.list(centre);
        for (int d = 0; radius == 1 && d < 4; d++) {
            int r = centre.getRow() + Forest.DR[d], c = centre.getCol() + Forest.DC[d];
            if (f.inBounds(r, c) && check(f, w, f.get(r, c), reserved) == null) {
                targets.add(f.get(r, c));
            }
        }
        return new Action("DROP", getId(), centre.getRow(), centre.getCol(), waterPerDrop, cost, targets);
    }

    // One minute of flight toward (r, c): lands on it if close enough, otherwise covers `speed`
    // cells, split between rows and columns, and stays over the map. Landing on the base parks it.
    private Action flyToward(Forest f, int r, int c) {
        int dr = r - fromRow(), dc = c - fromCol(), total = Math.abs(dr) + Math.abs(dc);
        int newRow = r, newCol = c;
        if (r == baseRow && c == baseCol && total <= speed) {
            newRow = -1; // parked again
            newCol = -1;
        } else if (total > speed) {
            int stepRows = (int) Math.round((double) dr * speed / total);
            int direction = dc == 0 ? 0 : dc / Math.abs(dc); // left -1, straight 0, right 1
            int stepCols = direction * (speed - Math.abs(stepRows));
            newRow = Math.max(0, Math.min(f.getRows() - 1, fromRow() + stepRows));
            newCol = Math.max(0, Math.min(f.getCols() - 1, fromCol() + stepCols));
        }
        return new Action("FLY", getId(), newRow, newCol, 0, 0, new ArrayList<Cell>());
    }

    public boolean canReach(Cell cell) {
        return minutesTo(cell.getRow(), cell.getCol()) <= 1;
    }

    public int minutesTo(int r, int c) {
        int d = Math.abs(fromRow() - r) + Math.abs(fromCol() - c);
        return (d + speed - 1) / speed; // rounded up
    }

    public void setBase(int r, int c) {
        baseRow = r;
        baseCol = c;
    }

    public boolean isParked() {
        return getRow() == -1 && getCol() == -1;
    }

    private int fromRow() { // where the next flight starts
        return isParked() ? baseRow : getRow();
    }

    private int fromCol() {
        return isParked() ? baseCol : getCol();
    }
}
