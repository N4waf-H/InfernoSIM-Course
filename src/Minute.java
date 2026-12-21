import java.util.ArrayList;

// M1. One row in the graph and report. Only numbers and text from that minute are saved.
public class Minute {
    public int time, active, affected, newFlames, burned, cleared, intact;
    public int reserve = Simulation.WATER, used = 0, credits = Simulation.CREDITS;
    public String tanks = "";
    public String weather, conditions;
    public ArrayList<String> decisions = new ArrayList<>();

    public Minute(Simulation sim) {
        time = sim.getMinute();
        active = sim.getActive();
        affected = sim.getAffected();
        newFlames = sim.getNewFlames();
        burned = sim.getForest().count(Cell.BURNED);
        cleared = sim.getForest().count(Cell.FIREBREAK);
        intact = sim.getPlanted() - affected - cleared;
        Sky sky = sim.sky;
        weather = sim.getWeather().toString();
        conditions = String.format("%4d %6.0f %11.0f %4.0f %-10s %-12s",
                time, sky.temperature, sky.humidity, sky.rain, sky.wind(), sky.center());
        readUnits(sim);
    }

    private void readUnits(Simulation sim) {
        Dispatcher team = sim.getDispatcher();
        if (team == null) {
            decisions.add("NO_UNITS");
            tanks = "-";
            return;
        }
        reserve = team.getWaterSupply();
        used = team.getWaterUsed();
        credits = team.getBudget();
        for (Unit u : team.getUnits()) {
            if (!tanks.isEmpty()) tanks += " ";
            tanks += u.getId() + ":" + u.getWater();
        }
        Response response = sim.getResponse();
        if (response == null) {
            decisions.addAll(team.getLog());
        } else {
            if (time < response.groundMinute) decisions.add("WAIT");
            decisions.addAll(response.messages);
        }
    }

    // Short labels for the response table. The complete messages go in the log.
    public String codes() {
        String result = "";
        for (String message : decisions) {
            if (!result.isEmpty()) result += ",";
            String[] words = message.split(" ");
            result += words[0];
            for (String word : words) {
                if (word.length() > 1 && word.charAt(0) == 'U' && Character.isDigit(word.charAt(1))) {
                    result += "/" + word;
                    break;
                }
            }
        }
        return result;
    }
}
