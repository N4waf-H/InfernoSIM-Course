import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;

// M1. The same local wind drives the flames, smoke, sparks and falling rain.
public class FireWeather extends MapArt {
    private static final Image[] FIRE = frames("fire/fire_", 4);
    private static final Image[] SMOKE = frames("effects/smoke_", 3);
    private static final Image SPARK = load("effects/ember");
    private static final Image CLOUD = load("weather/cloud");
    private static final Image[] TORNADO = frames("weather/twister", 12);

    // Change the size of the fire and tornado in cells here.
    private static final double FIRE_SIZE = 1.35;
    private static final double TORNADO_HEIGHT = 3.35;
    private static final int RAIN_DROPS = 220;

    FireWeather(ForestView map, Simulation sim) {
        super(map, sim);
    }

    void draw() {
        getChildren().clear();
        int fires = 0;
        int spacing = Math.max(1, sim.getActive() / 6);
        for (int r = 0; r < forest.getRows(); r++) {
            for (int c = 0; c < forest.getCols(); c++) {
                Cell cell = forest.get(r, c);
                if (cell.getGround() == Cell.WATER) ripple(r, c);
                if (cell.getState() == Cell.BURNING) {
                    fire(r, c, fires % spacing == 0);
                    fires++;
                }
            }
        }
        if (sim.sky.rain > 0) rain();
        if (sim.sky.stormOn) tornado();
    }

    private void ripple(int r, int c) {
        // Vary the time and position so reflections do not form a grid.
        int pattern = 593 * r + 271 * c + 31 * r * c;
        int age = (map.frame + pattern) % 37;
        if (age >= 12) return;
        double size = map.tile * .34 * Math.sin(Math.PI * age / 12);
        double x = map.x(c + .26 + age * .02 + .14 * Math.cos(pattern));
        double y = map.y(r + .5 + .22 * Math.sin(pattern));
        Rectangle light = new Rectangle(x, y, size, Math.max(1, map.tile / 17));
        light.setFill(new Color(.62, .94, .92, .7));
        getChildren().add(light);
    }

    private void fire(int r, int c, boolean smoke) {
        double[] wind = sim.getWeather().windAt(r, c);
        int time = map.frame + 13 * r + 7 * c;
        double height = FIRE_SIZE + Math.sin(time * .8) * .13;
        double x = c + .5 + .02 * wind[0], y = r + .85;
        Circle glow = new Circle(map.x(x), map.y(y - .62), map.tile * height * .58);
        glow.setFill(new Color(1, .4, .05, .27));
        getChildren().add(glow);
        drawImage(FIRE[time % 4], x - FIRE_SIZE / 2, y - height, FIRE_SIZE, height).setRotate(wind[0] * 2);

        // Space out smoke and sparks so the fire stays visible even in a large blaze.
        if (!smoke) return;
        double age = (time % 17) / 17.0;
        double dx = wind[0] * age / 4, dy = (wind[1] - 3) * age / 4;
        drawImage(SMOKE[time / 17 % 3], x + dx - .5, y + dy - 1.8, 1, 1);
        drawImage(SPARK, x + dx * .7, y + dy - 1.25, .44, .44);
    }

    // The clouds cross the top of the visible forest, even while zoomed in.
    private void rain() {
        double left = Math.max(0, map.x(0)), top = Math.max(0, map.y(0));
        double w = Math.min(map.getWidth(), map.tile * forest.getCols());
        double h = Math.min(map.getHeight(), map.tile * forest.getRows());
        Rectangle shade = new Rectangle(left, top, w, h);
        shade.setFill(new Color(.07, .12, .32, .16));
        getChildren().add(shade);

        double east = Forest.DC[sim.sky.windDir] * sim.sky.windSpeed;
        double drift = (map.frame * east * .4) % 160;
        for (int i = -2; i * 160 < w + 160; i++) {
            ImageView cloud = new ImageView(CLOUD);
            cloud.setX(left + i * 160 + drift);
            cloud.setY(top - 40 + 4 * Math.sin(i));
            cloud.setFitWidth(220);
            cloud.setFitHeight(70);
            getChildren().add(cloud);
        }
        for (int i = 0; i < RAIN_DROPS; i++) {
            double x = (i * 83 + map.frame * east) % w;
            if (x < 0) x += w;
            double y = (i * 197 + map.frame * (11 + i % 4)) % h;
            Line drop = new Line(left + x, top + y, left + x + east * .4, top + y + 7);
            drop.setStroke(new Color(.71, .87, 1, .55));
            getChildren().add(drop);
        }
    }

    private void tornado() {
        double x = sim.sky.stormCol + .5, y = sim.sky.stormRow + .5;
        // The ring shows the two-cell no-fly area around the funnel.
        Circle zone = new Circle(map.x(x), map.y(y), 2 * map.tile);
        zone.setFill(new Color(.16, .17, .34, .28));
        zone.setStroke(Color.LIGHTBLUE);
        getChildren().add(zone);
        double h = Math.min(TORNADO_HEIGHT, map.getHeight() * .48 / map.tile);
        drawImage(TORNADO[map.frame % 12], x - h / 2, y - h, h, h);
        drawImage(CLOUD, x - .7 * h, y - 1.25 * h, 1.4 * h, .45 * h);

        // Leaves and twigs rise as they spin around the funnel.
        Color[] colors = {Color.YELLOWGREEN, Color.GOLD, Color.LIMEGREEN, Color.SIENNA};
        for (int i = 0; i < 20; i++) {
            double angle = i * 2.4 + map.frame * .38;
            double lift = (map.frame + 13 * i) % 40 / 40.0;
            double col = x + Math.cos(angle) * (1 + lift);
            double row = y + Math.sin(angle) * .55 - h * lift;
            Rectangle leaf = new Rectangle(map.x(col), map.y(row),
                    Math.max(3, map.tile * .25), Math.max(2, map.tile * .09));
            leaf.setRotate(i * 33 + map.frame * 18);
            leaf.setFill(colors[i % 4]);
            getChildren().add(leaf);
        }
    }
}
