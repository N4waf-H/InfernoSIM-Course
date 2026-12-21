// Oak trees have thick bark and are the hardest to light.
public class Oak extends Plant {
    public Oak() {
        super(4);
    }

    public double baseChance() {
        return 0.24;
    }

    public String name() {
        return "Oak";
    }
}
