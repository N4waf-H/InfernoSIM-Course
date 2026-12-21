// M1. Read M4's public weather summary for the screen and the three report tables.
// Example from Weather.toString(): 30C 40% rain 0 wind 5 E storm (3,8)
public class Sky {
    public double temperature, humidity, rain, windSpeed;
    public int windDir, stormRow, stormCol, stormLeft;
    public boolean stormOn;

    public void read(Weather weather) {
        String[] words = weather.toString().split(" ");
        temperature = Integer.parseInt(words[0].replace("C", ""));
        humidity = Integer.parseInt(words[1].replace("%", ""));
        rain = Integer.parseInt(words[3]);
        windSpeed = Integer.parseInt(words[5]);
        for (int i = 0; i < Weather.DIRECTIONS.length; i++) {
            if (words[6].equals(Weather.DIRECTIONS[i])) windDir = i;
        }

        // A tornado lasts four minutes and moves one column east each minute.
        stormOn = weather.isStormOn();
        if (!stormOn) {
            stormLeft = 0;
            return;
        }
        String[] position = words[8].replace("(", "").replace(")", "").split(",");
        int row = Integer.parseInt(position[0]);
        int col = Integer.parseInt(position[1]);
        if (stormLeft <= 1 || row != stormRow || col != stormCol + 1) {
            stormLeft = 4;
        } else {
            stormLeft--;
        }
        stormRow = row;
        stormCol = col;
    }

    public String wind() {
        return (int) windSpeed + " " + Weather.DIRECTIONS[windDir];
    }

    public String center() {
        if (!stormOn) return "-";
        return "(" + stormRow + "," + stormCol + ")";
    }
}
