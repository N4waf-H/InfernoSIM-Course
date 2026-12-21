import java.util.ArrayList;

// M1. Convert one click into a job. A refused request still takes the unit's turn.
public class Order {
    public String kind;
    public int id;
    public String note = " (manual)";
    public final int row, col;

    public Order(String kind, int id, int row, int col) {
        this.kind = kind;
        this.id = id;
        this.row = row;
        this.col = col;
        if (kind == null || kind.equals("NONE")) cancel();
    }

    public void cancel() {
        kind = "";
        id = -1;
    }

    public void refill(int id) {
        kind = "REFILL";
        this.id = id;
    }

    private boolean known() {
        return kind.equals("MOVE") || kind.equals("REFILL") || kind.equals("WATER")
                || kind.equals("BREAK") || kind.equals("DROP");
    }

    // Move the selected unit to the front before M5 reserves targets for other units.
    public Action choose(Unit unit, ArrayList<Unit> ready, Forest forest,
                         Weather weather, int credits, ArrayList<String> log) {
        if (kind.isEmpty()) return null;
        if (unit == null || !known()) {
            log.add("INVALID request " + kind + " by unit " + id);
            return null;
        }
        if (!ready.remove(unit)) {
            log.add("INVALID U" + id + " cannot act this minute");
            return null;
        }

        Action job;
        if (kind.equals("REFILL")) {
            job = unit.refill();
        } else if (!forest.inBounds(row, col)) {
            log.add("INVALID U" + id + " (" + row + "," + col + ") is outside the map");
            return null;
        } else if (unit instanceof Aircraft) {
            job = drop((Aircraft) unit, forest, weather, credits, log);
            if (job == null) return fallback(ready, forest, log);
        } else {
            job = ground(unit, forest, log);
        }
        if (job != null) ready.add(0, unit);
        return job;
    }

    // Walking and fighting are separate jobs. A crew must be beside its target.
    private Action ground(Unit unit, Forest forest, ArrayList<String> log) {
        Cell target = forest.get(row, col);
        Cell here = unit.here(forest);
        String where = " (" + row + "," + col + ")";
        String problem = "INVALID U" + id;
        if (kind.equals("MOVE")) {
            if (forest.canEnter(here, target)) return unit.move(target);
            log.add(problem + " cannot step to" + where);
            return null;
        }
        boolean dig = kind.equals("BREAK");
        if (dig && unit instanceof WaterCrew) {
            log.add(problem + " cannot clear firebreaks");
        } else if (!dig && unit instanceof FirebreakCrew) {
            log.add(problem + " has no water");
        } else if (dig && (!target.canClear() || target == here)) {
            log.add(problem + where + " cannot become a firebreak");
        } else if (!dig && target.getState() != Cell.BURNING) {
            log.add(problem + where + " is not burning");
        } else {
            Cell step = unit.routeTo(forest, target);
            if (step == null) {
                log.add("NO_ROUTE " + DecisionLog.name(unit) + " to" + where);
            } else if (step != here) {
                return unit.move(step);
            } else {
                return new Action(dig ? "BREAK" : "WATER", id, row, col, dig ? 0 : 1, 1, Action.list(target));
            }
        }
        return null;
    }

    // Ask the aircraft to consider only the clicked flame, using all five M5 checks.
    private Action drop(Aircraft plane, Forest forest, Weather weather, int credits, ArrayList<String> log) {
        if (!kind.equals("DROP") && !kind.equals("WATER")) {
            log.add("INVALID U" + id + " aircraft can only DROP");
            return null;
        }
        Cell target = forest.get(row, col);
        boolean[][] reserved = new boolean[forest.getRows()][forest.getCols()];
        String reason = plane.check(forest, weather, target, reserved);
        if (reason != null) {
            log.add(reason + " " + plane + " (" + row + "," + col + ") refused");
            return null;
        }
        Action job = plane.turn(forest, weather, Action.list(target), reserved);
        if (job.cost > credits) {
            log.add("BUDGET " + plane + " needs " + job.cost + " credits, " + credits + " left");
            return null;
        }
        if (kind.equals("WATER")) {
            return new Action("DROP", id, row, col, job.water, job.cost, Action.list(target));
        }
        return job;
    }

    // A blocked flight gets one fallback. Find the first available crew with a route and water.
    private Action fallback(ArrayList<Unit> ready, Forest forest, ArrayList<String> log) {
        if (!kind.equals("DROP") && !kind.equals("WATER")) return null;
        if (forest.get(row, col).getState() != Cell.BURNING) return null;
        for (int i = 0; i < ready.size(); i++) {
            Unit crew = ready.get(i);
            if (crew instanceof Aircraft || crew.getWater() == 0) continue;
            if (crew.routeTo(forest, forest.get(row, col)) == null) continue;
            id = crew.getId();
            note = " (fallback)";
            ready.remove(i);
            ready.add(0, crew);
            return ground(crew, forest, log);
        }
        return null;
    }
}
