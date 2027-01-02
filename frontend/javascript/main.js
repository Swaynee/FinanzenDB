var debug = false;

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
    -umwandlung zu gültiger zahl vorm abschicken,
    -min/max entsprechend bei einnahme/ausgabe
    -eingaben sollen direkt beim verlassen des felds auf währung formatiert werden eg 123 -> 123,00
        -umwandeln von anzeige format zu rechenbarer nummer und wieder zurück für die anzeige 
*/

/*
    Deutsche Locale Schreibweise zu Datenbankformat, wirft Fehler bei ungültigen Eingaben.
*/
function normalizeNumber(input) 
{
    if (typeof input === "number") 
    {
        if (!Number.isFinite(input)) alert(`Invalid number: ${input}`);
        return input;
    }
    if (typeof input !== "string" || input.trim() === "") return 0;

  // Match optional +/- sign, digits with optional dot thousands separators,
  // and an optional comma decimal part (also allows plain digits without dots).
  const germanNumberPattern = /^[+-]?(\d{1,3}(\.\d{3})*|\d+)(,\d+)?$/;
  const trimmed = input.trim();

    if (!germanNumberPattern.test(trimmed)) alert(`Invalid German number format: "${input}"`);

  // Strip thousands dots and replace the decimal comma with a dot
  const normalized = trimmed.replace(/\./g, "").replace(",", ".");
  const result = Number(normalized);

  if (!Number.isFinite(result)) alert(`Could not parse number from: "${input}"`);

  return result;
}
