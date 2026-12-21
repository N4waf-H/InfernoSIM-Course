# InfernoSIM Course

A JavaFX wildfire simulator for EE364. Phase 1 follows a fire without intervention. Phase 2 adds ground crews, a helicopter and a tanker. Compare runs the other phase with the same seed, terrain, weather and ignition.

**Practising for a demonstration?** Open the [student edit guide](EDITING.md). It gives exact search terms, worked changes and a way to check each result.

## Compile and run

Use JDK 17 and the JavaFX 21 SDK for your operating system. Copy the contents of the SDK's `lib` folder into a local `lib` folder beside `src` and `art`. The tested Windows setup uses JavaFX 21.0.5. Open a terminal in this project's root so the pictures load.

```
javac -encoding UTF-8 --module-path lib --add-modules javafx.controls -d out src/*.java
java --module-path lib --add-modules javafx.controls -cp out Main
```

In IntelliJ, use JDK 17, mark `src` as the sources root, add the JavaFX library, run `Main` with VM options `--module-path lib --add-modules javafx.controls` and use the project root as the working directory. Rebuild after changing a constant.

## Try a run

Choose **Settings → Hills → Phase 2 → Auto**, type seed **116** and leave ignition blank on a 30 by 30 map. Press **Start**, then **Play** or **Step**. The alarm comes at minute 8, crews deploy at 10, the helicopter drops water at 16 and the tanker at 19. The automatic run ends after 39 minutes with 150 affected cells. Compare shows 293 cells in Phase 1.

- **New Run** changes the seed. **Reset** and **Replay** keep the original setup. Give the same manual orders to repeat a manually directed run.
- Use **+**, **−** and **Fit** for zoom, drag to pan, and hover to inspect a plant.
- Select a ready unit and click a target or choose **Refill**. The next minute uses one queued order. **Cancel** removes it.
- **Export** writes to `reports/`. Export after **Compare** for both phases.

## Repeat the ten reference cases

| Command after compilation | Output | Mean reduction |
|---|---|---|
| `java -cp out Main batch` or **10 Runs** | Original team cases in `reports/` | 64.6% |
| `java -cp out Main simple` | Simplified project's cases in `simple-reports/` | 52.6% |

The fixed cases use their original starting rules. The interactive forest has a connected pond, random ignition, delayed detection and distance-based flights. The two reference sets use different station, flight and refill rules.

## File list

Every name below is a Java file in `src/`. The numbered PNGs in `art/` are the images used at run time.

| Area | Files |
|---|---|
| M1 startup and screens | Main, App, Menu, RunScreen, SidePanel, Style, PixelTitle |
| M1 clock, readings and reports | Settings, Simulation, Sky, Minute, Report |
| M1 forest setup and drawing | CourseForest, SeedDice, ForestView, MapArt, Landscape, PlantCard, FireWeather, CrewView |
| M1 orders and response timing | Response, Roster, Flight, Order, DecisionLog |
| M2 terrain | Forest, Cell |
| M3 vegetation | Plant, Grass, Shrub, Pine, Oak |
| M4 weather | Weather |
| M5 firefighting | Action, Firefighter, Unit, WaterCrew, FirebreakCrew, Volunteer, Aircraft, Helicopter, AirTanker, Dispatcher |

Based on [InfernoSIM-Simple](https://github.com/ablobeus/InfernoSIM-Simple/tree/355ca16bb439bc33c6a4b19158f24e1e0f3dfa6e) and the team's working version of InfernoSIM. The two textbook substitutions in the shared files are square-root distances in Weather and the direction calculation in Aircraft.
