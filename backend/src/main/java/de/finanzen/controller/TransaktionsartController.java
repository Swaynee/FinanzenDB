package de.finanzen.controller;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import de.finanzen.api.HttpRequest;
import de.finanzen.api.HttpResponse;
import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.HttpException;
import de.finanzen.model.Transaktionsart;
import de.finanzen.service.TransaktionsartService;

public class TransaktionsartController implements HttpHandler
{
    private final TransaktionsartService transaktionsartService;
    private static final String          BASIS_PFAD = "/api/transaktionsarten";

    public TransaktionsartController(TransaktionsartService transaktionsartService)
    {
        this.transaktionsartService = transaktionsartService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException
    {
        if (!exchange.getRequestMethod().equals("GET"))
        {
            exchange.getResponseHeaders().set("Allow", "GET");

            throw new HttpException(405, "HTTP-Methode nicht erlaubt.");
        }

        try
        {
            handleGet(exchange);
        }
        catch (SQLException e)
        {
            throw new RuntimeException("Datenbankfehler im TransaktionsartController.", e);
        }
    }

    private void handleGet(HttpExchange exchange) throws SQLException, IOException
    {
        String pfad = exchange.getRequestURI().getPath();

        if (pfad.equals(BASIS_PFAD))
        {
            List<Transaktionsart> transaktionsarten = transaktionsartService.getAlle();
            HttpResponse.sendJSON(exchange, 200, transaktionsarten);
            return;
        }

        int             transaktionsart_id = HttpRequest.readId(exchange, BASIS_PFAD);
        Transaktionsart transaktionsart    = transaktionsartService.getById(transaktionsart_id);
        if (transaktionsart == null) throw new EntityNotFoundException("Transaktionsart nicht gefunden.");

        HttpResponse.sendJSON(exchange, 200, transaktionsart);
    }
}