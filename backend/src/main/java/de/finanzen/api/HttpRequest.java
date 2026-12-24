package de.finanzen.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;

import de.finanzen.exception.HttpException;

public class HttpRequest
{
    private static final Gson GSON          = JSONConfig.getGson();
    private static final int  MAX_BODY_SIZE = 1024 * 1024;

    public HttpRequest()
    {

    }

    public static <T> T readJSON(HttpExchange exchange, Class<T> typ) throws IOException
    {
        String contentType = exchange.getRequestHeaders().getFirst("Content-Type");

        if ((contentType == null) || !contentType.split(";", 2)[0].trim().equalsIgnoreCase("application/json"))
        {
            throw new HttpException(415, "Content-Type muss application/json sein.");
        }

        try (InputStream in = exchange.getRequestBody())
        {
            byte[] inhalt = in.readNBytes(MAX_BODY_SIZE + 1);

            if (inhalt.length > MAX_BODY_SIZE) throw new HttpException(413, "Request-Body ist zu groß.");

            String json = new String(inhalt, StandardCharsets.UTF_8);
            if (json.isBlank()) throw new HttpException(400, "Request-Body darf nicht leer sein.");

            T objekt = GSON.fromJson(json, typ);

            if (objekt == null) throw new HttpException(400, "Request-Body darf nicht null sein.");

            return objekt;
        }
        catch (JsonParseException e)
        {
            throw new HttpException(400, "Ungültige JSON-Daten.", e);
        }

    }

    public static JsonObject readJSONObject(HttpExchange exchange) throws IOException
    {
        return readJSON(exchange, JsonObject.class);
    }

    public static int readId(HttpExchange exchange, String basisPfad)
    {
        String pfad = exchange.getRequestURI().getPath();

        if (!pfad.matches(Pattern.quote(basisPfad) + "/[0-9]+")) throw new HttpException(404, "Endpunkt nicht gefunden.");

        int id;

        try
        {
            id = Integer.parseInt(pfad.substring(basisPfad.length() + 1));
        }
        catch (NumberFormatException e)
        {
            throw new HttpException(400, "Ungültige ID.");
        }

        if (id <= 0) throw new HttpException(400, "Ungültige ID.");

        return id;
    }

    public static long readLongId(HttpExchange exchange, String basisPfad)
    {
        String pfad = exchange.getRequestURI().getPath();

        if (!pfad.startsWith(basisPfad + "/")) throw new HttpException(404, "Endpunkt nicht gefunden.");

        String idString = pfad.substring(basisPfad.length() + 1);

        if (!idString.matches("[0-9]+")) throw new HttpException(404, "Endpunkt nicht gefunden.");

        try
        {
            long id = Long.parseLong(idString);
            if (id <= 0) throw new HttpException(400, "Ungültige ID.");
            return id;
        }
        catch (NumberFormatException e)
        {
            throw new HttpException(400, "Ungültige ID.");
        }
    }
}
