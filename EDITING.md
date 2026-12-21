# Find an edit during a demonstration

In IntelliJ on Windows, press **Ctrl + Shift + F** and search in `src` for a term from the middle column. The short comment above the code explains its purpose. Change one value, rebuild, and replay the same seed to see what changed.

## Window and controls

| Request | Search for | What to edit |
|---|---|---|
| Rename the program | `Window title` | [App](src/App.java) sets `TITLE` for the window and both pixel headings. Use letters, numbers and spaces. |
| Center the title or move it left | `Title alignment` | [Menu](src/Menu.java) uses `Pos.CENTER`. Try `Pos.CENTER_LEFT`. |
| Change the title size | `Title text and font size` | Change the menu pixel size from 7 to 6. The small header in [RunScreen](src/RunScreen.java) uses 3. |
| Change a letter's shape | `Pixel font alphabet` | [PixelTitle](src/PixelTitle.java) stores one letter per line. Each group of five digits draws one row. |
| Change label or button fonts | `Interface font` or `Button font size` | [Style](src/Style.java) holds shared fonts and colors. |
| Change the window dimensions | `WIDTH = 1340` | [App](src/App.java) sets width and height in screen pixels. |
| Reorder Start and Settings | `Menu button order` | Rearrange the names in the HBox in [Menu](src/Menu.java). Leave each button's event handler attached. |
| Put the side panel on the left | `GUI order` | In [RunScreen](src/RunScreen.java), replace `setRight(panel)` with `setLeft(panel)`. |
| Move the weather or graph | `Side panel order` | In [SidePanel](src/SidePanel.java), move the panel name earlier or later in the list. |
| Rearrange playback controls | `Bottom button order` | Move a button inside the row in [RunScreen](src/RunScreen.java). |
| Double playback speed | `MINUTE_MS = 600` | Use 300 in [App](src/App.java). Keep the speed slider at 1 when comparing. |
| Animate trees more often | `FRAME_MS = 80` | A smaller delay draws more frames. Weather and fire still advance only on a simulation step. |
| Change graph colors | `Damage graph` | [SidePanel](src/SidePanel.java) draws two lines between consecutive minutes. Change the matching legend labels too. |

## Firefighters and resources

Use the interactive window to check these edits. The batch command also uses Response for unit settings. The compact report command builds its units directly in Dispatcher.

| Request | Search for | What to edit |
|---|---|---|
| Charge four credits per water crew spray | `WATER_CREW_COST = 1` | Set it to 4 in [Response](src/Response.java). [Roster](src/Roster.java) uses it for the hose. [Dispatcher](src/Dispatcher.java) checks the budget and subtracts the charge. |
| Send three airplanes | `TANKERS = 1` | Set it to 3 in [Response](src/Response.java). The roster creates each tanker and assigns a different ID. |
| Add a helicopter | `HELICOPTERS = 1` | Set it to 2. The first aircraft always starts at ID 4. |
| Change available money or water | `Starting resources` | [Simulation](src/Simulation.java) sets `CREDITS` and `WATER`. These are shared balances, separate from unit tanks. |
| Change when smoke is reported | `Fire detection time` | [CourseForest](src/CourseForest.java) rolls between `earliest` and `latest`, including both limits. |
| Change ground crew delay | `MOBILIZE` | [Response](src/Response.java) adds this many minutes after detection. |
| Change flight speed or takeoff delay | `Flight speed` | [Flight](src/Flight.java) sets cells per minute, helicopter and tanker delays, and time between drops. Use positive speeds. |
| Change a manual order | `Manual orders` | [App](src/App.java) chooses a job from the selected unit and clicked cell. [Order](src/Order.java) checks that job on the next minute. |
| Change the time limit | `MAX_MINUTES` | [Simulation](src/Simulation.java) stops when the fire goes out or this minute is reached. |

**Check the changes.** On a normal 30 by 30 Phase 2 map, three tankers plus one helicopter and three ground units give seven buttons. Scroll the side panel to see them all. Export the report and find a `WATER U1` line. With a four-credit hose, its two credit values differ by four. A move costs nothing.

## Trees, water and weather

| Request | Search for | What to edit |
|---|---|---|
| Replace tree pixel art | `Tree pixel art` | Put transparent PNGs in [art/plants](art/plants). Replace both `pine.png` and `pine2.png`, or change their names in [Landscape](src/Landscape.java). Restart to reload images. |
| Make taller trees | `Plant heights in cells` | Raise `PINE_MIN` and `PINE_MAX` together. One unit means one grid cell. The root stays in the same place. |
| Change wind sway | `Sway with local gusts` | [Landscape](src/Landscape.java) uses local wind and extra tilt inside the tornado. |
| Resize the pond | `Pond size` | [CourseForest](src/CourseForest.java) uses 0.03 to 0.05 for a pond covering roughly 3 to 5 percent of the map. |
| Change rain, flames or tornado art | `TORNADO_HEIGHT` | [FireWeather](src/FireWeather.java) lists sizes, raindrop count and numbered PNGs. The visual size does not change the weather rules. |
| Change aircraft or crew size | `Width of each unit` | [CrewView](src/CrewView.java) sets widths in cells. Replace pictures in [art/units](art/units). |
| Change what appears on hover | `inspection lines` | [PlantCard](src/PlantCard.java) lists the text and its position in the card. |
| Change layer order or zoom limit | `Layer order` or `MAX_ZOOM` | [ForestView](src/ForestView.java) draws the first layer at the back. |
| Replace the volcano animation | `numbered volcano` | [Menu](src/Menu.java) loads [art/menu](art/menu). Frames 0 through 23 are calm. The remaining frames show the eruption and recovery. |

## Trace one minute

1. **App.step** sends one queued order. Both the Step button and playback use this method.
2. **Simulation.step** advances Weather and asks each living Plant to update its moisture.
3. **Response.step** prepares the units that can act. **Dispatcher.allocate** checks their proposals, avoids duplicate targets and pays for approved jobs.
4. **Simulation.spread** applies those jobs, checks the four neighbors and consumes fuel. New flames begin spreading on the next minute.
5. **Minute** saves the counts, weather, unit tanks and messages. **RunScreen** and **SidePanel** display them. **Report** writes them to disk.

**Example.** In the Hills demonstration with seed 116, the nearest pond is about 15.3 cells from ignition. Ground crews deploy at minute 10. The helicopter leaves two minutes later. At four cells per minute, the flight takes four whole minutes, so it reaches the fire at minute 16. Its second drop empties its tank at minute 18. It returns to the pond at minute 22. Check the log for `FLIGHT`, `DROP`, `RETURN` and `REFILL`.

## How the modules connect

- **Terrain.** Forest and Cell supply the ground and route search. CourseForest extends Forest to connect the pond. It repeats the plant cutoffs because the shared forest stores them privately. If the team ever changes those percentages, check both `PLANT_CUT` and `plantSoil`.
- **Plants.** Each plant defines its own fuel and chance of ignition. The inspector derives moisture from the public ignition chance. If that formula changes, review `Simulation.moisture`.
- **Weather.** Weather controls actual wind and rain. Sky reads its public text summary because the measurements are private. If the team changes `Weather.toString`, update `Sky.read` at the same time.
- **Firefighting.** Roster extends the existing units to accept manual orders. Flight times travel to the pond. The dispatcher still approves each refill. A crew price and extra aircraft can be changed in Response without editing shared unit files.
- **Replay.** SeedDice generates the same sequence of numbers each time you use a given seed. Change the pond and alarm settings in CourseForest. Changing the digit positions or constants in SeedDice changes the results for a given seed.
