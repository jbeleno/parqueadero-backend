package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.catalog.repository.TipoVehiculoRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.repository.TarifaRepository;
import com.usco.parqueaderos_api.ticket.dto.TicketDTO;
import com.usco.parqueaderos_api.ticket.dto.TicketManualDTO;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.user.service.UsuarioNombreResolver;
import com.usco.parqueaderos_api.vehicle.entity.Placa;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static com.usco.parqueaderos_api.common.util.Buscar.opcional;
import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Entradas que registra una persona. */
@Service
@RequiredArgsConstructor
public class EntradaService {

    private static final DateTimeFormatter MARCA = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final AperturaTicket apertura;
    private final PuntoParqueoRepository puntoParqueoRepository;
    private final VehiculoRepository vehiculoRepository;
    private final TarifaRepository tarifaRepository;
    private final TipoVehiculoRepository tipoVehiculoRepository;
    private final PersonaRepository personaRepository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final UsuarioNombreResolver nombres;
    private final TicketMapper mapper;
    private final ControlAcceso acceso;

    /** El estado, las fechas y el monto que vengan en la petición se ignoran: los pone el servidor. */
    @Transactional
    @Auditable(tabla = "ticket", accion = "CREATE")
    public TicketDTO registrar(TicketDTO dto) {
        acceso.exigirOperador();
        exigirCampos("parqueaderoId, puntoParqueoId, vehiculoId y tarifaId son obligatorios",
                dto.getParqueaderoId(), dto.getPuntoParqueoId(), dto.getVehiculoId(), dto.getTarifaId());
        Parqueadero parqueadero = gestionable(dto.getParqueaderoId());
        Ticket ticket = abrir(parqueadero, dto.getPuntoParqueoId(), dto.getTarifaId(),
                () -> porId(vehiculoRepository, "Vehiculo", dto.getVehiculoId()));
        ticket.setBienesDeclarados(dto.getBienesDeclarados());
        return mapper.toDTO(ticket);
    }

    /** Entrada por placa, o sin ella: si el vehículo no existe se crea como visitante en la misma operación. */
    @Transactional
    @Auditable(tabla = "ticket", accion = "CREATE")
    public TicketDTO registrarManual(TicketManualDTO dto) {
        acceso.exigirOperador();
        exigirCampos("parqueaderoId, puntoParqueoId, tarifaId y tipoVehiculoId son obligatorios",
                dto.getParqueaderoId(), dto.getPuntoParqueoId(), dto.getTarifaId(), dto.getTipoVehiculoId());
        Parqueadero parqueadero = gestionable(dto.getParqueaderoId());
        Ticket ticket = abrir(parqueadero, dto.getPuntoParqueoId(), dto.getTarifaId(), () -> vehiculoPorPlaca(dto));
        ticket.setBienesDeclarados(dto.getBienesDeclarados());
        ticket.setObservaciones(dto.getObservacion());
        return mapper.toDTO(ticket);
    }

    private Parqueadero gestionable(Long id) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", id);
        acceso.exigirGestion(parqueadero);
        return parqueadero;
    }

    private Ticket abrir(Parqueadero parqueadero, Long puntoId, Long tarifaId, Supplier<Vehiculo> vehiculo) {
        PuntoParqueo punto = puntoParqueoRepository.findByIdForUpdate(puntoId)
                .orElseThrow(() -> new ResourceNotFoundException("PuntoParqueo", puntoId));
        acceso.exigirGestion(punto.parqueadero());
        exigirMismo(parqueadero, punto.parqueadero(), "El punto no es de este parqueadero", "ERR_PUNTO_OTRO_PARQUEADERO");
        Tarifa tarifa = porId(tarifaRepository, "Tarifa", tarifaId);
        exigirMismo(parqueadero, tarifa.getParqueadero(), "La tarifa no es de este parqueadero", "ERR_TARIFA_OTRO_PARQUEADERO");
        Long operador = acceso.miUsuarioId();
        return apertura.abrir(punto, vehiculo.get(), tarifa, operador, nombres.nombreOf(operador));
    }

    private Vehiculo vehiculoPorPlaca(TicketManualDTO dto) {
        String placa = Placa.normalizar(dto.getPlaca());
        if (placa.isEmpty()) return crearVehiculo(placaDeVisitante(), dto, null);
        return vehiculoRepository.findPorPlaca(dto.getPlaca(), dto.getParqueaderoId())
                .orElseGet(() -> crearVehiculo(placa, dto, dto.getPersonaId()));
    }

    private Vehiculo crearVehiculo(String placa, TicketManualDTO dto, Long personaId) {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setPlaca(placa);
        vehiculo.setTipoVehiculo(porId(tipoVehiculoRepository, "TipoVehiculo", dto.getTipoVehiculoId()));
        vehiculo.setColor(dto.getColor());
        vehiculo.setUltimaActividad(LocalDateTime.now());
        vehiculo.setPersona(opcional(personaRepository, "Persona", personaId));
        vehiculo.setEsVisitante(personaId == null);
        return vehiculoRepository.save(vehiculo);
    }

    /** Ocupa justo los 20 caracteres de la columna. */
    private static String placaDeVisitante() {
        return "VIS-%s-%03d".formatted(LocalDateTime.now().format(MARCA), ThreadLocalRandom.current().nextInt(1000));
    }

    private static void exigirCampos(String mensaje, Object... campos) {
        if (Stream.of(campos).anyMatch(Objects::isNull)) throw new BusinessException(mensaje, "ERR_MISSING_FIELDS");
    }

    private static void exigirMismo(Parqueadero esperado, Parqueadero real, String mensaje, String codigo) {
        if (!esperado.getId().equals(real.getId())) throw new BusinessException(mensaje, codigo);
    }
}
