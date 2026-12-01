# Correo de RealBlack Tattoo

Cuando llega una solicitud, la API guarda la solicitud, la cita pendiente y el correo de confirmación en una sola transacción. Después, el proceso de correo envía el mensaje desde la cola y reintenta los fallos. Puede comprobarse el resultado en los logs de Render y en la tabla privada `realblack.email_outbox`.

## Configurar Gmail

1. Activa la verificación en dos pasos en la cuenta de Google del estudio.
2. Crea una **contraseña de aplicación** para RealBlack Tattoo en tu cuenta de Google. Guarda esa contraseña en Render como `SMTP_PASSWORD`. Google puede desactivar esta opción según la configuración de la cuenta.
3. Configura `SMTP_USERNAME` con el correo de Gmail. Por defecto, también será el remitente y la dirección de respuesta. Puedes configurar `MAIL_FROM` y `MAIL_REPLY_TO` si tu cuenta admite esas direcciones.
4. Configura `PASSWORD_RESET_RECIPIENT` con el buzón controlado por la persona responsable de todas las cuentas del panel. Los enlaces duran 30 minutos, son de un solo uso y solo se vuelven a emitir pasados cinco minutos.
5. Publica el cambio y prueba ambos correos desde el sitio de producción con direcciones que controles. Gmail utiliza `smtp.gmail.com:587` con STARTTLS. El plan Starter de Render permite usar ese puerto.

El envío está activado en el Blueprint de Render. En local puedes dejar `MAIL_ENABLED=false` para guardar los mensajes en la cola sin enviarlos. Si configuras `FRONTEND_URL`, usa la URL base de la web. Sin esa variable, la producción usa la URL de Render y el entorno de desarrollo usa `http://localhost:4200`.

La columna `sent_at` indica que el servidor SMTP aceptó el mensaje. Comprueba también que el mensaje aparece en la bandeja del destinatario.

[Contraseñas de aplicación de Google](https://support.google.com/accounts/answer/185833?hl=es) · [SMTP en Render](https://render.com/articles/can-i-send-email-over-smtp-from-render)
