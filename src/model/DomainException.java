package model;

import java.util.Objects;

public final class DomainException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    private final ErrorCode code;

    public DomainException(ErrorCode code) {
        super(Objects.requireNonNull(code, "code").name());
        this.code = code;
    }

    public ErrorCode getCode() {
        return code;
    }
}
