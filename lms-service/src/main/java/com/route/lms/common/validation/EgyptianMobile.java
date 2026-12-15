package com.route.lms.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = EgyptianMobileValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface EgyptianMobile {

    String message() default "must be an Egyptian mobile number (01 then 0, 1, 2 or 5, then 8 digits)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}