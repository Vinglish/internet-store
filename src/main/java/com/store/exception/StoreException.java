package com.store.exception;

public class StoreException extends RuntimeException {

    private final StoreErrorCode errorCode;

    private StoreException(StoreErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public static StoreException of(StoreErrorCode errorCode, Object... args) {
        String message = args.length == 0 ? errorCode.getMessage() : errorCode.getMessage().formatted(args);
        return new StoreException(errorCode, message);
    }

    public StoreErrorCode getErrorCode() {
        return errorCode;
    }
}
