package de.finanzen.api;

import java.util.logging.Logger;

import io.github.cdimascio.dotenv.Dotenv;

public class HttpServerManager
{
    private static final Dotenv dotenv       = Dotenv.load();
    private static final String SERVER_URL   = dotenv.get("SERVER_URL");
    private static final Logger LOGGER       = Logger.getLogger(HttpServerManager.class.getName()); 

    public HttpServerManager() 
    {
        
    }

    public void start() 
    {
        
    }

    public void stop() 
    {
        
    }

}
