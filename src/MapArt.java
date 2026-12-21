import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

// M1. Shared drawing tools. Every layer reads positions from the same map.
public class MapArt extends Pane {
    final ForestView map;
    final Simulation sim;
    final Forest forest;

    MapArt(ForestView map, Simulation sim) {
        this.map = map;
        this.sim = sim;
        forest = sim.getForest();
        setPrefSize(1, 1); // only the pictures themselves catch the mouse
    }

    // Replace a PNG in the art folder. Keep its name and transparency.
    static Image load(String name) {
        return new Image("file:art/" + name + ".png");
    }

    // Load numbered pictures starting at zero.
    static Image[] frames(String name, int count) {
        Image[] pictures = new Image[count];
        for (int i = 0; i < count; i++) pictures[i] = load(name + i);
        return pictures;
    }

    // Picture placement uses the top left corner, width and height in cells.
    ImageView drawImage(Image image, double col, double row, double w, double h) {
        ImageView sprite = new ImageView(image);
        map.place(sprite, col, row, w, h);
        getChildren().add(sprite);
        return sprite;
    }
}
