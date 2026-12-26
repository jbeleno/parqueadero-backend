package com.usco.parqueaderos_api.user.service;

import com.usco.parqueaderos_api.auth.acceso.Alcance;
import com.usco.parqueaderos_api.auth.acceso.ControlAcceso;
import com.usco.parqueaderos_api.user.dto.PersonaDTO;
import com.usco.parqueaderos_api.user.entity.Persona;
import com.usco.parqueaderos_api.user.repository.PersonaRepository;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

import static com.usco.parqueaderos_api.common.util.Buscar.porId;

/** Las personas no son de ninguna empresa: quien administra las ve todas para poder ponerles vehículos y tickets. */
@Service
@RequiredArgsConstructor
public class PersonaService {

    private final PersonaRepository personaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ControlAcceso acceso;

    @Transactional(readOnly = true)
    public Page<PersonaDTO> findAll(Pageable pagina) {
        return administra()
                ? personaRepository.findAll(pagina).map(this::toDTO)
                : new PageImpl<>(List.of(findById(acceso.miPersonaId())));
    }

    @Transactional(readOnly = true)
    public PersonaDTO findById(Long id) {
        return toDTO(accesible(id));
    }

    @Transactional
    public PersonaDTO save(PersonaDTO dto) {
        return guardar(new Persona(), dto);
    }

    @Transactional
    @CacheEvict(value = UsuarioNombreResolver.CACHE, allEntries = true)
    public PersonaDTO update(Long id, PersonaDTO dto) {
        return guardar(editable(id), dto);
    }

    private Persona accesible(Long id) {
        Persona persona = porId(personaRepository, "Persona", id);
        if (!administra() && !persona.getId().equals(acceso.miPersonaId())) {
            throw new AccessDeniedException("La persona es de otra cuenta");
        }
        return persona;
    }

    /** Un ADMIN no toca los datos de quien tiene cuenta en otra empresa: los cambia esa persona. */
    private Persona editable(Long id) {
        Persona persona = accesible(id);
        if (acceso.alcance() == Alcance.EMPRESA && !id.equals(acceso.miPersonaId())
                && usuarioRepository.tieneCuentaFuera(id, acceso.miEmpresaId())) {
            throw new AccessDeniedException("La persona tiene cuenta en otra empresa");
        }
        return persona;
    }

    private boolean administra() {
        return acceso.alcance() == Alcance.TODO || acceso.alcance() == Alcance.EMPRESA;
    }

    private PersonaDTO guardar(Persona persona, PersonaDTO dto) {
        if (!Objects.equals(dto.getNumeroDocumento(), persona.getNumeroDocumento())) {
            Persona.exigirDocumentoPermitido(dto.getNumeroDocumento());
        }
        persona.setNombre(dto.getNombre());
        persona.setApellido(dto.getApellido());
        persona.setTelefono(dto.getTelefono());
        persona.setTipoDocumento(dto.getTipoDocumento());
        persona.setNumeroDocumento(dto.getNumeroDocumento());
        return toDTO(personaRepository.save(persona));
    }

    private PersonaDTO toDTO(Persona persona) {
        PersonaDTO dto = new PersonaDTO();
        dto.setId(persona.getId());
        dto.setNombre(persona.getNombre());
        dto.setApellido(persona.getApellido());
        dto.setTelefono(persona.getTelefono());
        dto.setTipoDocumento(persona.getTipoDocumento());
        dto.setNumeroDocumento(persona.getNumeroDocumento());
        return dto;
    }
}
