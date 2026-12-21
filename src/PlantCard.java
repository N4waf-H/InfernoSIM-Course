import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

// M1. Pause the pointer over a tree, rock, pond or patch of soil to see its current details.
public class PlantCard {
    // Set the card size in pixels and leave room for the last line.
    private static final int WIDTH = 220, HEIGHT = 126;

    static void show(Pane pane, Simulation sim, Cell cell, double mouseX, double mouseY,
                     double width, double height) {
        if (width < WIDTH || height < HEIGHT) return;
        // Use the same pointer gap on both sides when the card flips to the left.
        double x = mouseX + 20;
        if (x + WIDTH > width) x = Math.max(0, mouseX - WIDTH - 20);
        double y = Math.max(2, Math.min(mouseY - 20, height - HEIGHT - 2));
        Rectangle card = new Rectangle(x, y, WIDTH, HEIGHT);
        // The card colors come from the fill and the outline.
        card.setFill(new Color(.125, .10, .12, 1));
        card.setStroke(Color.GOLD);
        card.setStrokeWidth(2);
        pane.getChildren().add(card);

        int r = cell.getRow(), c = cell.getCol();
        Plant plant = cell.getPlant();
        // Plants and firebreaks replace the default ground labels.
        String name = cell.getGround() == Cell.WATER ? "POND" : "ROCK";
        if (plant != null) name = plant.name().toUpperCase();
        if (cell.getState() == Cell.FIREBREAK) name = "FIREBREAK";
        String status = state(cell);
        if (sim.getWeather().inStorm(r, c)) status += "  TORNADO";

        // Change the card layout by swapping the y offsets of the inspection lines.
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
        // The card font applies to every line, including the heading.
        text.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        text.setFill(color);
        pane.getChildren().add(text);
    }

    // These words describe the plant condition after each minute.
    private static String state(Cell cell) {
        if (cell.getState() == Cell.BURNING) return "Burning";
        if (cell.getState() == Cell.BURNED) return "Burned to ash";
        if (cell.getState() == Cell.FIREBREAK) return "Cleared";
        if (cell.getPlant() == null) return "No vegetation";
        return cell.isEverBurned() ? "Extinguished" : "Unburned";
    }

    // The compass labels run clockwise from east because rows increase southward.
    private static String wind(double[] speed) {
        double east = speed[0], south = speed[1];
        double total = Math.sqrt(east * east + south * south);
        // Show calm winds below this speed in cells per minute.
        if (total < .05) return "Calm";
        String[] directions = {"E", "SE", "S", "SW", "W", "NW", "N", "NE"};
        double angle;
        if (east == 0) angle = south > 0 ? 90 : -90;
        else angle = Math.toDegrees(Math.atan(south / east));
        if (east < 0) angle += 180;
        int index = ((int) Math.round(angle / 45) + 8) % 8;
        // Change %.1f to %.2f for two wind speed decimals.
        return String.format("%s %.1f cells/min", directions[index], total);
    }
}
