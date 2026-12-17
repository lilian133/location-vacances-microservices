package com.vacances.webui.api;

/** Erreur renvoyée par la gateway ou par un service (code HTTP + message lisible). */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
