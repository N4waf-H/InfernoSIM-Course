import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;

// M1. The simulation screen surrounds the map with controls and readings.
public class RunScreen extends BorderPane {
    public final ForestView map = new ForestView();
    private final StackPane board = new StackPane(map);
    private final App app;
    private final SidePanel side;
    private final Label scenario = Style.label("", 13, Style.MUTED);
    private final Label minute = Style.heading("");
    // The counter colors and sizes apply to the five numbers above the map.
    private final Label active = Style.label("", 20, Style.RED);
    private final Label affected = Style.label("", 20, Style.GOLD);
    private final Label burned = Style.label("", 20, Style.MUTED);
    private final Label cleared = Style.label("", 20, Style.BLUE);
    private final Label intact = Style.label("", 20, Style.GREEN);
    private final Label hint = Style.label("", 14, Style.GOLD);
    private final Label notice = Style.heading("");
    private final Label result = Style.label("", 15, Style.CREAM);
    private final Label saved = Style.label("", 13, Style.BLUE);
    private final Button play = Style.button("PLAY");
    private final Button step = Style.button("STEP");
    // The speed slider range starts at 0.25. The last number is the starting rate.
    private final Slider speed = new Slider(0.25, 8, 1);
    // The notice duration is in milliseconds.
    private final Timeline hide = new Timeline(new KeyFrame(Duration.millis(2000), e -> board.getChildren().remove(notice)));

    public RunScreen(App app) {
        this.app = app;
        map.setApp(app);
        side = new SidePanel(app);
        setPadding(new Insets(10));
        setStyle("-fx-background-color: " + Style.INK + ";");
        // The padding, border and alignment control the alert placement and appearance.
        notice.setPadding(new Insets(9));
        notice.setStyle("-fx-background-color: #211923; -fx-border-color: #ffca72; -fx-text-fill: #ffca72;");
        StackPane.setAlignment(notice, Pos.TOP_CENTER);

        // The sidebar width includes room for the scroll bar.
        ScrollPane panel = new ScrollPane(side);
        panel.setPrefWidth(390);
        panel.setStyle("-fx-background-color: #18151e; -fx-background: #18151e;");
        // The screen layout puts the sidebar on the right. Replace setRight with setLeft to move it.
        setTop(header());
        setCenter(board);
        setRight(panel);
        setBottom(controls());
    }

    // The header layout puts the scenario on the left and the clock in the center.
    private BorderPane header() {
        BorderPane bar = new BorderPane();
        bar.setPadding(new Insets(0, 6, 10, 6));
        // The map heading uses smaller pixels than the menu.
        bar.setLeft(new VBox(4, new PixelTitle(App.TITLE, 3, new Color(1, .79, .45, 1)), scenario));
        bar.setCenter(minute);
        // The counter order follows the labels in this row.
        HBox counters = new HBox(16, counter(active, "ACTIVE"), counter(affected, "AFFECTED"),
                counter(burned, "BURNED"), counter(cleared, "CLEARED"), counter(intact, "INTACT"));
        bar.setRight(counters);
        return bar;
    }

