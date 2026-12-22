package de.finanzen.service;

public class ServiceException extends RuntimeException
{
    public ServiceException(String meldung)
    {
        super(meldung);
    }
    
}
