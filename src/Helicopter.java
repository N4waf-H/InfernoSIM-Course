// Tank 4, drops 2 water on one cell for 3 credits, flies 10 cells a minute, refills in 2 minutes.
public class Helicopter extends Aircraft {
    public Helicopter(int id) {
        super(id, "Helicopter", 4, 2, 10, 2, 3, 0);
    }
}
