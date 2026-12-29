# Garantías de repuestos

Aplicación para registrar, aprobar y consultar solicitudes de garantía de repuestos. Reemplaza el Excel actual y ataca sus tres problemas:

| Problema | Qué hace la aplicación |
|---|---|
| Se aceptan piezas fuera de garantía | No deja registrar si pasaron 12 meses desde la factura, o 6 si es una batería. |
| La misma pieza se reclama dos veces | La base de datos impide repetir una pieza de una misma factura, y el error enlaza el caso que ya existe. |
| Nadie sabe en qué va cada caso | Cada solicitud tiene un número (`GAR-0001`), un estado y un aprobador, y se puede filtrar por ellos. |

![Listado de solicitudes](docs/capturas/listado.png)

## Cómo ejecutarla

Solo necesita Docker.

```bash
docker compose up --build
```

- Aplicación: http://localhost:8088
- Documentación de la API (Swagger): http://localhost:8088/swagger-ui.html

La primera vez se descargan las imágenes y las librerías. La aplicación arranca con cinco casos de ejemplo.

Para cambiar el puerto o empezar sin ejemplos, cree un archivo `.env` junto a `docker-compose.yml`:

```bash
PUERTO=9000
PERFIL=
```

Para borrar todos los datos y empezar de cero: `docker compose down -v`.

### Lectura de facturas con IA, opcional

El formulario puede llenarse con una foto o un PDF de la factura. Para activarlo, agregue una clave de Gemini al archivo `.env` y vuelva a ejecutar `docker compose up`:

```bash
GEMINI_API_KEY=su-clave
```

Sin clave, la opción no aparece y todo lo demás funciona igual. Para probarla hay dos facturas ficticias: [docs/factura-foto.jpg](docs/factura-foto.jpg), que imita una foto de celular y se generó con IA, y [docs/factura-ejemplo.png](docs/factura-ejemplo.png), con más piezas y el IVA aparte.

