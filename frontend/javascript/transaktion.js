debug = true;

let transaktionsarten   = [];
let konten              = [];
let budgets             = [];

function pageInit() 
{
    initSelectOptionen();
    
    let i = 1, j = 1;
    document.getElementById("neueBuchung").addEventListener("click", function () {
        renderBuchungszeile(i++);
    });
    document.getElementById("neueBudgetBuchung").addEventListener("click", function () {
        renderBudgetBuchungszeile(j++);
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


function initTransaktionsartenSelect() 
{
    if (debug) console.log("Aktion: initTransaktionsartenSelect.");

    const taSelect = document.getElementById("transaktionsart");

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
    }

    if (transaktionsart_id == 4)
    {
        normaleBuchungContainer.style.display     = "none";
        budgetUmbuchungContainer.style.display    = "none";
        umbuchungContainer.style.display          = "flex";
    }
}


function renderBuchungszeile(i) 
{
    if (debug) console.log("Aktion: renderBuchungsZeile: i: ", i);

    const buchungenContainer = document.getElementById("buchungenContainer");

    let zeileDiv        = document.createElement("div");
    zeileDiv.id         = "buchungszeile_"+i;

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

    let loescheButton           = document.createElement("button");
    loescheButton.type          = "button";
    loescheButton.textContent   = "x";
    loescheButton.addEventListener("click", function () {
        loescheBuchungszeile(zeileDiv);
    })

    zeileDiv.appendChild(kontoSelect);
    zeileDiv.appendChild(betragInput);
    zeileDiv.appendChild(loescheButton);

    buchungenContainer.appendChild(zeileDiv);
}

function loescheBuchungszeile(buchungszeile) 
{
    if (debug) console.log("Aktion: loescheBuchungszeile: buchungszeile: ", buchungszeile);

    const buchungenContainer = document.getElementById("buchungenContainer");
    buchungenContainer.removeChild(buchungszeile);
}

function renderBudgetBuchungszeile(j) 
{
    if (debug) console.log("Aktion: renderBudgetBuchungszeile: j: ", j);

    const budgetBuchungenContainer = document.getElementById("budgetBuchungenContainer");

    let zeileDiv        = document.createElement("div");
    zeileDiv.id         = "budgetBuchungszeile_"+j;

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

    let loescheButton           = document.createElement("button");
    loescheButton.type          = "button";
    loescheButton.textContent   = "x";
    loescheButton.addEventListener("click", function () {
        loescheBudgetBuchungszeile(zeileDiv);
    })

    zeileDiv.appendChild(budgetSelect);
    zeileDiv.appendChild(betragInput);
    zeileDiv.appendChild(loescheButton);

    budgetBuchungenContainer.appendChild(zeileDiv);
}

function loescheBudgetBuchungszeile(budgetBuchungszeile) 
{
    if (debug) console.log("Aktion: loescheBuchungszeile: budgetBuchungszeile: ", budgetBuchungszeile);

    const budgetBuchungenContainer = document.getElementById("budgetBuchungenContainer");
    budgetBuchungenContainer.removeChild(budgetBuchungszeile);
}


async function speichereTransaktion() 
{
    if (debug) console.log("Aktion: speichereTransaktion");

    let form = document.getElementById("transaktionForm");
    let data = 
    {
        transaktion: leseTransaktion(form),
        buchungen: leseBuchungen(),
        budgetBuchungen: leseBudgetBuchungen()
    };

    //apiRequest("/api/transaktionen", "POST", data);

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
    const zeilen = document.querySelectorAll("div[id^='buchungszeile_']");

    for (let zeile of zeilen) 
    {
        let kontoId = zeile.querySelector('[name="konto_id"]').value;
        let betrag = zeile.querySelector('[name="betrag"]').value;

        let buchung = 
        {
            konto: { konto_id: Number(kontoId)},
            betrag: betrag
        };
        buchungen.push(buchung);
    }
    return buchungen;
}

function leseBudgetBuchungen() 
{
    if (debug) console.log("Aktion: leseBudgetBuchungen");

    const budgetBuchungen = [];
    const zeilen = document.querySelectorAll("div[id^='budgetBuchungszeile_']");

    for (let zeile of zeilen) 
    {
        let budgetId = zeile.querySelector('[name="budget_id"]').value;
        let betrag = zeile.querySelector('[name="betrag"]').value;

        let budgetBuchung = 
        {
            budget: { budget_id: Number(budgetId)},
            betrag: betrag
        };
        budgetBuchungen.push(budgetBuchung);
    }
    return budgetBuchungen;
}

pageInit();