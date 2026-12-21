import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

// M1. The interface palette supplies the background, borders and text colors.
public class Style {
    public static final String INK = "#18151e", CARD = "#28212a", EDGE = "#55404a";
    public static final String GOLD = "#ffca72", CREAM = "#fff3de", MUTED = "#d8c5be";
    public static final String BLUE = "#8bd9f5", GREEN = "#9fe4ac", RED = "#ff8368";

    // The label font uses the size supplied by the screen.
    public static Label label(String text, int size, String color) {
        Label label = new Label(text);
        label.setFont(Font.font("Segoe UI", size));
        label.setStyle("-fx-text-fill: " + color + ";");
        return label;
    }

    // The heading font is bold for each section of the sidebar.
    public static Label heading(String text) {
        Label label = label(text, 15, GOLD);
        label.setFont(Font.font("Consolas", FontWeight.BOLD, 16));
        return label;
    }

    // The button font and padding apply to standard controls.
    public static Button button(String text) {
        Button button = new Button(text);
        button.setFont(Font.font("Consolas", FontWeight.BOLD, 14));
        button.setPadding(new Insets(7, 12, 7, 12));
        paint(button, false);
        // The hover color lasts until the pointer leaves the button.
        button.setOnMouseEntered(e -> button.setStyle("-fx-background-color: #65505a; -fx-text-fill: white;"));
        button.setOnMouseExited(e -> paint(button, false));
        return button;
    }

    // The selection colors distinguish the chosen unit from the rest.
    public static void paint(Button button, boolean selected) {
        if (selected) button.setStyle("-fx-background-color: #ffca72; -fx-text-fill: #18151e;");
        else button.setStyle("-fx-background-color: #42323c; -fx-text-fill: #fff3de;");
    }

    // Panel padding adds space at the edges. The VBox gap separates children.
    public static VBox panel() {
        VBox panel = new VBox(6);
        panel.setPadding(new Insets(10));
        panel.setStyle("-fx-background-color: " + CARD + "; -fx-border-color: " + EDGE + ";");
        return panel;
    }

    // The menu and final results share this panel centering rule.
    public static GridPane centered(VBox box) {
        GridPane grid = new GridPane();
        grid.setAlignment(Pos.CENTER);
        grid.add(box, 0, 0);
        return grid;
    }
}
