debug = true;

let transaktionsarten   = [];
let konten              = [];
let budgets             = [];

function pageInit() 
{
    initSelectOptionen();
    initButtonEventListeners();
    
    document.getElementById("gesamtbetrag").addEventListener("change", function() {
        updateBetragsanzeigen();
    });
}

function initSelectOptionen() 
{
    initTransaktionsarten();
    initKonten();
    initBudgets();
}


async function initTransaktionsarten() 
{
    try 
    {
        transaktionsarten = await getTransaktionsarten();
        initTransaktionsartenSelect();
    }
    catch (error) 
    {
        console.error("Transaktionsarten konnten nicht geladen werden: ", error);
    }
}

async function getTransaktionsarten() 
{
    if (debug) console.log("Aktion: getTransaktionsarten.");

    const data = await apiRequest("/api/transaktionsarten");

    if (debug) console.log("fetched Transaktionsarten: ",data);

    return data;
}

function initTransaktionsartenSelect() 
{
    if (debug) console.log("Aktion: initTransaktionsartenSelect.");

    const taSelect = document.getElementById("transaktionsart_id");

    for(let ta of transaktionsarten) 
    {
        let option      = document.createElement("option");
        option.value    = ta.transaktionsart_id;
        option.text     = ta.name;
        if (ta.transaktionsart_id == 3) option.defaultSelected = true;
        taSelect.add(option);
    }

    taSelect.addEventListener("change", function () {
        updateSubForm(this.value);
    });
}

function initUmbuchungKontenSelect() 
{
    if (debug) console.log("Aktion: initUmbuchungKontenSelect.");

    const quellKontoSelect  = document.getElementById("quellKonto");
    const zielKontoSelect   = document.getElementById("zielKonto");
    
    [quellKontoSelect, zielKontoSelect].forEach(select => {
        for(let konto of konten) 
        {
            let option      = document.createElement("option");
            option.value    = konto.konto_id;
            option.text     = konto.name;
            if (konto.konto_id == 1) option.defaultSelected = true;
            select.add(option);
        }
    });
    

    //TODO: konto welches in quell konto ausgewählt wurde, aus ziel konto select ausblenden und vice versa
}

function initUmbuchungsbetragSync() 
{
    if (debug) console.log("Aktion: initUmbuchungsbetragSync");

    const gesamtbetrag      = document.getElementById("gesamtbetrag");
    const quellKontoBetrag  = document.getElementById("quellKontoBetrag");
    const zielKontoBetrag   = document.getElementById("zielKontoBetrag");
    
    gesamtbetrag.addEventListener("input", function() {
        quellKontoBetrag.value = (-1)*normalizeNumber(gesamtbetrag.value);
        zielKontoBetrag.value = normalizeNumber(gesamtbetrag.value);
    });
}

function updateSubForm(transaktionsart_id) 
{
    if (debug) console.log("Aktion: updateSubForm: transaktionsart_id: ", transaktionsart_id);

    const normaleBuchungContainer   = document.getElementById("normaleBuchungContainer");
    const umbuchungContainer        = document.getElementById("umbuchungContainer");
    const budgetUmbuchungContainer  = document.getElementById("budgetUmbuchungContainer");

    if ((transaktionsart_id == 1) || (transaktionsart_id == 3)) 
    {
        normaleBuchungContainer.style.display     = "flex";
        umbuchungContainer.style.display          = "none";
        budgetUmbuchungContainer.style.display    = "none";
    }

    if (transaktionsart_id == 2) 
    {
        normaleBuchungContainer.style.display     = "none";
        umbuchungContainer.style.display          = "flex";
        budgetUmbuchungContainer.style.display    = "none";
        initUmbuchungKontenSelect();
        initUmbuchungsbetragSync();
    }

    if (transaktionsart_id == 4)
    {
        normaleBuchungContainer.style.display     = "none";
        budgetUmbuchungContainer.style.display    = "none";
        umbuchungContainer.style.display          = "flex";
    }
}


