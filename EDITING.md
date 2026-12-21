# Editing InfernoSIM

Open the linked source line, change one value, rebuild, and replay the same seed to check the effect. In IntelliJ, press **Ctrl + G** to jump to a line in the open file.

## Window and controls

| Change | Source | What to edit |
|---|---|---|
| Change only the name beside the window icon | [App.java, line 46](src/App.java#L46) | To keep the in-app headings, replace only the argument of `stage.setTitle(...)` in App.java. For example, use `stage.setTitle("Forest Lab");` for the desktop window alone. |
| Rename the program | [App.java, line 13](src/App.java#L13) | Set `TITLE` in App.java to rename the app in all three places. The pixel letters support A to Z, numbers and spaces. |
| Center the title or move it left | [Menu.java, line 59](src/Menu.java#L59) | Menu uses `Pos.CENTER`. Try `Pos.CENTER_LEFT`. |
| Resize the menu heading | [Menu.java, line 56](src/Menu.java#L56) | Change the menu pixel size from 7 to 6 in Menu.java. The small heading in RunScreen uses 3. |
| Change a letter's shape | [PixelTitle.java, line 7](src/PixelTitle.java#L7) | PixelTitle stores one letter per line. Each group of five digits draws one row. |
| Set the typeface for labels and buttons | [Style.java, line 16](src/Style.java#L16) and [Style.java, line 31](src/Style.java#L31) | In Style.java, choose the family for regular labels and the size for standard buttons. Unit buttons have their own font in SidePanel.java. |
| Set the initial window width and height | [App.java, line 15](src/App.java#L15) | Set `WIDTH` and `HEIGHT` in pixels. Restart the app to see the change. |
| Reorder Start and Settings | [Menu.java, line 76](src/Menu.java#L76) | Rearrange the names in the HBox in Menu. Leave each button's event handler attached. |
| Put the side panel on the left | [RunScreen.java, line 57](src/RunScreen.java#L57) | In RunScreen, replace `setRight(panel)` with `setLeft(panel)`. |
| Move the weather or graph | [SidePanel.java, line 61](src/SidePanel.java#L61) | In SidePanel, move the panel name earlier or later in the list. |
| Rearrange playback controls | [RunScreen.java, line 110](src/RunScreen.java#L110) | Move a button inside the row in RunScreen. |
| Play twice as fast | [App.java, line 18](src/App.java#L18) | Change `MINUTE_MS` from 600 to 300. Keep the slider at 1 while comparing. |
| Animate trees more often | [App.java, line 20](src/App.java#L20) | Lower `FRAME_MS` from 80 to 50 for more frequent animation. The fire still advances on the simulation clock. |
| Change graph colors | [SidePanel.java, line 179](src/SidePanel.java#L179) and [SidePanel.java, line 50](src/SidePanel.java#L50) | Set the two plot colors in SidePanel.java and update the matching labels beside the graph. |

## Firefighters and resources

Use the interactive window to check these edits. The detailed reports also use Response for unit settings. Compact reports use the units created in Dispatcher.

| Change | Source | What to edit |
|---|---|---|
| Charge four credits per water crew spray | [Response.java, line 5](src/Response.java#L5) | Set `WATER_CREW_COST` to 4. Roster applies the price to the hose, and Dispatcher checks and deducts the credits. |
| Send three airplanes | [Response.java, line 10](src/Response.java#L10) | Set `TANKERS` to 3. Roster gives each airplane its own ID. |
| Add a helicopter | [Response.java, line 8](src/Response.java#L8) | Set `HELICOPTERS` to 2. The first aircraft has ID 4. |
| Change available money or water | [Simulation.java, line 6](src/Simulation.java#L6) | Simulation sets `CREDITS` and `WATER`. These are shared balances, separate from unit tanks. |
| Change when smoke is reported | [CourseForest.java, line 21](src/CourseForest.java#L21) | CourseForest rolls between `earliest` and `latest`, including both limits. |
| Change ground crew delay | [Response.java, line 12](src/Response.java#L12) | Increase `MOBILIZE` to add more minutes between the smoke report and deployment. |
| Change flight speed or takeoff delay | [Flight.java, line 5](src/Flight.java#L5) and [Flight.java, line 11](src/Flight.java#L11) | In Flight.java, change the speed in cells per minute or the delay after crew deployment. Keep both speeds positive. |
| Change a manual order | [App.java, line 140](src/App.java#L140) | App chooses a job from the selected unit and clicked cell. Order checks that job on the next minute. |
| Change the time limit | [Simulation.java, line 7](src/Simulation.java#L7) | Set `MAX_MINUTES` in Simulation. A run can end sooner if the fire goes out. |

**Check the changes.** On a normal 30 by 30 Phase 2 map, three tankers plus one helicopter and three ground units give seven buttons. Scroll the side panel to see them all. Export the report and find a `WATER U1` line. With a four-credit hose, its two credit values differ by four. A move costs nothing.

## Trees, water and weather

| Change | Source | What to edit |
|---|---|---|
| Replace tree pixel art | [Landscape.java, line 11](src/Landscape.java#L11) and [Landscape.java, line 13](src/Landscape.java#L13) | Put transparent PNGs in [art/plants](art/plants). Replace both `pine.png` and `pine2.png`, or change their names in Landscape. Restart to reload images. |
| Make taller trees | [Landscape.java, line 23](src/Landscape.java#L23) | Raise `PINE_MIN` and `PINE_MAX` together. One unit means one grid cell. The root stays in the same place. |
| Change wind sway | [Landscape.java, line 208](src/Landscape.java#L208) and [Landscape.java, line 217](src/Landscape.java#L217) | Landscape uses local wind and extra tilt inside the tornado. |
| Resize the pond | [CourseForest.java, line 7](src/CourseForest.java#L7) | CourseForest uses 0.03 to 0.05 for a pond covering roughly 3 to 5 percent of the map. |
| Change rain, flames or tornado art | [FireWeather.java, line 19](src/FireWeather.java#L19) and [FireWeather.java, line 21](src/FireWeather.java#L21) and [FireWeather.java, line 23](src/FireWeather.java#L23) | FireWeather lists sizes, raindrop count and numbered PNGs. The visual size does not change the weather rules. |
| Change aircraft or crew size | [CrewView.java, line 16](src/CrewView.java#L16) | CrewView.java sets the three widths in cells. Replace the matching PNGs in [art/units](art/units). |
| Change what appears on hover | [PlantCard.java, line 36](src/PlantCard.java#L36) | PlantCard lists the text and its position in the card. |
| Change layer order or zoom limit | [ForestView.java, line 79](src/ForestView.java#L79) and [ForestView.java, line 22](src/ForestView.java#L22) | In ForestView, the first layer sits at the back. Set `MAX_ZOOM` to change the magnification limit. |
| Replace the volcano animation | [Menu.java, line 38](src/Menu.java#L38) | Menu loads [art/menu](art/menu). Frames 0 through 23 are calm. The remaining frames show the eruption and recovery. |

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
