import java.util.ArrayList;

// A civilian volunteer with a bucket: sprays if it can, otherwise clears plants.
// After two jobs it must rest for one minute.
public class Volunteer extends Unit {
    private int jobs; // jobs since the last rest
    private boolean resting;

    public Volunteer(int id, int row, int col) {
        super(id, "Volunteer", row, col, 2, 2);
    }

    public Action turn(Forest f, Weather w, ArrayList<Cell> threats, boolean[][] reserved) {
        if (getWater() >= 1) {
            Action spray = waterTurn(f, threats, reserved);
            if (spray != null) {
                return spray;
            }
        }
        Action dig = breakTurn(f, threats, reserved);
        if (dig != null) {
            return dig;
        }
        return getWater() < getCapacity() ? refill() : null; // nothing to do: top up
    }

    public void jobDone() {
        jobs++;
        if (jobs >= 2) {
            resting = true;
            jobs = 0;
        }
    }

    public boolean isResting() {
        return resting;
    }

    public void rest() {
        resting = false; // rested after sitting out one minute
    }
}
