package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.api.JSONConfig;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.HttpException;
import de.finanzen.model.Budget;
import de.finanzen.service.BudgetService;

public class BudgetController implements HttpHandler
{
    private final BudgetService      budgetService;
    private static final Set<String> BUDGET_FELDER = Set.of("name", "aktiv");
    private static final String      BASIS_PFAD    = "/api/budgets";

    public BudgetController(BudgetService budgetService)
    {
        this.budgetService = budgetService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException
    {
        try
        {
            switch (exchange.getRequestMethod())
            {
                case "GET" -> handleGet(exchange);
                case "POST" -> handlePost(exchange);
                case "PUT" -> handlePut(exchange);
                case "DELETE" -> handleDelete(exchange);

                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE");
                    throw new HttpException(405, "HTTP-Methode nicht erlaubt.");
                }
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im BudgetController.", e);
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD))
        {
            List<Budget> budgets = budgetService.getAlleAktiven();
            HttpResponse.sendJSON(exchange, 200, budgets);
            return;
        }

        int budget_id = HttpRequest.readId(exchange, BASIS_PFAD);

        Budget budget = budgetService.getById(budget_id);

        if (budget == null) throw new EntityNotFoundException("Budget nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, budget);
    }

    private void handlePost(HttpExchange exchange) throws SQLException, IOException
    {
        if (!exchange.getRequestURI().getPath().equals(BASIS_PFAD)) throw new HttpException(404, "Endpunkt nicht gefunden.");

        JsonObject json = HttpRequest.readJSONObject(exchange);

        validiereJsonFelder(json, false);

        Budget budget = JSONConfig.getGson().fromJson(json, Budget.class);

        if (!budgetService.erstelle(budget)) throw new HttpException(500, "Budget konnte nicht erstellt werden.");

        exchange.getResponseHeaders().set("Location", "/api/budgets/" + budget.getId());

        HttpResponse.sendJSON(exchange, 201, budget);
    }

    private void handlePut(HttpExchange exchange) throws SQLException, IOException
    {
        int budget_id = HttpRequest.readId(exchange, BASIS_PFAD);

        JsonObject json = HttpRequest.readJSONObject(exchange);

        validiereJsonFelder(json, true);

        Budget budget = JSONConfig.getGson().fromJson(json, Budget.class);
        budget.setId(budget_id);

        if (!budgetService.aktualisiere(budget)) throw new HttpException(500, "Budget konnte nicht aktualisiert werden.");

        HttpResponse.sendJSON(exchange, 200, budget);
    }

    private void handleDelete(HttpExchange exchange) throws SQLException, IOException
    {
        int budget_id = HttpRequest.readId(exchange, BASIS_PFAD);

        if (!budgetService.deaktiviere(budget_id)) throw new HttpException(500, "Budget konnte nicht deaktiviert werden.");

        HttpResponse.sendNoContent(exchange);
    }

    private void validiereJsonFelder(JsonObject json, boolean vollstaendig)
    {
        JSONConfig.validiereErlaubteFelder(json, BUDGET_FELDER);

        if (vollstaendig) JSONConfig.validierePflichtfelder(json, BUDGET_FELDER);

        JSONConfig.validiereString(json, "name", false);
        JSONConfig.validiereBoolean(json, "aktiv");
    }
}