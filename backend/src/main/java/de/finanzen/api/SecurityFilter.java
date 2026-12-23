package de.finanzen.api;

import java.io.IOException;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.Filter;
import com.sun.net.httpserver.HttpExchange;

import de.finanzen.exception.HttpException;

public class SecurityFilter extends Filter
{
    private static final Logger LOGGER = Logger.getLogger(LoggingFilter.class.getName());

    private static final Set<String> SCHREIBENDE_METHODEN = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final Set<String> erlaubteHosts;
    private final Set<String> erlaubteOrigins;

    public SecurityFilter(Set<String> erlaubteHosts, Set<String> erlaubteOrigins) 
    {
        this.erlaubteHosts = Set.copyOf(erlaubteHosts);
        this.erlaubteOrigins = Set.copyOf(erlaubteOrigins);
    }

    @Override
    public String description() 
    {
        return "Prüft Host und Origin eingehender HTTP-Anfragen.";
    }

    @Override
    public void doFilter(HttpExchange exchange, Chain chain) throws IOException 
    {
        String host     = exchange.getRequestHeaders().getFirst("Host");
        String origin   = exchange.getRequestHeaders().getFirst("Origin");
        String methode  = exchange.getRequestMethod();
        
        if (host == null || !erlaubteHosts.contains(host)) 
        {
            LOGGER.log(Level.WARNING, "HTTP-Anfrage mit unzulässigem Host abgelehnt.");
            throw new HttpException(403, "Unzulässiger Host.");   
        }

        if (origin != null && (!erlaubteOrigins.contains(origin) || !origin.equals("http://"+host))) 
        {
            LOGGER.log(Level.WARNING, "HTTP-Anfrage mit unzulässigem Origin abgelehnt.");
            throw new HttpException(403, "Unzulässiger Origin.");   
        }

        if (SCHREIBENDE_METHODEN.contains(methode) && origin == null) 
        {
            LOGGER.log(Level.WARNING, "Schreibende HTTP-Anfrage ohne Origin abgelehnt.");
            throw new HttpException(403, "Origin fehlt.");   
        }

        chain.doFilter(exchange);
    }
    
}
