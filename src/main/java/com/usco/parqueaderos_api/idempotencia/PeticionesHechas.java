package com.usco.parqueaderos_api.idempotencia;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/** Qué se respondió a cada clave de cada cuenta. Fuera de la transacción de negocio: la reserva tiene que verse ya. */
@Repository
@RequiredArgsConstructor
class PeticionesHechas {

    record Hecha(String huella, Integer estado, String tipo, byte[] respuesta) {
        boolean sinTerminar() {
            return estado == null;
        }
    }

    private final JdbcTemplate jdbc;

    /** {@code false} si esa cuenta ya usó la clave. */
    boolean reservar(long usuarioId, String clave, String huella) {
        return jdbc.update("INSERT INTO peticion_idempotente (usuario_id, clave, huella) VALUES (?, ?, ?) ON CONFLICT DO NOTHING",
                usuarioId, clave, huella) == 1;
    }

    Optional<Hecha> buscar(long usuarioId, String clave) {
        return jdbc.query("SELECT huella, estado_http, tipo, respuesta FROM peticion_idempotente WHERE usuario_id = ? AND clave = ?",
                (fila, n) -> new Hecha(fila.getString(1), fila.getObject(2, Integer.class), fila.getString(3), fila.getBytes(4)),
                usuarioId, clave).stream().findFirst();
    }

    void terminar(long usuarioId, String clave, int estado, String tipo, byte[] respuesta) {
        jdbc.update("UPDATE peticion_idempotente SET estado_http = ?, tipo = ?, respuesta = ? WHERE usuario_id = ? AND clave = ?",
                estado, tipo, respuesta, usuarioId, clave);
    }

    void soltar(long usuarioId, String clave) {
        jdbc.update("DELETE FROM peticion_idempotente WHERE usuario_id = ? AND clave = ?", usuarioId, clave);
    }

    @Scheduled(cron = "0 10 3 * * *")
    void olvidarLasDeAyer() {
        jdbc.update("DELETE FROM peticion_idempotente WHERE creada_en < now() - interval '24 hours'");
    }
}
