package com.marafis.voltwise.toolsmcp;

public final class ToolException extends RuntimeException {

    private final String code;

    public ToolException(String code, String message) {
        this(code, message, null);
    }

    public ToolException(String code, String message, Throwable cause) {
        super(code + ": " + message, cause);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
