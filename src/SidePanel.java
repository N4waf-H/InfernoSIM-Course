import java.util.ArrayList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// M1. The status column groups weather, resources, units and the dispatch log.
public class SidePanel extends VBox {
    private final App app;
    private Unit highlighted;
    private final Label weather = Style.label("", 14, Style.CREAM);
    private final Label storm = Style.label("", 13, Style.BLUE);
    private final Label water = Style.label("", 13, Style.MUTED);
    private final Label credits = Style.label("", 13, Style.CREAM);
    private final Label reserve = Style.label("", 13, Style.CREAM);
    private final Rectangle moneyBar = new Rectangle();
    private final Rectangle waterBar = new Rectangle();
    private final VBox roster = new VBox(4);
    private final ArrayList<Button> buttons = new ArrayList<>();
    private final ArrayList<Unit> units = new ArrayList<>();
    private final Pane graph = new Pane();
    private final Label scale = Style.label("", 12, Style.MUTED);
    private final TextArea log = new TextArea();

    public SidePanel(App app) {
        this.app = app;
        // Keep the content width within the scroll pane in RunScreen.
        setPrefWidth(367);
        setSpacing(8);
        setPadding(new Insets(0, 0, 0, 10));
        VBox sky = Style.panel();
        sky.getChildren().addAll(Style.heading("WEATHER"), weather, storm);
        VBox team = Style.panel();
        // The resource colors distinguish credits from water.
        team.getChildren().addAll(Style.heading("RESPONSE"), bar(credits, moneyBar, Color.ORANGE),
                bar(reserve, waterBar, Color.LIGHTBLUE), water, roster);
        VBox plot = Style.panel();
        // The plot dimensions must also fit the lines drawn in drawHistory.
        graph.setPrefSize(315, 62);
        // The graph legend sits below the plot and identifies both lines.
        plot.getChildren().addAll(Style.heading("DAMAGE OVER TIME"), graph, new HBox(12,
                Style.label("Affected", 13, Style.RED), Style.label("Active", 13, Style.GOLD), scale));
        VBox feed = Style.panel();
        // The log appearance includes line wrapping, height and text color.
        log.setEditable(false);
        log.setWrapText(true);
        log.setPrefSize(315, 100);
        log.setStyle("-fx-control-inner-background: #211923; -fx-text-fill: #fff3de;");
        feed.getChildren().addAll(Style.heading("DISPATCH LOG"), log);

        // The first item in the section order appears at the top.
        getChildren().addAll(sky, team, plot, feed);
    }

