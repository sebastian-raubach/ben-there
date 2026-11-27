package baz.raubach.benthere;

public class OsrmException extends RuntimeException {

    private final String osrmCode;

    public OsrmException(String message) {
        this(message, null);
    }

    public OsrmException(String message, String osrmCode) {
        super(message);
        this.osrmCode = osrmCode;
    }

    public String getOsrmCode() {
        return osrmCode;
    }
}