package com.shopverse.common.error;

// "Another service we depend on is down or too slow." The global handler turns it into 503.
public class ServiceUnavailableException extends RuntimeException{
    public ServiceUnavailableException(String message){
        super(message);
    }
}
