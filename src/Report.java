import java.io.File;
import java.io.FileNotFoundException;
import java.io.PrintWriter;

// M1. Report files, phase comparisons and the ten test cases.
public class Report {
    private static final String LINE = "========================================================================";
    // The batch terrain list uses 0 for plains, 1 for hills and 2 for mountains.
    private static final int[] TERRAIN = {0, 1, 2, 0, 1, 2, 0, 1, 2, 0};
    // Pair each terrain with a storm setting at the same position in this list.
    private static final String[] STORM = {"OFF", "AUTO", "AUTO", "OFF", "AUTO", "OFF", "AUTO", "AUTO", "OFF", "TEST"};

    // Complete a fast comparison by taking steps without waiting for animation.
    public static Simulation finish(Simulation sim) {
        while (!sim.isFinished()) sim.step();
        return sim;
    }

    // Measure the damage reduction as a percentage of the Phase 1 total.
    public static double reduction(int a, int b) {
        return 100.0 * (a - b) / a;
    }

    // The comparison message shows both totals and explains which phase did better.
    public static String compare(Simulation first, Simulation second) {
        int a = first.getAffected(), b = second.getAffected();
        String change = String.format("%.1f%%", Math.abs(reduction(a, b)));
        String totals = "Phase 1   " + a + " cells      /      Phase 2   " + b + " cells";
        if (a == b) return totals + "\nBoth runs affected the same number of cells.";
        if (a < b) return totals + "\nDamage increased by " + change;
        return totals + "\nFirefighters reduced damage by " + change;
    }

    // Use separate batch folders so one mode cannot overwrite the other's files.
    public static String runBatch(boolean simple) {
        String mode = simple ? "simple" : "batch";
        String folder = simple ? "simple-reports" : "reports";
        new File(folder).mkdirs();
        String text = String.format("%-11s %5s %-10s %-5s %6s %6s %10s%n",
                "file", "seed", "terrain", "storm", "A", "B", "reduction");
        double sum = 0;
        int improved = 0;
        for (int i = 0; i < TERRAIN.length; i++) {
            Settings choices = new Settings();
            // Both phases use the same test seeds, beginning at 101.
            choices.seed = 101 + i;
            choices.terrain = TERRAIN[i];
            choices.storm = STORM[i];
            choices.phase = 1;
            Simulation one = finish(new Simulation(choices, mode));
            choices.phase = 2;
            Simulation two = finish(new Simulation(choices, mode));
            // Number the batch files in order, starting at 01.
            String file = String.format("run_%02d.txt", i + 1);
            write(folder + "/" + file, one, two, simple);
            int a = one.getAffected(), b = two.getAffected();
            if (b < a) improved++;
            sum += reduction(a, b);
            text += String.format("%-11s %5d %-10s %-5s %6d %6d %9.1f%%%n", file, choices.seed,
                    Forest.TERRAINS[choices.terrain], choices.storm, a, b, reduction(a, b));
        }
        // If the case count changes, update these totals and the button in Menu.
        text += "Saved 10 files in " + folder + "/.  Improved " + improved + " of 10.";
        text += String.format("  Mean reduction %.1f%%", sum / TERRAIN.length);
        if (!simple) text += " over 10 valid pairs";
        return text + ".";
    }

    // The export filename includes the seed, terrain and a label for one phase or a pair.
    public static String save(Simulation sim, Simulation other) {
        new File("reports").mkdirs();
        Settings s = sim.settings;
        String label = other == null ? "phase" + s.phase : "pair";
        String path = "reports/infernosim_seed" + s.seed + "_" + Forest.TERRAINS[s.terrain].toLowerCase()
                + "_" + label + ".txt";
        if (s.phase == 1) write(path, sim, other, false);
        else write(path, other, sim, false);
        return path;
    }

