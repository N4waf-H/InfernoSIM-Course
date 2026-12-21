import java.util.ArrayList;

// M1. Check the player request before Dispatcher approves the job.
public class Order {
    public String kind;
    public int id;
    // If you rename the manual label, change the same text in RunScreen.nextMinute().
    public String note = " (manual)";
    public final int row, col;

    public Order(String kind, int id, int row, int col) {
        this.kind = kind;
        this.id = id;
        this.row = row;
        this.col = col;
        if (kind == null || kind.equals("NONE")) cancel();
    }

    // Clear both the job and its unit ID when canceling an order.
    public void cancel() {
        kind = "";
        id = -1;
    }

    // A pond refill uses the aircraft ID and needs no target coordinates.
    public void refill(int id) {
        kind = "REFILL";
        this.id = id;
    }

    // Reject names outside the allowed commands before taking a unit's turn.
    private boolean known() {
        return kind.equals("MOVE") || kind.equals("REFILL") || kind.equals("WATER")
                || kind.equals("BREAK") || kind.equals("DROP");
    }

    // A valid order gives its unit first choice of targets before other crews act.
    public Action choose(Unit unit, ArrayList<Unit> ready, Forest forest,
                         Weather weather, int credits, ArrayList<String> log) {
        if (kind.isEmpty()) return null;
        if (unit == null || !known()) {
            log.add("INVALID request " + kind + " by unit " + id);
            return null;
        }
        // Removing the unit from the list reserves its turn, even if a later check rejects the target.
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

    // A walking order moves one step. Spraying or clearing requires standing beside the target.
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
        // Check crew tools before deciding whether the target can be cleared or sprayed.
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

    // Run all five M5 checks on the chosen flame before requesting a drop.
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
        // Refuse an unaffordable drop before asking a ground crew to help.
        if (job.cost > credits) {
            log.add("BUDGET " + plane + " needs " + job.cost + " credits, " + credits + " left");
            return null;
        }
        if (kind.equals("WATER")) {
            return new Action("DROP", id, row, col, job.water, job.cost, Action.list(target));
        }
        return job;
    }

    // After a refused drop, try the first backup crew with water and a route.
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
