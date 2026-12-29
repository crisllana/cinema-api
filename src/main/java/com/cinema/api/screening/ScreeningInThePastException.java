package com.cinema.api.screening;

import com.cinema.api.error.BusinessRuleException;
import java.time.LocalDateTime;

public class ScreeningInThePastException extends BusinessRuleException {

    private static final long serialVersionUID = 1L;

    public ScreeningInThePastException(LocalDateTime start) {
        super("A screening cannot start in the past (" + start + ")");
    }
}