    private static void write(String path, Simulation one, Simulation two, boolean simple) {
        try (PrintWriter out = new PrintWriter(path)) {
            if (simple) {
                writeSimple(out, one, two);
                return;
            }
            // The report title explains how long a simulation step lasts.
            out.println("InfernoSIM report  (time unit: 1 step = 1 minute)");
            out.println(LINE);
            if (one != null) writePhase(out, one);
            if (two != null) writePhase(out, two);
            // The final rows show why each phase stopped and how many cells caught fire.
            out.println("FOOTER");
            out.printf("%-6s %-6s %8s %6s %6s %12s%n", "phase", "stop", "elapsed", "A", "B", "reductionPct");
            String a = one == null ? "-" : "" + one.getAffected();
            String b = two == null ? "-" : "" + two.getAffected();
            String percent = "N/A";
            if (one != null && two != null) {
                percent = String.format("%.1f%%", reduction(one.getAffected(), two.getAffected()));
            }
            for (Simulation sim : new Simulation[] {one, two}) {
                if (sim != null) {
                    out.printf("%-6d %-6s %8d %6s %6s %12s%n", sim.getPhase(), sim.stopReason(),
                            sim.getMinute(), a, b, percent);
                }
            }
        } catch (FileNotFoundException ex) {
            throw new IllegalArgumentException("Could not write " + path);
        }
    }

    // The phase header records the map, starting fire and weather mode.
    private static void writePhase(PrintWriter out, Simulation sim) {
        Settings s = sim.settings;
        out.println("HEADER  (phase " + s.phase + ")");
        out.printf("%-6s %-10s %4s %4s %-8s %7s %-5s %5s%n", "seed", "terrain", "rows", "cols",
                "start", "minutes", "mode", "phase");
        String start = "(" + sim.getStartRow() + "," + sim.getStartCol() + ")";
        out.printf("%-6s %-10s %4d %4d %-8s %7d %-5s %5d%n", s.seed, Forest.TERRAINS[s.terrain],
                s.rows, s.cols, start, sim.getMinute(), s.storm, s.phase);
        out.println();
        out.println("WEATHER");
        out.printf("%4s %6s %11s %4s %-10s %-12s%n", "step", "tempC", "humidityPct", "rain", "wind", "stormCenter");
        for (Minute m : sim.history) out.println(m.conditions);
        out.println();
        // Keep the fire totals in the same order as their column headings.
        out.println("FIRE");
        out.printf("%4s %4s %6s %8s %6s %7s %6s%n", "step", "new", "active", "affected", "burned", "cleared", "intact");
        for (Minute m : sim.history) {
            out.printf("%4d %4d %6d %8d %6d %7d %6d%n", m.time, m.newFlames, m.active, m.affected,
                    m.burned, m.cleared, m.intact);
        }
        out.println();
        // The crew table lists actions and remaining supplies for each minute.
        out.println("RESPONSE");
        out.printf("%4s %-58s %-22s %7s %4s %6s%n", "step", "decisions", "unitWater", "reserve", "used", "budget");
        for (Minute m : sim.history) {
            out.printf("%4d %-58s %-22s %7d %4d %6d%n", m.time, m.codes(), m.tanks, m.reserve, m.used, m.credits);
        }
        out.println();
        out.println("DECISION LOG  (phase " + s.phase + ")");
        for (String line : sim.getLog()) out.println(line);
        out.println("------------------------------------------------------------------------");
    }

    // Main simple writes both phases in a shorter report.
    private static void writeSimple(PrintWriter out, Simulation one, Simulation two) {
        out.println("InfernoSIM report  (1 step = 1 minute)");
        for (Simulation sim : new Simulation[] {one, two}) {
            out.println(LINE);
            out.println(sim.settings());
            out.println("step  new active affected burned cleared  weather");
            for (Minute m : sim.history) {
                out.printf("%4d %4d %6d %8d %6d %7d  %s%n", m.time, m.newFlames, m.active, m.affected,
                        m.burned, m.cleared, m.weather);
            }
            if (sim.getPhase() == 2) {
                out.println("DECISIONS");
                for (String line : sim.getLog()) out.println(line);
            }
            out.println("stop " + sim.stopReason() + " after " + sim.getMinute() + " minutes");
        }
        out.println(LINE);
        out.printf("A = %d, B = %d, reduction %.1f%%%n", one.getAffected(), two.getAffected(),
                reduction(one.getAffected(), two.getAffected()));
    }
}
