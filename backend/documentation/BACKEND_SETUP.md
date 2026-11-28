# Configuración del Backend Supabase para NEXCALL

NEXCALL utiliza **Supabase** (nivel gratuito: PostgreSQL, Auth, Row Level Security y Edge Functions). Si aún no configuras Supabase, la aplicación Android compila y opera en **modo local** sin errores.

## 1. Crear proyecto gratuito en Supabase
1. Ingresa a [supabase.com](https://supabase.com) y crea una cuenta gratuita.
2. Crea un nuevo proyecto (por ejemplo, `nexcall-co`) y elige la región más cercana (ej. `us-east-1` o `sa-east-1`).
3. Guarda tu contraseña de base de datos en un lugar seguro.

## 2. Ejecutar las migraciones SQL en orden
Abre **SQL Editor** en Supabase y ejecuta estos tres archivos en orden exacto:
1. `backend/migrations/001_initial_schema.sql` — Crea las 12 tablas, índices y el trigger de perfiles.
2. `backend/migrations/002_rls_policies.sql` — Activa Row Level Security y bloquea escalación de privilegios.
3. `backend/migrations/003_functions_and_reputation.sql` — Crea las funciones RPC (`submit_report_safe`, `recalculate_phone_reputation`, `moderate_report`, `request_account_deletion`).

## 3. Obtener credenciales públicas (nunca usar service_role en el cliente)
En **Project Settings > API**, copia:
- **Project URL** (`https://xxxx.supabase.co`)
- **anon public key**

## 4. Conectar con GitHub Actions (sin guardar secretos en el código)
En tu repositorio de GitHub ve a **Settings (Configuración) > Secrets and variables > Actions** y agrega dos secretos:
- `NEXCALL_SUPABASE_URL`
- `NEXCALL_SUPABASE_ANON_KEY`

Al ejecutar el workflow de GitHub Actions, la APK quedará conectada a tu backend automáticamente.

## 5. Límites del nivel gratuito de Supabase (referencia)
- Base de datos PostgreSQL de 500 MB.
- Hasta 50.000 usuarios activos mensuales en Auth.
- Los proyectos gratuitos inactivos por más de 7 días pueden pausarse automáticamente y reactivarse desde el panel de Supabase.
