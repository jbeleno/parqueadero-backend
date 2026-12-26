package com.usco.parqueaderos_api.common.service;

import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** El HTML de cada correo. */
final class PlantillasCorreo {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");

    private PlantillasCorreo() {}

    static String confirmacion(String nombre, String pin) {
        return correo("Confirma tu cuenta", nombre, "Tu codigo de verificacion",
                "Ingresa este codigo en la app para activar tu cuenta. Expira en <strong>15 minutos</strong>.",
                cajaDelPin(pin), "#2563eb",
                nota("Si no creaste una cuenta en Parqueaderos, puedes ignorar este correo con seguridad."));
    }

    static String recuperacion(String nombre, String pin) {
        return correo("Recupera tu contrasena", nombre, "Codigo de recuperacion",
                "Usa este codigo para restablecer tu contrasena. Expira en <strong>15 minutos</strong>.",
                cajaDelPin(pin), "#7c3aed",
                nota("Si no solicitaste recuperar tu contrasena, ignora este correo. Tu cuenta sigue segura."));
    }

    static String contrasenaCambiada(String nombre, LocalDateTime cuando) {
        String hecho = """
            <div style="background:#ecfdf5;border:1px solid #6ee7b7;border-radius:12px;
                        padding:20px 24px;margin:24px 0;display:flex;align-items:center;gap:12px">
              <div>
                <p style="margin:0;font-weight:600;color:#065f46;font-size:1rem">Contrasena actualizada</p>
                <p style="margin:4px 0 0;color:#047857;font-size:.875rem">
                  Tu contrasena fue cambiada exitosamente el %s.
                </p>
              </div>
            </div>
            """.formatted(cuando.format(FECHA));
        return correo("Contrasena actualizada", nombre, "Tu contrasena fue cambiada",
                "Te informamos que la contrasena de tu cuenta fue modificada correctamente.",
                hecho, "#059669",
                nota("Si NO realizaste este cambio, contacta a soporte inmediatamente."));
    }

    private static String correo(String title, String nombre, String heading,
                              String intro, String contentBlock,
                              String accentColor, String footer) {
        return """
            <!DOCTYPE html>
            <html lang="es">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <title>%s</title>
            </head>
            <body style="margin:0;padding:0;background-color:#f1f5f9;font-family:'Segoe UI',Arial,sans-serif">
              <table width="100%%" cellpadding="0" cellspacing="0" style="background:#f1f5f9;padding:40px 16px">
                <tr>
                  <td align="center">
                    <table width="100%%" cellpadding="0" cellspacing="0"
                           style="max-width:520px;background:#ffffff;border-radius:16px;
                                  box-shadow:0 4px 24px rgba(0,0,0,.08);overflow:hidden">
                      <tr>
                        <td style="background:%s;padding:32px 40px;text-align:center">
                          <p style="margin:0;font-size:1.6rem;font-weight:700;color:#fff;letter-spacing:-.5px">
                            Parqueaderos
                          </p>
                          <p style="margin:6px 0 0;font-size:.875rem;color:rgba(255,255,255,.75);font-weight:400">
                            Sistema de gestion de parqueaderos
                          </p>
                        </td>
                      </tr>
                      <tr>
                        <td style="padding:36px 40px 28px">
                          <p style="margin:0 0 6px;font-size:.875rem;color:#64748b;font-weight:500">Hola,</p>
                          <h1 style="margin:0 0 20px;font-size:1.375rem;font-weight:700;color:#0f172a">%s</h1>
                          <h2 style="margin:0 0 8px;font-size:1.125rem;font-weight:600;color:#1e293b">%s</h2>
                          <p style="margin:0 0 20px;font-size:.9375rem;line-height:1.6;color:#475569">%s</p>
                          %s
                          <hr style="border:none;border-top:1px solid #e2e8f0;margin:28px 0" />
                          %s
                        </td>
                      </tr>
                      <tr>
                        <td style="background:#f8fafc;border-top:1px solid #e2e8f0;padding:20px 40px;text-align:center">
                          <p style="margin:0;font-size:.75rem;color:#94a3b8">
                            2026 Parqueaderos - USCO
                          </p>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """.formatted(title, accentColor, HtmlUtils.htmlEscape(nombre), heading, intro, contentBlock, footer);
    }

    private static String cajaDelPin(String pin) {
        StringBuilder digits = new StringBuilder();
        for (char c : pin.toCharArray()) {
            digits.append("""
                <span style="display:inline-block;width:44px;height:52px;line-height:52px;
                             background:#f8fafc;border:2px solid #e2e8f0;border-radius:10px;
                             font-size:1.5rem;font-weight:700;color:#1e293b;text-align:center;
                             margin:0 4px;box-shadow:0 1px 3px rgba(0,0,0,.06)">%c</span>
                """.formatted(c));
        }
        return """
            <div style="text-align:center;margin:24px 0">
              <p style="margin:0 0 12px;font-size:.75rem;font-weight:600;text-transform:uppercase;
                        letter-spacing:.1em;color:#64748b">Tu codigo de 6 digitos</p>
              <div style="display:inline-block;background:#f1f5f9;border-radius:14px;
                          padding:18px 24px;border:1px solid #e2e8f0">
                %s
              </div>
              <p style="margin:14px 0 0;font-size:.8125rem;color:#94a3b8">
                Expira en 15 minutos - Uso unico
              </p>
            </div>
            """.formatted(digits);
    }

    private static String nota(String note) {
        return """
            <div style="background:#fffbeb;border-left:4px solid #f59e0b;
                        border-radius:0 8px 8px 0;padding:12px 16px">
              <p style="margin:0;font-size:.8125rem;color:#92400e;line-height:1.5">
                <strong>Nota de seguridad:</strong> %s
              </p>
            </div>
            """.formatted(note);
    }
}
