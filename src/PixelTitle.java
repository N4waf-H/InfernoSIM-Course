import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;

// M1. Draw a title from small squares. Each letter is five squares wide and seven tall.
public class PixelTitle extends Pane {
    // The pixel alphabet uses seven rows of five digits per symbol. A 1 fills a square.
    private static final String LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final String[] SHAPES = {
        "01110 10001 10001 11111 10001 10001 10001", // A
        "11110 10001 10001 11110 10001 10001 11110", // B
        "01110 10001 10000 10000 10000 10001 01110", // C
        "11110 10001 10001 10001 10001 10001 11110", // D
        "11111 10000 10000 11110 10000 10000 11111", // E
        "11111 10000 10000 11110 10000 10000 10000", // F
        "01110 10001 10000 10111 10001 10001 01111", // G
        "10001 10001 10001 11111 10001 10001 10001", // H
        "01110 00100 00100 00100 00100 00100 01110", // I
        "00111 00010 00010 00010 00010 10010 01100", // J
        "10001 10010 10100 11000 10100 10010 10001", // K
        "10000 10000 10000 10000 10000 10000 11111", // L
        "10001 11011 10101 10101 10001 10001 10001", // M
        "10001 10001 11001 10101 10011 10001 10001", // N
        "01110 10001 10001 10001 10001 10001 01110", // O
        "11110 10001 10001 11110 10000 10000 10000", // P
        "01110 10001 10001 10001 10101 10010 01101", // Q
        "11110 10001 10001 11110 10100 10010 10001", // R
        "01111 10000 10000 01110 00001 00001 11110", // S
        "11111 00100 00100 00100 00100 00100 00100", // T
        "10001 10001 10001 10001 10001 10001 01110", // U
        "10001 10001 10001 10001 10001 01010 00100", // V
        "10001 10001 10001 10101 10101 10101 01010", // W
        "10001 10001 01010 00100 01010 10001 10001", // X
        "10001 10001 01010 00100 00100 00100 00100", // Y
        "11111 00001 00010 00100 01000 10000 11111", // Z
        "01110 10001 10011 10101 11001 10001 01110", // 0
        "00100 01100 00100 00100 00100 00100 01110", // 1
        "01110 10001 00001 00010 00100 01000 11111", // 2
        "11111 00010 00100 00010 00001 10001 01110", // 3
        "00010 00110 01010 10010 11111 00010 00010", // 4
        "11111 10000 11110 00001 00001 10001 01110", // 5
        "00110 01000 10000 11110 10001 10001 01110", // 6
        "11111 00001 00010 00100 01000 01000 01000", // 7
        "01110 10001 10001 01110 10001 10001 01110", // 8
        "01110 10001 10001 01111 00001 00010 01100", // 9
    };

    public PixelTitle(String title, int size, Color color) {
        // Five squares plus one for letter spacing make six. Use that width in both calculations.
        setPrefSize((title.length() * 6 - 1) * size, 7 * size);
        for (int i = 0; i < title.length(); i++) {
            int letter = LETTERS.indexOf(Character.toUpperCase(title.charAt(i)));
            if (letter >= 0) drawLetter(SHAPES[letter], i * 6 * size, size, color);
        }
    }

    private void drawLetter(String shape, int left, int size, Color color) {
        String[] rows = shape.split(" ");
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < 5; c++) {
                if (rows[r].charAt(c) == '1') {
                    // Each filled square gets its pixel shape and color here.
                    Rectangle dot = new Rectangle(left + c * size, r * size, size, size);
                    dot.setFill(color);
                    getChildren().add(dot);
                }
            }
        }
    }
}
