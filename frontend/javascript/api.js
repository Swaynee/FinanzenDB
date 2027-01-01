async function apiRequest(pfad, methode = "GET", daten = null) 
{
    const options = {method: methode, headers: {"Accept": "application/json"}};

    if (daten !== null) 
    {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(daten);
    }

    const response = await fetch(pfad, options);

    if (!response.ok) 
    {
        const fehler = await response.json().catch(() => null);

        const error = new Error(fehler?.meldung ?? `HTTP-Fehler: ${response.status}`);
        error.status = response.status;
        
        throw error;
    }

    if (response.status === 204) return null;

    return await response.json();
}