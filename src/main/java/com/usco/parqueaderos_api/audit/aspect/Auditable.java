package com.usco.parqueaderos_api.audit.aspect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Deja anotada en {@code audit_log} cada llamada al método: tabla, acción, registro y cómo acabó. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Auditable {
    /** Tabla afectada. Obligatorio. */
    String tabla();
    /** Accion: CREATE | UPDATE | ARCHIVE | UNARCHIVE | ANULAR | DELETE_FISICO | EXPORT | CALCULO */
    String accion();
    /** Si true, motivo es obligatorio en el AuditContext. Default true para destructivas. */
    boolean requiereMotivo() default false;
}
