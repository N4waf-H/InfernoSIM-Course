import java.util.ArrayList;
import java.util.Random;

// M1. Start with the team's Forest, then group its water into one pond.
// The window, fire and crews all use the same new cells.
public class CourseForest extends Forest {
    // Pond size as a fraction of the map. 0.03 means 3 percent.
    private static final double MIN_POND = 0.03, MAX_POND = 0.05;
    private final Cell[][] land;
    private final long seed;

    public CourseForest(int rows, int cols, int terrain, long seed) {
        super(rows, cols, terrain, seed);
        this.seed = seed;
        land = new Cell[rows][cols];
        removeScatteredWater(terrain);
        makePond(new SeedDice(seed + 5));
        plantSoil(terrain);
    }

    // Fire detection time. Use a separate roll so tree placement cannot change it.
    public static int detectionMinute(long seed) {
        int earliest = 5, latest = 9;
        return earliest + new SeedDice(seed + 7).index(latest - earliest + 1);
    }

    // Ignition. A typed location wins. Two blank fields mean any plant.
    public Cell chooseStart(int row, int col) {
        if (row != -1 || col != -1) {
            if (!inBounds(row, col) || !get(row, col).isBurnable()) {
                throw new IllegalArgumentException("Choose a plant inside the forest for the starting fire.");
            }
            return get(row, col);
        }
        ArrayList<Cell> choices = new ArrayList<>();
        for (Cell[] line : land) {
            for (Cell cell : line) {
                if (cell.isBurnable()) choices.add(cell);
            }
        }
        if (choices.isEmpty()) {
            throw new IllegalArgumentException("This forest has no plants. Try another seed.");
        }
        return choices.get(new SeedDice(seed + 6).index(choices.size()));
    }

    // Turn old water into soil at the height of its original 3 by 3 patch.
    private void removeScatteredWater(int terrain) {
        for (int r = 0; r < getRows(); r++) {
            for (int c = 0; c < getCols(); c++) {
                Cell old = super.get(r, c);
                if (old.getGround() == Cell.WATER) {
                    int height = dryHeight(r - r % 3, c - c % 3, terrain);
                    old = new Cell(r, c, Cell.SOIL, height);
                }
                land[r][c] = old;
            }
        }
    }

    private int dryHeight(int top, int left, int terrain) {
        for (int r = top; r < top + 3 && r < getRows(); r++) {
            for (int c = left; c < left + 3 && c < getCols(); c++) {
                Cell cell = super.get(r, c);
                if (cell.getGround() != Cell.WATER) return cell.getHeight();
            }
        }
        return terrain == 2 ? 1 : 0;
    }

    // Reserve at least one soil cell on tiny maps.
    private void makePond(SeedDice dice) {
        int area = getRows() * getCols();
        int size = (int) Math.round(area * dice.decimal(MIN_POND, MAX_POND));
        ArrayList<Cell> rocks = new ArrayList<>();
        for (Cell[] line : land) {
            for (Cell cell : line) {
                if (cell.getGround() == Cell.ROCK) rocks.add(cell);
            }
        }
        int soil = area - rocks.size();
        if (area == 1 || soil == 0) return;
        if (soil == 1) {
            addWater(rocks.get(dice.index(rocks.size())));
            return;
        }
        growPond(dice, Math.max(1, Math.min(size, soil - 1)));
    }

    private void addWater(Cell cell) {
        int r = cell.getRow(), c = cell.getCol();
        land[r][c] = new Cell(r, c, Cell.WATER, 0);
    }

    // Pond location. Leave room for a bank near the edge of the forest.
    private int center(int length, double radius, SeedDice dice) {
        int margin = Math.min((length - 1) / 2, (int) Math.ceil(radius) + 1);
        return margin + dice.index(length - 2 * margin);
    }

