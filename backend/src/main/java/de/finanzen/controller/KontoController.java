package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpException;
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
            throw new RuntimeException("Datenbankfehler im KontoController.");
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

        if (pfad.matches("\\/api\\/konten\\/[0-9]+"))
        {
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

            Konto konto = kontoService.getById(konto_id);

            if (konto == null)
            {
                throw new HttpException(404, "Konto nicht gefunden.");
            }

            HttpResponse.sendJSON(exchange, 200, konto);
            return;
        }

        throw new HttpException(404, "Endpunkt nicht gefunden.");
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
