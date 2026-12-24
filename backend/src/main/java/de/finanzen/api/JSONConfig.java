package de.finanzen.api;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import de.finanzen.exception.HttpException;

public class JSONConfig
{
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    LocalDate.class,
                    (JsonSerializer<LocalDate>) (datum, typ, context) -> new JsonPrimitive(datum.toString()))
            .registerTypeAdapter(
                    LocalDate.class,
                    (JsonDeserializer<LocalDate>) (json, typ, context) ->
                    {
                        if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) throw new JsonParseException("Ungültiges Datumsformat.");
                        try
                        {
                            return LocalDate.parse(json.getAsString());
                        }
                        catch (java.time.format.DateTimeParseException e)
                        {
                            throw new JsonParseException("Ungültiges Datumsformat.");
                        }
                    })
            .create();

    private JSONConfig()
    {
    }

    public static Gson getGson()
    {
        return GSON;
    }

    public static void validiereErlaubteFelder(JsonObject json, Set<String> erlaubteFelder)
    {
        for (String feld : json.keySet()) if (!erlaubteFelder.contains(feld)) throw new HttpException(400, "Unzulässiges Feld: " + feld);
    }

    public static void validierePflichtfelder(JsonObject json, Set<String> pflichtfelder)
    {
        for (String feld : pflichtfelder) if (!json.has(feld)) throw new HttpException(400, "Fehlendes Feld: " + feld);
    }

    public static void validiereString(JsonObject json, String feld, boolean nullable)
    {
        if (!json.has(feld)) return;

        JsonElement wert = json.get(feld);
        if (wert.isJsonNull() && nullable) return;
        if (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isString()) throw new HttpException(400, "Das Feld " + feld + " muss ein String sein.");
    }

    public static void validiereBoolean(JsonObject json, String feld)
    {
        if (!json.has(feld)) return;

        JsonElement wert = json.get(feld);
        if (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isBoolean()) throw new HttpException(400, "Das Feld " + feld + " muss ein Boolean sein.");
    }

    public static void validiereBigDecimal(JsonObject json, String feld, boolean nullable)
    {
        if (!json.has(feld)) return;

        JsonElement wert = json.get(feld);
        if (wert.isJsonNull() && nullable) return;

        if (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isNumber()) throw new HttpException(400, "Das Feld " + feld + " muss eine Zahl sein.");

        try
        {
            wert.getAsBigDecimal();
        }
        catch (NumberFormatException e)
        {
            throw new HttpException(400, "Ungültiger Zahlenwert: " + feld);
        }
    }

    public static void validiereLocalDate(JsonObject json, String feld, boolean nullable)
    {
        if (!json.has(feld)) return;

        JsonElement wert = json.get(feld);
        if (wert.isJsonNull() && nullable) return;

        validiereString(json, feld, false);

        try
        {
            LocalDate.parse(wert.getAsString());
        }
        catch (DateTimeParseException e)
        {
            throw new HttpException(400, "Das Feld " + feld + " muss ein gültiges Datum im Format YYYY-MM-DD sein.");
        }
    }

    public static void validiereInteger(JsonObject json, String feld)
    {
        if (!json.has(feld) || json.get(feld).isJsonNull()) throw new HttpException(400, feld + " darf nicht leer sein.");
        if (!json.get(feld).isJsonPrimitive() || !json.get(feld).getAsJsonPrimitive().isNumber()) throw new HttpException(400, feld + " muss eine Ganzzahl sein.");

        try
        {
            json.get(feld).getAsBigDecimal().intValueExact();
        }
        catch (ArithmeticException | NumberFormatException e)
        {
            throw new HttpException(400, feld + " muss eine gültige Ganzzahl sein.");
        }
    }

    public static void validiereReferenz(JsonObject json, String feld, String idFeld, boolean nullable)
    {
        if (!json.has(feld) || json.get(feld).isJsonNull())
        {
            if (!nullable) throw new HttpException(400, feld + " darf nicht leer sein.");
            return;
        }

        if (!json.get(feld).isJsonObject()) throw new HttpException(400, feld + " muss ein JSON-Objekt sein.");

        JsonObject referenz = json.getAsJsonObject(feld);
        validiereErlaubteFelder(referenz, Set.of(idFeld));
        validiereInteger(referenz, idFeld);

        if (referenz.get(idFeld).getAsInt() <= 0) throw new HttpException(400, idFeld + " muss größer als 0 sein.");
    }

    public static void validiereLong(JsonObject json, String feld)
    {
        if (!json.has(feld)) return;

        JsonElement wert = json.get(feld);

        if (!wert.isJsonPrimitive() || !wert.getAsJsonPrimitive().isNumber()) throw new HttpException(400, feld + " muss eine Ganzzahl sein.");

        try
        {
            if (wert.getAsBigDecimal().longValueExact() < 0) throw new HttpException(400, feld + " darf nicht negativ sein.");
        }
        catch (ArithmeticException | NumberFormatException e)
        {
            throw new HttpException(400, feld + " muss eine gültige Ganzzahl sein.");
        }
    }
}
