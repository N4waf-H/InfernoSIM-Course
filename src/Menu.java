import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

// M1. The opening menu collects settings over an animated volcano.
public class Menu extends StackPane {
    private final App app;
    private final VBox box = Style.panel();
    private final GridPane options = new GridPane();
    private final ComboBox<String> terrain = new ComboBox<>();
    private final ComboBox<String> storm = new ComboBox<>();
    // The phase labels distinguish the two choices.
    private final RadioButton phase1 = new RadioButton("Phase 1");
    private final RadioButton phase2 = new RadioButton("Phase 2");
    private final TextField seed = new TextField();
    // The default map size fills the row and column boxes.
    private final TextField rows = new TextField("30"), cols = new TextField("30");
    private final TextField row = new TextField(), col = new TextField();
    private final Label summary = Style.label("", 14, Style.MUTED);
    private final Label message = Style.label("", 13, Style.BLUE);
    private final Button settings = Style.button("SETTINGS");
    private boolean expanded;

    // The volcano artwork uses numbered PNGs in art/menu. Frames 0 through 23 show calm scenery.
    private final Image[] pictures = MapArt.frames("menu/", 116);
    private final ImageView background = new ImageView(pictures[0]);
    private int frame;
    private Simulation pending;

    public Menu(App app) {
        this.app = app;
        widthProperty().addListener(e -> background.setFitWidth(getWidth()));
        heightProperty().addListener(e -> background.setFitHeight(getHeight()));
        getChildren().addAll(new Pane(background), Style.centered(box));
        box.setAlignment(Pos.CENTER);
        // The inner menu margins run clockwise from the top. Spacing separates the rows.
        box.setPadding(new Insets(24, 32, 24, 32));
        box.setSpacing(13);
        // The menu border surrounds a dark background.
        box.setStyle("-fx-background-color: #201923; -fx-border-color: #ffc86b; -fx-border-width: 3;");

        // The second argument sets the title size in pixels per square. The color follows it.
        PixelTitle title = new PixelTitle(App.TITLE, 7, new Color(1, .79, .45, 1));
        HBox titleRow = new HBox(title);
        // For left or right title alignment, use CENTER_LEFT or CENTER_RIGHT.
        titleRow.setAlignment(Pos.CENTER);
        // The course subtitle sits below the main heading.
        Label subtitle = Style.label("WILDFIRE SIMULATOR    /    EE364", 14, Style.CREAM);
        makeOptions();

        // Extra padding makes the Start button wider.
        Button start = Style.button("START");
        start.setPadding(new Insets(9, 28, 9, 28));
        Style.paint(start, true);
        start.setOnMouseExited(e -> Style.paint(start, true));
        start.setOnAction(e -> launch());
        settings.setOnAction(e -> toggleOptions());
        // The ten-run button prints a summary on the menu.
        Button batch = Style.button("10 RUNS");
        batch.setOnAction(e -> runReports());

        // The HBox sets the menu button order from left to right.
        HBox buttons = new HBox(12, settings, start, batch);
        buttons.setAlignment(Pos.CENTER);
        // The menu layout runs from the heading down to the message.
        box.getChildren().addAll(titleRow, subtitle, summary, buttons, message);
        open("");
    }

    // The scenario choices start with the selected terrain and weather mode.
    private void makeOptions() {
        terrain.getItems().addAll(Forest.TERRAINS);
        // The default landscape must be one of the terrain names.
        terrain.setValue("PLAINS");
        storm.getItems().addAll("OFF", "AUTO", "TEST");
        // The default storm mode can be OFF, AUTO or TEST.
        storm.setValue("AUTO");
        ToggleGroup phases = new ToggleGroup();
        phase1.setToggleGroup(phases);
        phase2.setToggleGroup(phases);
        // The selected radio button sets the initial phase.
        phase2.setSelected(true);
        phase1.setStyle("-fx-text-fill: white;");
        phase2.setStyle("-fx-text-fill: white;");
        // The field widths use approximate character counts.
        seed.setPrefColumnCount(10);
        for (TextField input : new TextField[] {rows, cols, row, col}) input.setPrefColumnCount(4);
        // Clearing this box requests an automatic seed.
        Button automatic = Style.button("AUTO");
        automatic.setOnAction(e -> seed.setText(""));
        // For tighter form spacing, reduce the horizontal and vertical gaps.
        options.setHgap(12);
        options.setVgap(10);
        options.setAlignment(Pos.CENTER);
        // Number the settings rows from zero and give each label and input the same number.
        options.add(Style.heading("SCENARIO"), 0, 0);
        options.add(new HBox(12, terrain, storm), 1, 0);
        options.add(Style.heading("RESPONSE"), 0, 1);
        options.add(new HBox(12, phase1, phase2), 1, 1);
        options.add(Style.heading("SEED"), 0, 2);
        options.add(new HBox(10, seed, automatic), 1, 2);
        options.add(Style.heading("MAP SIZE"), 0, 3);
        options.add(fields(rows, cols), 1, 3);
        options.add(Style.heading("IGNITION"), 0, 4);
        options.add(fields(row, col), 1, 4);
        // The ignition hint also gives the start time for a test tornado.
        options.add(Style.label("Blank = automatic. Coordinates start at 0. TEST starts a tornado at minute 4.",
                12, Style.MUTED), 0, 5, 2, 1);
    }

