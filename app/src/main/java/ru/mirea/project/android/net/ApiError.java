package ru.mirea.project.android.net;

public final class ApiError {
    private final int httpCode;
    private final String message;
    private final Throwable cause;

    public ApiError(int httpCode, String message, Throwable cause) {
        this.httpCode = httpCode;
        this.message = message;
        this.cause = cause;
    }

    public int getHttpCode() {
        return httpCode;
    }

    public String getMessage() {
        return message;
    }

    public Throwable getCause() {
        return cause;
    }
}
