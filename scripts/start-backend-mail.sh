#!/usr/bin/env bash
set -euo pipefail
backend_port=${PORT:-3000}
if ( : > /dev/tcp/127.0.0.1/"$backend_port" ) 2>/dev/null; then
  echo "El puerto $backend_port ya está ocupado. Detén el backend anterior con Ctrl+C antes de arrancar otro." >&2
  exit 1
fi
script_dir=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
secret_dir="$script_dir/../.local"
secret_file="$secret_dir/gmail-app-password"
save_password=false
# La variable de entorno tiene prioridad sobre la clave local.
if [[ -z "${SMTP_PASSWORD:-}" && -f "$secret_file" ]]; then
  chmod 700 "$secret_dir"
  chmod 600 "$secret_file"
  SMTP_PASSWORD=$(< "$secret_file")
fi
if [[ -z "${SMTP_PASSWORD:-}" ]]; then
  if [[ ! -t 0 ]]; then
    echo "Ejecuta este script en una terminal o configura SMTP_PASSWORD en el entorno." >&2
    exit 1
  fi
  read -r -s -p "Contraseña de aplicación de Gmail para alvarochp@gmail.com: " SMTP_PASSWORD
  printf '\n'
  save_password=true
fi
# Google muestra la clave en grupos separados por espacios.
SMTP_PASSWORD=${SMTP_PASSWORD//[[:space:]]/}
if [[ -z "$SMTP_PASSWORD" ]]; then
  echo "La contraseña de aplicación es obligatoria." >&2
  exit 1
fi
if [[ "$save_password" == true ]]; then
  (umask 077; mkdir -p -- "$secret_dir"; chmod 700 "$secret_dir";
    printf '%s' "$SMTP_PASSWORD" > "$secret_file"; chmod 600 "$secret_file")
  echo "Clave guardada localmente para los próximos arranques (excluida de Git)."
fi
export SMTP_PASSWORD
export MAIL_ENABLED=true
export SMTP_HOST=smtp.gmail.com
export SMTP_PORT=587
export SMTP_USERNAME=alvarochp@gmail.com
export MAIL_FROM=alvarochp@gmail.com
export MAIL_REPLY_TO=alvarochp@gmail.com
cd -- "$script_dir/../backend"
exec bash mvnw spring-boot:run
