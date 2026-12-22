package de.finanzen.logging;

import java.io.IOException;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoggerConfig 
{
    public static void setup() throws IOException
    {
        Logger rootLogger = Logger.getLogger("");

        // Vorhandene Handler entfernen
        for (Handler handler : rootLogger.getHandlers())
        {
            rootLogger.removeHandler(handler);
            handler.close();
        }
            

        // Globales Log-Level
        rootLogger.setLevel(Level.INFO);
        Logger.getLogger("de.finanzen").setLevel(Level.FINE);

        // -------------------------------------------------
        // Konsole
        // -------------------------------------------------

        ConsoleHandler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(Level.INFO);
        consoleHandler.setFormatter(new LogFormatter());

        rootLogger.addHandler(consoleHandler);

        // -------------------------------------------------
        // Logdatei
        // -------------------------------------------------

        FileHandler fileHandler = new FileHandler("finanzen.log", true);
        fileHandler.setLevel(Level.FINE);
        fileHandler.setFormatter(new LogFormatter());

        rootLogger.addHandler(fileHandler);
    }
}
