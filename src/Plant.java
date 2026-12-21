// A plant on a soil cell. Every kind has its own base chance of catching fire and its own fuel.
public abstract class Plant {
    private double fuel; // minutes it can still burn
    private double moisture = 0.20; // 0 = dry, 1 = soaked

    public Plant(double fuel) {
        this.fuel = fuel;
    }

    public abstract double baseChance(); // chance before moisture, wind and slope

    public abstract String name();

    public double ignitionChance() {
        return baseChance() * (1 - moisture); // wet plants burn less
    }

    public void changeMoisture(double delta) {
        moisture = Math.max(0, Math.min(1, moisture + delta));
    }

    public void burn() {
        fuel = Math.max(0, fuel - 1); // one unit of fuel per minute
    }

    public double getFuel() {
        return fuel;
    }
}
