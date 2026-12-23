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
import de.finanzen.model.Notiz;
import de.finanzen.service.NotizService;

public class NotizController implements HttpHandler
{
    private final NotizService       notizService;
    private static final String      BASIS_PFAD   = "/api/notizen";
    private static final Set<String> NOTIZ_FELDER = Set.of("text", "betrag", "faellig", "geloescht");

    public NotizController(NotizService notizService)
    {
        this.notizService = notizService;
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
            throw new RuntimeException("Datenbankfehler im NotizController.", e);
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD))
        {
            List<Notiz> notizen = notizService.getAlle();
            HttpResponse.sendJSON(exchange, 200, notizen);
            return;
        }

        int notiz_id = HttpRequest.readId(exchange, BASIS_PFAD);
        Notiz notiz = notizService.getById(notiz_id);
        if (notiz == null) throw new EntityNotFoundException("Notiz nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, notiz);
    }

    private void handlePost(HttpExchange exchange) throws SQLException, IOException
    {
        if (!exchange.getRequestURI().getPath().equals(BASIS_PFAD)) throw new HttpException(404, "Endpunkt nicht gefunden.");

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJsonFelder(json, false);

        Notiz notiz = JSONConfig.getGson().fromJson(json, Notiz.class);
        if (!notizService.erstelle(notiz)) throw new HttpException(500, "Notiz konnte nicht erstellt werden.");

        exchange.getResponseHeaders().set("Location", BASIS_PFAD + "/" + notiz.getId());

        HttpResponse.sendJSON(exchange, 201, notiz);
    }

    private void handlePut(HttpExchange exchange) throws SQLException, IOException
    {
        int notiz_id = HttpRequest.readId(exchange, BASIS_PFAD);

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJsonFelder(json, true);

        Notiz notiz = JSONConfig.getGson().fromJson(json, Notiz.class);
        notiz.setId(notiz_id);
        if (!notizService.aktualisiere(notiz)) throw new HttpException(500, "Notiz konnte nicht aktualisiert werden.");

        HttpResponse.sendJSON(exchange, 200, notiz);
    }

    private void handleDelete(HttpExchange exchange) throws SQLException, IOException
    {
        int notiz_id = HttpRequest.readId(exchange, BASIS_PFAD);

        if (!notizService.loesche(notiz_id)) throw new HttpException(500, "Notiz konnte nicht gelöscht werden.");

        HttpResponse.sendNoContent(exchange);
    }

    private void validiereJsonFelder(JsonObject json, boolean vollstaendig)
    {
        JSONConfig.validiereErlaubteFelder(json, NOTIZ_FELDER);

        if (vollstaendig) JSONConfig.validierePflichtfelder(json, NOTIZ_FELDER);

        JSONConfig.validiereString(json, "text", false);
        JSONConfig.validiereBigDecimal(json, "betrag", true);
        JSONConfig.validiereLocalDate(json, "faellig", true);
        JSONConfig.validiereBoolean(json, "geloescht");
    }
}