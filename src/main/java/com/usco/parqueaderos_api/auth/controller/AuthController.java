package com.usco.parqueaderos_api.auth.controller;

import com.usco.parqueaderos_api.auth.acceso.CuentaSesion;
import com.usco.parqueaderos_api.auth.dto.AuthRequest;
import com.usco.parqueaderos_api.auth.dto.AuthResponse;
import com.usco.parqueaderos_api.auth.dto.CambiarPasswordRequest;
import com.usco.parqueaderos_api.auth.dto.MeResponse;
import com.usco.parqueaderos_api.auth.dto.PinRequest;
import com.usco.parqueaderos_api.auth.dto.RefreshRequest;
import com.usco.parqueaderos_api.auth.dto.RegistroRequest;
import com.usco.parqueaderos_api.auth.dto.ResetearPasswordRequest;
import com.usco.parqueaderos_api.auth.dto.VerificarPinRequest;
import com.usco.parqueaderos_api.auth.service.ContrasenaService;
import com.usco.parqueaderos_api.auth.service.RegistroService;
import com.usco.parqueaderos_api.auth.service.SesionService;
import com.usco.parqueaderos_api.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Sesión y cuenta")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistroService registroService;
    private final SesionService sesionService;
    private final ContrasenaService contrasenaService;

    /** Crea una cuenta y manda un PIN al correo para confirmarla. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<String> registro(@Valid @RequestBody RegistroRequest request) {
        return ApiResponse.ok(registroService.registro(request), "Registro exitoso");
    }

    /** Entra con correo y contraseña. Tras cinco fallos la cuenta se bloquea media hora. */
    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        return ApiResponse.ok(sesionService.login(request), "Login exitoso");
    }

    /** Cambia un refresh token por un access token nuevo. */
    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ApiResponse.ok(sesionService.refresh(request), "Token renovado");
    }

    /** Cierra la sesión: el refresh token deja de valer. */
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request) {
        sesionService.logout(request);
        return ApiResponse.ok(null, "Sesión cerrada exitosamente");
    }

    /** Confirma la cuenta con el PIN del correo. */
    @PostMapping("/confirmar-cuenta")
    public ApiResponse<String> confirmarCuenta(@Valid @RequestBody VerificarPinRequest request) {
        return ApiResponse.ok(registroService.confirmarCuenta(request), "Cuenta confirmada");
    }

    /** Manda otro PIN de confirmación. */
    @PostMapping("/reenviar-confirmacion")
    public ApiResponse<String> reenviarConfirmacion(@Valid @RequestBody PinRequest request) {
        return ApiResponse.ok(registroService.reenviarConfirmacion(request), "PIN reenviado");
    }

    /** Manda un PIN para cambiar una contraseña olvidada. */
    @PostMapping("/olvide-password")
    public ApiResponse<String> olvidePassword(@Valid @RequestBody PinRequest request) {
        return ApiResponse.ok(contrasenaService.olvidePassword(request), "Solicitud procesada");
    }

    /** Dice si el PIN vale, sin gastarlo. */
    @PostMapping("/verificar-pin")
    public ApiResponse<String> verificarPin(@Valid @RequestBody VerificarPinRequest request) {
        return ApiResponse.ok(contrasenaService.verificarPin(request), "PIN válido");
    }

    /** Cambia la contraseña con el PIN del correo. */
    @PostMapping("/resetear-password")
    public ApiResponse<String> resetearPassword(@Valid @RequestBody ResetearPasswordRequest request) {
        return ApiResponse.ok(contrasenaService.resetearPassword(request), "Contraseña actualizada");
    }

    /** Cambia la contraseña propia sabiendo la actual. */
    @PutMapping("/cambiar-password")
    public ApiResponse<String> cambiarPassword(
            @Valid @RequestBody CambiarPasswordRequest request,
            @AuthenticationPrincipal CuentaSesion cuenta) {
        return ApiResponse.ok(contrasenaService.cambiarPassword(cuenta.correo(), request), "Contraseña actualizada");
    }

    /** Quién es la cuenta de la sesión: sus roles, su empresa y sus parqueaderos. */
    @GetMapping("/me")
    public ApiResponse<MeResponse> me(@AuthenticationPrincipal CuentaSesion cuenta) {
        return ApiResponse.ok(sesionService.me(cuenta.correo()), "Usuario autenticado");
    }
}

