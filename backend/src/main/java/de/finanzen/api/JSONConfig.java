package de.finanzen.api;

import java.time.LocalDate;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

public class JSONConfig 
{
    private static final Gson GSON = new GsonBuilder()
        .registerTypeAdapter(
            LocalDate.class,
            (JsonSerializer<LocalDate>) (datum, typ, context) -> new JsonPrimitive(datum.toString())
        )
        .registerTypeAdapter(
            LocalDate.class,
            (JsonDeserializer<LocalDate>) (json, typ, context) -> {
                if (!json.isJsonPrimitive() || !json.getAsJsonPrimitive().isString()) throw new JsonParseException("Ungültiges Datumsformat.");
                try
                {
                    return LocalDate.parse(json.getAsString());
                }
                catch (java.time.format.DateTimeParseException e)
                {
                    throw new JsonParseException("Ungültiges Datumsformat.");
                }
            }
        )
    .create();

    private JSONConfig() {}

    public static Gson getGson() { return GSON; }
}