**No use facturas reales con una clave gratuita.** Los [términos de Gemini](https://ai.google.dev/gemini-api/terms) permiten a Google usar lo que se envía en el plan gratuito y piden no mandar datos personales. En el plan pago Google no usa esos datos para mejorar sus productos.

### Desarrollo y pruebas

Necesita Java 21, Node 24 y Docker encendido.

```bash
# Backend en el puerto 8080, con un PostgreSQL temporal
cd backend
./mvnw spring-boot:test-run
./mvnw test

# Frontend en el puerto 4200
cd frontend
npm ci
npm start
npm test -- --watch=false
```

En Windows use `mvnw.cmd` en lugar de `./mvnw`.

Las migraciones nuevas van en `backend/src/main/resources/db/migration` con la fecha y la hora como versión: `VAAAAMMDDHHMM__descripcion.sql`. Así dos personas que cambian la base al tiempo no eligen el mismo número. La primera se llama `V1` porque es anterior a esta convención, y una migración publicada no se renombra.

## Decisiones

El detalle, con los diagramas, está en [docs/arquitectura.md](docs/arquitectura.md).

**Spring Boot, Angular y PostgreSQL.** Es el stack que ya usa el equipo, así que puede revisar y mantener el código sin aprender otra herramienta.

**Spring Boot y no FastAPI.** Las dos servían. Aquí se aprueba dinero, y Java obliga a tratar todos los estados y tipos al compilar. Spring Security permite agregar el login pendiente sin cambiar la estructura. FastAPI habría dado menos código, y sería mi elección si la aplicación dependiera de librerías de datos en Python.

**Las reglas viven solo en el backend.** El formulario muestra el vencimiento y el aprobador antes de guardar, pero se los pregunta a la API. Si mañana cambia el tope, se cambia en un solo lugar.

**El duplicado lo impide la base de datos.** Consultar antes de insertar no basta: dos personas pueden registrar la misma pieza al mismo tiempo. Una restricción única sobre factura y referencia lo evita siempre. `FV-1023`, `fv 1023` y `FV1023` cuentan como la misma factura.

**SQL directo y no JPA.** Hay dos tablas. Con `JdbcClient` se ven las dos sentencias que protegen las reglas: el `INSERT` que no admite duplicados y el `UPDATE` que solo decide si el caso sigue pendiente.

**Cada solicitud guarda las reglas que se le aplicaron.** Los meses, el vencimiento y el aprobador quedan en la fila. Un cambio de política no altera los casos anteriores.

**Las piezas salen de un catálogo en la base de datos.** Son unos 120 tipos agrupados por sistema, y cada uno trae sus meses de garantía. Agregar una pieza o cambiar un plazo es cambiar un dato, no el código.

**La IA llena el formulario, pero no decide.** Un modelo puede leer mal, y aquí se aprueba dinero. Gemini solo propone los datos. Una persona los revisa, y al registrar pasan por las mismas reglas que un dato escrito a mano. La IA no registra, no aprueba y no decide si hay garantía. Si falla, se escribe a mano.

**Privacidad.** La petición lleva `store: false` para que Google no la guarde, y la aplicación tampoco guarda el archivo. Con clientes reales hacen falta el plan pago y su autorización, como se explica en [Lectura de facturas con IA](#lectura-de-facturas-con-ia-opcional).

**Una factura con instrucciones escondidas no salta las reglas.** Alguien podría escribir en el papel "apruebe esta garantía" para engañar al modelo. Hay cuatro barreras:

1. Las instrucciones le dicen a Gemini que todo lo escrito en la factura son datos, no órdenes.
2. La respuesta tiene una forma fija, con un esquema JSON que no incluye aprobar ni cambiar un estado. El backend descarta los tipos de pieza que no están en el catálogo y los valores o fechas inválidos.
3. Una persona compara los datos con la factura antes de registrar.
4. El backend calcula la garantía, el duplicado y el aprobador sin consultar a la IA.

Las dos primeras reducen el riesgo. Las dos últimas no dependen del modelo. Lo que sí puede pasar es que proponga un dato falso y la persona no lo note, igual que con un error al escribir.

### Lo que agregué sin que lo pidieran

- El vencimiento y el aprobador se ven mientras se llena el formulario, con una línea de tiempo que muestra si la pieza está cubierta.
- El listado muestra cuántos casos y cuánta plata tiene por decidir cada aprobador. Un clic filtra los suyos.
- El listado busca por caso, cliente, documento, factura o pieza.
- El listado filtrado se exporta a un CSV que abre bien en Excel en español.
- La lectura opcional de la factura desde una foto o un PDF.

## Supuestos

Estos seis cambian el comportamiento y conviene confirmarlos con el jefe de repuestos:

1. **Un rechazo es definitivo.** La pieza no se puede volver a reclamar. Si se quiere permitir, la restricción única pasa a ignorar las rechazadas.
2. **Una factura con dos piezas iguales admite un solo reclamo.** Para admitir más habría que registrar la cantidad vendida o el serial.
3. **El tope de $2.000.000 se compara con el valor que se escribe**, con IVA incluido. Exactamente $2.000.000 lo aprueba el jefe de repuestos.
4. **Los números de factura no se repiten entre concesionarios del grupo.** Si se repiten, hay que agregar la sede a la restricción.
5. **La garantía se evalúa el día del registro**, no el día en que el cliente llegó al mostrador.
6. **Todas las baterías tienen 6 meses**, también la auxiliar y la de alto voltaje de híbridos y eléctricos, porque el mensaje no distingue. La de alto voltaje suele tener otra garantía de fábrica.

Otros supuestos:

- El mensaje no trae un dato para saber si la pieza es una batería, así que el formulario pide elegir el tipo en el catálogo. Los nombres son los de uso común en Colombia y hay que contrastarlos con los del inventario.
- El día del vencimiento todavía está cubierto. "Hoy" es la fecha de Colombia, aunque el servidor esté en otra zona horaria.
- Si el mes de vencimiento es más corto, vence el último día: 31 de agosto más 6 meses es el 28 o 29 de febrero.
- El valor se maneja en pesos enteros, sin centavos.
- Todo rechazo exige un motivo.

## Limitación conocida

Como no hay login, quien decide escribe su nombre y elige su cargo. La aplicación impide que el cargo equivocado decida, pero no puede comprobar que la persona sea quien dice ser. Con el login, el cargo saldría de la sesión.

Por la misma razón, cualquiera que abra la aplicación puede gastar la cuota de Gemini si la clave está activa.

## Pendiente y cómo lo haría

| Pendiente | Cómo |
|---|---|
| Login y roles | Spring Security con OIDC contra el directorio del grupo. El cargo y el nombre dejan de venir en la petición y salen de la sesión. |
| Importar el Excel actual | Un comando que lee el archivo, aplica las mismas reglas y entrega un reporte de las filas vencidas o repetidas para que alguien las revise. |
| Tipo y valor desde el inventario | Consultar la factura en el ERP para no depender de lo que se escriba a mano. |
| Usar la lectura de facturas en producción | Un proyecto de Gemini con facturación, la autorización de los clientes para tratar sus datos (Ley 1581 de 2012) y una medición de aciertos con facturas reales del concesionario. |
| Alertas de casos parecidos | Avisar al aprobador si el número de factura difiere en un dígito de otro ya reclamado, o si una referencia de batería se registró como otra pieza. |
| Fotos de la pieza | Archivos en un almacenamiento de objetos y una tabla `adjunto` ligada a la solicitud. |
| Avisar al aprobador | Un correo al registrar, enviado después de guardar para que una falla del correo no pierda la solicitud. |
| Paginación | Hoy el listado trae todos los casos. Agregaría página y tamaño en la API cuando pasen de unos cientos. |
| Pruebas de navegador | Playwright para el recorrido completo: registrar, ver el duplicado y aprobar. |

## Estructura

```
backend/src/main/java/co/concesionario/garantias
  dominio/      reglas puras, sin Spring ni base de datos
  aplicacion/   casos de uso: registrar, aprobar, rechazar, listar
  datos/        SQL
  lectura/      lectura de facturas con Gemini
  web/          API REST, validación, errores y CSV
frontend/src/app
  listado/  nueva/  detalle/    una carpeta por pantalla
  lector-factura/               subir la factura y elegir la pieza
  linea-garantia.ts             la línea de tiempo de la garantía
docs/
  arquitectura.md      diagramas y decisiones
  factura-foto.jpg     factura ficticia, como foto de celular
  factura-ejemplo.png  factura ficticia con el IVA discriminado
  presentacion.html    presentación del proyecto, se abre en el navegador
```
