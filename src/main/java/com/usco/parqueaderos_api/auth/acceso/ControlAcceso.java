package com.usco.parqueaderos_api.auth.acceso;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import static com.usco.parqueaderos_api.common.util.Filtro.atributo;

/**
 * Quién puede qué sobre qué empresa. Los servicios preguntan aquí y no miran roles:
 * {@code exigir…} corta con 403 y {@code visibles…} deja en la consulta solo lo que corresponde.
 */
@Service
public class ControlAcceso {

    public Alcance alcance() {
        if (tengoRol("SUPER_ADMIN")) return Alcance.TODO;
        if (tengoRol("ADMIN")) return Alcance.EMPRESA;
        if (tengoRol("ADMIN_PARQUEADERO") || tengoRol("OPERARIO_CAJA")) return Alcance.PARQUEADEROS;
        return Alcance.PROPIO;
    }

    // ── Por rol ─────────────────────────────────────────────────────────────

    public void exigirSuperAdmin() {
        exigir(alcance() == Alcance.TODO, "Solo SUPER_ADMIN");
    }

    /** SUPER_ADMIN o ADMIN. */
    public void exigirAdministrador() {
        exigir(alcance() == Alcance.TODO || alcance() == Alcance.EMPRESA, "Solo ADMIN o SUPER_ADMIN");
    }

    /** Todos los que administran, sin el cajero. */
    public void exigirEncargado() {
        exigir(alcance() != Alcance.PROPIO && (alcance() != Alcance.PARQUEADEROS || tengoRol("ADMIN_PARQUEADERO")),
                "Solo quien administra el parqueadero");
    }

    /** Cualquiera menos el cliente. */
    public void exigirOperador() {
        exigir(alcance() != Alcance.PROPIO, "Solo el operador");
    }

    // ── Por cuenta ──────────────────────────────────────────────────────────

    /** SUPER_ADMIN cualquier cuenta, ADMIN las de su empresa y los demás la suya. */
    public void exigirCuenta(Usuario cuenta) {
        exigir(switch (alcance()) {
            case TODO -> true;
            case EMPRESA -> cuenta.getEmpresa() != null && esMiEmpresa(cuenta.getEmpresa().getId());
            case PARQUEADEROS, PROPIO -> cuenta.getId().equals(miUsuarioId());
        }, "Cuenta de otra persona u otra empresa");
    }

    // ── Por empresa y parqueadero ───────────────────────────────────────────

    /** SUPER_ADMIN, o la empresa de quien pregunta. */
    public void exigirEmpresa(Long empresaId) {
        exigir(alcance() == Alcance.TODO || esMiEmpresa(empresaId), "Recurso de otra empresa");
    }

    /** Operar sobre un parqueadero: ADMIN en su empresa y el personal donde está asignado. Un cliente, nunca. */
    public void exigirGestion(Parqueadero parqueadero) {
        exigir(gestiona(parqueadero), "Parqueadero fuera de tu alcance");
    }

    /** Como la gestión, y además un cliente en los parqueaderos de su empresa. */
    public void exigirLectura(Parqueadero parqueadero) {
        exigir(gestiona(parqueadero) || alcance() == Alcance.PROPIO && deMiEmpresa(parqueadero),
                "Parqueadero fuera de tu alcance");
    }

    /**
     * Como la gestión, y además el cliente dueño del dato. Quien trabaja en un parqueadero no entra por aquí: puede
     * cambiar de dueño un vehículo, y con ponerse a sí mismo leería lo de otra empresa.
     */
    public void exigirGestionODueno(Parqueadero parqueadero, Long personaDuena) {
        exigir(gestiona(parqueadero)
                        || alcance() == Alcance.PROPIO && personaDuena != null && personaDuena.equals(miPersonaId()),
                "El dato es de otra persona");
    }

    /** Como la gestión, y además la cuenta que hizo la reserva. */
    public void exigirGestionOCuenta(Parqueadero parqueadero, Long usuarioDueno) {
        exigir(gestiona(parqueadero) || miUsuarioId().equals(usuarioDueno), "La reserva es de otra persona");
    }

    /** Un cliente solo usa vehículos a su nombre. */
    public void exigirVehiculoPropioSiEsCliente(Vehiculo vehiculo) {
        exigir(alcance() != Alcance.PROPIO
                || vehiculo.idPersona() != null && vehiculo.idPersona().equals(miPersonaId()),
                "El vehículo es de otra persona");
    }