    private VBox counter(Label value, String name) {
        // The counter label sits below the number.
        VBox box = new VBox(value, Style.label(name, 11, Style.MUTED));
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // These control actions connect the buttons and speed slider to App.
    private VBox controls() {
        play.setOnAction(e -> app.play());
        play.setOnMouseExited(e -> Style.paint(play, play.getText().equals("PLAY")));
        step.setOnAction(e -> app.stepOnce());
        speed.setPrefWidth(110);
        speed.valueProperty().addListener(e -> app.speed(speed.getValue()));
        Button reset = Style.button("RESET");
        Button fresh = Style.button("NEW RUN");
        Button menu = Style.button("MENU");
        Button export = Style.button("EXPORT");
        reset.setOnAction(e -> app.restart(false));
        fresh.setOnAction(e -> app.restart(true));
        menu.setOnAction(e -> app.showMenu(""));
        export.setOnAction(e -> app.export());

        // Use a zoom increment above 1 for plus and divide by it for minus.
        Button plus = Style.button("+"), fit = Style.button("FIT"), minus = Style.button("-");
        plus.setOnAction(e -> map.zoom(1.4));
        minus.setOnAction(e -> map.zoom(1 / 1.4));
        fit.setOnAction(e -> map.fit());
        Button refill = Style.button("REFILL"), cancel = Style.button("CANCEL");
        refill.setOnAction(e -> app.refill());
        cancel.setOnAction(e -> app.cancel());

        // The playback row lists its buttons from left to right.
        HBox playback = new HBox(9, play, step, Style.heading("SPEED"), speed, minus, fit, plus,
                export, reset, fresh, menu);
        playback.setAlignment(Pos.CENTER_LEFT);
        // The orders row keeps the hint beside Refill and Cancel.
        HBox orders = new HBox(10, Style.heading("ORDERS"), refill, cancel, hint);
        orders.setAlignment(Pos.CENTER_LEFT);
        VBox rows = new VBox(7, playback, orders);
        rows.setPadding(new Insets(9, 0, 0, 0));
        return rows;
    }

    public void reset(Simulation sim) {
        hide.stop();
        board.getChildren().clear();
        board.getChildren().add(map);
        saved.setText("");
        map.reset(sim);
        side.reset(sim);
        Settings s = sim.settings;
        // The scenario details include the seed and ignition coordinates.
        scenario.setText(Forest.TERRAINS[s.terrain] + "   /   Phase " + s.phase + "   /   " + s.storm
                + "   /   Seed " + s.seed + "   /   Start (" + sim.getStartRow() + "," + sim.getStartCol() + ")");
        note(s.phase == 1 ? "PHASE 1   /   BASELINE" : "PHASE 2   /   FIRE UNREPORTED");
    }

    public void nextMinute(Simulation sim) {
        map.update(App.MINUTE_MS / speed.getValue());
        side.nextMinute(sim);
        Minute now = sim.history.get(sim.getMinute());
        // The dispatch alerts appear over the map as events arrive.
        for (String line : now.decisions) {
            if (line.startsWith("ALERT ")) note("SMOKE REPORTED   /   CREWS MOBILIZING");
            if (line.startsWith("DISPATCH ")) note("GROUND CREWS DISPATCHED");
            if (line.startsWith("INVALID ") || line.contains("(manual)")) note(line);
        }
        if (sim.sky.stormLeft == 4) note("TORNADO   /   NO DROPS INSIDE");
    }

    public void update(Simulation sim, boolean playing, Unit selected, Order order) {
        Minute now = sim.history.get(sim.getMinute());
        // The minute display shows elapsed time and the stopping limit.
        minute.setText("MINUTE  " + now.time + " / " + Simulation.MAX_MINUTES);
        active.setText("" + now.active);
        affected.setText("" + now.affected);
        burned.setText("" + now.burned);
        cleared.setText("" + now.cleared);
        intact.setText("" + now.intact);
        play.setText(playing ? "PAUSE" : "PLAY");
        Style.paint(play, !playing);
        side.highlight(selected);
        map.select(selected == null ? -1 : selected.getId(), order.row, order.col);
        hint.setText(orderHint(sim, selected, order));
    }

    // The order hints change with the selection and crew availability.
    private String orderHint(Simulation sim, Unit selected, Order order) {
        if (sim.isFinished()) return "Run finished.";
        if (sim.getPhase() == 1) return "Baseline. No firefighting units in this phase.";
        if (!order.kind.isEmpty()) {
            String where = order.row < 0 ? "" : " at (" + order.row + "," + order.col + ")";
            return "Next minute   /   " + order.kind + " by unit " + order.id + where;
        }
        if (selected != null) return "Unit " + selected.getId() + " selected. Click a target.";
        int wait = sim.getResponse().groundMinute - sim.getMinute();
        if (wait > Response.MOBILIZE) return "Fire unreported. Waiting for detection.";
        if (wait > 0) return "Smoke reported. Ground crews deploy in " + wait + " min.";
        return "Auto dispatch. Select a unit, then click a target. Drag to pan. Hover to inspect.";
    }

    public void note(String text) {
        saved.setText(text);
        notice.setText(text);
        if (!board.getChildren().contains(notice)) board.getChildren().add(notice);
        hide.stop();
        hide.play();
    }

    // The results panel summarizes the final minute.
    public void finish(Simulation sim) {
        VBox card = Style.panel();
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(24));
        card.setSpacing(12);
        Minute m = sim.history.get(sim.getMinute());
        // The finish message explains why the clock stopped.
        String reason = m.active == 0 ? "FIRE OUT" : "TIME LIMIT";
        Label totals = Style.label("Minute " + m.time + "    /    Affected " + m.affected + "    /    Burned "
                + m.burned + "    /    Cleared " + m.cleared + "    /    Active " + m.active, 14, Style.CREAM);
        HBox title = new HBox(new PixelTitle(reason, 5, new Color(1, .79, .45, 1)));
        title.setAlignment(Pos.CENTER);
        card.getChildren().addAll(title, totals);
        if (sim.getPhase() == 2) {
            card.getChildren().add(Style.label("Water used " + m.used + "    /    Credits " + m.credits
                    + "    /    Reserve " + m.reserve, 14, Style.BLUE));
        }
        Button replay = Style.button("REPLAY"), fresh = Style.button("NEW RUN");
        Button compare = Style.button("COMPARE"), export = Style.button("EXPORT"), menu = Style.button("MENU");
        replay.setOnAction(e -> app.restart(false));
        fresh.setOnAction(e -> app.restart(true));
        compare.setOnAction(e -> app.compare());
        export.setOnAction(e -> app.export());
        menu.setOnAction(e -> app.showMenu(""));
        result.setText("Compare both phases using this seed.");
        saved.setText("");
        // The results buttons appear below the comparison.
        HBox buttons = new HBox(7, compare, export, replay, fresh, menu);
        buttons.setAlignment(Pos.CENTER);
        card.getChildren().addAll(result, buttons, saved);
        GridPane overlay = Style.centered(card);
        // The last value sets the backdrop opacity behind the results.
        overlay.setStyle("-fx-background-color: rgba(14,10,19,0.76);");
        board.getChildren().add(overlay);
    }

    public void resultText(String text) {
        result.setText(text);
    }
}
