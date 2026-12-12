# SDK OpenSRI (Java) — `sdk/sri-sdk-java`

SDK para emitir comprobantes electrónicos del SRI (Ecuador): genera clave de acceso,
serializa a XML (JAXB), firma XAdES-BES (xades4j) y envía por SOAP (Recepción/Autorización).
Publicado en Maven Central como `io.github.nulldoomer:opensri` (versión en `build.gradle.kts`).

## Comandos

```bash
cd sdk/sri-sdk-java
./gradlew spotlessApply      # formatear (obligatorio antes de commit)
./gradlew spotlessCheck test # lo que exige CONTRIBUTING.md antes de un PR
```

- Java 21 (toolchain). Gradle con configuration-cache.
- `test` depende de `generateTestCertificate`: crea `src/test/resources/test-firma.p12` con `keytool`
  (alias `sri-test-firma`, password `password`). `*.p12` está en `.gitignore`; nunca commitear certificados.
- `SRISOAPGatewayIntegrationTest` pega a los endpoints reales de pruebas (`celcer.sri.gob.ec`); puede
  fallar si el SRI está caído.

## Reglas de formato

- Google Java Format vía Spotless (solo `src/main`; los tests no se formatean).
- Toda fuente en `src/main` lleva cabecera de licencia (Spotless la inserta):
  ```java
  // SPDX-License-Identifier: Apache-2.0
  // Copyright (c) 2026 Nulldoomer
  ```
- JavaDoc obligatorio en todo lo público (el build genera javadoc jar; un JavaDoc roto rompe el build,
  ver CHANGELOG 1.0.1). Idioma: mayormente español; lo referido a tablas del SRI siempre en español
  citando la tabla (`// Código del documento | Tabla Nro. 3 SRI | <codDoc>`).
- Cada cambio publicado se registra en `CHANGELOG.md` (español, secciones `Añadido` / `Arreglado`).

## Arquitectura (Clean / Hexagonal)

Paquete raíz `io.github.nulldoomer.opensri`. Dependencias solo hacia adentro:
`api → application → domain`, `infrastructure → application/domain`. **Sin lógica de negocio en infraestructura.**

| Capa | Paquete | Contenido |
|------|---------|-----------|
| api | `api.client.OpenSRIClient` | Fachada pública. Se crea con `OpenSRIClientBuilder`. Un método `sendXxx` por documento + `checkAuthorization(accessKey)`. |
| api | `api.builders.<doc>` | Step builders fluidos por documento. |
| application | `application` | `OPENSRIApplication` (fachada), `SendDocumentUseCase` y `CheckAuthorizationUseCase` (package-private). |
| application | `application.ports` | `AccessKeyGenerator`, `XmlSerializer<T>`, `DocumentSigner`, `SRIGateway`. |
| domain | `domain.entities.<doc>`, `entities.common`, `entities.responses` | Records inmutables. |
| domain | `domain.valueobjects` | VOs que se autovalidan en el constructor compacto. |
| domain | `domain.enums` | Catálogos del SRI con `code` + `fromCode()`. |
| infrastructure | `serializers.<doc>` | `XxxXmlSerializer` (package-private) + `XxxXmlSerializerFactory.create()`. |
| infrastructure | `models.<doc_en_español>` | DTOs JAXB `*XML` con `static fromDomain(...)`. |
| infrastructure | `crypto` | `CertificateLoader` (.p12 → `SigningKey`), `XAdEsSigner` + factory. |
| infrastructure | `sri` | `SRISOAPGateway`, `client/` (SOAP sobre `java.net.http.HttpClient`), `parsers/`, `mappers/`, `SRIEndpoints`, `SRIGatewayFactory`. |
| infrastructure | `services` | `SRIAccessKeyGenerator` + factory. |
| shared | `shared.exceptions` | Jerarquía de excepciones. |

### Flujo de emisión (idéntico para todo documento)

`SendDocumentUseCase.execute(doc, serializer, env, profile)`:
1. `accessKeyGenerator.generate(doc.issueDate(), doc.documentNumber(), doc.taxInfo(), env)`
2. `serializer.serialize(doc, accessKey, env, profile)` → XML sin firmar
3. `documentSigner.signDocument(xml)`
4. `sriGateway.sendDocument(signedXml)` → `ReceiptResponse`
5. Devuelve `SendDocumentResult(accessKey, signedXml, response)`

Regla: la clave de acceso se propaga explícitamente por el flujo; **nunca** recuperarla parseando el XML.
Autorización es una llamada aparte (`checkAuthorization`); el SDK no hace polling.

## Modelado de dominio

