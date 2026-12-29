debug = true;

function pageInit() 
{
    initTransaktionsartenSelect();
}

async function initTransaktionsartenSelect() 
{
    if (debug) console.log("Aktion: initTransaktionsartenSelect.");

    const transaktionsarten = getTransaktionsarten();
    const taSelect          = document.getElementById("transaktionsart");

    for(let ta of transaktionsarten) 
    {
        let option      = document.createElement("option");
        option.value    = ta.transaktionsart_id;
        option.text     = ta.name;
        if (ta.transaktionsart_id === 3) option.defaultSelected = true;
        taSelect.add(option);
    }

    taSelect.addEventListener("change", updateSubForm(this.value));
}

async function getTransaktionsarten() 
{
    if (debug) console.log("Aktion: getTransaktionsarten.");

    try 
    {
        const transaktionsarten = await apiRequest("/api/transaktionsarten");
        if (debug) console.log("fetched Transaktionsarten: "+transaktionsarten);
        return transaktionsarten;
    }
    catch (error) 
    {
        console.error("Transaktionsarten konnten nicht geladen werden: ",error);
    }
}

function updateSubForm(transaktionsart_id) 
{
    if (debug) console.log("Aktion: updateSubForm.");

    const normaleBuchungContainer   = document.getElementById("normaleBuchungContainer");
    const umbuchungContainer        = document.getElementById("umbuchungContainer");

    if ((transaktionsart_id === 1) || (transaktionsart_id === 3)) 
    {
        normaleBuchungContainer.display = "flex";
        umbuchungContainer.display      = "none";
    }

    if (transaktionsart_id === 1) 
    {
        normaleBuchungContainer.display = "none";
        umbuchungContainer.display      = "flex";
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