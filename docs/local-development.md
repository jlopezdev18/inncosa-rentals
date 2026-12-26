# Desarrollo Local

Esta guia explica como levantar los servicios locales que la aplicacion usara durante el desarrollo.

## Servicios

Docker Compose levanta tres contenedores:

- `postgres`: base de datos PostgreSQL local.
- `minio`: almacenamiento compatible con S3 para fotografias.
- `minio-create-bucket`: tarea corta que crea el bucket local si no existe.

PostgreSQL guarda datos relacionales: clientes, maquinas, rentas, pagos y auditoria.

MinIO simula S3 en la maquina local. Esto permite desarrollar subida de fotografias sin crear recursos de AWS.

## Preparacion

Crear el archivo local de variables:

```powershell
copy .env.example .env
```

El archivo `.env` no debe subirse a Git. Ahi pueden cambiarse puertos o credenciales locales.

## Levantar servicios

```powershell
docker compose up -d
```

`up -d` significa:

- `up`: crea o arranca los contenedores definidos en `docker-compose.yml`.
- `-d`: deja los contenedores corriendo en segundo plano.

Ver el estado:

```powershell
docker compose ps
```

## Verificar PostgreSQL

```powershell
docker compose exec postgres pg_isready -U inncosa -d inncosa_rentals
```

Si responde `accepting connections`, PostgreSQL esta listo.

Datos por defecto:

- Host desde la maquina: `localhost`
- Puerto desde la maquina: `5433`
- Puerto dentro de Docker: `5432`
- Base de datos: `inncosa_rentals`
- Usuario: `inncosa`
- Password: `change-me-local-only`
- JDBC URL: `jdbc:postgresql://localhost:5433/inncosa_rentals`

## Verificar MinIO

Probar salud del servicio:

```powershell
Invoke-WebRequest http://localhost:9000/minio/health/live
```

Abrir consola web:

```text
http://localhost:9001
```

Credenciales por defecto:

- Usuario: `change-me-local-only`
- Password: `change-me-local-only`
- Bucket: `inncosa-rentals-local`

## Apagar servicios

Apagar sin borrar datos:

```powershell
docker compose down
```

Apagar y borrar volumenes locales:

```powershell
docker compose down -v
```

Usar `down -v` solo cuando quieras reiniciar la base y los archivos locales desde cero.

## Fotografias locales (MVP-015)

Docker Compose configura el bucket privado y una regla ILM que expira solamente el prefijo
`photo-uploads/` despues de un dia. Los objetos definitivos viven en `photos/`.
La regla cubre incluso una reutilizacion tardia de una URL PUT ya confirmada.

Variables de backend en el perfil local:

| Variable | Valor por defecto | Uso |
| --- | --- | --- |
| `MINIO_ENDPOINT` | `http://localhost:9000` | Endpoint accesible desde Spring |
| `MINIO_PUBLIC_ENDPOINT` | El mismo endpoint | Direccion accesible desde el navegador para URLs firmadas |
| `MINIO_BUCKET` | `inncosa-rentals-local` | Bucket privado |
| `MINIO_ACCESS_KEY` / `MINIO_SECRET_KEY` | Valores locales de `.env.example` | Solo backend/Compose |
| `MINIO_CORS_ORIGINS` | `http://localhost:3000,http://127.0.0.1:3000` | Origenes permitidos por MinIO |

Si cambia el puerto del frontend, incluir su origen exacto en `MINIO_CORS_ORIGINS` y volver
a ejecutar `docker compose up -d`. No reemplazar el host de una URL despues de firmarla:
la firma incluye el host. No colocar credenciales en variables `NEXT_PUBLIC_*`.
Docker Compose lee `.env`; Spring necesita esas mismas variables exportadas al proceso
si se cambian los valores por defecto. En AWS se usa `S3_PHOTOS_BUCKET`, `AWS_REGION` y la
cadena de credenciales del rol; no se configura endpoint ni credenciales estaticas.

La interfaz acepta originales de hasta 10 MiB, reduce sin ampliar a 1600 px y prefiere
WebP, con alternativa JPEG. Busca hasta 500 KiB y rechaza resultados mayores de 2 MiB.
El servidor valida el archivo recibido y no confia solamente en el MIME del navegador.

