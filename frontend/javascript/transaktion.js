debug = true;

function pageInit() 
{
    initTransaktionsartenSelect();
}

async function initTransaktionsartenSelect() 
{
    if (debug) console.log("Aktion: initTransaktionsartenSelect.");

    const taSelect          = document.getElementById("transaktionsart");
    const transaktionsarten = await getTransaktionsarten();
    
    for(let ta of transaktionsarten) 
    {
        let option      = document.createElement("option");
        option.value    = ta.transaktionsart_id;
        option.text     = ta.name;
        if (ta.transaktionsart_id === 3) option.defaultSelected = true;
        taSelect.add(option);
    }

    taSelect.addEventListener("change", function () {
        updateSubForm(this.value);
    });
}

async function getTransaktionsarten() 
{
    if (debug) console.log("Aktion: getTransaktionsarten.");

    try 
    {
        const transaktionsarten = await apiRequest("/api/transaktionsarten");
        if (debug) console.log("fetched Transaktionsarten: ",transaktionsarten);
        return transaktionsarten;
    }
    catch (error) 
    {
        console.error("Transaktionsarten konnten nicht geladen werden: ",error);
    }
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

async function getKonten() 
{
    if (debug) console.log("Aktion: getKonten.");

    try 
    {
        return await apiRequest("/api/konten");
    }
    catch (error) 
    {
        console.error("Konten konnten nicht geladen werden: ",error);
    }
}

pageInit();