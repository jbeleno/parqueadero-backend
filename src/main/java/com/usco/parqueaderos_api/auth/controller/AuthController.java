package com.usco.parqueaderos_api.auth.controller;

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
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final RegistroService registroService;
    private final SesionService sesionService;
    private final ContrasenaService contrasenaService;

    /** 1. Registro de nueva cuenta */
    @PostMapping("/registro")
    public ResponseEntity<ApiResponse<String>> registro(@Valid @RequestBody RegistroRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(registroService.registro(request), "Registro exitoso"));
    }

    /** 2. Login */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody AuthRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(sesionService.login(request), "Login exitoso"));
    }

    /** 3. Renovar access token con refresh token */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(sesionService.refresh(request), "Token renovado"));
    }

    /** 4. Logout — revocar refresh token */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody RefreshRequest request) {
        sesionService.logout(request);
        return ResponseEntity.ok(ApiResponse.ok(null, "Sesión cerrada exitosamente"));
    }

    /** 5. Confirmar cuenta con PIN */
    @PostMapping("/confirmar-cuenta")
    public ResponseEntity<ApiResponse<String>> confirmarCuenta(@Valid @RequestBody VerificarPinRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(registroService.confirmarCuenta(request), "Cuenta confirmada"));
    }

    /** 6. Reenviar PIN de confirmación */
    @PostMapping("/reenviar-confirmacion")
    public ResponseEntity<ApiResponse<String>> reenviarConfirmacion(@Valid @RequestBody PinRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(registroService.reenviarConfirmacion(request), "PIN reenviado"));
    }

    /** 7. Solicitar PIN de recuperación de contraseña */
    @PostMapping("/olvide-password")
    public ResponseEntity<ApiResponse<String>> olvidePassword(@Valid @RequestBody PinRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(contrasenaService.olvidePassword(request), "Solicitud procesada"));
    }

    /** 8. Verificar PIN (sin cambiar contraseña aún) */
    @PostMapping("/verificar-pin")
    public ResponseEntity<ApiResponse<String>> verificarPin(@Valid @RequestBody VerificarPinRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(contrasenaService.verificarPin(request), "PIN válido"));
    }

    /** 9. Resetear contraseña usando PIN */
    @PostMapping("/resetear-password")
    public ResponseEntity<ApiResponse<String>> resetearPassword(@Valid @RequestBody ResetearPasswordRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(contrasenaService.resetearPassword(request), "Contraseña actualizada"));
    }

    /** 10. Cambiar contraseña (requiere JWT) */
    @PutMapping("/cambiar-password")
    public ResponseEntity<ApiResponse<String>> cambiarPassword(
            @Valid @RequestBody CambiarPasswordRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok(
                contrasenaService.cambiarPassword(userDetails.getUsername(), request), "Contraseña actualizada"));
    }

    /** 11. Datos del usuario autenticado */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me(@AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(ApiResponse.ok(sesionService.me(userDetails.getUsername()), "Usuario autenticado"));
    }
}

