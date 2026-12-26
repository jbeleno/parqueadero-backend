package com.usco.parqueaderos_api.placa.service;

import com.usco.parqueaderos_api.audit.aspect.Auditable;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.parking.entity.Parqueadero;
import com.usco.parqueaderos_api.parking.repository.ParqueaderoRepository;
import com.usco.parqueaderos_api.placa.dto.NuevaPlacaEspecial;
import com.usco.parqueaderos_api.placa.dto.PlacaEspecialDTO;
import com.usco.parqueaderos_api.placa.entity.PlacaEspecial;
import com.usco.parqueaderos_api.placa.repository.PlacaEspecialRepository;
import com.usco.parqueaderos_api.vehicle.entity.Placa;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Las placas vetadas y exentas de cada parqueadero: quién está en la lista y quién la cambia. */
@Service
@RequiredArgsConstructor
public class PlacasEspecialesService {

    private final PlacaEspecialRepository repository;
    private final ParqueaderoRepository parqueaderoRepository;
    private final ControlAcceso acceso;

    /** El motivo del veto vigente, si lo hay. */
    @Transactional(readOnly = true)
    public Optional<String> veto(Long parqueaderoId, String placa) {
        return vigente(parqueaderoId, placa, PlacaEspecial.Tipo.VETADA);
    }

    /** Por qué no se le cobra, si está exenta. */
    @Transactional(readOnly = true)
    public Optional<String> exencion(Long parqueaderoId, String placa) {
        return vigente(parqueaderoId, placa, PlacaEspecial.Tipo.EXENTA);
    }

    @Transactional(readOnly = true)
    public List<PlacaEspecialDTO> lista(Long parqueaderoId) {
        acceso.exigirOperador();
        gestionable(parqueaderoId);
        return repository.findByParqueaderoIdAndRetiradaEnIsNullOrderByPlaca(parqueaderoId).stream()
                .map(PlacaEspecialDTO::de).toList();
    }

    @Transactional
    @Auditable(tabla = "placa_especial", accion = "CREATE")
    public PlacaEspecialDTO anadir(Long parqueaderoId, NuevaPlacaEspecial nueva) {
        acceso.exigirEncargado();
        PlacaEspecial especial = new PlacaEspecial();
        especial.setParqueadero(gestionable(parqueaderoId));
        especial.setPlaca(Placa.normalizar(nueva.placa()));
        if (especial.getPlaca().isEmpty()) throw new BusinessException("La placa es obligatoria", "ERR_MISSING_FIELDS");
        especial.setTipo(nueva.tipo());
        especial.setMotivo(nueva.motivo().trim());
        especial.setVigenteHasta(nueva.vigenteHasta());
        especial.setCreadaEn(LocalDateTime.now());
        especial.setCreadaPorUsuarioId(acceso.miUsuarioId());
        repository.findByParqueaderoIdAndPlacaAndRetiradaEnIsNull(parqueaderoId, especial.getPlaca())
                .ifPresent(this::relevar);
        try {
            return PlacaEspecialDTO.de(repository.saveAndFlush(especial));
        } catch (DataIntegrityViolationException e) {
            throw yaEsta();
        }
    }

    @Transactional
    @Auditable(tabla = "placa_especial", accion = "RETIRAR")
    public PlacaEspecialDTO quitar(Long parqueaderoId, Long id) {
        acceso.exigirEncargado();
        gestionable(parqueaderoId);
        PlacaEspecial especial = repository.findByIdAndParqueaderoIdAndRetiradaEnIsNull(id, parqueaderoId)
                .orElseThrow(() -> new ResourceNotFoundException("PlacaEspecial", id));
        retirar(especial);
        return PlacaEspecialDTO.de(especial);
    }

    /** Una que ya venció deja su sitio a la nueva; una que aún cuenta hay que quitarla antes. */
    private void relevar(PlacaEspecial anterior) {
        if (anterior.getVigenteHasta() == null || !anterior.getVigenteHasta().isBefore(LocalDate.now())) throw yaEsta();
        retirar(anterior);
        repository.flush();
    }

    private void retirar(PlacaEspecial especial) {
        especial.setRetiradaEn(LocalDateTime.now());
        especial.setRetiradaPorUsuarioId(acceso.miUsuarioId());
    }

    private Optional<String> vigente(Long parqueaderoId, String placa, PlacaEspecial.Tipo tipo) {
        return repository.findVigente(parqueaderoId, Placa.normalizar(placa), tipo, LocalDate.now()).map(PlacaEspecial::getMotivo);
    }

    private Parqueadero gestionable(Long parqueaderoId) {
        Parqueadero parqueadero = porId(parqueaderoRepository, "Parqueadero", parqueaderoId);
        acceso.exigirGestion(parqueadero);
        return parqueadero;
    }

    private static BusinessException yaEsta() {
        return new BusinessException("Esa placa ya está en la lista de este parqueadero", "ERR_PLACA_YA_EN_LISTA");
    }
}
