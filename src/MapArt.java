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

    // Replace a PNG inside the project's art folder. Keep its name and transparency.
    static Image load(String name) {
        return new Image("file:art/" + name + ".png");
    }

    // An animation uses numbered pictures starting with 0.
    static Image[] frames(String name, int count) {
        Image[] pictures = new Image[count];
        for (int i = 0; i < count; i++) pictures[i] = load(name + i);
        return pictures;
    }

    ImageView drawImage(Image image, double col, double row, double w, double h) {
        ImageView sprite = new ImageView(image);
        map.place(sprite, col, row, w, h);
        getChildren().add(sprite);
        return sprite;
    }
}
