// Shrubs burn a little slower than grass.
public class Shrub extends Plant {
    public Shrub() {
        super(3);
    }

    public double baseChance() {
        return 0.32;
    }

    public String name() {
        return "Shrub";
    }
}
