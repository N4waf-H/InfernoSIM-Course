import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.util.Duration;

// M1. The window switches between the start menu and one simulation at a time.
public class App extends Application {
    // Window title, starting width and starting height. The pixel title also uses TITLE.
    public static final String TITLE = "InfernoSIM";
    private static final int WIDTH = 1340, HEIGHT = 880;

    // Animation speed. A smaller delay makes the simulation play faster.
    public static final int MINUTE_MS = 600;
    public static final int FRAME_MS = 80;
    private final BorderPane window = new BorderPane();
    private Menu menu;
    private RunScreen screen;
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(MINUTE_MS), e -> step()));
    private final Timeline animation = new Timeline(new KeyFrame(Duration.millis(FRAME_MS), e -> screen.map.animate()));
    private final Timeline volcano = new Timeline(new KeyFrame(Duration.millis(125), e -> menu.animate()));
    private Simulation sim, other;
    private boolean playing, inRun;
    private Unit selected;
    private Order pending;

    public void start(Stage stage) {
        menu = new Menu(this);
        screen = new RunScreen(this);
        clock.setCycleCount(Animation.INDEFINITE);
        animation.setCycleCount(Animation.INDEFINITE);
        volcano.setCycleCount(Animation.INDEFINITE);
        showMenu("");
        Scene scene = new Scene(window, WIDTH, HEIGHT);
        scene.setOnKeyPressed(e -> {
            if (inRun && e.getCode() == KeyCode.SPACE) play();
        });
        stage.setTitle(TITLE + " - Wildfire Simulator");
        stage.setScene(scene);
        stage.show();
    }

    public void showMenu(String message) {
        clock.stop();
        animation.stop();
        inRun = false;
        menu.open(message);
        window.setCenter(menu);
        volcano.play();
    }

    public long lastSeed() {
        if (sim == null) return -1;
        return sim.settings.seed;
    }

    public void showRun(Simulation run) {
        volcano.stop();
        clock.stop();
        playing = false;
        inRun = true;
        sim = run;
        other = null;
        selected = null;
        pending = new Order("", -1, -1, -1);
        window.setCenter(screen);
        screen.reset(sim);
        refresh();
        animation.play();
    }

    // RESET reuses all settings. NEW RUN changes the seed, including weather and pond.
    public void restart(boolean fresh) {
        Settings choices = sim.settings;
        if (fresh) choices = choices.fresh();
        try {
            showRun(new Simulation(choices));
        } catch (IllegalArgumentException ex) {
            showMenu(ex.getMessage());
        }
    }

    public void speed(double rate) {
        clock.setRate(rate);
    }

    public void play() {
        if (sim.isFinished()) return;
        playing = !playing;
        if (playing) clock.play();
        else clock.stop();
        refresh();
    }

    public void stepOnce() {
        if (!playing) step();
    }

    // One pending order is sent with the next minute. The animation never runs the fire.
    private void step() {
        if (sim.isFinished()) return;
        sim.step(pending.kind, pending.id, pending.row, pending.col);
        pending = new Order("", -1, -1, -1);
        if (selected != null && !sim.getResponse().canOrder(selected)) selected = null;
        if (sim.isFinished()) {
            clock.stop();
            playing = false;
        }
        screen.nextMinute(sim);
        refresh();
        if (sim.isFinished()) screen.finish(sim);
    }

    // Unit selection. A second click on the same unit restores automatic targeting.
    public void choose(Unit unit) {
        if (sim.isFinished()) return;
        if (!sim.getResponse().canOrder(unit)) {
            screen.note(unit + "   /   " + sim.getResponse().status(unit));
            return;
        }
        if (selected == unit) selected = null;
        else selected = unit;
        refresh();
    }

    // Manual orders. The selected unit and the clicked cell decide the type of work.
    public void target(int row, int col) {
        if (sim.isFinished() || sim.getPhase() == 1) return;
        if (selected == null) {
            screen.note("Choose an available unit in RESPONSE first.");
            return;
        }
        Cell cell = sim.getForest().get(row, col);
        String kind = "MOVE";
        if (selected instanceof Aircraft) kind = "DROP";
        else if (cell.getState() == Cell.BURNING) {
            kind = selected instanceof FirebreakCrew ? "BREAK" : "WATER";
        } else if (!(selected instanceof WaterCrew) && cell.canClear()) {
            kind = "BREAK";
        }
        pending = new Order(kind, selected.getId(), row, col);
        refresh();
    }

    public void refill() {
        if (selected == null) {
            screen.note("Select a unit before choosing REFILL.");
            return;
        }
        pending = new Order("REFILL", selected.getId(), -1, -1);
        refresh();
    }

    public void cancel() {
        pending = new Order("", -1, -1, -1);
        refresh();
    }

    private void refresh() {
        screen.update(sim, playing, selected, pending);
        screen.requestFocus(); // Space controls the clock after a button click
    }

    // COMPARE starts fresh objects with the same seed, terrain and ignition settings.
    public void compare() {
        if (other == null) {
            Settings choices = sim.settings.copy();
            choices.phase = 3 - choices.phase;
            other = Report.finish(new Simulation(choices));
        }
        if (sim.getPhase() == 1) screen.resultText(Report.compare(sim, other));
        else screen.resultText(Report.compare(other, sim));
    }

    public void export() {
        try {
            screen.note("Saved " + Report.save(sim, other));
        } catch (IllegalArgumentException ex) {
            screen.note(ex.getMessage());
        }
    }
}
