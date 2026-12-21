import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

// M1. Pause the pointer over a tree, rock, pond or patch of soil to see its current details.
public class PlantCard {
    private static final int WIDTH = 220, HEIGHT = 126;

    static void show(Pane pane, Simulation sim, Cell cell, double mouseX, double mouseY,
                     double width, double height) {
        if (width < WIDTH || height < HEIGHT) return;
        double x = mouseX + 20;
        if (x + WIDTH > width) x = Math.max(0, mouseX - WIDTH - 20);
        double y = Math.max(2, Math.min(mouseY - 20, height - HEIGHT - 2));
        Rectangle card = new Rectangle(x, y, WIDTH, HEIGHT);
        card.setFill(new Color(.125, .10, .12, 1));
        card.setStroke(Color.GOLD);
        card.setStrokeWidth(2);
        pane.getChildren().add(card);

        int r = cell.getRow(), c = cell.getCol();
        Plant plant = cell.getPlant();
        String name = cell.getGround() == Cell.WATER ? "POND" : "ROCK";
        if (plant != null) name = plant.name().toUpperCase();
        if (cell.getState() == Cell.FIREBREAK) name = "FIREBREAK";
        String status = state(cell);
        if (sim.getWeather().inStorm(r, c)) status += "  TORNADO";

        // Change the order and vertical spacing of the inspection lines here.
        line(pane, x, y + 24, name + "  (" + r + "," + c + ")", Color.GOLD);
        line(pane, x, y + 46, status, Color.WHITE);
        String fuel = plant == null ? "None" : (int) plant.getFuel() + " min";
        String wet = plant == null ? "-" : Math.round(sim.moisture(cell) * 100) + "%";
        line(pane, x, y + 70, "Fuel left    " + fuel, Color.WHITE);
        line(pane, x, y + 90, "Moisture     " + wet, Color.LIGHTBLUE);
        line(pane, x, y + 110, "Wind    " + wind(sim.getWeather().windAt(r, c)), Color.WHITE);
    }

    private static void line(Pane pane, double x, double y, String words, Color color) {
        Text text = new Text(x + 12, y, words);
        text.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        text.setFill(color);
        pane.getChildren().add(text);
    }

    private static String state(Cell cell) {
        if (cell.getState() == Cell.BURNING) return "Burning";
        if (cell.getState() == Cell.BURNED) return "Burned to ash";
        if (cell.getState() == Cell.FIREBREAK) return "Cleared";
        if (cell.getPlant() == null) return "No vegetation";
        return cell.isEverBurned() ? "Extinguished" : "Unburned";
    }

    // Rows increase towards the south. Each compass direction covers 45 degrees.
    private static String wind(double[] speed) {
        double east = speed[0], south = speed[1];
        double total = Math.sqrt(east * east + south * south);
        if (total < .05) return "Calm";
        String[] directions = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
        double angle;
        if (east == 0) angle = south > 0 ? 90 : -90;
        else angle = Math.toDegrees(Math.atan(south / east));
        if (east < 0) angle += 180;
        int index = ((int) Math.round(angle / 45) + 8) % 8;
        return String.format("%s %.1f cells/min", directions[index], total);
    }
}
