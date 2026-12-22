package de.finanzen.api;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

public class StaticFileHandler implements HttpHandler
{
    private final Path          frontendPfad;
    private static final Logger LOGGER = Logger.getLogger(StaticFileHandler.class.getName()); 

    public StaticFileHandler(Path frontendPfad) throws IOException
    {
        this.frontendPfad = frontendPfad.toRealPath();
        if (!Files.isDirectory(this.frontendPfad)) throw new IOException("Der Frontend-Pfad ist kein Verzeichnis");
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException 
    {
        try (exchange) 
        {
            //weiterer try block, damit der exchange beim fehler nicht geschlossen wird und die fehlermeldung noch geschickt werden kann
            try 
            {
                verarbeiteAnfrage(exchange);
            }
            catch (IOException | RuntimeException e)
            {
                LOGGER.log(Level.SEVERE,"Fehler beim Verarbeiten der HTTP-Anfrage.", e);

                if (exchange.getResponseCode() == -1) exchange.sendResponseHeaders(500, -1);
            }
        } 
    }

    private void verarbeiteAnfrage(HttpExchange exchange) throws IOException 
    {
        LOGGER.log(Level.FINE, "HTTP-Anfrage: {0} {1}", new Object[]{exchange.getRequestMethod(),exchange.getRequestURI().getPath()});

        if (!exchange.getRequestMethod().equals("GET")) 
        {
            exchange.getResponseHeaders().set("Allow", "GET");
            exchange.sendResponseHeaders(405, -1);
            return;
        }
        
        String pfad = exchange.getRequestURI().getPath();
        if (pfad.equals("/")) pfad = "/html/index.html";

        Path datei = frontendPfad.resolve(pfad.substring(1)).normalize();

        if (!datei.startsWith(frontendPfad)) 
        {
            LOGGER.log(Level.WARNING,"Unzulässiger Dateizugriff: {0}", pfad);

            exchange.sendResponseHeaders(403, -1);
            return;
        }

        if (!Files.isRegularFile(datei))
        {
            LOGGER.log(Level.FINE,"Datei nicht gefunden: {0}", pfad);

            exchange.sendResponseHeaders(404, -1);
            return;
        }

        datei = datei.toRealPath();

        if (!datei.startsWith(frontendPfad)) 
        {
            LOGGER.log(Level.WARNING,"Unzulässiger Dateizugriff: {0}", pfad);
            
            exchange.sendResponseHeaders(403, -1);
            return;
        }

        byte[] inhalt = Files.readAllBytes(datei);
        
        exchange.getResponseHeaders().set("Content-Type", getContentType(datei));
        exchange.sendResponseHeaders(200, inhalt.length);

        try (OutputStream out = exchange.getResponseBody()) 
        {
            out.write(inhalt);
        }
    }

    private String getContentType(Path datei) 
    {
        String name         = datei.getFileName().toString().toLowerCase(Locale.ROOT);
        String zeichenSatz  = "charset=UTF-8";

        if (name.endsWith(".html")) return "text/html; "+zeichenSatz;
        if (name.endsWith(".css"))  return "text/css; "+zeichenSatz;
        if (name.endsWith(".js"))   return "text/javascript; "+zeichenSatz;
        if (name.endsWith(".json")) return "application/json";
        if (name.endsWith(".png"))  return "image/png";
        if (name.endsWith(".jpg"))  return "image/jpeg";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        if (name.endsWith(".ico"))  return "image/x-icon";

        return "application/octet-stream";
    }
    
}