async function initKonten() 
{
    try 
    {
        konten = await getKonten();
    }
    catch (error) 
    {
        console.error("Konten konnten nicht geladen werden: ", error);
    }
}

async function getKonten() 
{
    if (debug) console.log("Aktion: getKonten.");

    const data = await apiRequest("/api/konten");

    if (debug) console.log("fetched Konten: ",data);

    return data;
}

async function initBudgets() 
{
    try 
    {
        budgets = await getBudgets();
    }
    catch (error) 
    {
        console.error("Budgets konnten nicht geladen werden: ", error);
    }
}

async function getBudgets() 
{
    if (debug) console.log("Aktion: getBudgets.");

    const data = await apiRequest("/api/budgets");

    if (debug) console.log("fetched Budgets: ",data);

    return data;
}


function initButtonEventListeners() 
{
    if (debug) console.log("Aktion: initButtonEventListeners");

    document.getElementById("neueBuchung").addEventListener("click", function () { renderBuchungszeile(); });
    document.getElementById("neueBudgetBuchung").addEventListener("click", function () { renderBudgetBuchungszeile(); });
    document.getElementById("speichernButton").addEventListener("click", function() { speichereTransaktion(); });
    document.getElementById("resetButton").addEventListener("click", function() { resetAlleZeilen(); });
}

function updateBetragsanzeigen() 
{
    if (debug) console.log("Aktion: updateBetragsanzeigen");

    const gesamtbetragInput = document.getElementById("gesamtbetrag");

    const kontoVerbucht     = document.getElementById("kontoVerbucht");
    const kontoNochOffen    = document.getElementById("kontoNochOffen");

    const budgetVerbucht    = document.getElementById("budgetVerbucht");
    const budgetNochOffen   = document.getElementById("budgetNochOffen");

    let buchungenSumme = 0;
    for (let buchung of leseBuchungen()) buchungenSumme = buchungenSumme + buchung.betrag;
    kontoVerbucht.textContent   = buchungenSumme;
    kontoNochOffen.textContent  = gesamtbetragInput.value - buchungenSumme;

    let budgetBuchungenSumme = 0;
    for (let budgetBuchung of leseBudgetBuchungen()) budgetBuchungenSumme = budgetBuchungenSumme + budgetBuchung.betrag;
    budgetVerbucht.textContent  = budgetBuchungenSumme;
    budgetNochOffen.textContent = gesamtbetragInput.value - budgetBuchungenSumme;
}

function renderBuchungszeile() 
{
    if (debug) console.log("Aktion: renderBuchungsZeile.");

    const buchungenContainer = document.getElementById("buchungenContainer");

    let zeileDiv        = document.createElement("div");
    zeileDiv.classList.add("buchungszeile");

    let kontoSelect     = document.createElement("select");
    kontoSelect.name      = "konto_id"
    for(let konto of konten) 
    {
        let option      = document.createElement("option");
        option.value    = konto.konto_id;
        option.text     = konto.name;
        if (konto.konto_id == 1) option.defaultSelected = true;
        kontoSelect.add(option);
    }

    let betragInput     = document.createElement("input");
    betragInput.name    = "betrag";
    betragInput.type    = "text";
    betragInput.pattern = "[0-9.,]+";
    betragInput.required= true;
    betragInput.value   = 0;
    betragInput.addEventListener("change", function() { 
        updateBetragsanzeigen();
    });

    let loescheButton           = document.createElement("button");
    loescheButton.type          = "button";
    loescheButton.textContent   = "x";
    loescheButton.addEventListener("click", function () {
        zeileDiv.remove();
        updateBetragsanzeigen();
    })

    zeileDiv.appendChild(kontoSelect);
    zeileDiv.appendChild(betragInput);
    zeileDiv.appendChild(loescheButton);

    buchungenContainer.appendChild(zeileDiv);
}