- `ElectronicDocument` (interfaz): `issueDate()`, `documentNumber()`, `taxInfo()`, `documentVersion()`.
  Todo documento la implementa y así entra al pipeline genérico.
- Documentos (records): `Invoice`, `CreditNote`, `DebitNote`, `PurchaseSettlement`, `RemissionGuide`,
  `WithholdingReceipt`. Todos empiezan con `issueDate, establishmentDirection, taxInfo, documentNumber,
  documentVersion` y luego sus campos propios.
- Listas en records: el constructor compacto normaliza `null → List.of()` y hace `List.copyOf` (inmutables,
  nunca null). Respetar este patrón en records nuevos.
- Comunes: `DocumentNumber(documentCode, establishment, emissionPoint, sequentialNumber)` (3/3/9 dígitos),
  `TaxInfo(emissionType, Issuer, parentAddress)`, `Issuer(name, Ruc)`,
  `IssuerProfile(Ruc, SpecialTaxPayer, AccountingObligation)` (va en el cliente, no en el documento),
  `Client(ClientIdentification, name)`, `Totals`, `ModifiedDocument`, `Compensation`, `Tax`, `TotalTax`.
- Jerarquías selladas:
  - `ClientIdentification permits Ruc, NationalId, Passport, ForeignId, FinalConsumer` — cada VO valida su
    formato (RUC: 13 dígitos, provincia 01–24, 3er dígito ≠ 7/8, dígito verificador según tipo
    natural (10º dígito) / pública (9º dígito, establecimiento de 4) / privada (10º), establecimiento ≠ 000).
  - `Payment permits ImmediatePayment, DeferredPayment` (diferido lleva `Term` + `TimeUnit`).
- `IssueDate`: no null, no futura **en hora de Ecuador** (`America/Guayaquil`);
  `IssueDate.from("2026-03-05")` (patrón `uuuu-MM-dd` STRICT: `yyyy` no sirve con STRICT), `format()` → `dd/MM/yyyy`.
- `Totals.from(items)` agrupa impuestos por (código, tarifa) y calcula
  `importeTotal = Σ totalPriceWithoutTax + impuestos + propina`. `totalPriceWithoutTax` de cada ítem ya
  es neto de descuento (cantidad × precio − descuento); `totalDiscount` es solo informativo. En la
  factura los totales **siempre se derivan** en `build()`, el usuario no los pasa.
- Enums de catálogo SRI (`DocumentType`, `TaxRate` Tabla 17, `Environment` PRUEBAS=1/PRODUCCION=2,
  `PaymentMethod`, `TaxType`, `IdentificationType`, `Currency`, ...): campos `code`/`description`,
  getters, y `static fromCode(...)` que lanza `OpenSRIValidationException` si no existe.
- Respuestas: `ReceiptResponse(status, messages)`, `AuthorizationResponse(documentsNumber, Authorization,
  messages)`, `SRIMessage`. Todo como `String` tal cual lo devuelve el SRI.
- Nomenclatura: dominio en inglés (`Invoice`, `WithholdingReceipt`); modelos XML en español idénticos al
  XSD (`FacturaXML`, `InfoTributariaXML`, paquete `models.factura`). Algunos campos de dominio conservan
  el nombre español del SRI (`retenciones`, `otrosRubrosTerceros`, `motivo`).

## Step builders (`api.builders.<doc>`)

- `XxxBuilder` es `final` con constructor privado y `static builder()` que retorna el primer step.
- `steps/` contiene una interfaz por paso (`IssueDateStep → EstablishmentDirectionStep → TaxInfoStep →
  DocumentNumberStep → DocumentVersionStep → ClientStep → ...`) y una clase `Steps` que implementa todas
  y guarda el estado mutable. El orden se impone en compilación: cada setter devuelve la siguiente interfaz.
- Obligatorios: `Objects.requireNonNull(x, "X is required")`. Listas: `addXxx(List)` acumulable, valida
  cada elemento no-null (`addAllRequired`). Opcionales se ofrecen en el paso que los permite y devuelven
  el mismo step.
- `build()` valida invariantes de negocio con `OpenSRIValidationException` (factura: ≥1 ítem, ≥1 pago,
  suma de pagos == `totals.totalValue()`), y crea el record con `List.copyOf`.
- `OpenSRIClientBuilder`: environment → certificate (bytes .p12) → password → alias → issuerProfile →
  timeout → build.

## Versiones de esquema XML

`DocumentVersion`: `VERSION_100/110/200/210`. La versión vive en la entidad (no se pasa aparte). El
modelo `*XML.fromDomain` decide qué secciones emitir según versión; los campos no soportados se ignoran
en silencio. Factura:
- `retenciones` solo en 1.1.0 y 2.1.0.
- `infoSustitutivaGuiaRemision` y `otrosRubrosTerceros` solo en 2.0.0 y 2.1.0.

