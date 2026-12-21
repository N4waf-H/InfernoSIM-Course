import java.util.ArrayList;

// M1. Keep the original report wording. The Dispatcher already paid for these actions.
public class DecisionLog {
    public static String name(Unit unit) {
        if (unit instanceof Volunteer) return "U" + unit.getId() + " CivilianVolunteer";
        return unit.toString();
    }

    // Each ready unit has one log line. Only successful actions have a receipt.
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
            int transfer = Math.min(reserve, job.water);
            if (job.kind.equals("REFILL")) reserve -= transfer;
            String text = approved(job, unit, cols, credits, transfer, reserve);
            if (unit.getId() == order.id && !order.kind.isEmpty()) text += order.note;
            lines.add(text);
            credits -= job.cost;
        }
        if (jobs.isEmpty()) lines.add("HOLD no action approved");
    }

    private static Action receipt(ArrayList<Action> jobs, Unit unit) {
        for (Action job : jobs) {
            if (job.unitId == unit.getId()) return job;
        }
        return null;
    }

    private static String refused(String line, Unit unit) {
        if (line.startsWith("EMPTY ")) return "WATER " + name(unit) + " reserve is empty, cannot refill";
        // M5 puts the refused aircraft's coordinates before its name. Reports put them last.
        if (unit instanceof Aircraft && line.contains(" (")) {
            String reason = unit.getReason();
            int space = reason.indexOf(' ');
            return reason.substring(0, space) + " " + name(unit) + reason.substring(space);
        }
        if (line.startsWith("BUDGET ") && digging(unit)) {
            line = line.replace("1 credits", "1 credit");
        }
        return line.replace(unit.toString(), name(unit));
    }

    private static boolean digging(Unit unit) {
        if (unit instanceof Roster.Helper) return ((Roster.Helper) unit).digging;
        return unit instanceof FirebreakCrew;
    }

    // Number target cells from left to right so an exported run can be checked by hand.
    private static String approved(Action job, Unit unit, int cols, int credits, int transfer, int reserve) {
        String start = job.kind + " " + name(unit);
        String where = "(" + job.row + "," + job.col + ")";
        if (job.kind.equals("MOVE")) return start + " to " + where;
        if (job.kind.equals("REFILL")) return start + " +" + transfer + " water, reserve " + reserve;
        ArrayList<Integer> targets = new ArrayList<>();
        for (Cell cell : job.targets) targets.add(cell.getRow() * cols + cell.getCol());
        String cost = " credits " + credits + "->" + (credits - job.cost);
        if (job.kind.equals("BREAK")) return start + " clears " + where + " targets " + targets + cost;
        int water = unit.getWater();
        return start + " on " + where + " targets " + targets
                + " water " + (water + job.water) + "->" + water + cost;
    }
}
