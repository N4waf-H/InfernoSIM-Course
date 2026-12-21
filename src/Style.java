import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// M1. Common colors and fonts. JavaFX reads these short styles directly from Java.
public class Style {
    public static final String INK = "#18151e", CARD = "#28212a", EDGE = "#55404a";
    public static final String GOLD = "#ffca72", CREAM = "#fff3de", MUTED = "#d8c5be";
    public static final String BLUE = "#8bd9f5", GREEN = "#9fe4ac", RED = "#ff8368";

    // Interface font. Headings use bold letters and regular labels use normal letters.
    public static Label label(String text, int size, String color) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", size));
        label.setStyle("-fx-text-fill: " + color + ";");
        return label;
    }

    public static Label heading(String text) {
        Label label = label(text, 15, GOLD);
        label.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        return label;
    }

    // Button font size and colors. Hovering changes the background.
    public static Button button(String text) {
        Button button = new Button(text);
        button.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        button.setPadding(new Insets(7, 12, 7, 12));
        paint(button, false);
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color: #65505a; -fx-text-fill: white;"));
        button.setOnMouseExited(e -> paint(button, false));
        return button;
    }

    public static void paint(Button button, boolean selected) {
        if (selected) button.setStyle("-fx-background-color: #ffca72; -fx-text-fill: #18151e;");
        else button.setStyle("-fx-background-color: #42323c; -fx-text-fill: #fff3de;");
    }

    // Panel padding and the space between rows.
    public static VBox panel() {
        VBox panel = new VBox(6);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-background-color: " + CARD + "; -fx-border-color: " + EDGE + ";");
        return panel;
    }

    // A single item centered on the screen, used by the title and the result.
    public static GridPane centered(VBox box) {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.add(box, 0, 0);
        return grid;
    }
}
