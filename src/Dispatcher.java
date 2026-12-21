import java.util.ArrayList;

// The control room. It owns the units, the shared water reserve and the credits, and it is the
// only class that moves units and spends water or credits. Each minute every unit proposes one
// action; the dispatcher checks it, pays for it and writes one line in the log.
public class Dispatcher {
    private final ArrayList<Unit> units = new ArrayList<>();
    private final ArrayList<String> log = new ArrayList<>();
    private int waterSupply, budget, waterUsed;

    // Three ground crews start at their own stations (centre, south-west, north-east);
    // the two aircraft wait at an airbase just past the south-east corner.
    public Dispatcher(Forest f, int waterSupply, int budget) {
        this.waterSupply = waterSupply;
        this.budget = budget;
        int last = f.getRows() - 1, lastCol = f.getCols() - 1;
        ArrayList<Cell> taken = new ArrayList<>();
        Cell centre = station(f, last / 2, lastCol / 2, taken);
        Cell southWest = station(f, last, 0, taken);
        Cell northEast = station(f, 0, lastCol, taken);
        if (centre != null) {
            units.add(new WaterCrew(1, centre.getRow(), centre.getCol()));
        }
        if (southWest != null) {
            units.add(new FirebreakCrew(2, southWest.getRow(), southWest.getCol()));
        }
        if (northEast != null) {
            units.add(new Volunteer(3, northEast.getRow(), northEast.getCol()));
        }
        Aircraft helicopter = new Helicopter(4), tanker = new AirTanker(5);
        helicopter.setBase(f.getRows(), f.getCols());
        tanker.setBase(f.getRows(), f.getCols());
        units.add(helicopter);
        units.add(tanker);
    }

    // The free soil cell nearest to (row, col) that a crew can walk out of (ties: first in row order).
    private static Cell station(Forest f, int row, int col, ArrayList<Cell> taken) {
        Cell best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int r = 0; r < f.getRows(); r++) {
            for (int c = 0; c < f.getCols(); c++) {
                Cell cell = f.get(r, c);
                int d = Math.abs(r - row) + Math.abs(c - col);
                if (cell.getGround() == Cell.SOIL && cell.getState() != Cell.BURNING && !taken.contains(cell)
                        && f.exits(cell) >= 2 && d < bestDistance) {
                    best = cell;
                    bestDistance = d;
                }
            }
        }
        if (best != null) {
            taken.add(best);
        }
        return best;
    }

    // One minute of dispatch. Returns the approved actions for the fire step.
    public ArrayList<Action> allocate(Forest f, Weather w) {
        log.clear();
        ArrayList<Action> approved = new ArrayList<>();
        boolean[][] reserved = new boolean[f.getRows()][f.getCols()]; // cells already claimed this minute
        for (Unit u : units) {
            u.tick(); // refills move on one minute
        }
        ArrayList<Cell> threats = rankThreats(f);
        for (Unit u : units) { // in id order
            if (u.isRefilling()) {
                log.add("REFILLING " + u + " busy, " + u.getRefillLeft() + " min left");
            } else if (u instanceof Volunteer && ((Volunteer) u).isResting()) {
                ((Volunteer) u).rest();
                log.add("REST " + u + " rests this minute");
            } else {
                Action proposal = u.turn(f, w, threats, reserved);
                Action ok = proposal == null ? null : commit(f, u, proposal, reserved);
                if (proposal == null) {
                    log.add(u.getReason() + " " + u);
                } else if (ok != null) {
                    approved.add(ok);
                }
            }
        }
        if (approved.isEmpty()) {
            log.add("HOLD no action approved");
        }
        return approved;
    }

    // Burning cells, the ones with the most burnable neighbours first (insertion sort, so ties
    // keep row order).
    private static ArrayList<Cell> rankThreats(Forest f) {
        ArrayList<Cell> list = new ArrayList<>();
        for (int r = 0; r < f.getRows(); r++) {
            for (int c = 0; c < f.getCols(); c++) {
                if (f.get(r, c).getState() == Cell.BURNING) {
                    list.add(f.get(r, c));
                }
            }
        }
        for (int i = 1; i < list.size(); i++) {
            Cell key = list.get(i);
            int j = i - 1;
            while (j >= 0 && f.burnableNeighbours(list.get(j)) < f.burnableNeighbours(key)) {
                list.set(j + 1, list.get(j));
                j--;
            }
            list.set(j + 1, key);
        }
        return list;
    }

    // Checks a proposal against the current map and pays for it. Returns null if refused.
    private Action commit(Forest f, Unit u, Action a, boolean[][] reserved) {
        if (a.kind.equals("MOVE") && !f.canEnter(u.here(f), f.get(a.row, a.col))) {
            log.add("NO_ROUTE " + u + " step to (" + a.row + "," + a.col + ") blocked");
            return null;
        } else if (a.kind.equals("MOVE") || a.kind.equals("FLY")) {
            u.moveTo(a.row, a.col);
            log.add(a.kind + " " + u + " to (" + a.row + "," + a.col + ")");
            return a;
        } else if (a.kind.equals("REFILL")) {
            int missing = u.getCapacity() - u.getWater();
            if (missing <= 0) {
                log.add("HOLD " + u + " tank already full");
                return null;
            } else if (waterSupply <= 0) {
                log.add("EMPTY " + u + " reserve is empty");
                return null;
            }
            int transfer = Math.min(missing, waterSupply);
            waterSupply -= transfer; // the reserve pays now
            u.startRefill(transfer); // the tank fills when the time is up
            log.add("REFILL " + u + " +" + transfer + " water in " + u.getRefillLeft() + " min, reserve " + waterSupply);
            return a;
        }
        ArrayList<Cell> targets = new ArrayList<>(); // WATER, DROP or BREAK: keep cells still valid
        for (Cell c : a.targets) {
            boolean valid = a.kind.equals("BREAK") ? c.canClear() : c.getState() == Cell.BURNING;
            if (valid && !reserved[c.getRow()][c.getCol()]) {
                targets.add(c);
            }
        }
        if (targets.isEmpty()) {
            log.add("RESERVED " + u + " target already taken");
            return null;
        } else if (u.getWater() < a.water) {
            log.add("WATER " + u + " needs " + a.water + " water, has " + u.getWater());
            return null;
        } else if (budget < a.cost) {
            log.add("BUDGET " + u + " needs " + a.cost + " credits, " + budget + " left");
            return null;
        }
        u.spendWater(a.water);
        budget -= a.cost;
        waterUsed += a.water;
        for (Cell c : targets) {
            reserved[c.getRow()][c.getCol()] = true; // nobody else pays for these cells
        }
        if (u instanceof Aircraft) {
            u.moveTo(a.row, a.col); // now over the drop
        }
        if (u instanceof Volunteer) {
            ((Volunteer) u).jobDone();
        }
        log.add(a.kind + " " + u + " on (" + a.row + "," + a.col + ") cells " + targets.size() + ", credits " + budget);
        return new Action(a.kind, a.unitId, a.row, a.col, a.water, a.cost, targets);
    }

    public ArrayList<Unit> getUnits() {
        return units;
    }

    public ArrayList<String> getLog() {
        return log;
    }

    public int getWaterSupply() {
        return waterSupply;
    }

    public int getBudget() {
        return budget;
    }

    public int getWaterUsed() {
        return waterUsed;
    }
}
