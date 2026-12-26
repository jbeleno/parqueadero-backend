package com.usco.parqueaderos_api.auth.service;

import java.time.Instant;
import com.usco.parqueaderos_api.auth.dto.CambiarPasswordRequest;
import com.usco.parqueaderos_api.auth.dto.PinRequest;
import com.usco.parqueaderos_api.auth.dto.ResetearPasswordRequest;
import com.usco.parqueaderos_api.auth.dto.VerificarPinRequest;
import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.common.exception.ResourceNotFoundException;
import com.usco.parqueaderos_api.common.service.EmailService;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Recuperar y cambiar la contraseña. Ponerla nueva cierra las sesiones abiertas. */
@Service
@RequiredArgsConstructor
public class ContrasenaService {

    private final UsuarioRepository usuarioRepository;
    private final PinService pinService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    /** Responde lo mismo exista o no el correo. */
    @Transactional
    public String olvidePassword(PinRequest request) {
        usuarioRepository.findPorCorreo(request.getCorreo()).ifPresent(usuario -> {
            String pin = pinService.guardarPin(usuario);
            emailService.enviarRecuperacionPassword(usuario.getCorreo(), usuario.getPersona().nombreCompleto(), pin);
        });
        return "Si el correo está registrado, recibirás un PIN de recuperación.";
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public String verificarPin(VerificarPinRequest request) {
        conPin(request.getCorreo(), request.getPin());
        return "PIN válido.";
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public String resetearPassword(ResetearPasswordRequest request) {
        Usuario usuario = conPin(request.getCorreo(), request.getPin());
        pinService.limpiarPin(usuario);
        return cambiarYAvisar(usuario, request.getPasswordNuevo());
    }

    @Transactional
    public String cambiarPassword(String correo, CambiarPasswordRequest request) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", 0L));
        exigirActual(usuario, request.getPasswordActual());
        return cambiarYAvisar(usuario, request.getPasswordNuevo());
    }

    public void exigirActual(Usuario usuario, String actual) {
        if (actual == null || !passwordEncoder.matches(actual, usuario.getPasswordHash())) {
            throw new BusinessException("La contraseña actual es incorrecta");
        }
    }

    @Transactional
    public void poner(Usuario usuario, String nueva) {
        usuario.setPasswordHash(passwordEncoder.encode(nueva));
        usuario.setClaveCambiadaEn(Instant.now());
        usuario.desbloquear();
        usuarioRepository.save(usuario);
        refreshTokenService.revocarTokensDeUsuario(usuario.getId());
    }

    private String cambiarYAvisar(Usuario usuario, String nueva) {
        poner(usuario, nueva);
        emailService.enviarCambioPasswordExitoso(usuario.getCorreo(), usuario.getPersona().nombreCompleto());
        return "Contraseña actualizada exitosamente.";
    }

    private Usuario conPin(String correo, String pin) {
        Usuario usuario = usuarioRepository.findByCorreoParaIntento(correo)
                .orElseThrow(PinService::invalido);
        pinService.exigirPin(usuario, pin);
        return usuario;
    }
}