Versiones soportadas por documento (XSD en `src/main/resources/xml-xsd/`): factura 1.0.0/1.1.0/2.0.0/2.1.0,
nota de crédito 1.0.0/1.1.0, nota de débito 1.0.0, liquidación de compra 1.0.0/1.1.0, guía de remisión
1.0.0/1.1.0, comprobante de retención 1.0.0/2.0.0. Cada carpeta trae XSD + XML de ejemplo oficial +
`xmldsig-core-schema.xsd`.

## Modelos JAXB (`infrastructure.models`)

- `@XmlRootElement(name = "<raíz>")`, `@XmlAccessorType(FIELD)`, constructor público vacío para JAXB.
- Atributos raíz: `id` y `version`.
- Listas con `@XmlElementWrapper` + `@XmlElement` (ej. `detalles/detalle`, `infoAdicional/campoAdicional`).
- Construcción solo por `public static XxxXML fromDomain(domain, ...)`. Listas vacías → dejar el campo
  `null` para que la sección no se emita.
- Reutilizables en `models.common`: `InfoTributariaXML`, `InfoAdicionalXML`, `PagosXML`, `CompensacionXML`.
- Atributo `id` de la raíz = `RootElement.ID` (`"comprobante"`), el mismo que referencia la firma XAdES.
- Serializer: `XxxXML.fromDomain(...)` y luego `JaxbMarshaller.marshal(dto, "mensaje de error")`. El helper
  cachea un `JAXBContext` por clase y envuelve `JAXBException` en `XmlSerializationException`.

## Clave de acceso (49 dígitos)

`ddMMyyyy + codDoc(2) + RUC(13) + ambiente(1) + estab(3)+ptoEmi(3) + secuencial(9) + código numérico(8)
+ tipoEmision(1) + dígito verificador módulo 11` (factores 7..2 cíclicos; 11→0, 10→1).

## Excepciones (`shared.exceptions`, todas unchecked)

`SRIException` (raíz, extiende `RuntimeException`) ←
`OpenSRIValidationException` (datos inválidos en dominio/VOs/enums),
`OpenSRICommunicationException` (IO/interrupción SOAP; en `InterruptedException` restaurar
`Thread.currentThread().interrupt()`), `SRICertificateException` (carga/firma),
`XmlSerializationException`, `OpenSRIInfrastructureException`.
Las invariantes de `build()` lanzan `OpenSRIValidationException`; los argumentos null, `NullPointerException` vía `requireNonNull`.

## Visibilidad y factories

- Implementaciones de infraestructura son package-private (`class InvoiceXmlSerializer`,
  `class SRIAccessKeyGenerator`, `class XAdEsSigner`) y se exponen solo por `XxxFactory.create(...)`
  (clase con constructor privado). Los use cases también son package-private.
- Dependencias externas solo en infraestructura; el `api` publica únicamente `slf4j-api`.

## Tests

- JUnit 5 + jqwik (property tests, `@Property(tries = N)` + `@Provide`) + Mockito.
- Nombres: `XxxTest`, `XxxPropertyTest`, `XxxIntegrationTest`, `XxxEndToEndTest`,
  `XxxXmlSerializerXsdValidationTest`. Métodos en snake_case: `should_build_invoice_and_...`.
- Cada serializer nuevo necesita su `XsdValidationTest`: construir con el builder, serializar, firmar con
  `test-firma.p12` y validar contra el XSD de `src/main/resources/xml-xsd/` con `SchemaFactory`.
- El E2E de aplicación usa fakes escritos a mano de los puertos (no Mockito).
- Datos de prueba válidos: RUC `1710034065001` / `1791248678001`, cédula `1710034065`.

## Agregar un documento nuevo (checklist)

1. Record en `domain.entities.<doc>` que implemente `ElectronicDocument` (+ constructor compacto de listas).
2. Step builder en `api.builders.<doc>` (`XxxBuilder` + `steps/`).
3. Modelos JAXB en `infrastructure.models.<nombre_sri>` con `fromDomain` y ramas por versión.
4. `XxxXmlSerializer` (package-private) + `XxxXmlSerializerFactory`.
5. Método `sendXxx` en `OpenSRIClient` con su serializer como campo.
6. XSD + XML de ejemplo en `resources/xml-xsd/<doc>/` y `XsdValidationTest`.
7. Entrada en `CHANGELOG.md` y bump de `version` en `build.gradle.kts`.

## Pendientes conocidos

- `Totals.totalTipValue` siempre es 0: la propina todavía no se modela.