    /** Solo limita al personal: el resto ve la distribución de cualquier parqueadero para poder reservar. */
    public void exigirAsignadoSiEsPersonal(Long parqueaderoId) {
        exigir(alcance() != Alcance.PARQUEADEROS || misParqueaderos().contains(parqueaderoId),
                "Parqueadero no asignado");
    }

    public boolean gestiona(Parqueadero parqueadero) {
        return switch (alcance()) {
            case TODO -> true;
            case EMPRESA -> deMiEmpresa(parqueadero);
            case PARQUEADEROS -> parqueadero != null && misParqueaderos().contains(parqueadero.getId());
            case PROPIO -> false;
        };
    }

    // ── Listados ────────────────────────────────────────────────────────────

    /**
     * Filas que alcanza quien pregunta; un cliente ve las de su empresa.
     *
     * @param rutaParqueadero atributos desde la entidad hasta su parqueadero, separados por puntos
     */
    public <T> Specification<T> visibles(String rutaParqueadero) {
        return filas(rutaParqueadero, () -> deEmpresa(rutaParqueadero));
    }

    /** Como {@link #visibles(String)}, pero un cliente solo ve lo suyo: las filas donde {@code rutaDueno} es él. */
    public <T> Specification<T> visiblesOMias(String rutaParqueadero, String rutaDueno, Supplier<Long> yo) {
        return filas(rutaParqueadero, () -> igual(rutaDueno, yo.get()));
    }

    private <T> Specification<T> filas(String ruta, Supplier<Specification<T>> delCliente) {
        return switch (alcance()) {
            case TODO -> Specification.unrestricted();
            case EMPRESA -> deEmpresa(ruta);
            case PARQUEADEROS -> (fila, consulta, cb) -> atributo(fila, ruta + ".id").in(misParqueaderos());
            case PROPIO -> delCliente.get();
        };
    }

    private <T> Specification<T> deEmpresa(String ruta) {
        return igual(ruta + ".empresa.id", miEmpresaId());
    }

    private static <T> Specification<T> igual(String ruta, Long valor) {
        return (fila, consulta, cb) -> valor == null ? cb.disjunction() : cb.equal(atributo(fila, ruta), valor);
    }

    // ── Quién soy ───────────────────────────────────────────────────────────

    /** Vacío en lo que corre sin nadie conectado: los jobs y la lectura de placas. */
    public Optional<CuentaSesion> cuentaSiHay() {
        Authentication sesion = SecurityContextHolder.getContext().getAuthentication();
        return sesion != null && sesion.getPrincipal() instanceof CuentaSesion cuenta ? Optional.of(cuenta) : Optional.empty();
    }

    public CuentaSesion cuenta() {
        return cuentaSiHay().orElseThrow(() -> new BusinessException("Usuario no autenticado"));
    }

    public boolean tengoRol(String rol) {
        return cuentaSiHay().filter(cuenta -> cuenta.tieneRol(rol)).isPresent();
    }

    public Long miUsuarioId() {
        return cuenta().id();
    }

    public Long miUsuarioIdSiHay() {
        return cuentaSiHay().map(CuentaSesion::id).orElse(null);
    }

    public Long miPersonaId() {
        if (cuenta().personaId() == null) throw new BusinessException("Usuario sin persona asociada");
        return cuenta().personaId();
    }

    /** Null si la cuenta no tiene empresa: entonces no alcanza a ninguna. */
    public Long miEmpresaId() {
        return cuenta().empresaId();
    }

    /** Para lo que siempre es de una empresa: quien no tiene, no pasa. */
    public Long exigirMiEmpresaId() {
        exigir(miEmpresaId() != null, "Usuario sin empresa asociada");
        return miEmpresaId();
    }

    public List<Long> misParqueaderos() {
        return cuenta().parqueaderoIds();
    }

    private boolean deMiEmpresa(Parqueadero parqueadero) {
        return parqueadero != null && parqueadero.getEmpresa() != null
                && esMiEmpresa(parqueadero.getEmpresa().getId());
    }

    private boolean esMiEmpresa(Long empresaId) {
        return empresaId != null && empresaId.equals(miEmpresaId());
    }

    private static void exigir(boolean permitido, String motivo) {
        if (!permitido) throw new AccessDeniedException(motivo);
    }
}
