package com.usco.parqueaderos_api.auth.service;

import com.usco.parqueaderos_api.common.exception.BusinessException;
import com.usco.parqueaderos_api.user.entity.Usuario;
import com.usco.parqueaderos_api.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PinService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.pin.expiration-minutes:15}")
    private int expirationMinutes;

    @Value("${app.pin.max-intentos:5}")
    private int maxIntentos;

    private static final SecureRandom random = new SecureRandom();

    public String generarPin() {
        int number = random.nextInt(900000) + 100000;
        return String.valueOf(number);
    }

    @Transactional
    public String guardarPin(Usuario usuario) {
        String pinPlano = generarPin();
        usuario.setPinCodigo(passwordEncoder.encode(pinPlano));
        usuario.setPinExpiracion(LocalDateTime.now().plusMinutes(expirationMinutes));
        usuario.setPinIntentos(0);
        usuarioRepository.save(usuario);
        return pinPlano;
    }

    /** Al llegar al máximo de fallos el PIN deja de valer. La transacción que llama tiene que guardar el conteo. */
    @Transactional(noRollbackFor = BusinessException.class)
    public void exigirPin(Usuario usuario, String pin) {
        if (!coincide(usuario, pin)) throw invalido();
    }

    static BusinessException invalido() {
        return new BusinessException("PIN inválido o expirado");
    }

    private boolean coincide(Usuario usuario, String pin) {
        if (usuario.getPinCodigo() == null || usuario.getPinExpiracion() == null) {
            return false;
        }
        if (LocalDateTime.now().isAfter(usuario.getPinExpiracion())) {
            return false;
        }
        if (passwordEncoder.matches(pin, usuario.getPinCodigo())) {
            return true;
        }
        int intentos = (usuario.getPinIntentos() == null ? 0 : usuario.getPinIntentos()) + 1;
        usuario.setPinIntentos(intentos);
        if (intentos >= maxIntentos) {
            limpiarPin(usuario);
        } else {
            usuarioRepository.save(usuario);
        }
        return false;
    }

    @Transactional
    public void limpiarPin(Usuario usuario) {
        usuario.setPinCodigo(null);
        usuario.setPinExpiracion(null);
        usuario.setPinIntentos(null);
        usuarioRepository.save(usuario);
    }
}
