package de.finanzen.exception;

public class EntityNotFoundException extends RuntimeException
{
    public EntityNotFoundException(String meldung)
    {
        super(meldung);
    }
}