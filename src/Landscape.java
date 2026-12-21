import java.util.ArrayList;
import java.util.Random;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Ellipse;

// M1. Build the forest once, then move the existing trees as the wind changes.
public class Landscape extends MapArt {
    // Tree pixel art. Replace pine.png and pine2.png in art/plants to change both pines.
    private static final Image[] PINE = {load("plants/pine"), load("plants/pine2")};
    private static final Image[] OAK = {load("plants/oak"), load("plants/oak2")};
    private static final Image SHRUB = load("plants/shrub");
    private static final Image BURNT_PINE = load("plants/pine_burnt");
    private static final Image BURNT_OAK = load("plants/oak_burnt");
    private static final Image BURNT_SHRUB = load("plants/shrub_burnt");
    private static final Image BURNT_GRASS = load("plants/grass_burnt");

    // Plant heights in cells. Each tree gets a random height between these limits.
    private static final double PINE_MIN = 1.45, PINE_MAX = 2.35;
    private static final double OAK_MIN = 1.14, OAK_MAX = 1.95;
    private static final double SHRUB_MIN = .40, SHRUB_MAX = .76;

    private static final Image MEADOW = load("land/meadow");
    private static final Image[] GRASS = frames("land/grass", 4);
    private static final Image[] ROCK = frames("land/rock", 4);
    private static final Image[] SHORE = new Image[16];
    private static final Image ASH = load("land/ash");
    private static final Image DIRT = load("land/firebreak");
    private static final Image SCORCHED = load("land/scorched");

    private final Random art = new Random(397); // independent of the fire dice
    private final ArrayList<Tree> trees = new ArrayList<>();
    private final Pane ground = new Pane();
    private final Pane scars = new Pane();

    Landscape(ForestView map, Simulation sim) {
        super(map, sim);
        ground.setPrefSize(1, 1);
        scars.setPrefSize(1, 1);
        getChildren().addAll(ground, scars);
        for (int i = 1; i <= 15; i++) {
            if (SHORE[i] == null) SHORE[i] = load("pond/shore" + i);
        }
        // Back rows first so the front trees can cover them.
        for (int r = 0; r < forest.getRows(); r++) {
            for (int c = 0; c < forest.getCols(); c++) {
                Cell cell = forest.get(r, c);
                if (cell.getPlant() != null && !(cell.getPlant() instanceof Grass)) {
                    trees.add(new Tree(cell));
                }
            }
        }
        for (Tree tree : trees) getChildren().add(tree.shadow);
        for (Tree tree : trees) getChildren().add(tree.picture);
    }

