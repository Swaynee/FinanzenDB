package de.finanzen.api;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

public class HttpResponse 
{
    private static final Gson GSON = JSONConfig.getGson();

    private HttpResponse() {}

    public static void sendJSON(HttpExchange exchange, int statusCode, Object daten) throws IOException 
    {
        byte[] inhalt = GSON.toJson(daten).getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(statusCode, inhalt.length);

        try (OutputStream out = exchange.getResponseBody()) 
        {
            out.write(inhalt);
        }
    }

    public static void sendError(HttpExchange exchange, int statusCode, String meldung) throws IOException 
    {
        sendJSON(exchange, statusCode, new ErrorResponse(meldung));
    }

    private record ErrorResponse(String meldung) {}

    public static void sendNoContent(HttpExchange exchange) throws IOException
    {
        exchange.sendResponseHeaders(204, -1);
    }
}
