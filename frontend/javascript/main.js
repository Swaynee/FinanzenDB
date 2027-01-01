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
*/

