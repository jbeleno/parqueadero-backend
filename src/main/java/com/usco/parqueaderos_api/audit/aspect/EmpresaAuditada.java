package com.usco.parqueaderos_api.audit.aspect;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.auth.service.CurrentUserService;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.stereotype.Component;

/** De qué empresa es un cambio: la del parqueadero del resultado y, si no lo dice, la de quien lo hizo. */
@Component
@RequiredArgsConstructor
class EmpresaAuditada {

    private final ParqueaderoRepository parqueaderos;
    private final ControlAcceso acceso;
    private final CurrentUserService usuario;

    Long de(Object resultado) {
        Long parqueaderoId = propiedad(resultado, "parqueaderoId");
        if (parqueaderoId != null) return parqueaderos.findEmpresaId(parqueaderoId).orElse(null);
        return usuario.hayUsuario() && acceso.alcance() != Alcance.TODO ? acceso.miEmpresaId() : null;
    }

    /** Null si el resultado no tiene esa propiedad o no es un id. */
    static Long propiedad(Object resultado, String nombre) {
        if (resultado == null) return null;
        BeanWrapperImpl objeto = new BeanWrapperImpl(resultado);
        return objeto.isReadableProperty(nombre) && objeto.getPropertyValue(nombre) instanceof Long id ? id : null;
    }
}
