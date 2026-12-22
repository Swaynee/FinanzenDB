package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpException;
import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.model.Konto;
import de.finanzen.service.KontoService;

public class KontoController implements HttpHandler 
{
    private final KontoService kontoService;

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
                case "PATCH" -> handlePatch(exchange);
                case "DELETE" -> handleDelete(exchange);
                default -> { 
                    exchange.getResponseHeaders().set("Allow", "GET, POST, PUT, PATCH, DELETE");
                    throw new HttpException(405, "HTTP-Methode nicht erlaubt");
                }
            }
        }  
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im KontoController.",e);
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

        Konto konto = HttpRequest.readJson(exchange, Konto.class);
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
        exchange.getResponseHeaders().set("Location", "/api/konten/"+konto.getId());
        HttpResponse.sendJSON(exchange, 201, konto);
    }

    private void handlePut(HttpExchange exchange) throws SQLException, IOException
    {
        int konto_id = getKontoId(exchange);
        Konto konto = HttpRequest.readJson(exchange, Konto.class);
        if ((konto.getId() != 0) && konto.getId() != konto_id) throw new HttpException(400, "Konto-ID stimmt nicht mit der URL überein.");
        
        konto.setId(konto_id);
        if (kontoService.getById(konto_id) == null) throw new HttpException(404, "Konto nicht gefunden.");

        boolean erfolgreich;

        try 
        {
            erfolgreich = kontoService.aktualisiere(konto);
        } 
        catch (IllegalArgumentException e) 
        {
            throw new HttpException(500, "Konto konnte nicht aktualisiert werden.");
        }

        if (!erfolgreich) throw new HttpException(500, "Konto konnte nicht aktualisiert werden.");

        HttpResponse.sendJSON(exchange, 200, konto);
    }

    private void handlePatch(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private void handleDelete(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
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

    
}
