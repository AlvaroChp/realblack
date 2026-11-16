# Contraseñas y correos de solicitudes

El login `/admin/login` incluye «¿Has olvidado tu contraseña?». Introduce el nombre de usuario existente. Para las cuentas con rol admin o manager, el enlace y el aviso de contraseña cambiada se dirigen exclusivamente a **alvarochp@gmail.com**. No se envían contraseñas por correo. El enlace dura 30 minutos, funciona una sola vez y cada cuenta admite una solicitud cada cinco minutos. Las respuestas no revelan si existe el usuario. La contraseña nueva requiere entre 12 y 72 caracteres, con un máximo de 72 bytes por BCrypt.

Cada solicitud válida de cita guarda la solicitud, la cita pendiente y el correo al cliente en una misma transacción. El mensaje explica que el estudio contactará en el email del formulario y que fecha y hora están pendientes. SMTP se procesa en segundo plano cada 5 segundos; un fallo no pierde la solicitud ni provoca que el cliente tenga que repetirla.

## Activar el envío

El envío está activado por defecto; configura SMTP_PASSWORD antes de arrancar para que Gmail acepte los mensajes. Puedes desactivarlo con MAIL_ENABLED=false. No se ha creado ninguna cuenta externa, buzón ni dominio, y no se han enviado mensajes reales.

Se utiliza **alvarochp@gmail.com** como remitente y dirección de respuesta, mediante Gmail SMTP con STARTTLS (puerto 587). No hace falta crear un buzón corporativo ni una cuenta en Brevo.

1. En la cuenta Google de `alvarochp@gmail.com`, activar la verificación en dos pasos si no lo está.
2. Crear una contraseña de aplicación para «RealBlack Tattoo» en https://myaccount.google.com/apppasswords . La opción puede no estar disponible según la política de la cuenta. No usar la contraseña habitual de Google ni compartir la clave en el chat.
3. Configurar estas variables en el proceso del backend o en los secretos del alojamiento:

```dotenv
MAIL_ENABLED=true
SMTP_PASSWORD=contraseña_de_aplicacion_de_google
FRONTEND_URL=https://url-publica-de-la-web
```

El backend ya tiene estos valores por defecto (pueden sobrescribirse mediante variables de entorno):

```dotenv
MAIL_FROM=alvarochp@gmail.com
MAIL_REPLY_TO=alvarochp@gmail.com
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=alvarochp@gmail.com
```

Spring Boot no carga archivos `.env` automáticamente: configura las variables en el alojamiento o expórtalas en el proceso que inicia Java. Usa `MAIL_ENABLED=false` si necesitas arrancar sin intentar envíos mientras configuras la clave.

Documentación oficial:
- Contraseñas de aplicación y verificación en dos pasos: https://support.google.com/accounts/answer/185833?hl=es
- SMTP y STARTTLS: https://developers.google.com/workspace/gmail/imap/imap-smtp

4. Reiniciar el backend. Spring crea las tablas nuevas de forma idempotente con `schema.sql`. El esquema de `scripts/` también está actualizado.
5. Solicitar una recuperación por cada usuario desde el login y comprobar que ambos llegan a alvarochp@gmail.com. Abrir el enlace, cambiar la contraseña y comprobar que el enlace no funciona otra vez. Enviar una solicitud con un correo del que seas titular y comprobar recepción y contenido.

En producción, el frontend debe apuntar a la API publicada: actualmente `API_URL` en `frontend/src/app/core/auth.service.ts` sigue apuntando a localhost. Ajusta también CORS en `SecurityConfig` al origen publicado. `FRONTEND_URL` debe ser un origen fijo de confianza con HTTPS; no procede de la petición del visitante.

## Arranque local con Gmail

Detén primero el backend anterior para liberar el puerto 3000. Desde la raíz del repositorio:

```sh
bash scripts/start-backend-mail.sh
```

El script pide la contraseña de aplicación la primera vez, sin mostrarla, y la guarda en `.local/gmail-app-password` (archivo 600, directorio 700, excluido de Git). En los siguientes arranques la carga automáticamente, configura Gmail y activa el envío. La clave se guarda en texto plano: está protegida por permisos del sistema, no cifrada. Para cambiarla, elimina ese archivo y vuelve a ejecutar el script. Una variable SMTP_PASSWORD ya definida tiene prioridad sobre el archivo local. No introduzcas la contraseña habitual de Google. Conserva las variables de conexión a MySQL que hayas configurado en esa terminal. Si Gmail acepta el mensaje, el registro de `email_outbox` tendrá `sent_at` informado; esto acredita la entrega al servidor SMTP, no la llegada a la bandeja de entrada.

Las solicitudes se consultan en `/admin/solicitudes` desde una sesión admin o manager. El resumen y la lista se actualizan cada 30 segundos y tienen botón Actualizar. Un fallo de autenticación o de conexión se muestra como error de carga.

## Cola y límites

`email_outbox` conserva los mensajes pendientes en MySQL. Durante los primeros diez intentos fallidos, reintenta tras cinco segundos en el siguiente ciclo de la cola. Al producirse el décimo fallo, pasa a reintentar cada cinco minutos hasta enviar el mensaje. No se detiene al llegar a diez intentos. Los cuerpos enviados se vacían, para no conservar enlaces de recuperación. Un fallo entre la entrega SMTP y el commit podría causar un correo duplicado (entrega al menos una vez).

Para revisar mensajes que ya reintentan cada cinco minutos sin exponer su contenido:

```sql
SELECT id, attempts, next_attempt FROM email_outbox WHERE sent_at IS NULL AND attempts >= 10;
```

No actives la cola con mensajes de prueba antiguos: los enlaces caducan a los 30 minutos. Solicita enlaces nuevos después de configurar SMTP. El cambio de contraseña no revoca los JWT que ya estuvieran emitidos; conservan la política de caducidad existente. La limitación de recuperación es por cuenta; antes de exposición pública conviene limitar peticiones en el proxy para evitar abuso de los formularios públicos.

## Comprobaciones locales

```sh
cd backend
bash mvnw test
cd ../frontend
npm ci
npm run build
```
