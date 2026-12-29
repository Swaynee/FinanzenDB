package de.finanzen;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import de.finanzen.api.HttpServerManager;
import de.finanzen.controller.BudgetController;
import de.finanzen.controller.KontoController;
import de.finanzen.controller.NotizController;
import de.finanzen.controller.TransaktionController;
import de.finanzen.controller.TransaktionWiederkehrendController;
import de.finanzen.controller.TransaktionsartController;
import de.finanzen.logging.LoggerConfig;
import de.finanzen.repository.BuchungRepository;
import de.finanzen.repository.BudgetBuchungRepository;
import de.finanzen.repository.BudgetRepository;
import de.finanzen.repository.KontoRepository;
import de.finanzen.repository.NotizRepository;
import de.finanzen.repository.TransaktionRepository;
import de.finanzen.repository.TransaktionWiederkehrendRepository;
import de.finanzen.repository.TransaktionsartRepository;
import de.finanzen.service.BuchungService;
import de.finanzen.service.BudgetBuchungService;
import de.finanzen.service.BudgetService;
import de.finanzen.service.FinanzenService;
import de.finanzen.service.KontoService;
import de.finanzen.service.NotizService;
import de.finanzen.service.TransaktionService;
import de.finanzen.service.TransaktionWiederkehrendService;
import de.finanzen.service.TransaktionsartService;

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

            NotizRepository notizRepository = new NotizRepository();
            NotizService    notizService    = new NotizService(notizRepository);
            NotizController notizController = new NotizController(notizService);

            TransaktionsartRepository transaktionsartRepository = new TransaktionsartRepository();
            TransaktionsartService    transaktionsartService    = new TransaktionsartService(transaktionsartRepository);
            TransaktionsartController transaktionsartController = new TransaktionsartController(transaktionsartService);

            TransaktionWiederkehrendRepository transaktionWiederkehrendRepository = new TransaktionWiederkehrendRepository(transaktionsartRepository, kontoRepository, budgetRepository);
            TransaktionWiederkehrendService    transaktionWiederkehrendService    = new TransaktionWiederkehrendService(transaktionWiederkehrendRepository, transaktionsartRepository, kontoRepository, budgetRepository);
            TransaktionWiederkehrendController transaktionWiederkehrendController = new TransaktionWiederkehrendController(transaktionWiederkehrendService);

            TransaktionRepository transaktionRepository = new TransaktionRepository(transaktionsartRepository, transaktionWiederkehrendRepository);
            TransaktionService    transaktionService    = new TransaktionService(transaktionRepository, transaktionsartRepository);

            BuchungRepository buchungRepository = new BuchungRepository(transaktionRepository, kontoRepository);
            BuchungService    buchungService    = new BuchungService(buchungRepository, kontoRepository);

            BudgetBuchungRepository budgetBuchungRepository = new BudgetBuchungRepository(transaktionRepository, budgetRepository);
            BudgetBuchungService    budgetBuchungService    = new BudgetBuchungService(budgetBuchungRepository, budgetRepository);

            FinanzenService       finanzenService       = new FinanzenService(transaktionService, buchungService, budgetBuchungService, transaktionWiederkehrendService);
            TransaktionController transaktionController = new TransaktionController(transaktionService, finanzenService);

            HttpServerManager server = new HttpServerManager();
            server.registriereController("/api/konten", kontoController);
            server.registriereController("/api/budgets", budgetController);
            server.registriereController("/api/notizen", notizController);
            server.registriereController("/api/transaktionsarten", transaktionsartController);
            server.registriereController("/api/wiederkehrende", transaktionWiederkehrendController);
            server.registriereController("/api/transaktionen", transaktionController);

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
