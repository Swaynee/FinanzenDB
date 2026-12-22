package de.finanzen;

import java.io.IOException;

import de.finanzen.api.HttpServerManager;
import de.finanzen.controller.KontoController;
import de.finanzen.repository.KontoRepository;
import de.finanzen.service.KontoService;

public class Main 
{
    public static void main(String[] args) 
    {
        KontoRepository kontoRepository = new KontoRepository();
        KontoService kontoService       = new KontoService(kontoRepository);
        KontoController kontoController = new KontoController(kontoService);
        try 
        {
            HttpServerManager server        = new HttpServerManager();
            server.registriereController("/api/konten", kontoController);
            Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
            server.start();
        }
        catch (IOException e) 
        {

        }

    }
}
