# Decisión 0002 - Código automático de máquinas

## Estado

Aprobada.

## Contexto

Cada máquina tendrá un campo `code` para identificación operativa.

## Decisión

El código será generado automáticamente por el sistema.

Ejemplo esperado:

```text
EQ-0001
EQ-0002
EQ-0003
```

## Consecuencias

- Se reduce el error humano al crear máquinas.
- Habrá que definir una estrategia segura de generación para evitar duplicados.
- La implementación final debe considerar concurrencia.

