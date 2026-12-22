package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpResponse;
import de.finanzen.model.Konto;
import de.finanzen.service.KontoService;

public class KontoController implements HttpHandler 
{
    private static final Logger LOGGER = Logger.getLogger(KontoController.class.getName()); 
    private final KontoService kontoService;


    public KontoController(KontoService kontoService) 
    {
        this.kontoService = kontoService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException 
    {
        try (exchange) 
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
                    HttpResponse.sendError(exchange, 405, "HTTP-Methode nicht erlaubt");
                }
            }
        }  
        catch (SQLException | RuntimeException e)
        {
            LOGGER.log(Level.SEVERE, "Fehler beim Verarbeiten der Konto-Anfrage.", e);
            if (exchange.getResponseCode() == -1) HttpResponse.sendError(exchange, 500, "Interner Serverfehler.");
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        LOGGER.log(Level.FINE, "GET-Anfrage: {0}", pfad);

        if (!pfad.equals("/api/konten")) 
        {
            HttpResponse.sendError(exchange, 404, "Endpunkt nicht gefunden.");
            return;
        }
        List<Konto> konten = kontoService.getAlleAktiven();
        HttpResponse.sendJSON(exchange, 200, konten);   
    }

    private void handlePost(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private void handlePut(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private void handlePatch(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    private void handleDelete(HttpExchange exchange) {
        throw new UnsupportedOperationException("Not supported yet.");
    }

    

    
}
