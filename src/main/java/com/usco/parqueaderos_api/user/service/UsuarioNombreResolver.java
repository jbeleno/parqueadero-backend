package com.usco.parqueaderos_api.user.service;

import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Nombre legible de un usuario, en caché porque los listados lo piden una vez por fila. */
@Service
@RequiredArgsConstructor
public class UsuarioNombreResolver {

    static final String CACHE = "usuarioNombre";

    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    @Cacheable(value = CACHE, unless = "#result == null")
    public String nombreOf(Long usuarioId) {
        if (usuarioId == null) return null;
        return usuarioRepository.findById(usuarioId).map(u -> u.getPersona().nombreCompleto()).orElse(null);
    }
}
