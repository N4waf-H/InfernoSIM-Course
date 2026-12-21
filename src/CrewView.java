import java.util.ArrayList;
import javafx.scene.image.Image;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.text.Font;
import javafx.scene.text.Text;

// M1. Walk or fly from the previous position to the new one, then show water on approved targets.
public class CrewView extends MapArt {
    // Replace water_drop.png and the three splash pictures in art/effects.
    private static final Image DROP = load("effects/water_drop");
    private static final Image[] SPLASH = frames("effects/splash_", 3);
    private static final Image DUST = load("effects/smoke_0");

    // The crew width, helicopter width and tanker width are measured in cells.
    private static final double PERSON = 1.25, HELICOPTER = 2.4, PLANE = 4.4;
    private final ArrayList<Marker> team = new ArrayList<>();
    private final ArrayList<Action> sprays = new ArrayList<>();
    private final Response response;
    private long started, sprayTime;
    private double duration;

    CrewView(ForestView map, Simulation sim) {
        super(map, sim);
        response = sim.getResponse();
        if (response != null) {
            for (Unit unit : response.dispatcher.getUnits()) team.add(new Marker(unit));
        }
    }

    void update(double millis) {
        started = System.currentTimeMillis();
        duration = Math.max(1, millis);
        for (Marker marker : team) marker.move();
        for (Action job : sim.getActions()) {
            if (!job.targets.isEmpty()) {
                sprays.clear();
                sprays.addAll(sim.getActions());
                // Subtract more milliseconds from duration to start the spray sooner.
                sprayTime = started + (long) Math.max(0, duration - 120);
                break;
            }
        }
    }

    void draw() {
        getChildren().clear();
        double time = (System.currentTimeMillis() - started) / duration;
        // The travel animation uses the first 80 percent of each step.
        double progress = Math.min(1, time / .8);
        for (Marker marker : team) marker.show(progress);
        // The splash duration is in milliseconds.
        double age = (System.currentTimeMillis() - sprayTime) / 500.0;
        if (age >= 0 && age < 1) {
            for (Action job : sprays) {
                for (Cell cell : job.targets) splash(job.kind, cell, age);
            }
        }
    }

    private void splash(String kind, Cell cell, double age) {
        int c = cell.getCol(), r = cell.getRow();
        // Use dust for a firebreak and falling water for an aircraft drop.
        if (kind.equals("BREAK")) {
            drawImage(DUST, c, r - age, 1, 1);
        } else if (kind.equals("DROP") && age < .25) {
            drawImage(DROP, c, r - 1 + age * 4, 1, 1);
        } else {
            int frame = (int) (age * 3);
            // The last two numbers give the splash size in cells.
            drawImage(SPLASH[frame], c - .1, r - .1, 1.2, 1.2);
        }
    }

    // Every extra aircraft added to the roster gets its own marker.
    private class Marker {
        Unit unit;
        Image[] pictures;
        double lastRow, lastCol, row = -1, col = -1;

        Marker(Unit unit) {
            this.unit = unit;
            // Each pair of aircraft pictures in art/units animates the propellers.
            if (unit instanceof AirTanker) pictures = frames("units/air_tanker_", 2);
            else if (unit instanceof Helicopter) pictures = frames("units/helicopter_", 2);
            else {
                String name = "volunteer";
                if (unit instanceof WaterCrew) name = "water_crew";
                if (unit instanceof FirebreakCrew) name = "firebreak_crew";
                // Use these endings for the five crew poses in art/units.
                String[] poses = {"idle", "walk1", "walk2", "work", "rest"};
                pictures = new Image[poses.length];
                for (int i = 0; i < poses.length; i++) pictures[i] = load("units/" + name + "_" + poses[i]);
            }
        }

        void move() {
            lastRow = row;
            lastCol = col;
            row = response.row(unit);
            col = response.col(unit);
            if (lastRow < 0) {
                lastRow = row;
                lastCol = col;
            }
        }

        void show(double progress) {
            if (row < 0) return; // still waiting for dispatch
            double x = lastCol + (col - lastCol) * progress + .5;
            double y = lastRow + (row - lastRow) * progress + .5;
            boolean plane = unit instanceof AirTanker;
            boolean air = unit instanceof Aircraft;
            double width = PERSON;
            if (air) width = plane ? PLANE : HELICOPTER;
            double height = plane ? width / 2 : width;
            // The flight height starts at 1.9 cells for tankers and .85 for helicopters.
            double altitude = air ? (plane ? 1.9 : .85) + .05 * Math.sin(map.frame * .28) : .15;
            // The last two values set the radii of the unit shadow.
            Ellipse shadow = new Ellipse(map.x(x), map.y(y + .3), width * map.tile * .28, map.tile * .13);
            shadow.setFill(new Color(.04, .07, .09, .42));
            // A gold outline around the shadow marks the selected unit.
            if (map.selected == unit.getId()) shadow.setStroke(Color.GOLD);
            getChildren().add(shadow);
            // Use map.frame / 2 % 2 to halve the propeller speed.
            int pose = air ? map.frame % 2 : pose(progress);
            drawImage(pictures[pose], x - width / 2, y - height / 2 - altitude, width, height);
            if (!air) badge(map.x(x + .4), map.y(y - .6));
        }

        int pose(double progress) {
            // Raise the divisor after map.frame to slow the walking pace.
            if (progress < 1 && (row != lastRow || col != lastCol)) return 1 + map.frame / 2 % 2;
            for (Action job : sim.getActions()) {
                if (job.unitId == unit.getId() && !job.targets.isEmpty()) return 3;
            }
            for (String line : response.messages) {
                if (line.startsWith("REST U" + unit.getId() + " ")) return 4;
            }
            return 0;
        }

        void badge(double x, double y) {
            // The minimum badge size keeps small numbers readable.
            double size = Math.max(5, map.tile * .2);
            Circle circle = new Circle(x, y, size, Color.BLACK);
            Text number = new Text(x - .4 * size, y + .4 * size, "" + unit.getId());
            // The badge text scales with the circle radius.
            number.setFill(Color.WHITE);
            number.setFont(Font.font("Consolas", size * 1.4));
            getChildren().addAll(circle, number);
        }
    }
}
