// Tank 8, drops 4 water on a cross of up to 5 cells for 5 credits, flies 15 cells a minute,
// refills in 3 minutes.
public class AirTanker extends Aircraft {
    public AirTanker(int id) {
        super(id, "AirTanker", 8, 3, 15, 4, 5, 1);
    }
}
