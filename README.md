# RealBlack Tattoo

Web pública del estudio y panel de citas. En producción, un único servicio publica Angular y la API de Spring Boot bajo el mismo dominio. GitHub guarda el código, Render ejecuta la aplicación y Supabase aloja PostgreSQL.

## 1. Subir el código a GitHub

Crea un repositorio vacío en GitHub. Puedes hacerlo privado y autorizar a Render a acceder solo a ese repositorio. Desde la carpeta de RealBlack Tattoo, reemplaza la URL del ejemplo por la del repositorio nuevo:

```sh
git status --short
git add -A
git commit -m "Prepara RealBlack Tattoo para Render y Supabase"
git remote add publicacion https://github.com/TU_USUARIO/TU_REPOSITORIO.git
git push publicacion HEAD:main
```

Esto conserva el remoto original y envía el código y su historial al repositorio nuevo. Las contraseñas se configuran más adelante en Supabase y Render.

## 2. Preparar Supabase

1. En el panel de Supabase, elige **New project** y una región europea cercana a Frankfurt. Guarda la contraseña del proyecto en tu gestor de contraseñas.
2. Abre **SQL Editor → New query**, pega el contenido de [scripts/supabase.sql](scripts/supabase.sql) y pulsa **Run**. Crea las tablas en el esquema privado `realblack`. Mantén ese esquema fuera de los esquemas expuestos por la Data API.
3. En otra consulta, ejecuta [scripts/supabase-role.sql](scripts/supabase-role.sql) **una sola vez**. Guarda el valor `database_password` del resultado en tu gestor de contraseñas. Es la contraseña del usuario limitado `realblack_app` que utilizará la aplicación.
4. Abre **Connect → Session pooler** y copia el nombre del servidor que muestra Supabase. Anota también la referencia del proyecto. El usuario para el pooler será `realblack_app.REFERENCIA_DEL_PROYECTO`.

Los archivos `scripts/schema.sql` y `scripts/data.sql` corresponden a MySQL. Si necesitas conservar un catálogo o citas existentes, exporta la base antigua y verifica la importación en una base de pruebas antes de copiar los datos a producción. Este despliegue crea una base vacía.

[Guía oficial de Supabase para Spring Boot](https://supabase.com/docs/guides/getting-started/quickstarts/spring-boot) · [Conexión al Session pooler](https://supabase.com/docs/guides/database/connecting-to-postgres#shared-pooler-session-mode)

## 3. Publicar en Render

Primero, verifica un remitente y genera una clave de API en [Brevo](EMAIL_SETUP.md). En Render, elige **New → Blueprint**, conecta el nuevo repositorio y acepta la configuración de `render.yaml`. El Blueprint selecciona **Free** en Frankfurt y envía los correos por HTTPS a través de Brevo. Tras 15 minutos sin visitas, Render puede suspender el servicio hasta la siguiente petición.

| Variable en Render | Qué debes introducir |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://HOST_DEL_POOLER:5432/postgres?sslmode=require`, reemplazando el host por el que muestra Supabase. |
| `SPRING_DATASOURCE_USERNAME` | `realblack_app.REFERENCIA_DEL_PROYECTO` |
| `SPRING_DATASOURCE_PASSWORD` | La contraseña generada por el script del usuario limitado. |
| `BOOTSTRAP_ADMIN_PASSWORD` | Una contraseña nueva de al menos 12 caracteres y hasta 72 bytes. Se usa para crear el primer usuario del panel, `admin`. |
| `MAIL_FROM` | La dirección que has verificado como remitente en Brevo. |
| `BREVO_API_KEY` | La clave de API de Brevo. Sigue [la guía de correo](EMAIL_SETUP.md). |
| `PASSWORD_RESET_RECIPIENT` | El buzón del estudio autorizado para recuperar todas las cuentas del panel. |

Render genera `JWT_SECRET`. La aplicación toma la URL pública de Render para los enlaces de recuperación. Si añades un dominio propio, configura `FRONTEND_URL=https://tu-dominio` en el servicio y vuelve a desplegar.

[Guía de Render Blueprints](https://render.com/docs/infrastructure-as-code) · [Límites de Render Free](https://render.com/docs/free)

## 4. Comprobar y abrir al público

1. Abre la URL HTTPS que muestra Render. Comprueba que `/api/health` devuelve `{"status":"ok"}`.
2. Abre directamente `/admin/login` e inicia sesión como `admin`. Después quita `BOOTSTRAP_ADMIN_PASSWORD` de las variables de Render y vuelve a desplegar. La cuenta seguirá guardada.
3. Carga el catálogo e imágenes iniciales desde el panel, envía una solicitud con un correo que controles y verifica que llega la confirmación y aparece una sola cita pendiente. Comprueba también la recuperación de contraseña.
4. Antes de recibir solicitudes reales, configura las copias de seguridad de la base y protege el formulario y el inicio de sesión contra el abuso en el punto de entrada público. Revisa el contenido legal y elimina los datos de prueba desde el panel.

## Desarrollo en Windows y Linux

Con PostgreSQL local o una base de pruebas, aplica `scripts/supabase.sql` desde un cliente SQL. Configura `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` y un `JWT_SECRET` aleatorio de al menos 32 bytes en la terminal del backend. Para el primer arranque puedes usar también `BOOTSTRAP_ADMIN_PASSWORD`. El SMTP local está desactivado por defecto.

- En `backend/`, ejecuta `./mvnw spring-boot:run` en Linux o `.\mvnw.cmd spring-boot:run` en PowerShell. También puedes usar `mvn spring-boot:run` si tienes Maven instalado.
- En `frontend/`, con Node.js 24, ejecuta `npm ci` y luego `npm start`. Abre `http://localhost:4200`. El servidor de desarrollo reenvía `/api` al puerto 3000.
- Para construir la imagen de producción desde la raíz, ejecuta `docker build -t realblack-tattoo .`.
