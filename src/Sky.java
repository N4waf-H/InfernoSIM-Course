// M1. Read the weather summary for the screen and the report.
public class Sky {
    public double temperature, humidity, rain, windSpeed;
    public int windDir, stormRow, stormCol, stormLeft;
    public boolean stormOn;

    public void read(Weather weather) {
        // Keep these word positions in step with the text from Weather.toString().
        String[] words = weather.toString().split(" ");
        temperature = Integer.parseInt(words[0].replace("C", ""));
        humidity = Integer.parseInt(words[1].replace("%", ""));
        rain = Integer.parseInt(words[3]);
        windSpeed = Integer.parseInt(words[5]);
        for (int i = 0; i < Weather.DIRECTIONS.length; i++) {
            if (words[6].equals(Weather.DIRECTIONS[i])) windDir = i;
        }

        // A tornado moves one column east each minute.
        stormOn = weather.isStormOn();
        if (!stormOn) {
            stormLeft = 0;
            return;
        }
        String[] position = words[8].replace("(", "").replace(")", "").split(",");
        int row = Integer.parseInt(position[0]);
        int col = Integer.parseInt(position[1]);
        // Keep the tornado countdown in sync with STORM_MINUTES in Weather and the alert in RunScreen.
        if (stormLeft <= 1 || row != stormRow || col != stormCol + 1) {
            stormLeft = 4;
        } else {
            stormLeft--;
        }
        stormRow = row;
        stormCol = col;
    }

    // Show the wind reading as speed followed by compass direction.
    public String wind() {
        return (int) windSpeed + " " + Weather.DIRECTIONS[windDir];
    }

    // The storm coordinates show row first. A dash means no storm.
    public String center() {
        if (!stormOn) return "-";
        return "(" + stormRow + "," + stormCol + ")";
    }
}
