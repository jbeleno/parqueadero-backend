package com.usco.parqueaderos_api.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

/** Largo máximo en UTF-8, donde una ñ o una tilde ocupan dos: bcrypt no admite contraseñas de más de 72 bytes. */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = MaximoBytes.Validador.class)
public @interface MaximoBytes {

    int value();

    String message() default "La contraseña es demasiado larga";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<MaximoBytes, String> {

        private int maximo;

        @Override
        public void initialize(MaximoBytes anotacion) {
            maximo = anotacion.value();
        }

        @Override
        public boolean isValid(String texto, ConstraintValidatorContext contexto) {
            return texto == null || texto.getBytes(StandardCharsets.UTF_8).length <= maximo;
        }
    }
}
