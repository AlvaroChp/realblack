# Correo de RealBlack Tattoo con Render Free

Spring Boot guarda las confirmaciones de cita y los enlaces de recuperación en PostgreSQL. Un proceso en segundo plano los envía por la API HTTPS de Brevo. Si falla el envío, la cola conserva el mensaje y lo reintenta cuando el servicio está activo.

1. Crea una cuenta **Free** en [Brevo](https://www.brevo.com/).
2. En **Settings → Senders, Domains & Dedicated IPs → Senders**, añade un remitente y completa la verificación. Si usas Gmail como remitente, Brevo puede mostrar una dirección `brevosend.com` en el mensaje. Las respuestas se dirigen a la dirección que configuraste.
3. En **Settings → SMTP & API → API Keys**, genera una clave para RealBlack Tattoo. Guarda la clave para pegarla directamente en Render.
4. Al configurar el Blueprint en Render, pon la dirección verificada en `MAIL_FROM`, la clave de API en `BREVO_API_KEY` y tu buzón de recuperación en `PASSWORD_RESET_RECIPIENT`. El Blueprint activa el correo y selecciona el transporte `brevo`. Si quieres que las respuestas vayan a otro buzón, añade `MAIL_REPLY_TO`.
5. Envía una solicitud de cita con un correo que controles y prueba la recuperación del panel. Comprueba los resultados en **Transactional → Logs** de Brevo y en tu bandeja de entrada.

Brevo Free incluye hasta **300 correos al día**. Render Free suspende el servicio tras 15 minutos sin recibir tráfico. Si quedan correos pendientes, el proceso los reintenta al reactivarse. Los enlaces de recuperación caducan a los 30 minutos, así que, si un envío se retrasa, puede ser necesario solicitar otro enlace.

En local, el correo está desactivado por defecto. Puedes probar Brevo configurando `MAIL_ENABLED=true`, `MAIL_TRANSPORT=brevo`, `BREVO_API_KEY` y `MAIL_FROM`. Para seguir usando Gmail SMTP en local, selecciona `MAIL_TRANSPORT=smtp` y define `SMTP_USERNAME` y `SMTP_PASSWORD` con la contraseña de aplicación de Gmail.

[Plan Free de Brevo](https://help.brevo.com/hc/en-us/articles/208580669-FAQs-What-are-the-limits-of-the-Free-plan) · [Remitentes y dominios](https://help.brevo.com/hc/en-us/articles/14925263522578-Comply-with-Gmail-Yahoo-and-Microsoft-s-requirements-for-email-senders) · [Render Free](https://render.com/docs/free)