    private HBox bar(Label label, Rectangle fill, Color color) {
        label.setMinWidth(105);
        fill.setFill(color);
        // Both resource gauges use the same bar thickness.
        fill.setHeight(9);
        HBox row = new HBox(8, label, fill);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    public void reset(Simulation sim) {
        roster.getChildren().clear();
        buttons.clear();
        units.clear();
        log.setText("");
        if (sim.getPhase() == 1) {
            roster.getChildren().add(Style.label("Baseline run without firefighters", 14, Style.CREAM));
        } else {
            for (Unit unit : sim.getDispatcher().getUnits()) addUnit(unit);
        }
        nextMinute(sim);
    }

    // The roster icons come from art/units. Use a PNG for each unit type.
    private void addUnit(Unit unit) {
        String file = "volunteer_idle";
        if (unit instanceof WaterCrew) file = "water_crew_idle";
        if (unit instanceof FirebreakCrew) file = "firebreak_crew_idle";
        if (unit instanceof Helicopter) file = "helicopter_0";
        if (unit instanceof AirTanker) file = "air_tanker_0";
        ImageView icon = new ImageView(MapArt.load("units/" + file));
        // The icon dimensions give the tanker extra width.
        icon.setFitHeight(24);
        icon.setFitWidth(unit instanceof AirTanker ? 46 : 24);
        Button button = Style.button("");
        button.setGraphic(icon);
        // Each unit button has its own width, padding and roster font.
        button.setPrefWidth(334);
        button.setPadding(new Insets(2, 7, 2, 7));
        button.setFont(Font.font("Consolas", FontWeight.BOLD, 13));
        button.setOnMouseExited(e -> Style.paint(button, highlighted == unit));
        button.setAlignment(Pos.CENTER_LEFT);
        button.setOnAction(e -> app.choose(unit));
        buttons.add(button);
        units.add(unit);
        roster.getChildren().add(button);
    }

    public void highlight(Unit selected) {
        highlighted = selected;
        for (int i = 0; i < units.size(); i++) {
            Style.paint(buttons.get(i), units.get(i) == selected);
        }
    }

    public void nextMinute(Simulation sim) {
        Minute m = sim.history.get(sim.getMinute());
        Sky sky = sim.sky;
        // The weather readout combines temperature, humidity, rain and wind.
        String rain = sky.rain > 0 ? "Rain" : "Dry";
        weather.setText((int) sky.temperature + " °C     Humidity " + (int) sky.humidity
                + "%     " + rain + "     Wind " + sky.wind());
        // The storm warning displays the drop restrictions from Weather.
        storm.setText(sky.stormOn ? "TORNADO " + sky.center() + "   /   Radius 2   /   " + sky.stormLeft
                + " min left" : "No tornado. Drops require wind below 12.");
        credits.setText("Credits   " + m.credits + " / " + Simulation.CREDITS);
        reserve.setText("Reserve   " + m.reserve + " / " + Simulation.WATER);
        // The gauge length scales with the fraction of each resource left.
        moneyBar.setWidth(210.0 * m.credits / Math.max(1, Simulation.CREDITS));
        waterBar.setWidth(210.0 * m.reserve / Math.max(1, Simulation.WATER));
        String pond = "";
        Response team = sim.getResponse();
        if (team != null && team.pondDistance >= 0) {
            // One decimal place sets the pond distance precision.
            pond = String.format("     /     Pond distance   %.1f cells", team.pondDistance);
        }
        water.setText("Water used   " + m.used + pond);
        for (int i = 0; i < units.size(); i++) {
            Unit u = units.get(i);
            // The tank labels show water for each unit or saws for a firebreak crew.
            String tank = u.getCapacity() == 0 ? "Saws" : "Water " + u.getWater();
            buttons.get(i).setText(u + "   /   " + tank + "\n" + team.status(u));
        }
        drawHistory(sim);
        showMessages(m, sky);
    }

    // Put fresh log entries above the messages already on screen.
    private void showMessages(Minute m, Sky sky) {
        String lines = "";
        if (m.time == 0) lines += "Ignition. One cell burning.\n";
        if (m.newFlames > 0) lines += "FIRE   +" + m.newFlames + " new flames\n";
        if (m.active == 0) lines += "Fire out.\n";
        if (sky.stormLeft == 4) lines += "TORNADO   " + sky.center() + "\n";
        if (sky.rain > 0) lines += "RAIN   Plants get wetter.\n";
        for (String line : m.decisions) {
            if (!line.equals("WAIT") && !line.equals("NO_UNITS")) lines += line + "\n";
        }
        if (!lines.isEmpty()) log.setText("Minute " + m.time + "\n" + lines + log.getText());
    }

    // The damage graph uses the affected count to scale both lines.
    private void drawHistory(Simulation sim) {
        graph.getChildren().clear();
        int highest = sim.getAffected();
        int last = sim.getMinute();
        scale.setText("0 to " + last + " min    /    0 to " + highest + (highest == 1 ? " cell" : " cells"));
        // The grid lines divide the plot into equal bands. Reduce the step for more lines.
        for (int y = 0; y <= 60; y += 20) line(0, y, 315, y, new Color(.35, .25, .3, 1));
        for (int i = 1; i <= last; i++) {
            Minute before = sim.history.get(i - 1);
            Minute now = sim.history.get(i);
            double x = 315.0 / last;
            double y = 60.0 / highest;
            // Keep the line colors consistent with the affected and active labels.
            line((i - 1) * x, 60 - before.affected * y, i * x, 60 - now.affected * y, Color.SALMON);
            line((i - 1) * x, 60 - before.active * y, i * x, 60 - now.active * y, Color.ORANGE);
        }
    }

    private void line(double x1, double y1, double x2, double y2, Color color) {
        Line line = new Line(x1, y1, x2, y2);
        line.setStroke(color);
        // The stroke width applies to every line in the chart.
        line.setStrokeWidth(2);
        graph.getChildren().add(line);
    }
}
