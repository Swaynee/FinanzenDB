var debug = false;

const betragFormatter = new Intl.NumberFormat("de-DE", {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
});

const waehrungsFormatter = new Intl.NumberFormat("de-DE", {
    style: "currency",
    currency: "EUR"
});

/* funktion für datumsfelder
    -default heute
    -eingabe optionen ähnlich zu pmsInput
        -datum ohne punkte zb 010627
        -leer enter/tab -> default
        -"-60" für "vor 60 tagen"
*/

/* funktion für monatsfeld
    -default heute
    -value automatisch als datenbank formatiertes datum
        "Juli 2026" value="2027-07-01", wenn möglich
*/

/* funktion für betragsfeld eingabe validierung/anzeige
    -negativ bei ausgabe (oder positiv zu lassen und ein minus davor um zu signalisieren),
    -akzeptieren von komma als seperator, 
    -umwandlung zu gültiger zahl vorm rechnen/abschicken,
    -min/max entsprechend des "gesamtbetrag"
    -eingaben sollen direkt beim verlassen des felds auf währung formatiert werden eg 123 -> 123,00
    -umwandeln von anzeige format zu rechenbarer nummer und wieder zurück für die anzeige 
*/

function validateBetrag(betrag, min = 0.01, max = Infinity)
{
    if (!Number.isFinite(betrag)) throw new Error("Ungültiger Betrag.");
    if (betrag < min) throw new Error(`Der Mindestbetrag beträgt ${formatCurrency(min)}.`);
    if (betrag > max) throw new Error(`Der Höchstbetrag beträgt ${formatCurrency(max)}.`);
}

function toCents(betrag)
{
    const cents = Math.round(betrag * 100);
    if (!Number.isSafeInteger(cents)) throw new Error("Betrag außerhalb des gültigen Zahlenbereichs.");
    return cents;
}

function fromCents(cents)
{
    return cents / 100;
}

function formatNumber(betrag) 
{
    return betragFormatter.format(betrag);
}

function formatCurrency(betrag)
{
    return waehrungsFormatter.format(betrag);
}

function normalizeNumber(input) 
{
    if (typeof input === "number") 
    {
        if (!Number.isFinite(input)) throw new Error("Ungültige Zahl.");
        return input;
    }
    if (typeof input !== "string" || input.trim() === "") return 0;

    // Match optional +/- sign, digits with optional dot thousands separators,
    // and an optional comma decimal part (also allows plain digits without dots).
    const germanNumberPattern = /^[+-]?(\d{1,3}(\.\d{3})*|\d+)(,\d{1,2})?$/;
    const trimmed = input.trim();

    if (!germanNumberPattern.test(trimmed)) throw new Error("Ungültiges Betragsformat.");

    // Strip thousands dots and replace the decimal comma with a dot
    const normalized = trimmed.replace(/\./g, "").replace(",", ".");
    const result = Number(normalized);

    if (!Number.isFinite(result)) throw new Error("Ungültige Zahl.");

    return result;
}