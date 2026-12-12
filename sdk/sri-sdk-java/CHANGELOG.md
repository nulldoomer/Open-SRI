# CHANGELOG

---
Todos los cambios notables en la librería específica de JAVA serán documentados
en este archivo.

---
## [1.0.0] - 2026-05-20

### Añadido

- MVP del SDK del SRI para la emisión y autorización de facturas.
- Documentación JavaDoc en español en las capas específicas referenciadas a las tablas o documentación del SRI.
- MVP actual mantiene soporte para la emisión de facturas (v1.0.0).
- Firma electrónica XAdES-BES.
- Clientes SOAP para servicios del SRI (Recepción y Autorización).

## [1.0.1] - 2026-05-20

### Arreglado

- Fix del JavaDoc para un clean build de java usando gradlew.

## [1.0.2] - 2026-05-20

### Arreglado

- Orden de creación de los recursos para los test solucionado.


## [1.1.0] - 2026-06-09

### Añadido

- Implementación de todas las versiones de facturas para la creación y serialización 1.0.0, 1.1.0, 2.0.0 y 2.1.0.
- Actualización de fluent builder de Invoice para los nuevos campos de las versiones variantes.
- Actualización del dominio de Invoice.
- Actualización de los tests unitarios, de integración y test E2E.


## [1.2.0] - 2026-06-21

### Añadido

- Implementación de todos los documentos electrónicos para la creación y serialización de todas sus versiones.
- Creación de fluent builder para cada tipo de documento.
- Creación del dominio de cada documento.
- Implementación de modelos para la serialización XML de cada documento.
- Desacoplamiento del `SendoDocumentUseCase` a una abstracción genérica para cualquier tipo de documento electrónico.
- Implementación de `ElectronicDocument`, abstracción genérica de atributos generales en todos los documentos 
  electrónicos en la capa de dominio.
- Creación de Test Unitarios de validación con los documentos XSD de cada tipo de comprobante.

## [1.2.1] - 2026-06-21

### Arreglado

- Actualizada la version del build en gradle.

## [1.2.2] - 2026-06-22

### Arreglado

- Cambio del nombre del package para consistencia con el namespace de maven central.
- Configuración del `build.gradle.kts` para la publicación de la librería en maven central.


## [1.2.3] - 2026-06-22

### Arreglado

- Eliminar `publishingTimeout` por que crea error en el build de github actions.


## [1.2.4] - 2026-06-22

### Arreglado

- Corrección del versionado de maven central y los tags de github.

## [2.0.0] - 2026-12-12

### Arreglado

- `Ruc`: los RUC de entidades públicas (tercer dígito 6) eran rechazados porque el dígito verificador
  se leía en la posición 10 en vez de la 9 (ej. `1760001550001`, el RUC del propio SRI). El código de
  establecimiento de una entidad pública ahora se valida con sus 4 dígitos.
- `Totals.from`: el descuento se restaba dos veces del `importeTotal`. `precioTotalSinImpuesto` ya
  viene neto de descuento, así que `importeTotal = totalSinImpuestos + impuestos + propina`. Afecta a
  facturas, notas de crédito (`valorModificacion`) y liquidaciones de compra con descuento.
- `IssueDate`: la fecha de hoy se calcula en hora de Ecuador (`America/Guayaquil`) y no en la zona
  del servidor.
- `IssueDate.from()` fallaba con cualquier fecha (patrón `yyyy` con `ResolverStyle.STRICT`); ahora usa
  `uuuu-MM-dd`.
- `XAdEsSigner`: distingue un XML nulo o vacío de un error real de firma en el mensaje de la excepción.
- Los serializadores reutilizan un `JAXBContext` por tipo de comprobante en vez de crearlo en cada
  llamada.
- El orden de `totalConImpuestos` ahora es determinista (orden de aparición en los ítems).

### Cambiado (breaking)

- Los builders lanzan `OpenSRIValidationException` (antes `IllegalStateException`) cuando no se
  cumplen sus invariantes en `build()`: sin ítems, sin pagos, pagos que no cuadran con el total, etc.
- `SRIMessage.AdditionalInfo()` → `SRIMessage.additionalInfo()`.
- `DocumentVersion.setVersion()` eliminado; los campos de los enums del dominio ahora son `final`.
- Paquete `infrastructure.models.liquidaction_compra` → `infrastructure.models.liquidacion_compra`.
- `SRIEndpoints`: las constantes pierden el sufijo `_WSDL` (ej. `SRI_PRUEBAS_RECEPCION_COMPROBANTES`)
  y las URIs ya no incluyen `?wsdl`.

### Migración desde 1.2.x

- Reemplazar `message.AdditionalInfo()` por `message.additionalInfo()`.
- Si capturabas `IllegalStateException` al construir documentos, capturar
  `OpenSRIValidationException`.
- Facturas con descuento: el `importeTotal` sube al valor correcto, así que los pagos deben sumar el
  nuevo total.
