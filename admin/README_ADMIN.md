# Panel Administrativo Web de NEXCALL

El panel administrativo es una aplicación web ligera, sin dependencias de pago ni compilación compleja, desplegable gratis en **GitHub Pages**, **Netlify** o **Vercel**, o usable directamente desde el navegador.

## 1. Requisitos de seguridad
- Nunca se permite el acceso sin autenticación real de Supabase.
- Al iniciar sesión, el panel verifica que tu perfil en `public.user_profiles` tenga `role = 'admin'` o `'moderator'` y `is_suspended = false`.
- Un usuario normal **no puede** auto-asignarse el rol de administrador (bloqueado por políticas RLS en `002_rls_policies.sql`).

## 2. Cómo designar el primer administrador
1. Crea tu cuenta normalmente desde la app o desde **Supabase > Authentication > Users**.
2. Abre el **SQL Editor** de tu proyecto Supabase y ejecuta:
```sql
UPDATE public.user_profiles
SET role = 'admin'
WHERE id = (SELECT id FROM auth.users WHERE email = 'tu-correo@ejemplo.com');
```

## 3. Configuración y despliegue gratuito
1. Copia `admin/config.example.js` como `admin/config.js` e ingresa tu `SUPABASE_URL` y `SUPABASE_ANON_KEY` (o ingrésalas en el formulario de inicio de sesión).
2. Sube la carpeta `admin/` a **GitHub Pages** (Settings > Pages) o arrástrala a **Netlify Drop** para obtener una URL HTTPS gratuita.
