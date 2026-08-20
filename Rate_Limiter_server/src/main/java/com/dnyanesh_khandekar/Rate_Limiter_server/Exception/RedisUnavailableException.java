package com.dnyanesh_khandekar.Rate_Limiter_server.Exception;

public class RedisUnavailableException extends RuntimeException {

    public RedisUnavailableException(Throwable cause) {
        super(cause);
    }

    public RedisUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
