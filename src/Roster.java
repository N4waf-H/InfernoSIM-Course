import java.util.ArrayList;

// M1. A unit follows the player's order if it has one, or uses its usual M5 turn.
// Each subclass inherits its unit's tank, tools and automatic decisions.
public class Roster {
    public final ArrayList<Unit> units = new ArrayList<>();
    public Action manual;

    // Use the first three soil cells without fire as crew starting positions.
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

        // Start aircraft numbering at 4 even when a tiny map fits fewer than three crews.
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

    // Only the matching unit follows the player's order.
    private boolean hasOrder(Unit unit) {
        return manual != null && manual.unitId == unit.getId();
    }

    private class Hose extends WaterCrew {
        Hose(int row, int col) {
            super(1, row, col);
        }

        // Apply the same hose charge to automatic and manual sprays.
        public Action turn(Forest f, Weather w, ArrayList<Cell> fires, boolean[][] reserved) {
            Action job = hasOrder(this) ? manual : super.turn(f, w, fires, reserved);
            if (job == null || !job.kind.equals("WATER")) return job;
            return new Action("WATER", getId(), job.row, job.col, job.water, Response.WATER_CREW_COST, job.targets);
        }
    }

    // A firebreak request takes priority over the crew's automatic choice.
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
            // Record the volunteer task so the report can explain a refused firebreak.
            Action job = hasOrder(this) ? manual : super.turn(f, w, fires, reserved);
            digging = job != null && job.kind.equals("BREAK");
            return job;
        }
    }

    // Flight handles helicopter travel in the window, so M5 skips a second distance check.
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

    // The tanker pilot follows the requested order or lets M5 choose a target.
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
