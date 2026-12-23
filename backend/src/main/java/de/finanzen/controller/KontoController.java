package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.api.JSONConfig;
import de.finanzen.exception.HttpException;
import de.finanzen.model.Konto;
import de.finanzen.service.KontoService;

public class KontoController implements HttpHandler
{
    private final KontoService kontoService;
    private static final Set<String> KONTO_FELDER = Set.of("name", "konto_art", "aktiv", "iban", "bic", "bank");

    public KontoController(KontoService kontoService)
    {
        this.kontoService = kontoService;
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
                //case "PATCH" -> handlePatch(exchange);
                case "DELETE" -> handleDelete(exchange);
                default -> {
                    //exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, PATCH, DELETE");
                    exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE");
                    throw new HttpException(405, "HTTP-Methode nicht erlaubt");
                }
            }
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im KontoController.", e);
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals("/api/konten"))
        {
            List<Konto> konten = kontoService.getAlleAktiven();
            HttpResponse.sendJSON(exchange, 200, konten);
            return;
        }

        int konto_id = getKontoId(exchange);

        Konto konto = kontoService.getById(konto_id);
        if (konto == null) throw new HttpException(404, "Konto nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, konto);
    }

    private void handlePost(HttpExchange exchange) throws SQLException, IOException
    {
        if (!exchange.getRequestURI().getPath().equals("/api/konten")) throw new HttpException(404, "Endpunkt nicht gefunden.");

        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJSONFelder(json, false);
        Konto konto = JSONConfig.getGson().fromJson(json, Konto.class);

        boolean erfolgreich;
        try
        {
            erfolgreich = kontoService.erstelle(konto);
        }
        catch (IllegalArgumentException e)
        {
            throw new HttpException(400, e.getMessage(), e);
        }
        if (!erfolgreich) throw new HttpException(500, "Konto konnte nicht erstellt werden.");
        exchange.getResponseHeaders().set("Location", "/api/konten/" + konto.getId());
        HttpResponse.sendJSON(exchange, 201, konto);
    }

    private void handlePut(HttpExchange exchange) throws SQLException, IOException
    {
        int konto_id = getKontoId(exchange);
        
        JsonObject json = HttpRequest.readJSONObject(exchange);
        validiereJSONFelder(json, true);

        Konto konto = JSONConfig.getGson().fromJson(json, Konto.class);
        konto.setId(konto_id);

        boolean erfolgreich;

        try
        {
            erfolgreich = kontoService.aktualisiere(konto);
        }
        catch (IllegalArgumentException e)
        {
            throw new HttpException(400, e.getMessage(), e);
        }

        if (!erfolgreich) throw new HttpException(500, "Konto konnte nicht aktualisiert werden.");

        HttpResponse.sendJSON(exchange, 200, konto);
    }

/*     private void handlePatch(HttpExchange exchange) throws SQLException, IOException
    {
        int konto_id = getKontoId(exchange);

        JsonObject aenderungen = HttpRequest.readJSONObject(exchange);
        if (aenderungen.isEmpty()) throw new HttpException(400, "Es wurden keine Änderungen übermittelt.");
        validiereJSONFelder(aenderungen, false);

        Konto vorhanden = kontoService.getById(konto_id);
        if (vorhanden == null) throw new ServiceException("Konto nicht gefunden.");

        JsonObject json = JSONConfig.getGson().toJsonTree(vorhanden).getAsJsonObject();

        for (String feld : aenderungen.keySet()) json.add(feld, aenderungen.get(feld));

        Konto konto = JSONConfig.getGson().fromJson(json, Konto.class);

        boolean erfolgreich;
        
        try
        {
            erfolgreich = kontoService.aktualisiere(konto);
        }
        catch (IllegalArgumentException e)
        {
            throw new HttpException(400, e.getMessage(), e);
        }

        if (!erfolgreich) throw new HttpException(500, "Konto konnte nicht aktualisiert werden.");

        HttpResponse.sendJSON(exchange, 200, konto);
    } */

    private void handleDelete(HttpExchange exchange) throws SQLException, IOException
    {
        int konto_id = getKontoId(exchange);

        boolean erfolgreich = kontoService.deaktiviere(konto_id);
        if (!erfolgreich) throw new HttpException(500, "Konto konnte nicht deaktiviert werden.");

        HttpResponse.sendNoContent(exchange);
    }

    private int getKontoId(HttpExchange exchange)
    {
        String pfad = exchange.getRequestURI().getPath();

        if (!pfad.matches("/api/konten/[0-9]+")) throw new HttpException(404, "Endpunkt nicht gefunden.");

        int konto_id;

        try
        {
            konto_id = Integer.parseInt(pfad.split("/")[3]);
        }
        catch (NumberFormatException e)
        {
            throw new HttpException(400, "Ungültige Konto-ID.");
        }

        if (konto_id <= 0)
        {
            throw new HttpException(400, "Ungültige Konto-ID.");
        }

        return konto_id;
    }

    private void validiereJSONFelder(JsonObject json, boolean vollstaendig)
    {
        for (String feld : json.keySet()) if (!KONTO_FELDER.contains(feld)) throw new HttpException(400, "Unzulässiges Feld: " + feld);
        if (vollstaendig) for (String feld : KONTO_FELDER) if (!json.has(feld)) throw new HttpException(400, "Fehlendes Feld: " + feld);

        if (json.has("aktiv")) 
        {
            JsonElement wert = json.get("aktiv");
            if (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isBoolean()) throw new HttpException(400, "Das Feld aktiv muss ein Boolean sein.");
        }

        for (String feld : KONTO_FELDER)
        {
            if (feld.equals("aktiv") || !json.has(feld)) continue;
            JsonElement wert = json.get(feld);
            if (!wert.isJsonNull() && (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isString())) throw new HttpException(400, "Das Feld "+ feld+" muss ein String sein.");
        }
    }
}
