package com.route.lms.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class EgyptianMobileValidator implements ConstraintValidator<EgyptianMobile, String> {

    private static final Pattern PATTERN = Pattern.compile("^01[0125][0-9]{8}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // The phone is optional: null means "not provided", which is valid
        return value == null || PATTERN.matcher(value).matches();
    }
}