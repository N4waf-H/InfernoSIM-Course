import java.util.Random;

// The map: a grid of cells built from a seed. It also answers "can a crew walk here?" and
// finds the first step of the shortest walk to a target (breadth-first search).
public class Forest {
    public static final String[] TERRAINS = {"PLAINS", "HILLS", "MOUNTAINS"};
    public static final int[] DR = {-1, 0, 1, 0}; // north, east, south, west
    public static final int[] DC = {0, 1, 0, -1};
    private static final double[] SOIL_CUT = {0.90, 0.75, 0.60}; // per terrain: share of soil
    private static final double[] ROCK_CUT = {0.95, 0.90, 0.90}; // soil + rock, the rest is water
    private static final int[] MIN_HEIGHT = {0, 0, 1};
    private static final int[] MAX_HEIGHT = {0, 2, 3};
    private static final double[][] PLANT_CUT = {{0.60, 0.85, 0.90}, {0.25, 0.60, 0.80}, {0.10, 0.30, 0.90}};

    private final int rows, cols;
    private final Cell[][] cells;

    public Forest(int rows, int cols, int terrain, long seed) {
        this.rows = rows;
        this.cols = cols;
        cells = new Cell[rows][cols];
        Random rng = new Random(seed + 1); // terrain dice
        int[][] patch = new int[(rows + 2) / 3][(cols + 2) / 3]; // heights come in 3 by 3 patches
        for (int i = 0; i < patch.length; i++) {
            for (int j = 0; j < patch[i].length; j++) {
                patch[i][j] = MIN_HEIGHT[terrain] + rng.nextInt(MAX_HEIGHT[terrain] - MIN_HEIGHT[terrain] + 1);
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double u = rng.nextDouble();
                int ground = u < SOIL_CUT[terrain] ? Cell.SOIL : u < ROCK_CUT[terrain] ? Cell.ROCK : Cell.WATER;
                cells[r][c] = new Cell(r, c, ground, ground == Cell.WATER ? 0 : patch[r / 3][c / 3]);
            }
        }
        Random plants = new Random(seed + 2); // plant dice
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (cells[r][c].getGround() == Cell.SOIL) {
                    cells[r][c].setPlant(makePlant(PLANT_CUT[terrain], plants.nextDouble()));
                }
            }
        }
    }

    private static Plant makePlant(double[] cut, double u) {
        if (u < cut[0]) {
            return new Grass();
        } else if (u < cut[1]) {
            return new Shrub();
        } else if (u < cut[2]) {
            return new Pine();
        }
        return new Oak();
    }

    public boolean inBounds(int r, int c) {
        return r >= 0 && r < rows && c >= 0 && c < cols;
    }

    public Cell get(int r, int c) {
        return cells[r][c];
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    // A crew may step to a side neighbour on soil that is not burning, at most one level up or down.
    public boolean canEnter(Cell from, Cell to) {
        return distance(from, to) == 1 && from.getGround() == Cell.SOIL && to.getGround() == Cell.SOIL
                && to.getState() != Cell.BURNING && Math.abs(from.getHeight() - to.getHeight()) <= 1;
    }

    public boolean canDropAt(Cell cell) { // aircraft cannot drop on rock, water or peaks
        return cell.getGround() == Cell.SOIL && cell.getHeight() < 3;
    }

    public double slope(Cell from, Cell to) { // fire runs faster uphill: +10% per level, at most 2
        int dh = Math.max(-2, Math.min(2, to.getHeight() - from.getHeight()));
        return 1 + 0.10 * dh;
    }

    public int count(int state) {
        int n = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                n += cells[r][c].getState() == state ? 1 : 0;
            }
        }
        return n;
    }

    public int burnableNeighbours(Cell cell) {
        int n = 0;
        for (int d = 0; d < 4; d++) {
            int r = cell.getRow() + DR[d], c = cell.getCol() + DC[d];
            n += inBounds(r, c) && cells[r][c].isBurnable() ? 1 : 0;
        }
        return n;
    }

    public int exits(Cell cell) { // neighbours a crew could step onto
        int n = 0;
        for (int d = 0; d < 4; d++) {
            int r = cell.getRow() + DR[d], c = cell.getCol() + DC[d];
            n += inBounds(r, c) && canEnter(cell, cells[r][c]) ? 1 : 0;
        }
        return n;
    }

    // First step of the shortest walk from start to a cell beside target.
    // Returns start if it is already beside the target, or null if there is no way.
    public Cell nextStep(Cell start, Cell target) {
        if (start == target) {
            return null;
        }
        if (distance(start, target) == 1) {
            return start;
        }
        boolean[][] seen = new boolean[rows][cols];
        Cell[][] first = new Cell[rows][cols]; // first step on the way to each cell
        Cell[] queue = new Cell[rows * cols];
        int head = 0, tail = 0;
        queue[tail++] = start;
        seen[start.getRow()][start.getCol()] = true;
        while (head < tail) {
            Cell u = queue[head++];
            for (int d = 0; d < 4; d++) {
                int r = u.getRow() + DR[d], c = u.getCol() + DC[d];
                if (!inBounds(r, c) || seen[r][c] || cells[r][c] == target || !canEnter(u, cells[r][c])) {
                    continue;
                }
                Cell v = cells[r][c];
                seen[r][c] = true;
                first[r][c] = u == start ? v : first[u.getRow()][u.getCol()];
                if (distance(v, target) == 1) {
                    return first[r][c];
                }
                queue[tail++] = v;
            }
        }
        return null;
    }

    public static int distance(Cell a, Cell b) {
        return Math.abs(a.getRow() - b.getRow()) + Math.abs(a.getCol() - b.getCol());
    }
}
