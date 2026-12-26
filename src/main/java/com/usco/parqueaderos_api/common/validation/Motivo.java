package com.usco.parqueaderos_api.common.validation;

import com.usco.parqueaderos_api.common.exception.BusinessException;

/** El porqué que acompaña a lo que se anula, se archiva o se ajusta a mano. */
public final class Motivo {

    public static final int MINIMO = 10;

    private Motivo() {}

    public static void exigir(String motivo, String mensaje, String codigo) {
        if (motivo == null || motivo.trim().length() < MINIMO) throw new BusinessException(mensaje, codigo);
    }
}
