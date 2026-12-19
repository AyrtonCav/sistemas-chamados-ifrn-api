#!/bin/sh
set -eu
umask 077

ler_ou_gerar() {
    arquivo="/run/chamados/$1"
    if [ ! -s "$arquivo" ]; then
        temporario=$(mktemp /run/chamados/.credencial.XXXXXX)
        head -c "$2" /dev/urandom | base64 > "$temporario"
        if [ ! -s "$temporario" ]; then
            rm -f "$temporario"
            return 1
        fi
        ln "$temporario" "$arquivo" 2>/dev/null || test -s "$arquivo"
        rm -f "$temporario"
    fi
    cat "$arquivo"
}

if [ -z "${APP_JWT_SECRET:-}" ]; then
    APP_JWT_SECRET=$(ler_ou_gerar jwt-secret 32)
fi
if [ -z "${APP_ADMIN_PASSWORD:-}" ]; then
    APP_ADMIN_PASSWORD=$(ler_ou_gerar admin-password 24)
fi
export APP_JWT_SECRET APP_ADMIN_PASSWORD

exec java -jar /app/app.jar "$@"
