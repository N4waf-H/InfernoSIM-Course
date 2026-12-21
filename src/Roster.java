import java.util.ArrayList;

// M1. A unit follows the player's order if it has one, or uses its usual M5 turn.
// Each small subclass inherits the original tank, tools and automatic decisions.
public class Roster {
    public final ArrayList<Unit> units = new ArrayList<>();
    public Action manual;

    // Starting positions: the first three different patches of soil away from the fire.
    public Roster(Forest forest) {
        for (int r = 0; r < forest.getRows() && units.size() < 3; r++) {
            for (int c = 0; c < forest.getCols() && units.size() < 3; c++) {
                Cell cell = forest.get(r, c);
                if (cell.getGround() != Cell.SOIL || cell.getState() == Cell.BURNING) continue;
                if (units.isEmpty()) units.add(new Hose(r, c));
                else if (units.size() == 1) units.add(new Saws(r, c));
                else units.add(new Helper(r, c));
            }
        }

        // Aircraft numbers start at 4, even when a tiny map fits fewer than three crews.
        int id = 4;
        for (int i = 0; i < Response.HELICOPTERS; i++) units.add(new RescueHelicopter(id++));
        for (int i = 0; i < Response.TANKERS; i++) units.add(new RescueTanker(id++));
    }

    public Unit find(int id) {
        for (Unit unit : units) {
            if (unit.getId() == id) return unit;
        }
        return null;
    }

    private boolean hasOrder(Unit unit) {
        return manual != null && manual.unitId == unit.getId();
    }

    private class Hose extends WaterCrew {
        Hose(int row, int col) {
            super(1, row, col);
        }

        // Charge the same price for an automatic spray and a manual spray.
        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            Action job = hasOrder(this) ? manual : super.turn(f, w, fires, reserved);
            if (job == null || !job.kind.equals("WATER")) return job;
            return new Action("WATER", getId(), job.row, job.col, job.water, Response.WATER_CREW_COST, job.targets);
        }
    }

    private class Saws extends FirebreakCrew {
        Saws(int row, int col) {
            super(2, row, col);
        }

        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            if (hasOrder(this)) return manual;
            return super.turn(f, w, fires, reserved);
        }
    }

    class Helper extends Volunteer {
        boolean digging;

        Helper(int row, int col) {
            super(3, row, col);
        }

        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            // The report distinguishes a refused firebreak from a refused spray.
            Action job = hasOrder(this) ? manual : super.turn(f, w, fires, reserved);
            digging = job != null && job.kind.equals("BREAK");
            return job;
        }
    }

    // Flight already timed the trip from the pond. M5 still checks weather and terrain.
    private class RescueHelicopter extends Helicopter {
        RescueHelicopter(int id) {
            super(id);
        }

        public boolean canReach(Cell target) {
            return true;
        }

        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            if (hasOrder(this)) return manual;
            return super.turn(f, w, fires, reserved);
        }
    }

    private class RescueTanker extends AirTanker {
        RescueTanker(int id) {
            super(id);
        }

        public boolean canReach(Cell target) {
            return true;
        }

        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            if (hasOrder(this)) return manual;
            return super.turn(f, w, fires, reserved);
        }
    }
}
