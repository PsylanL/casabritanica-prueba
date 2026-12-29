# Arquitectura

## Vista general

```mermaid
flowchart LR
    U[Navegador] -->|puerto 8088| N[nginx<br/>archivos de Angular]
    N -->|/api| A[Spring Boot<br/>API REST y reglas]
    A -->|JDBC| P[(PostgreSQL)]
```

nginx entrega Angular y reenvía `/api` al backend. El navegador ve un solo origen, por eso no hace falta configurar CORS. Solo se publica un puerto.

Dentro del backend, cada paquete depende solo de los que están a su derecha:

```mermaid
flowchart LR
    web --> aplicacion --> datos --> dominio
```

`dominio` no conoce Spring ni SQL, así que sus pruebas corren sin base de datos.

## Registrar una solicitud

```mermaid
flowchart TD
    I[Llega la solicitud] --> V{¿Datos completos<br/>y válidos?}
    V -- No --> E1[400: error por campo]
    V -- Sí --> F{¿Fecha de factura<br/>futura?}
    F -- Sí --> E2[422: fecha futura]
    F -- No --> G{¿Hoy es posterior<br/>al vencimiento?}
    G -- Sí --> E3[422: garantía vencida]
    G -- No --> D{¿Ya existe esa pieza<br/>en esa factura?}
    D -- Sí --> E4[409: enlaza el caso existente]
    D -- No --> T{¿Valor hasta<br/>2.000.000?}
    T -- Sí --> J[Pendiente<br/>Aprueba: jefe de repuestos]
    T -- No --> K[Pendiente<br/>Aprueba: gerencia]
```

### Dos personas registran la misma pieza a la vez

```mermaid
sequenceDiagram
    participant A as Persona A
    participant B as Persona B
    participant S as Backend
    participant P as PostgreSQL
    A->>S: registrar FV-1023, AMO-4410
    B->>S: registrar fv 1023, amo4410
    S->>P: INSERT ... ON CONFLICT DO NOTHING (A)
    S->>P: INSERT ... ON CONFLICT DO NOTHING (B)
    P-->>S: fila creada (A)
    P-->>S: ninguna fila (B)
    S-->>A: 201, GAR-0001
    S-->>B: 409, ya se reclamó en GAR-0001
```

El servicio también consulta antes de insertar. Esa consulta solo evita gastar un número de caso en cada duplicado. Si dos inserciones llegan juntas, decide la restricción única.

## Estados

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: registrar
    PENDIENTE --> APROBADA: aprobar
    PENDIENTE --> RECHAZADA: rechazar, con motivo
    APROBADA --> [*]
    RECHAZADA --> [*]
```

La decisión es una sola sentencia: `UPDATE ... WHERE id = ? AND estado = 'PENDIENTE'`. Si dos personas deciden a la vez, la segunda no encuentra una fila pendiente y recibe un 409.

## Datos

```mermaid
erDiagram
    SOLICITUD {
        bigint id PK "se muestra como GAR-0001"
        text cliente_documento
        text cliente_nombre
        text factura_numero "como se escribió"
        text factura_clave UK "sin espacios ni guiones, en mayúsculas"
        date factura_fecha
        text pieza_referencia "como se escribió"
        text pieza_clave UK "sin espacios ni guiones, en mayúsculas"
        text pieza_tipo "BATERIA u OTRA"
        bigint valor "pesos enteros"
        text descripcion_falla
        int meses_garantia "regla aplicada"
        date garantia_vence "regla aplicada"
        text aprobador "regla aplicada"
        text estado
        text decidido_por
        timestamptz decidido_en
        text motivo_rechazo
        timestamptz creado_en
    }
```

La restricción única es sobre el par `(factura_clave, pieza_clave)`. Otra restricción impide estados incoherentes, por ejemplo una solicitud rechazada sin motivo.

Una sola tabla alcanza. Clientes, facturas y piezas ya existen en otros sistemas del concesionario, y copiarlos aquí crearía una segunda versión de esos datos.

## API

| Método y ruta | Uso |
|---|---|
| `GET /api/cobertura` | Vencimiento y aprobador, sin registrar nada |
| `POST /api/solicitudes` | Registrar |
| `GET /api/solicitudes?estado=&aprobador=&texto=` | Listar y filtrar |
| `GET /api/solicitudes/exportar` | El mismo listado en CSV |
| `GET /api/solicitudes/{id}` | Consultar un caso |
| `POST /api/solicitudes/{id}/decision` | Aprobar o rechazar |

Los errores usan el formato estándar `ProblemDetail` (RFC 9457), con un campo `codigo` estable:

| Estado HTTP | `codigo` |
|---|---|
| 400 | `DATOS_INVALIDOS`, `MOTIVO_REQUERIDO` |
| 403 | `APROBADOR_INCORRECTO` |
| 404 | `SOLICITUD_NO_EXISTE`, `RUTA_NO_EXISTE` |
| 405 | `METODO_NO_PERMITIDO` |
| 406 y 415 | `FORMATO_NO_ADMITIDO` |
| 409 | `PIEZA_YA_RECLAMADA`, `SOLICITUD_YA_DECIDIDA` |
| 422 | `GARANTIA_VENCIDA`, `FECHA_FACTURA_FUTURA` |

## Alternativas descartadas

| Alternativa | Por qué no |
|---|---|
| FastAPI | Servía y habría dado menos código. Pesaron más los tipos en compilación y tener listo el camino para el login. |
| SQLite | Bastaba para un concesionario. PostgreSQL admite varias sedes escribiendo a la vez y es la base que el equipo ya opera. |
| Páginas renderizadas en el servidor | Menos código que Angular, pero el equipo mantiene Angular. |
| JPA e Hibernate | Con una tabla, agrega configuración y esconde las dos sentencias que protegen las reglas. |
| NgRx u otra librería de estado | Son tres pantallas que leen del servidor. Los filtros viven en la dirección de la página. |

## Pruebas

- **Reglas:** el día exacto del vencimiento, el fin de mes, el tope de $2.000.000 y la comparación de facturas.
- **API:** corren contra un PostgreSQL real que Testcontainers crea y borra. Incluyen ocho registros y ocho decisiones simultáneas, y un duplicado que va directo a la base sin la consulta previa.
- **Zona horaria:** el reloj de las pruebas está fijo a las 10:30 p. m. en Bogotá, cuando en UTC ya es el día siguiente.
- **Frontend:** la lectura de valores en pesos, las fechas en Colombia y el formulario de registro.
