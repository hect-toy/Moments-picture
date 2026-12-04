package app.moments.web;

import org.springframework.http.HttpStatus;

/** Error con un mensaje pensado para mostrarse al usuario. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() { return status; }
}
