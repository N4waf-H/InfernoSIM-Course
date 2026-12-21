// M1. Run Main for the window. The two report commands work without opening JavaFX.
public class Main {
    public static void main(String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("batch")) {
            System.out.println(Report.runBatch(false));
        } else if (args.length > 0 && args[0].equalsIgnoreCase("simple")) {
            System.out.println(Report.runBatch(true));
        } else {
            javafx.application.Application.launch(App.class, args);
        }
    }
}
