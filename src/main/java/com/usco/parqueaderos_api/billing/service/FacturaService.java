package com.usco.parqueaderos_api.billing.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.billing.dto.FacturaDTO;
import com.usco.parqueaderos_api.billing.entity.Factura;
import com.usco.parqueaderos_api.billing.repository.FacturaRepository;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.ticket.entity.Ticket;
import com.usco.parqueaderos_api.ticket.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;
import static com.usco.parqueaderos_api.common.util.Filtro.siViene;

@Service
@RequiredArgsConstructor
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final TicketRepository ticketRepository;
    private final EmisorFacturas emisor;
    private final FacturaMapper mapper;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<FacturaDTO> findAll(Long parqueaderoId, String estado, Pageable pagina) {
        return facturaRepository.findAll(
                acceso.<Factura>visiblesOMias("parqueadero", "vehiculo.persona.id", acceso::miPersonaId)
                        .and(siViene("parqueadero.id", parqueaderoId)).and(siViene("estado", estado)), pagina)
                .map(mapper::completa);
    }

    @Transactional(readOnly = true)
    public FacturaDTO findById(Long id) {
        return mapper.completa(legible(id));
    }

    /** La factura que puede ver quien pregunta: quien gestiona el parqueadero o la persona dueña del vehículo. */
    @Transactional(readOnly = true)
    public Factura legible(Long id) {
        Factura factura = porId(facturaRepository, "Factura", id);
        acceso.exigirGestionODueno(factura.getParqueadero(), factura.getVehiculo().idPersona());
        return factura;
    }

    /**
     * El valor sale del ticket, nunca de la petición. Si la salida ya emitió la factura y sigue sin pagar, devuelve esa:
     * quien factura a mano después de la salida recibe lo mismo que esperaba.
     */
    @Transactional
    @Auditable(tabla = "factura", accion = "CREATE")
    public FacturaDTO save(FacturaDTO dto) {
        Ticket ticket = porId(ticketRepository, "Ticket", dto.getTicketId());
        acceso.exigirGestion(ticket.getParqueadero());
        if (!Ticket.CERRADO.equals(ticket.getEstado())) {
            throw new BusinessException("El ticket debe estar CERRADO para facturar. Estado actual: " + ticket.getEstado(),
                    "ERR_TICKET_NOT_CLOSED");
        }
        Optional<Factura> vigente = emisor.vigente(ticket);
        if (vigente.filter(Factura::esAutomaticaPendiente).isPresent()) return mapper.completa(vigente.get());
        if (vigente.isPresent()) {
            throw new BusinessException("El ticket ya tiene una factura vigente asociada", "ERR_INVOICE_DUPLICATE");
        }
        double valor = emisor.porCobrar(ticket);
        if (valor <= Factura.TOLERANCIA) {
            throw new BusinessException("El ticket no tiene monto por cobrar", "ERR_TICKET_NO_AMOUNT");
        }
        return mapper.completa(emisor.emitir(ticket, valor, EmisorFacturas.MANUAL, acceso.miUsuarioId(), LocalDateTime.now()));
    }

    /** Corrección de una factura ya emitida: solo su estado. */
    @Transactional
    @Auditable(tabla = "factura", accion = "UPDATE")
    public FacturaDTO update(Long id, FacturaDTO dto) {
        acceso.exigirSuperAdmin();
        Factura factura = facturaRepository.findByIdForUpdate(id).orElseThrow(() -> new ResourceNotFoundException("Factura", id));
        String estado = dto.getEstado() == null ? factura.getEstado() : dto.getEstado().toUpperCase(Locale.ROOT);
        if (Factura.ANULADA.equals(estado) && !estado.equals(factura.getEstado())) emisor.anular(factura);
        factura.setEstado(estado);
        return mapper.completa(factura);
    }

    @Transactional
    @Auditable(tabla = "factura", accion = "DELETE_FISICO", requiereMotivo = true)
    public void delete(Long id) {
        acceso.exigirSuperAdmin();
        facturaRepository.delete(porId(facturaRepository, "Factura", id));
    }
}
