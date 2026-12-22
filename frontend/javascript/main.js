async function ladeKonten() 
{
    try 
    {
        const konten = await apiRequest("/api/konten");
        console.log(konten);
    }
    catch (error) 
    {
        console.error("Konten konnten nicht geladen werden: ",error);
    }
}

ladeKonten();