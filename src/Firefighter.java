import java.util.ArrayList;

// Anything that can be sent to fight the fire. Each minute it proposes one action (or null).
public interface Firefighter {
    Action turn(Forest f, Weather w, ArrayList<Cell> threats, boolean[][] reserved);
}
