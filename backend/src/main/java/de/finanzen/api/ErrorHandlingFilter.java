package de.finanzen.api;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;

import de.finanzen.exception.EntityNotFoundException;
import de.finanzen.exception.HttpException;
import de.finanzen.exception.ValidationException;

public class ErrorHandlingFilter extends Filter
{
    private static final Logger LOGGER = Logger.getLogger(ErrorHandlingFilter.class.getName());

    @Override
    public String description()
    {
        return "Zentrale Fehlerbehandlung für HTTP-Anfragen.";
    }

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException
    {
        try
        {
            chain.doFilter(exchange);
        }
        catch (HttpException e)
        {
            LOGGER.log((e.getStatusCode() >= 500) ? Level.SEVERE : Level.FINE, "HTTP-Fehler: {0} - {1}", new Object[] { e.getStatusCode(), e.getMessage() });
            sendError(exchange, e.getStatusCode(), e.getMessage());
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Unerwarteter Fehler bei der HTTP-Verarbeitung.", e);
            sendError(exchange, 500, "Interner Serverfehler.");
        }
        catch (EntityNotFoundException e)
        {
            LOGGER.log(Level.FINE, e.getMessage());
            sendError(exchange, 404, e.getMessage());
        }
        catch (ValidationException e)
        {
            LOGGER.log(Level.FINE, e.getMessage());
            sendError(exchange, 400, e.getMessage());
        }
        catch (Exception e)
        {
            LOGGER.log(Level.SEVERE, "Unerwarteter Fehler bei HTTP-Anfrage.", e);
            HttpResponse.sendError(exchange, 500, "Interner Serverfehler.");
        }
    }

    private void sendError(HttpExchange exchange, int statusCode, String meldung) throws IOException
    {
        if (exchange.getResponseCode() == -1)
        {
            try
            {
                HttpResponse.sendError(exchange, statusCode, meldung);
            }
            catch (IOException e)
            {
                LOGGER.log(Level.WARNING, "HTTP-Fehlerantwort konnte nicht gesendet werden.", e);
                throw e;
            }
        }
        else
        {
            LOGGER.log(Level.WARNING, "HTTP-Antwort wurde bereits begonnen. Fehlerantwort nicht mehr möglich.");
        }
    }

}
