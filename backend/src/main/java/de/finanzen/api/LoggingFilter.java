package de.finanzen.api;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;

public class LoggingFilter extends Filter
{
    private static final Logger LOGGER = Logger.getLogger(LoggingFilter.class.getName());

    @Override
    public String description()
    {
        return "Protokolliert HTTP-Anfragen und deren Ausführungsdauer.";
    }

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException
    {
        String methode = exchange.getRequestMethod();
        String pfad    = exchange.getRequestURI().getPath();
        long   start   = System.nanoTime();

        LOGGER.log(Level.FINE, "HTTP-Anfrage: {0} {1}", new Object[] { methode, pfad });

        try
        {
            chain.doFilter(exchange);
        }
        finally
        {
            long dauer = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);

            LOGGER.log(Level.FINE, "HTTP-Anfrage abgeschlossen: {0} {1} | Status: {2} | Dauer: {3} ms" + System.lineSeparator(), new Object[] { methode, pfad, exchange.getResponseCode(), dauer });
        }
    }

}