    // The forest floor has no visible grid lines. The meadow runs under all plants.
    void resizePictures() {
        ground.getChildren().clear();
        Random patches = new Random(71); // keep each rock and grass tuft in place when zooming
        int rows = forest.getRows(), cols = forest.getCols();
        tile(MEADOW, 0, 0, cols, rows);
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Cell cell = forest.get(r, c);
                int style = patches.nextInt(4);
                if (cell.getGround() == Cell.ROCK) tile(ROCK[style], c, r, 1, 1);
                if (cell.getPlant() instanceof Grass) tile(GRASS[style], c, r, 1, 1);
            }
        }
        pond();
        for (Tree tree : trees) tree.place();
        update();
    }

    private void tile(Image image, double col, double row, double w, double h) {
        ImageView picture = new ImageView(image);
        map.place(picture, col, row, w, h);
        ground.getChildren().add(picture);
    }

    // The four corners choose a curved shoreline. Water in every corner gives 15 (deep water).
    private void pond() {
        for (int r = 0; r <= forest.getRows(); r++) {
            for (int c = 0; c <= forest.getCols(); c++) {
                int shape = 0;
                if (wet(r - 1, c - 1)) shape += 1;
                if (wet(r - 1, c)) shape += 2;
                if (wet(r, c - 1)) shape += 4;
                if (wet(r, c)) shape += 8;
                if (shape > 0) tile(SHORE[shape], c - .5, r - .5, 1, 1);
            }
        }
    }

    private boolean wet(int row, int col) {
        return forest.inBounds(row, col) && forest.get(row, col).getGround() == Cell.WATER;
    }

    // Burn scars and firebreaks go below the trees. Each picture covers a little extra ground.
    void update() {
        scars.getChildren().clear();
        for (int r = 0; r < forest.getRows(); r++) {
            for (int c = 0; c < forest.getCols(); c++) {
                Cell cell = forest.get(r, c);
                if (!cell.isEverBurned() && cell.getState() != Cell.FIREBREAK) continue;
                Image image = SCORCHED;
                if (cell.getState() == Cell.FIREBREAK) image = DIRT;
                if (cell.getState() == Cell.BURNED) image = ASH;
                ImageView scar = new ImageView(image);
                map.place(scar, c - .22, r - .22, 1.44, 1.44);
                scars.getChildren().add(scar);
                if (cell.getPlant() instanceof Grass && cell.getState() == Cell.BURNED) {
                    ImageView grass = new ImageView(BURNT_GRASS);
                    map.place(grass, c, r, 1, 1);
                    scars.getChildren().add(grass);
                }
            }
        }
        for (Tree tree : trees) tree.checkFire();
    }

    void sway() {
        for (Tree tree : trees) tree.sway();
    }

    private double between(double low, double high) {
        return low + art.nextDouble() * (high - low);
    }

    // One plant keeps its size, root and shadow for the whole run.
    private class Tree {
        Cell cell;
        ImageView picture = new ImageView();
        Ellipse shadow = new Ellipse();
        double x, y, w, h;
        boolean lost;

        Tree(Cell cell) {
            this.cell = cell;
            Plant plant = cell.getPlant();
            x = cell.getCol() + between(.26, .74);
            y = cell.getRow() + between(.57, .98);
            if (plant instanceof Pine) {
                picture.setImage(PINE[art.nextInt(2)]);
                h = between(PINE_MIN, PINE_MAX);
                w = h * .65;
            } else if (plant instanceof Oak) {
                picture.setImage(OAK[art.nextInt(2)]);
                h = between(OAK_MIN, OAK_MAX);
                w = h * .87;
            } else {
                picture.setImage(SHRUB);
                h = between(SHRUB_MIN, SHRUB_MAX);
                w = h * 1.35;
            }
            w *= between(.88, 1.13);
            shadow.setFill(new Color(.04, .15, .13, .36));
            picture.setOnMouseEntered(e -> map.overTree = cell);
            picture.setOnMouseExited(e -> map.overTree = null);
        }

        void place() {
            map.place(picture, x - w / 2, y - h, w, h);
            shadow.setCenterX(map.x(x + w * .13));
            shadow.setCenterY(map.y(y - w * .06));
            shadow.setRadiusX(w * map.tile * .5);
            shadow.setRadiusY(w * map.tile * .15);
        }

        void checkFire() {
            if (lost || cell.getState() == Cell.UNBURNED || cell.getState() == Cell.BURNING) return;
            lost = true;
            getChildren().remove(shadow);
            if (cell.getState() == Cell.FIREBREAK) {
                getChildren().remove(picture);
            } else {
                if (cell.getPlant() instanceof Pine) picture.setImage(BURNT_PINE);
                else if (cell.getPlant() instanceof Oak) picture.setImage(BURNT_OAK);
                else picture.setImage(BURNT_SHRUB);
                picture.setRotate(0);
                w = .9;
                h = 1;
                place();
            }
        }

        // Sway with local gusts. Move the centre with the tilt to keep the root planted.
        void sway() {
            if (lost) return;
            int r = cell.getRow(), c = cell.getCol();
            double[] wind = sim.getWeather().windAt(r, c);
            double gust = .7 + .3 * Math.sin(map.frame * .32 - x * .5 - y);
            double angle = wind[0] * gust;
            if (sim.getWeather().inStorm(r, c)) angle += 13 * Math.sin(map.frame + x + y);
            double height = h * (1 - wind[1] * gust * .012);
            double shift = height * Math.sin(Math.toRadians(angle)) / 2;
            picture.setRotate(angle);
            picture.setX(map.x(x + shift - w / 2));
            picture.setY(map.y(y - height));
            picture.setFitHeight(height * map.tile);
        }
    }
}
