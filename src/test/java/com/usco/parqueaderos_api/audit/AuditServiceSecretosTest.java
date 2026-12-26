package com.usco.parqueaderos_api.audit;

import com.usco.parqueaderos_api.audit.entity.AuditLog;
import com.usco.parqueaderos_api.audit.repository.AuditLogRepository;
import com.usco.parqueaderos_api.audit.service.AuditService;
import com.usco.parqueaderos_api.auth.entity.RefreshToken;
import com.usco.parqueaderos_api.caja.entity.Caja;
import com.usco.parqueaderos_api.parking.entity.Camara;
import com.usco.parqueaderos_api.user.entity.Usuario;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditServiceSecretosTest {

    @Test
    void noEscribeContrasenasPinesNiTokens() {
        Usuario usuario = new Usuario();
        usuario.setCorreo("cajero@local.test");
        usuario.setPasswordHash("SECRETO-hash");
        usuario.setPinCodigo("SECRETO-pin");
        usuario.setPinExpiracion(LocalDateTime.of(2031, 1, 1, 0, 0));
        Caja caja = new Caja();
        caja.setUsuario(usuario);
        RefreshToken refresh = new RefreshToken();
        refresh.setToken("SECRETO-token");
        refresh.setUsuario(usuario);
        Camara camara = new Camara();
        camara.setPasswordAccesoCifrado("SECRETO-camara");
        AuditLogRepository repository = mock(AuditLogRepository.class);

        new AuditService(repository).log("caja", 1L, "ABRIR", List.of(refresh, camara), caja, 1L);

        ArgumentCaptor<AuditLog> fila = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(fila.capture());
        String json = fila.getValue().getValoresAntes() + fila.getValue().getValoresDespues();
        assertThat(json).contains("cajero@local.test")
                .doesNotContain("SECRETO", "passwordHash", "pinCodigo", "pinExpiracion", "passwordAccesoCifrado");
    }
}
