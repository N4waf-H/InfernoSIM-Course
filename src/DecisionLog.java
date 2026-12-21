import java.util.ArrayList;

// M1. Describe the actions and costs after Dispatcher approves them.
public class DecisionLog {
    // Use the longer volunteer name in the dispatch log.
    public static String name(Unit unit) {
        if (unit instanceof Volunteer) return "U" + unit.getId() + " CivilianVolunteer";
        return unit.toString();
    }

    // Match each dispatch entry to the approved job for that unit, if any.
    public static void write(ArrayList<String> lines, Dispatcher dispatcher, ArrayList<Action> jobs,
                             Order order, int credits, int reserve, int cols) {
        int i = 0;
        for (Unit unit : dispatcher.getUnits()) {
            String line = dispatcher.getLog().get(i++);
            Action job = receipt(jobs, unit);
            if (job == null) {
                lines.add(refused(line, unit));
                continue;
            }
            // Track the remaining reserve after each refill in case several units refill together.
            int transfer = Math.min(reserve, job.water);
            if (job.kind.equals("REFILL")) reserve -= transfer;
            String text = approved(job, unit, cols, credits, transfer, reserve);
            if (unit.getId() == order.id && !order.kind.isEmpty()) text += order.note;
            lines.add(text);
            credits -= job.cost;
        }
        // Start the idle message with HOLD so the report can use it as a short code.
        if (jobs.isEmpty()) lines.add("HOLD no action approved");
    }

    private static Action receipt(ArrayList<Action> jobs, Unit unit) {
        for (Action job : jobs) {
            if (job.unitId == unit.getId()) return job;
        }
        return null;
    }

    // Explain a refill refusal when the shared water supply runs out.
    private static String refused(String line, Unit unit) {
        if (line.startsWith("EMPTY ")) return "WATER " + name(unit) + " reserve is empty, cannot refill";
        // Put the drop coordinates after the aircraft name when a drop is refused.
        if (unit instanceof Aircraft && line.contains(" (")) {
            String reason = unit.getReason();
            int space = reason.indexOf(' ');
            return reason.substring(0, space) + " " + name(unit) + reason.substring(space);
        }
        // Use the singular word credit in a one-credit warning for digging.
        if (line.startsWith("BUDGET ") && digging(unit)) {
            line = line.replace("1 credits", "1 credit");
        }
        return line.replace(unit.toString(), name(unit));
    }

    private static boolean digging(Unit unit) {
        if (unit instanceof Roster.Helper) return ((Roster.Helper) unit).digging;
        return unit instanceof FirebreakCrew;
    }

    // Report movement and refill jobs without a list of target cells.
    private static String approved(Action job, Unit unit, int cols, int credits, int transfer, int reserve) {
        String start = job.kind + " " + name(unit);
        String where = "(" + job.row + "," + job.col + ")";
        if (job.kind.equals("MOVE")) return start + " to " + where;
        if (job.kind.equals("REFILL")) return start + " +" + transfer + " water, reserve " + reserve;
        // Start cell numbering at zero and count from left to right across each row.
        ArrayList<Integer> targets = new ArrayList<>();
        for (Cell cell : job.targets) targets.add(cell.getRow() * cols + cell.getCol());
        // Show the credit and water balances before and after each job.
        String cost = " credits " + credits + "->" + (credits - job.cost);
        if (job.kind.equals("BREAK")) return start + " clears " + where + " targets " + targets + cost;
        int water = unit.getWater();
        return start + " on " + where + " targets " + targets
                + " water " + (water + job.water) + "->" + water + cost;
    }
}