function renderBudgetBuchungszeile() 
{
    if (debug) console.log("Aktion: renderBudgetBuchungszeile.");

    const budgetBuchungenContainer = document.getElementById("budgetBuchungenContainer");

    let zeileDiv        = document.createElement("div");
    zeileDiv.classList.add("budgetBuchungszeile");

    let budgetSelect     = document.createElement("select");
    budgetSelect.name      = "budget_id"
    for(let budget of budgets) 
    {
        let option      = document.createElement("option");
        option.value    = budget.budget_id;
        option.text     = budget.name;
        budgetSelect.add(option);
    }

    let betragInput     = document.createElement("input");
    betragInput.name    = "betrag";
    betragInput.type    = "text";
    betragInput.pattern = "[0-9.,]+";
    betragInput.required= true;
    betragInput.value   = 0;
    betragInput.addEventListener("change", function() { 
        updateBetragsanzeigen(); 
    });

    let loescheButton           = document.createElement("button");
    loescheButton.type          = "button";
    loescheButton.textContent   = "x";
    loescheButton.addEventListener("click", function () {
        zeileDiv.remove();
        updateBetragsanzeigen();
    })

    zeileDiv.appendChild(budgetSelect);
    zeileDiv.appendChild(betragInput);
    zeileDiv.appendChild(loescheButton);

    budgetBuchungenContainer.appendChild(zeileDiv);
}

function resetAlleZeilen() 
{
    if (debug) console.log("Aktion: resetAlleZeilen.");

    document.getElementById("buchungenContainer").innerHTML = "";
    document.getElementById("budgetBuchungenContainer").innerHTML = "";
    updateBetragsanzeigen();
}


async function speichereTransaktion() 
{
    if (debug) console.log("Aktion: speichereTransaktion");

    let form = document.getElementById("transaktionForm");
    if (!form.reportValidity()) return;
    
    let data = 
    {
        transaktion: leseTransaktion(form),
        buchungen: leseBuchungen(),
        budgetBuchungen: leseBudgetBuchungen()
    };

    try 
    {
        let transaktion = await apiRequest("/api/transaktionen", "POST", data);

        if (debug) console.log("Transaktion erfolgreich gespeichert., transaktion: ",transaktion);

        form.reset();
        resetAlleZeilen();
    }
    catch (error) 
    {
        console.error("Speichern der Transaktion fehlgeschlagen: ", error);
        alert(error.message);
    }
    

}

function leseTransaktion(form) 
{
    if (debug) console.log("Aktion: leseTransaktion, form: ", form);

    const formData  = new FormData(form);
    const json      = 
    {
        transaktionsart:    { transaktionsart_id: Number(formData.get("transaktionsart_id")) },
        datum:              formData.get("datum"),
        planungsmonat:      formData.get("planungsmonat") + "-01",
        beschreibung:       formData.get("beschreibung")
    };
    return json;
}

function leseBuchungen() 
{
    if (debug) console.log("Aktion: leseBuchungen");

    const buchungen = [];
    const zeilen = document.querySelectorAll(".buchungszeile");

    for (let zeile of zeilen) 
    {
        let kontoId = zeile.querySelector('[name="konto_id"]').value;
        let betrag = zeile.querySelector('[name="betrag"]').value;

        let buchung = 
        {
            konto: { konto_id: Number(kontoId)},
            betrag: normalizeNumber(betrag)
        };
        buchungen.push(buchung);
    }
    return buchungen;
}

function leseBudgetBuchungen() 
{
    if (debug) console.log("Aktion: leseBudgetBuchungen");

    const budgetBuchungen = [];
    const zeilen = document.querySelectorAll(".budgetBuchungszeile");

    for (let zeile of zeilen) 
    {
        let budgetId = zeile.querySelector('[name="budget_id"]').value;
        let betrag = zeile.querySelector('[name="betrag"]').value;

        let budgetBuchung = 
        {
            budget: { budget_id: Number(budgetId)},
            betrag: normalizeNumber(betrag)
        };
        budgetBuchungen.push(budgetBuchung);
    }
    return budgetBuchungen;
}

pageInit();