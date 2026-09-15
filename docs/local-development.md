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
