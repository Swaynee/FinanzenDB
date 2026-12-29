async function sendeAnfrage()
{
    leereAusgabe();

    const methode = document.getElementById("methode").value;
    const endpunkt = document.getElementById("endpunkt").value.trim();
    const requestBody = document.getElementById("requestBody").value.trim();

    const status = document.getElementById("status");
    const ergebnis = document.getElementById("ergebnis");
    const dauer = document.getElementById("dauer");
    const responseBody = document.getElementById("responseBody");

    const optionen =
    {
        method: methode,
        headers:
        {
            "Accept": "application/json"
        }
    };

    if (!endpunkt.startsWith("/api/"))
    {
        ergebnis.textContent = "Ungültiger API-Endpunkt.";
        return;
    }

    if (methode !== "GET" && requestBody !== "")
    {
        try
        {
            JSON.parse(requestBody);
        }
        catch (error)
        {
            ergebnis.textContent = "Ungültiges Request-JSON.";
            responseBody.textContent = error.message;
            return;
        }

        optionen.headers["Content-Type"] = "application/json";
        optionen.body = requestBody;
    }

    if (methode === "DELETE")
    {
        if (!confirm("DELETE-Anfrage wirklich ausführen?"))
            return;
    }

    const start = performance.now();

    ergebnis.textContent = "Anfrage läuft ...";

    try
    {
        const response = await fetch(endpunkt, optionen);

        const antwort = await response.text();

        status.textContent =
            response.status + " " + response.statusText;

        dauer.textContent =
            Math.round(performance.now() - start) + " ms";

        if (response.ok)
        {
            ergebnis.textContent = "Erfolgreich";
        }
        else
        {
            ergebnis.textContent = "Fehlgeschlagen";
        }

        if (antwort === "")
        {
            responseBody.textContent = "(Leere Antwort)";
            return;
        }

        try
        {
            const json = JSON.parse(antwort);

            responseBody.textContent =
                JSON.stringify(json, null, 4);
        }
        catch (error)
        {
            responseBody.textContent = antwort;
        }
    }
    catch (error)
    {
        status.textContent = "Keine HTTP-Antwort";
        ergebnis.textContent = "Verbindungsfehler";

        dauer.textContent =
            Math.round(performance.now() - start) + " ms";

        responseBody.textContent = error.message;
    }
}

function formatiereJson()
{
    const requestBody = document.getElementById("requestBody");

    try
    {
        const json = JSON.parse(requestBody.value);

        requestBody.value = JSON.stringify(json, null, 4);
    }
    catch (error)
    {
        alert("Ungültiges JSON: " + error.message);
    }
}

function leereAusgabe()
{
    document.getElementById("status").textContent = "-";
    document.getElementById("ergebnis").textContent = "-";
    document.getElementById("dauer").textContent = "-";
    document.getElementById("responseBody").textContent = "";
}