### Mantenimiento de cargas y reemplazos

La limpieza inmediata ocurre despues de confirmar la transaccion. Si falla, los metadatos
conservan la marca pendiente. Para reintentar eliminaciones y expirar sesiones abandonadas
de mas de 24 horas, desde `backend`:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local" "-Dspring-boot.run.arguments=--spring.main.web-application-type=none --app.photos.cleanup-only=true"
```

El comando termina al completar la tarea y puede repetirse. No elimina archivos definitivos
`READY`, incluidas las evidencias, ni borra metadatos historicos. No es una tarea programada:
debe ejecutarse periodicamente en local; la programacion en AWS queda para despliegue.
Una sesion vence a los 15 minutos, aunque su limpieza fisica puede ser posterior.

Las claves antiguas en `mainPhotoKey` sin registro en `photos` no se convierten automaticamente
en fotografias autorizadas ni se eliminan: deben reemplazarse mediante una carga confirmada.

Pruebas del modulo:

```powershell
cd backend
.\mvnw.cmd "-Ddebug=false" "-Dtest=PhotoImageValidatorTest,PhotosIntegrationTest,PhotosApiSecurityIntegrationTest" test
```

Desde `frontend`: `npm run test:photos`, `npm run test:pwa`, `npm run typecheck`,
`npm run lint` y `npm run build`. Las pruebas de integracion requieren Docker activo.

## Iniciar sesión en local

Al arrancar el backend con la base vacía se crea el primer administrador:

- Celular: `9999-0000`
- Contraseña temporal: `change-me-local-only` (la app pide cambiarla al entrar)

Se pueden cambiar con `BOOTSTRAP_ADMIN_PHONE`, `BOOTSTRAP_ADMIN_EMAIL` y `BOOTSTRAP_ADMIN_PASSWORD`
antes del primer arranque. Después, los demás usuarios se crean desde **Usuarios** en la app.

"Olvidé mi contraseña" no envía correos en local: el enlace aparece en la consola del backend
(`Enlace para restablecer la contraseña de ...`). Para probar el envío real, define las variables
`SPRING_MAIL_*` descritas en `deployment.md`.

La cookie de sesión no lleva `Secure` en local (`AUTH_COOKIE_SECURE=false`) porque se usa HTTP.

## Notificaciones push en local (MVP-019)

Push queda apagado hasta definir las llaves VAPID. Para generarlas, desde `backend`:

```bash
./mvnw -q compile
java -cp target/classes com.inncosa.rentals.notifications.push.Vapid
```

En Windows PowerShell (5.1 no admite `&&`, así que van en dos líneas):

```powershell
.\mvnw.cmd -q compile
java -cp target/classes com.inncosa.rentals.notifications.push.Vapid
```

Copia las dos líneas que imprime (`PUSH_VAPID_PUBLIC_KEY=...` y `PUSH_VAPID_PRIVATE_KEY=...`) al entorno del
backend y reinícialo. Usa siempre las mismas: si cambian, hay que volver a activar las notificaciones en cada
navegador.

Para probar:

1. Abre la app en `http://localhost:3000` (localhost cuenta como conexión segura) con Chrome, Edge o Firefox.
2. Menú de la cuenta → **Notificaciones** → **Activar en este dispositivo** y acepta el permiso.
3. **Enviar notificación de prueba**. Debe aparecer aunque la pestaña esté en segundo plano.
4. Los recordatorios de devolución salen cada hora de 7:00 a 20:00. Para probarlos sin esperar, crea una renta
   confirmada que vuelva hoy y usa `PUSH_REMINDERS_CRON="0 * * * * *"` (cada minuto) mientras pruebas.
5. Revocar: bloquea el permiso desde el candado de la barra de direcciones. Al volver a la app se desactivan
   en ese navegador, y la pantalla **Notificaciones** explica cómo volver a permitirlas.

En `npm run dev` el service worker no se registra al cargar; se registra la primera vez que activas las
notificaciones.
