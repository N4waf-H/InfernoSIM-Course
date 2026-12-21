// Grass catches fire easily but burns out fast.
public class Grass extends Plant {
    public Grass() {
        super(2);
    }

    public double baseChance() {
        return 0.40;
    }

    public String name() {
        return "Grass";
    }
}
