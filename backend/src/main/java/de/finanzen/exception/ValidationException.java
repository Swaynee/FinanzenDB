package de.finanzen.exception;

public class ValidationException extends RuntimeException
{
    public ValidationException(String meldung)
    {
        super(meldung);
    }
}