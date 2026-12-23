package de.finanzen.exception;

public class HttpException extends RuntimeException
{
    private final int statusCode;

    public HttpException(int statusCode, String meldung) 
    {
        super(meldung);
        this.statusCode = statusCode;
    }

    public HttpException(int statusCode, String meldung, Throwable cause) 
    {
        super(meldung, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() { return this.statusCode; }
}
