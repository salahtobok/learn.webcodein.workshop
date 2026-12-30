package com.webcodein.highconcurrency.domain;

public class BulkheadSaturatedException extends RuntimeException {

    public BulkheadSaturatedException(String message) {
        super(message);
    }
}