    private HBox fields(TextField first, TextField second) {
        HBox pair = new HBox(8, Style.label("Row", 13, Style.MUTED), first,
                Style.label("Column", 13, Style.MUTED), second);
        pair.setAlignment(Pos.CENTER_LEFT);
        return pair;
    }

    // The expandable form goes above the menu buttons.
    private void toggleOptions() {
        if (pending != null) return;
        expanded = !expanded;
        if (expanded) box.getChildren().add(3, options);
        else box.getChildren().remove(options);
        settings.setText(expanded ? "CLOSE" : "SETTINGS");
        message.setText("");
    }

    // Start triggers input conversion after the player finishes typing.
    private Settings read() {
        Settings s = new Settings();
        for (int i = 0; i < Forest.TERRAINS.length; i++) {
            if (terrain.getValue().equals(Forest.TERRAINS[i])) s.terrain = i;
        }
        s.storm = storm.getValue();
        s.phase = phase2.isSelected() ? 2 : 1;
        s.rows = Integer.parseInt(rows.getText().trim());
        s.cols = Integer.parseInt(cols.getText().trim());
        if (!row.getText().trim().isEmpty() || !col.getText().trim().isEmpty()) {
            s.row = Integer.parseInt(row.getText().trim());
            s.col = Integer.parseInt(col.getText().trim());
        }
        if (seed.getText().trim().isEmpty()) {
            s.seed = app.lastSeed();
            return s.fresh();
        }
        s.seed = Long.parseLong(seed.getText().trim());
        return s;
    }

    private void launch() {
        if (pending != null) return;
        try {
            pending = new Simulation(read());
            frame = 24;
            getChildren().remove(1);
        } catch (NumberFormatException ex) {
            // The number warning covers missing or invalid coordinates.
            message.setText("Use whole numbers. Fill both ignition coordinates or leave both blank.");
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
        }
    }

    private void runReports() {
        try {
            // The summary font keeps the report columns aligned.
            message.setFont(new Font("Consolas", 13));
            message.setText(Report.runBatch(false));
        } catch (IllegalArgumentException ex) {
            message.setText(ex.getMessage());
        }
    }

    public void open(String text) {
        frame = 0;
        pending = null;
        if (getChildren().size() == 1) getChildren().add(Style.centered(box));
        message.setText(text);
        showChoices();
    }

    // The scenario preview shows the selections before launch.
    private void showChoices() {
        String number = seed.getText().trim();
        if (number.isEmpty()) number = "AUTO";
        String phase = phase2.isSelected() ? "2" : "1";
        summary.setText(terrain.getValue() + "    /    PHASE " + phase + "    /    STORM "
                + storm.getValue() + "    /    SEED " + number);
    }

    // The eruption sequence starts at launch or after a minute on the menu.
    public void animate() {
        frame++;
        // The scene transition reveals the forest at this frame.
        if (pending != null && frame >= 54) {
            app.showRun(pending);
            return;
        }
        if (pending == null) {
            showChoices();
            // The idle loop plays 480 calm frames before the eruption.
            if (frame >= 572) frame = 0;
            int picture = frame < 480 ? frame % 24 : frame - 480 + 24;
            background.setImage(pictures[picture]);
        } else {
            background.setImage(pictures[frame]);
        }
    }
}
