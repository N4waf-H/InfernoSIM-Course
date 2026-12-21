// One square of the map: its ground, its height, its plant and whether it is on fire.
public class Cell {
    public static final int SOIL = 0, ROCK = 1, WATER = 2; // kinds of ground
    public static final int UNBURNED = 0, BURNING = 1, BURNED = 2, FIREBREAK = 3; // fire states

    private final int row, col, ground, height;
    private int state = UNBURNED;
    private boolean everBurned; // true once it has caught fire (even if put out later)
    private Plant plant; // null on rock, water and firebreaks

    public Cell(int row, int col, int ground, int height) {
        this.row = row;
        this.col = col;
        this.ground = ground;
        this.height = height;
    }

    public boolean isBurnable() {
        return ground == SOIL && state == UNBURNED && plant != null && plant.getFuel() > 0;
    }

    public void ignite() {
        state = BURNING;
        everBurned = true;
    }

    public void burn() { // one minute of burning
        plant.burn();
        if (plant.getFuel() <= 0) {
            state = BURNED;
        }
    }

    public void extinguish() {
        state = UNBURNED; // the plant keeps its fuel and can catch again
    }

    public boolean canClear() { // a firebreak needs a plant that never burned
        return ground == SOIL && plant != null && state == UNBURNED && !everBurned;
    }

    public void clear() {
        plant = null;
        state = FIREBREAK;
    }

    public void setPlant(Plant plant) {
        this.plant = plant;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public int getGround() {
        return ground;
    }

    public int getHeight() {
        return height;
    }

    public int getState() {
        return state;
    }

    public boolean isEverBurned() {
        return everBurned;
    }

    public Plant getPlant() {
        return plant;
    }
}