    // Grow from the center, adding only neighbors that share a side.
    private void growPond(SeedDice dice, int size) {
        double radius = Math.sqrt(size / Math.PI);
        double stretch = dice.decimal(0.75, 1.35);
        int row = center(getRows(), radius / stretch, dice);
        int col = center(getCols(), radius * stretch, dice);
        double angle = dice.decimal(0, Math.PI);

        ArrayList<Cell> edge = new ArrayList<>();
        double[][] scores = new double[getRows()][getCols()];
        boolean[][] seen = new boolean[getRows()][getCols()];
        edge.add(get(row, col));
        seen[row][col] = true;
        for (int i = 0; i < size; i++) {
            Cell wet = takeClosest(edge, scores);
            addWater(wet);
            for (int d = 0; d < 4; d++) {
                int r = wet.getRow() + DR[d], c = wet.getCol() + DC[d];
                if (!inBounds(r, c) || seen[r][c]) continue;
                if (getRows() >= 3 && (r == 0 || r == getRows() - 1)) continue;
                if (getCols() >= 3 && (c == 0 || c == getCols() - 1)) continue;
                seen[r][c] = true;
                scores[r][c] = shoreDistance(c - col, r - row, angle, stretch) + dice.decimal(0, 0.75);
                edge.add(get(r, c));
            }
        }
    }

    // Rotate and stretch a circle, then bend its shoreline slightly.
    private double shoreDistance(int dx, int dy, double angle, double stretch) {
        double x = (dx * Math.cos(angle) - dy * Math.sin(angle)) / stretch;
        double y = (dx * Math.sin(angle) + dy * Math.cos(angle)) * stretch;
        double distance = Math.sqrt(x * x + y * y);
        double direction = Math.acos(x / distance);
        if (y < 0) direction = -direction;
        return distance * (1 + 0.13 * Math.sin(3 * direction + angle));
    }

    private Cell takeClosest(ArrayList<Cell> edge, double[][] scores) {
        Cell closest = edge.get(0);
        for (Cell cell : edge) {
            if (scores[cell.getRow()][cell.getCol()] < scores[closest.getRow()][closest.getCol()]) {
                closest = cell;
            }
        }
        edge.remove(closest);
        return closest;
    }

    // Repeat Forest's plant percentages in row order, skipping the new water.
    private void plantSoil(int terrain) {
        double[][] cuts = {{0.60, 0.85, 0.90}, {0.25, 0.60, 0.80}, {0.10, 0.30, 0.90}};
        Random plants = new Random(seed + 2);
        for (Cell[] line : land) {
            for (Cell cell : line) {
                if (cell.getGround() != Cell.SOIL) continue;
                double roll = plants.nextDouble();
                if (roll < cuts[terrain][0]) cell.setPlant(new Grass());
                else if (roll < cuts[terrain][1]) cell.setPlant(new Shrub());
                else if (roll < cuts[terrain][2]) cell.setPlant(new Pine());
                else cell.setPlant(new Oak());
            }
        }
    }

    // Forest stores its original cells privately, so look up the new ones here.
    public Cell get(int row, int col) {
        return land[row][col];
    }

    public int count(int state) {
        int total = 0;
        for (Cell[] line : land) {
            for (Cell cell : line) {
                if (cell.getState() == state) total++;
            }
        }
        return total;
    }

    public int burnableNeighbours(Cell cell) {
        int total = 0;
        for (int d = 0; d < 4; d++) {
            int r = cell.getRow() + DR[d], c = cell.getCol() + DC[d];
            if (inBounds(r, c) && get(r, c).isBurnable()) total++;
        }
        return total;
    }

    // Keep the team's route search. Each step checks the new terrain and fires.
    public boolean canEnter(Cell from, Cell to) {
        return super.canEnter(get(from.getRow(), from.getCol()), get(to.getRow(), to.getCol()));
    }

    public Cell nextStep(Cell start, Cell target) {
        Cell from = super.get(start.getRow(), start.getCol());
        Cell to = super.get(target.getRow(), target.getCol());
        Cell move = super.nextStep(from, to);
        if (move == null) return null;
        return get(move.getRow(), move.getCol());
    }
}
