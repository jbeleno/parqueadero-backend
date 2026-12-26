package com.usco.parqueaderos_api.ticket.service;

import com.usco.parqueaderos_api.catalog.entity.TipoVehiculo;
import com.usco.parqueaderos_api.catalog.repository.TipoVehiculoRepository;
import com.usco.parqueaderos_api.parking.entity.PuntoParqueo;
import com.usco.parqueaderos_api.parking.repository.PuntoParqueoRepository;
import com.usco.parqueaderos_api.placa.service.PlacasEspecialesService;
import com.usco.parqueaderos_api.tariff.entity.Tarifa;
import com.usco.parqueaderos_api.tariff.repository.TarifaRepository;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import com.usco.parqueaderos_api.ticket.service.ResultadoCamara.Accion;
import com.usco.parqueaderos_api.user.entity.Persona;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.vehicle.entity.Vehiculo;
import com.usco.parqueaderos_api.vehicle.repository.VehiculoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Optional;

/** Entrada de un vehículo que leyó la cámara: elige punto y tarifa sin que nadie intervenga. */
@Component
@RequiredArgsConstructor
class EntradaAutomatica {

    static final String OPERADOR = "OCR";
    private static final String DOCUMENTO_INVITADO = "SISTEMA_INVITADO";

    private final AperturaTicket apertura;
    private final PlacasEspecialesService placas;
    private final TicketRepository ticketRepository;
    private final VehiculoRepository vehiculoRepository;
    private final PuntoParqueoRepository puntoParqueoRepository;
    private final TarifaRepository tarifaRepository;
    private final TipoVehiculoRepository tipoVehiculoRepository;
    private final PersonaRepository personaRepository;

    @Transactional
    public ResultadoCamara registrar(Long parqueaderoId, String placa) {
        Optional<String> veto = placas.veto(parqueaderoId, placa);
        if (veto.isPresent()) return ResultadoCamara.sinTicket(Accion.ERROR, "Placa vetada: " + veto.get());
        Optional<Vehiculo> conocido = vehiculoRepository.findByPlacaNormalizada(placa);
        Vehiculo vehiculo = conocido.orElseGet(() -> crearInvitado(placa));
        boolean creado = conocido.isEmpty();
        if (ticketRepository.existsByVehiculoIdAndParqueaderoIdAndEstado(vehiculo.getId(), parqueaderoId, Ticket.EN_CURSO)) {
            return sinEntrada(Accion.ENTRADA_DUPLICADA, vehiculo, creado, "Vehiculo ya tiene ticket abierto en este parqueadero");
        }
        Optional<PuntoParqueo> punto = puntoParqueoRepository
                .findLibresForUpdate(parqueaderoId, vehiculo.getId(), LocalDateTime.now(), Limit.of(1)).stream().findFirst();
        if (punto.isEmpty()) return sinEntrada(Accion.ERROR, vehiculo, creado, "No hay puntos de parqueo libres");
        Optional<Tarifa> tarifa = tarifaPara(parqueaderoId, vehiculo.getTipoVehiculo());
        if (tarifa.isEmpty()) {
            return sinEntrada(Accion.ERROR, vehiculo, creado, "No hay tarifa configurada para este parqueadero/tipo de vehiculo");
        }
        Ticket ticket = apertura.abrir(punto.get(), vehiculo, tarifa.get(), null, OPERADOR);
        return ResultadoCamara.deTicket(Accion.ENTRADA_REGISTRADA, ticket, creado, "Entrada registrada automaticamente");
    }

    private static ResultadoCamara sinEntrada(Accion accion, Vehiculo vehiculo, boolean creado, String mensaje) {
        return new ResultadoCamara(accion, null, vehiculo.getId(), creado, null, null, mensaje);
    }

    /** La de su tipo de vehículo antes que otra, y una vigente antes que una vencida. */
    private Optional<Tarifa> tarifaPara(Long parqueaderoId, TipoVehiculo tipo) {
        LocalDate hoy = LocalDate.now();
        return tarifaRepository.findActivas(parqueaderoId).stream()
                .min(Comparator.comparing((Tarifa tarifa) -> !tarifa.getTipoVehiculo().getId().equals(tipo.getId()))
                        .thenComparing(tarifa -> !tarifa.vigente(hoy)));
    }

    private Vehiculo crearInvitado(String placa) {
        Vehiculo vehiculo = new Vehiculo();
        vehiculo.setPlaca(placa);
        vehiculo.setColor("Desconocido");
        vehiculo.setPersona(personaRepository.findByNumeroDocumento(DOCUMENTO_INVITADO).orElseGet(this::crearPersonaInvitada));
        vehiculo.setTipoVehiculo(tipoVehiculoRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("No hay tipos de vehiculo en BD")));
        return vehiculoRepository.save(vehiculo);
    }

    private Persona crearPersonaInvitada() {
        Persona persona = new Persona();
        persona.setNombre("Invitado");
        persona.setApellido("Sistema");
        persona.setTipoDocumento("SISTEMA");
        persona.setNumeroDocumento(DOCUMENTO_INVITADO);
        return personaRepository.save(persona);
    }
}
