import java.util.ArrayList;

// What every firefighting unit has: an id, a position, a water tank and a refill that takes time.
// Units only propose actions; the Dispatcher checks them, pays for them and moves the units.
public abstract class Unit implements Firefighter {
    private static final int ROUTE_TRIES = 12; // flames tried before giving up this minute

    private final int id, capacity, refillTime;
    private final String name;
    private int row, col, water, refillLeft, incoming;
    protected String reason = "HOLD"; // why the last turn proposed nothing

    public Unit(int id, String name, int row, int col, int capacity, int refillTime) {
        this.id = id;
        this.name = name;
        this.row = row;
        this.col = col;
        this.capacity = capacity;
        this.water = capacity; // starts full
        this.refillTime = refillTime;
    }

    public Action move(Cell next) {
        return new Action("MOVE", id, next.getRow(), next.getCol(), 0, 0, new ArrayList<Cell>());
    }

    public Action refill() {
        return new Action("REFILL", id, row, col, capacity - water, 0, new ArrayList<Cell>());
    }

    public Cell here(Forest f) {
        return f.get(row, col);
    }

    // The cell to step to next, this cell if already beside the target, or null if unreachable.
    public Cell routeTo(Forest f, Cell target) {
        Cell here = here(f), next = f.nextStep(here, target);
        if (next == null || next == here) {
            return next;
        }
        return f.canEnter(here, next) ? next : null;
    }

    // Water crews and volunteers: walk to the worst flame they can reach, then spray it.
    protected Action waterTurn(Forest f, ArrayList<Cell> threats, boolean[][] reserved) {
        int tries = 0;
        for (Cell target : threats) {
            if (reserved[target.getRow()][target.getCol()]) {
                continue; // another unit took it
            }
            if (tries++ >= ROUTE_TRIES) {
                break;
            }
            Cell step = routeTo(f, target);
            if (step == here(f)) {
                return new Action("WATER", id, target.getRow(), target.getCol(), 1, 1, Action.list(target));
            } else if (step != null) {
                return move(step);
            }
        }
        reason = threats.isEmpty() ? "HOLD" : "NO_ROUTE";
        return null;
    }

    // Firebreak crews and volunteers: clear a plant next to a flame before it catches.
    protected Action breakTurn(Forest f, ArrayList<Cell> threats, boolean[][] reserved) {
        Cell here = here(f);
        int tries = 0;
        for (Cell threat : threats) {
            for (int d = 0; d < 4; d++) {
                int r = threat.getRow() + Forest.DR[d], c = threat.getCol() + Forest.DC[d];
                if (!f.inBounds(r, c) || f.get(r, c) == here || !f.get(r, c).canClear() || reserved[r][c]) {
                    continue;
                }
                if (tries++ >= ROUTE_TRIES) {
                    reason = "NO_ROUTE";
                    return null;
                }
                Cell step = routeTo(f, f.get(r, c));
                if (step == here) {
                    return new Action("BREAK", id, r, c, 0, 1, Action.list(f.get(r, c)));
                } else if (step != null) {
                    return move(step);
                }
            }
        }
        reason = threats.isEmpty() ? "HOLD" : "NO_ROUTE";
        return null;
    }

    public void moveTo(int r, int c) {
        row = r;
        col = c;
    }

    public void spendWater(int amount) {
        water -= amount;
    }

    public void startRefill(int amount) { // the water arrives when the refill time is up
        refillLeft = Math.max(1, refillTime);
        incoming = amount;
    }

    public void tick() { // one minute of a refill in progress
        if (refillLeft > 0 && --refillLeft == 0) {
            water = Math.min(capacity, water + incoming);
            incoming = 0;
        }
    }

    public boolean isRefilling() {
        return refillLeft > 0;
    }

    public int getRefillLeft() {
        return refillLeft;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getWater() {
        return water;
    }

    public int getCapacity() {
        return capacity;
    }

    public String getReason() {
        return reason;
    }

    public String toString() {
        return "U" + id + " " + name;
    }
}
