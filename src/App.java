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
    // The program name appears in the title bar and both pixel headings.
    public static final String TITLE = "InfernoSIM";
    // The initial window dimensions are in pixels.
    private static final int WIDTH = 1340, HEIGHT = 880;

    // Shorten the delay per simulated minute to increase playback speed.
    public static final int MINUTE_MS = 600;
    // The frame interval sets animation speed even while the clock is paused.
    public static final int FRAME_MS = 80;
    private final BorderPane window = new BorderPane();
    private Menu menu;
    private RunScreen screen;
    private final Timeline clock = new Timeline(new KeyFrame(Duration.millis(MINUTE_MS), e -> step()));
    private final Timeline animation = new Timeline(new KeyFrame(Duration.millis(FRAME_MS), e -> screen.map.animate()));
    // The volcano speed depends on this delay between pictures.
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
        // The spacebar toggles playback while the map is open.
        scene.setOnKeyPressed(e -> {
            if (inRun && e.getCode() == KeyCode.SPACE) play();
        });
        // The window title beside the icon uses TITLE plus a caption. Change only this line to keep the pixel headings.
        stage.setTitle(TITLE + " - Wildfire Simulator");
        stage.setScene(scene);
        stage.show();
    }

    // Returning to the menu stops both timers for the forest.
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

    // Opening a run clears the selection and starts the map animation.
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

    // Reset and New Run share this restart behavior. Only New Run draws a fresh seed.
    public void restart(boolean fresh) {
        Settings choices = sim.settings;
        if (fresh) choices = choices.fresh();
        try {
            showRun(new Simulation(choices));
        } catch (IllegalArgumentException ex) {
            showMenu(ex.getMessage());
        }
    }

    // The slider applies a rate multiplier to the clock.
    public void speed(double rate) {
        clock.setRate(rate);
    }

    // Play and the space key use the same pause toggle.
    public void play() {
        if (sim.isFinished()) return;
        playing = !playing;
        if (playing) clock.play();
        else clock.stop();
        refresh();
    }

    // A single step is available while playback is stopped.
    public void stepOnce() {
        if (!playing) step();
    }

    // Send one pending order per minute, then empty the queue.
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

    // A second click clears the unit selection and restores automatic targeting.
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

    // The target click and the selected unit determine the job.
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

    // A refill request needs a unit but no map coordinates.
    public void refill() {
        if (selected == null) {
            screen.note("Select a unit before choosing REFILL.");
            return;
        }
        pending = new Order("REFILL", selected.getId(), -1, -1);
        refresh();
    }

    // The Cancel button clears the pending job and leaves the unit on automatic duty.
    public void cancel() {
        pending = new Order("", -1, -1, -1);
        refresh();
    }

    private void refresh() {
        screen.update(sim, playing, selected, pending);
        screen.requestFocus(); // Space controls the clock after a button click
    }

    // A paired comparison keeps the setup and switches the phase.
    public void compare() {
        if (other == null) {
            Settings choices = sim.settings.copy();
            choices.phase = 3 - choices.phase;
            other = Report.finish(new Simulation(choices));
        }
        if (sim.getPhase() == 1) screen.resultText(Report.compare(sim, other));
        else screen.resultText(Report.compare(other, sim));
    }

    // The save confirmation shows the path returned by Report.
    public void export() {
        try {
            screen.note("Saved " + Report.save(sim, other));
        } catch (IllegalArgumentException ex) {
            screen.note(ex.getMessage());
        }
    }
}
