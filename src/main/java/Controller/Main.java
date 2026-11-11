package Controller;

import UI.ClassRosterApp;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) { }
        SwingUtilities.invokeLater(() -> {
            ClassRosterApp app = new ClassRosterApp(args.length>0 && args[0].equals("--screenshots"));
            if (args.length>0 && args[0].equals("--screenshots")) {
                try { app.captureScreens(Path.of(args.length>1?args[1]:"screenshots")); }
                catch (Exception e) { e.printStackTrace(); }
                finally { app.dispose(); }
            } else if (app.isReady()) app.setVisible(true);
        });
    }
}
