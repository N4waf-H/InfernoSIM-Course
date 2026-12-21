// M1. The startup commands run reports without opening the JavaFX window.
public class Main {
    public static void main(String[] args) {
        // The batch command writes detailed reports.
        if (args.length > 0 && args[0].equalsIgnoreCase("batch")) {
            System.out.println(Report.runBatch(false));
        } else if (args.length > 0 && args[0].equalsIgnoreCase("simple")) {
            // Use compact output for the second report command.
            System.out.println(Report.runBatch(true));
        } else {
            // For a desktop launch, JavaFX opens App.
            javafx.application.Application.launch(App.class, args);
        }
    }
}
