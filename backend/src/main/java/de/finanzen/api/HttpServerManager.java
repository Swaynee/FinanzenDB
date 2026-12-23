package de.finanzen.api;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import io.github.cdimascio.dotenv.Dotenv;

public class HttpServerManager
{
    private final HttpServer server;

    private static final Dotenv dotenv          = Dotenv.load();
    private static final String SERVER_HOST     = dotenv.get("SERVER_HOST");
    private static final int    SERVER_PORT     = Integer.parseInt(dotenv.get("SERVER_PORT"));
    private static final String FRONTEND_PATH   = dotenv.get("FRONTEND_PATH");
    private final Set<String> erlaubteHosts     = leseKonfigurationsSet("ALLOWED_HOSTS");
    private final Set<String> erlaubteOrigins   = leseKonfigurationsSet("ALLOWED_ORIGINS");

    private static final Logger LOGGER          = Logger.getLogger(HttpServerManager.class.getName()); 

    public HttpServerManager() throws IOException 
    {
        this.server = HttpServer.create(new InetSocketAddress(SERVER_HOST, SERVER_PORT),0);
        registriereContext("/", new StaticFileHandler(Path.of(FRONTEND_PATH)));

        LOGGER.log(Level.CONFIG, "Frontend-Pfad: {0}", FRONTEND_PATH);
    }

    public void registriereController(String pfad, HttpHandler controller) 
    {
        registriereContext(pfad,controller);
    }

    private void registriereContext(String pfad, HttpHandler handler) 
    {
        HttpContext context = this.server.createContext(pfad, handler);

        context.getFilters().add(new LoggingFilter());
        context.getFilters().add(new ErrorHandlingFilter());
        context.getFilters().add(new SecurityFilter(erlaubteHosts,erlaubteOrigins));

        LOGGER.log(Level.FINE, "HTTP-Context registriert: {0}",pfad);
    }

    public void start() 
    {
        this.server.start();

        LOGGER.log(Level.INFO, "HTTP-Server gestartet: http://{0}:{1}",new Object[]{SERVER_HOST, String.valueOf(SERVER_PORT)});
    }

    public void stop() 
    {
        LOGGER.log(Level.INFO, "HTTP-Server wird beendet.");

        this.server.stop(5);

        LOGGER.log(Level.INFO, "HTTP-Server beendet.");
    }

    private Set<String> leseKonfigurationsSet(String schluessel) 
    {
        String wert = dotenv.get(schluessel);
        if ((wert == null) || wert.isBlank()) throw new IllegalStateException("Fehlende Konfiguration: "+schluessel);
        
        Set<String> eintraege = new HashSet<>();
        for (String eintrag: wert.split(",")) if(!eintrag.trim().isEmpty()) eintraege.add(eintrag);
        
        if (eintraege.isEmpty()) throw new IllegalStateException("Leere Konfiguration: "+schluessel);

        return Set.copyOf(eintraege);
    }

}
