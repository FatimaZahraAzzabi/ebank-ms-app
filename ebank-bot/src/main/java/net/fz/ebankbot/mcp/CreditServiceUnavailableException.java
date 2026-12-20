package net.fz.ebankbot.mcp;

/** Le microservice de credit (ou le serveur MCP) est injoignable. */
public class CreditServiceUnavailableException extends RuntimeException {
    public CreditServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
