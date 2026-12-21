import javafx.scene.control.ScrollPane;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;

// M1. The map uses one cell as its ruler. Rows grow down and columns grow right.
public class ForestView extends BorderPane {
    private final Pane board = new Pane();
    private final Pane border = new Pane();
    private final Pane notes = new Pane();
    private App app;
    private Landscape land;
    private FireWeather effects;
    private CrewView crews;
    private Simulation sim;
    private Forest forest;

    // The maximum zoom is a multiple of the fitted map size.
    private static final double MAX_ZOOM = 8;
    // The margin color fills gaps around the map.
    private static final Color MARGIN = new Color(.06, .055, .085, 1);
    private double zoom = 1, centerCol, centerRow;
    private double width, height, left, top;
    double tile;
    int frame;
    int selected, targetRow, targetCol;
    Cell overTree;

    private double pressX, pressY, mouseX, mouseY;
    private boolean dragging, inside;
    private int hoverFrame;

    public ForestView() {
        // The scroll pane clips branches at the map boundary when zoomed in.
        ScrollPane view = new ScrollPane(board);
        view.setStyle("-fx-background-color: #18151e; -fx-background: #0f0e16;");
        setCenter(view);
        border.setPrefSize(1, 1);
        notes.setPrefSize(1, 1);
        widthProperty().addListener(e -> resizeMap());
        heightProperty().addListener(e -> resizeMap());

        board.setOnMouseMoved(e -> {
            mouseX = e.getX();
            mouseY = e.getY();
            inside = true;
            hoverFrame = frame;
        });
        board.setOnMouseExited(e -> inside = false);
        board.setOnMousePressed(e -> {
            pressX = e.getX();
            pressY = e.getY();
            dragging = false;
        });
        board.setOnMouseDragged(e -> drag(e.getX(), e.getY()));
        board.setOnMouseClicked(e -> {
            // Use PRIMARY for the left mouse button or SECONDARY for the right.
            if (!dragging && e.getButton() == MouseButton.PRIMARY) click(e.getX(), e.getY());
        });
    }

    public void setApp(App app) {
        this.app = app;
    }

    public void reset(Simulation run) {
        sim = run;
        forest = sim.getForest();
        frame = 0;
        select(-1, -1, -1);
        land = new Landscape(this, sim);
        effects = new FireWeather(this, sim);
        crews = new CrewView(this, sim);
        board.getChildren().clear();
        // The map layer order runs from the landscape at the back to the notes in front.
        board.getChildren().addAll(land, effects, crews, border, notes);
        fit();
        update(1);
    }

    public void select(int unitId, int row, int col) {
        selected = unitId;
        targetRow = row;
        targetCol = col;
    }

    // A step changes the fire. Animation frames only move the pictures.
    public void update(double millis) {
        land.update();
        crews.update(millis);
        paint();
    }

    public void animate() {
        frame++;
        paint();
    }

    private void paint() {
        if (sim == null || tile <= 0) return;
        land.sway();
        effects.draw();
        crews.draw();
        inspect();
    }

    public void fit() {
        // The Fit button resets the zoom to 1 to show the entire map.
        zoom = 1;
        resizeMap();
    }

    public void zoom(double factor) {
        zoom = Math.max(1, Math.min(MAX_ZOOM, zoom * factor));
        resizeMap();
    }

    // The panning bounds keep small maps centered and large maps within reach.
    private double edge(double middle, double size, double space) {
        if (size <= space) return (space - size) / 2;
        return Math.max(space - size, Math.min(0, space / 2 - middle * tile));
    }

    private void resizeMap() {
        if (sim == null || getWidth() < 8 || getHeight() < 8) return;
        width = getWidth() - 3;
        height = getHeight() - 3;
        board.setPrefSize(width, height);
        // The smaller of the two scales sets the cell size on screen.
        tile = zoom * Math.min(width / forest.getCols(), height / forest.getRows());
        double w = tile * forest.getCols(), h = tile * forest.getRows();
        left = edge(centerCol, w, width);
        top = edge(centerRow, h, height);
        centerCol = (width / 2 - left) / tile;
        centerRow = (height / 2 - top) / tile;

        border.getChildren().clear();
        if (left > 0) {
            margin(0, 0, left, height);
            margin(left + w, 0, left, height);
        }
        if (top > 0) {
            margin(0, 0, width, top);
            margin(0, top + h, width, top);
        }
        overTree = null;
        inside = false;
        land.resizePictures();
        paint();
    }

    private void margin(double x, double y, double w, double h) {
        Rectangle bar = new Rectangle(x, y, w, h);
        bar.setFill(MARGIN);
        border.getChildren().add(bar);
    }

    private void drag(double x, double y) {
        double dx = x - pressX, dy = y - pressY;
        // The drag threshold in pixels separates a click from a pan.
        if (tile <= 0 || (!dragging && Math.abs(dx) + Math.abs(dy) < 4)) return;
        dragging = true;
        centerCol -= dx / tile;
        centerRow -= dy / tile;
        pressX = x;
        pressY = y;
        resizeMap();
    }

    // Convert cell coordinates to pixel positions on the map.
    double x(double col) {
        return left + col * tile;
    }

    double y(double row) {
        return top + row * tile;
    }

    void place(ImageView image, double col, double row, double w, double h) {
        image.setX(Math.round(x(col)));
        image.setY(Math.round(y(row)));
        image.setFitWidth(Math.max(1, Math.round(x(col + w)) - image.getX()));
        image.setFitHeight(Math.max(1, Math.round(y(row + h)) - image.getY()));
    }

    // Undo the zoom and pan to convert the click location to a row and column.
    private Cell cellAt(double x, double y) {
        int row = (int) Math.floor((y - top) / tile);
        int col = (int) Math.floor((x - left) / tile);
        if (!forest.inBounds(row, col)) return null;
        return forest.get(row, col);
    }

    private void click(double x, double y) {
        Cell cell = cellAt(x, y);
        if (app != null && cell != null) app.target(cell.getRow(), cell.getCol());
    }

    private void ring(int row, int col, Color color) {
        // The ring size uses a fraction of the cell width for its radius.
        Circle circle = new Circle(x(col + .5), y(row + .5), tile * .46);
        circle.setFill(null);
        circle.setStroke(color);
        circle.setStrokeWidth(2);
        notes.getChildren().add(circle);
    }

    private void inspect() {
        notes.getChildren().clear();
        // Gold marks the ignition ring and orange marks the target ring.
        ring(sim.getStartRow(), sim.getStartCol(), Color.GOLD);
        if (targetRow >= 0) ring(targetRow, targetCol, Color.ORANGE);
        if (!inside) return;
        Cell cell = cellAt(mouseX, mouseY);
        if (cell == null) return;
        // Follow overhanging branches to their roots unless aiming or pointing at fire.
        if (overTree != null && selected < 0 && cell.getState() != Cell.BURNING) cell = overTree;
        // The white pointer ring marks the cell under inspection.
        ring(cell.getRow(), cell.getCol(), Color.WHITE);
        // Count the hover delay in frames.
        if (frame - hoverFrame >= 3) {
            PlantCard.show(notes, sim, cell, mouseX, mouseY, width, height);
        }
    }
}
