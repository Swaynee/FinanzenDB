package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.api.JSONConfig;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.HttpException;
import de.finanzen.model.Buchung;
import de.finanzen.model.BudgetBuchung;
import de.finanzen.model.Transaktion;
import de.finanzen.service.FinanzenService;
import de.finanzen.service.TransaktionService;

public class TransaktionController implements HttpHandler
{
    private final TransaktionService transaktionService;
    private final FinanzenService finanzenService;
    private static final String BASIS_PFAD = "/api/transaktionen";

    private static final Set<String> REQUEST_FELDER = Set.of("transaktion","buchungen","budgetBuchungen");
    private static final Set<String> TRANSAKTION_FELDER = Set.of("transaktionsart","datum","planungsmonat","beschreibung");
    private static final Set<String> BUCHUNG_FELDER = Set.of("buchung_id", "konto", "betrag");
    private static final Set<String> BUDGET_BUCHUNG_FELDER = Set.of("budget_buchung_id", "budget", "betrag");

    public TransaktionController(TransaktionService transaktionService, FinanzenService finanzenService)
    {
        this.transaktionService = transaktionService;
        this.finanzenService = finanzenService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException
    {
        try
        {
            switch (exchange.getRequestMethod())
            {
                case "GET"    -> handleGet(exchange);
                case "POST"   -> handlePost(exchange);
                case "PUT"    -> handlePut(exchange);
                case "DELETE" -> handleDelete(exchange);

                default ->
                {
                    exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE");
                    throw new HttpException(405, "HTTP-Methode nicht erlaubt.");
                }
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im TransaktionController.", e);
        }
    }


    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD))
        {
            HttpResponse.sendJSON(exchange, 200, transaktionService.getAlle());
            return;
        }

        long id = HttpRequest.readLongId(exchange, BASIS_PFAD);
        Transaktion transaktion = transaktionService.getById(id);
        if (transaktion == null) throw new EntityNotFoundException("Transaktion nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, transaktion);
    }


    private void handlePost(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD + "/generieren"))
        {
            handleGenerieren(exchange);
            return;
        }

        if (!pfad.equals(BASIS_PFAD)) throw new HttpException(404, "Endpunkt nicht gefunden.");

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereRequest(json);

        Transaktion transaktion = JSONConfig.getGson().fromJson(json.getAsJsonObject("transaktion"),Transaktion.class);
        List<Buchung> buchungen = Arrays.asList(JSONConfig.getGson().fromJson(json.getAsJsonArray("buchungen"),Buchung[].class));
        List<BudgetBuchung> budgetBuchungen = Arrays.asList(JSONConfig.getGson().fromJson(json.getAsJsonArray("budgetBuchungen"),BudgetBuchung[].class));

        boolean erfolgreich = finanzenService.erstelleTransaktion(transaktion,buchungen,budgetBuchungen);
        if (!erfolgreich) throw new HttpException(500, "Transaktion konnte nicht erstellt werden.");

        transaktion = transaktionService.getById(transaktion.getId());

        exchange.getResponseHeaders().set("Location", BASIS_PFAD + "/" + transaktion.getId());

        HttpResponse.sendJSON(exchange, 201, transaktion);
    }

    private void handlePut(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private void handleDelete(HttpExchange exchange) throws SQLException, IOException
    {
        long id = HttpRequest.readLongId(exchange, BASIS_PFAD);

        if (!transaktionService.loesche(id)) throw new HttpException(500, "Transaktion konnte nicht gelöscht werden.");

        exchange.sendResponseHeaders(204, -1);
    }


    private void handleGenerieren(HttpExchange exchange) throws SQLException, IOException
    {
        boolean erfolgreich = finanzenService.erzeugeWiederkehrendeTransaktionen();

        HttpResponse.sendJSON(exchange, 200, Map.of("erfolgreich", erfolgreich,"meldung", erfolgreich ? "Generierung erfolgreich abgeschlossen.": "Generierung abgeschlossen. Mindestens eine Transaktion ist fehlgeschlagen."));
    }


    private void validiereRequest(JsonObject json)
    {
        JSONConfig.validiereErlaubteFelder(json, REQUEST_FELDER);
        JSONConfig.validierePflichtfelder(json, REQUEST_FELDER);

        if (!json.get("transaktion").isJsonObject()) throw new HttpException(400, "Transaktion muss ein JSON-Objekt sein.");
        if (!json.get("buchungen").isJsonArray()) throw new HttpException(400, "Buchungen muss ein JSON-Array sein.");
        if (!json.get("budgetBuchungen").isJsonArray()) throw new HttpException(400, "BudgetBuchungen muss ein JSON-Array sein.");

        JsonObject transaktion = json.getAsJsonObject("transaktion");

        JSONConfig.validiereErlaubteFelder(transaktion, TRANSAKTION_FELDER);
        JSONConfig.validierePflichtfelder(transaktion, TRANSAKTION_FELDER);

        JSONConfig.validiereString(transaktion, "beschreibung", false);
        JSONConfig.validiereLocalDate(transaktion, "datum", false);
        JSONConfig.validiereLocalDate(transaktion, "planungsmonat", false);

        JSONConfig.validiereReferenz(transaktion, "transaktionsart", "transaktionsart_id", false);
    }

}