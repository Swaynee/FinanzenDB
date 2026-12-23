package de.finanzen;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.api.HttpServerManager;
import de.finanzen.controller.BudgetController;
import de.finanzen.controller.KontoController;
import de.finanzen.logging.LoggerConfig;
import de.finanzen.repository.BudgetRepository;
import de.finanzen.repository.KontoRepository;
import de.finanzen.service.BudgetService;
import de.finanzen.service.KontoService;

public class Main
{
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args)
    {
        try
        {
            LoggerConfig.setup();
            LOGGER.log(Level.INFO, "Anwendung wird gestartet.");

            KontoRepository kontoRepository = new KontoRepository();
            KontoService    kontoService    = new KontoService(kontoRepository);
            KontoController kontoController = new KontoController(kontoService);

            BudgetRepository budgetRepository = new BudgetRepository();
            BudgetService    budgetService    = new BudgetService(budgetRepository);
            BudgetController budgetController = new BudgetController(budgetService);

            HttpServerManager server = new HttpServerManager();
            server.registriereController("/api/konten", kontoController);
            server.registriereController("/api/budgets", budgetController);

            Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
            server.start();
        }
        catch (IOException | RuntimeException e)
        {
            LOGGER.log(Level.SEVERE, "Anwendung konnte nicht gestartet werden.");
            System.exit(1);
        }
    }
}
