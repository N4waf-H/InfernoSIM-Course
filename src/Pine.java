// Pine trees are full of resin: they catch easily and burn for a long time.
public class Pine extends Plant {
    public Pine() {
        super(5);
    }

    public double baseChance() {
        return 0.36;
    }

    public String name() {
        return "Pine";
    }
}
