# Infrastructure

Infraestructura como código para Inncosa Rentas.

## Desarrollo local

La infraestructura local vive en `docker-compose.yml` en la raiz del repositorio.

Servicios locales:

- PostgreSQL para base de datos de desarrollo.
- MinIO como almacenamiento compatible con S3.

Ver instrucciones completas en `docs/local-development.md`.

## AWS

Tecnología prevista:

- AWS SAM.

Servicios objetivo:

- Amazon Cognito.
- API Gateway HTTP API.
- AWS Lambda.
- Aurora DSQL.
- Amazon S3.
- CloudFront.
- CloudWatch.
- IAM.
- AWS Budgets.

No se crearán recursos de AWS sin autorización explícita.
