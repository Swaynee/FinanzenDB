package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Set;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.api.JSONConfig;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.HttpException;
import de.finanzen.model.TransaktionWiederkehrend;
import de.finanzen.service.TransaktionWiederkehrendService;

public class TransaktionWiederkehrendController implements HttpHandler
{
    private final TransaktionWiederkehrendService transaktionWiederkehrendService;
    private static final String                   BASIS_PFAD = "/api/wiederkehrend";
    private static final Set<String>              FELDER     = Set.of("transaktionsart", "konto", "konto_ziel", "budget", "budget_ziel", "beschreibung", "betrag", "zahlungstag", "planungsmonat_versatz", "gueltig_ab", "gueltig_bis");

    public TransaktionWiederkehrendController(TransaktionWiederkehrendService transaktionWiederkehrendService)
    {
        this.transaktionWiederkehrendService = transaktionWiederkehrendService;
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

                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, POST, PUT");
                    throw new HttpException(405, "HTTP-Methode nicht erlaubt.");
                }
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im TransaktionWiederkehrendController.", e);
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD))
        {
            HttpResponse.sendJSON(exchange, 200, transaktionWiederkehrendService.getAlleGueltige());
            return;
        }

        int                      id          = HttpRequest.readId(exchange, BASIS_PFAD);
        TransaktionWiederkehrend wiederkehrend = transaktionWiederkehrendService.getById(id);
        if (wiederkehrend == null) throw new EntityNotFoundException("Wiederkehrende Transaktion nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, wiederkehrend);
    }

    private void handlePost(HttpExchange exchange) throws SQLException, IOException
    {
        if (!exchange.getRequestURI().getPath().equals(BASIS_PFAD)) throw new HttpException(404, "Endpunkt nicht gefunden.");

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJsonFelder(json, false);

        TransaktionWiederkehrend wiederkehrend = JSONConfig.getGson().fromJson(json, TransaktionWiederkehrend.class);
        if (!transaktionWiederkehrendService.erstelle(wiederkehrend)) throw new HttpException(500, "Wiederkehrende Transaktion konnte nicht erstellt werden.");

        wiederkehrend = transaktionWiederkehrendService.getById(wiederkehrend.getId());

        exchange.getResponseHeaders().set("Location", BASIS_PFAD + "/" + wiederkehrend.getId());

        HttpResponse.sendJSON(exchange, 201, wiederkehrend);
    }

    private void handlePut(HttpExchange exchange) throws SQLException, IOException
    {
        int id = HttpRequest.readId(exchange, BASIS_PFAD);

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJsonFelder(json, true);

        TransaktionWiederkehrend wiederkehrend = JSONConfig.getGson().fromJson(json, TransaktionWiederkehrend.class);
        wiederkehrend.setId(id);
        if (!transaktionWiederkehrendService.aktualisiere(wiederkehrend)) throw new HttpException(500, "Wiederkehrende Transaktion konnte nicht aktualisiert werden.");

        wiederkehrend = transaktionWiederkehrendService.getById(wiederkehrend.getId());

        HttpResponse.sendJSON(exchange, 200, wiederkehrend);
    }

    private void validiereJsonFelder(JsonObject json, boolean vollstaendig)
    {
        JSONConfig.validiereErlaubteFelder(json, FELDER);

        if (vollstaendig) JSONConfig.validierePflichtfelder(json, FELDER);

        JSONConfig.validiereString(json, "beschreibung", false);
        JSONConfig.validiereBigDecimal(json, "betrag", false);
        JSONConfig.validiereLocalDate(json, "gueltig_ab", false);
        JSONConfig.validiereLocalDate(json, "gueltig_bis", true);

        JSONConfig.validiereInteger(json, "zahlungstag");
        JSONConfig.validiereInteger(json, "planungsmonat_versatz");

        JSONConfig.validiereReferenz(json, "transaktionsart", "transaktionsart_id", false);
        JSONConfig.validiereReferenz(json, "konto", "konto_id", true);
        JSONConfig.validiereReferenz(json, "konto_ziel", "konto_id", true);
        JSONConfig.validiereReferenz(json, "budget", "budget_id", true);
        JSONConfig.validiereReferenz(json, "budget_ziel", "budget_id", true);
    }
}