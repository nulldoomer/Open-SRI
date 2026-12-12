# Open-SRI

SDK open-source multi-lenguaje y playground interactivo para la facturación electrónica del SRI (Ecuador).
Maneja generación de clave de acceso, serialización XML (validada con XSD), firma digital XAdES-BES
y comunicación SOAP con el entorno de pruebas — para que no tengas que hacerlo tú.

[![Maven Central](https://img.shields.io/maven-central/v/io.github.nulldoomer/opensri)](https://central.sonatype.com/artifact/io.github.nulldoomer/opensri)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache%202.0-green.svg)](LICENSE)
[![Java](https://img.shields.io/badge/Java-21-orange)](https://openjdk.org/projects/jdk/21/)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-nulldoomer-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/nulldoomer)

![Demo del Playground](docs/demo.gif)

---

## Por qué existe esto

Integrar facturación electrónica con el SRI implica mucho más que generar una factura.
Hay que construir una clave de acceso de 49 dígitos, generar XML con esquemas específicos,
firmarlos con XAdES-BES y comunicarse con servicios SOAP — todo sin una librería oficial que lo abstraiga.

Como resultado, cada empresa, startup o desarrollador independiente termina implementando la misma
lógica una y otra vez. Muchas de las soluciones disponibles además se basan en servicios de terceros
bajo modelos de suscripción, lo que representa una barrera innecesaria.

**Open-SRI encapsula todo ese flujo en un SDK open-source**, documentado y probado, para que puedas
concentrarte en construir tu producto, no en descifrar los detalles internos del SRI.

---

## Qué hace

| Paso | Qué maneja Open-SRI |
|---|---|
| 1 | **Generación de clave de acceso** — 49 dígitos con dígito verificador módulo 11 |
| 2 | **Serialización XML** — JAXB, validado contra los XSD oficiales del SRI (v1.0–v2.1) |
| 3 | **Firma XAdES-BES** — RSA-SHA256 con tu certificado PKCS#12 |
| 4 | **Envío SOAP** — `RecepcionComprobantes` + `AutorizacionComprobantes` |

---

## SDK Java

### Instalación

**Gradle (Kotlin DSL)**
```kotlin
dependencies {
    implementation("io.github.nulldoomer:opensri:2.0.0")
}
```

**Maven**
```xml
<dependency>
    <groupId>io.github.nulldoomer</groupId>
    <artifactId>opensri</artifactId>
    <version>2.0.0</version>
</dependency>
```

![Maven Central](docs/maven-central.png)

> ¿Vienes de 1.2.x? La 2.0.0 trae cambios que rompen la API; revisa la guía de migración en el
> [CHANGELOG](sdk/sri-sdk-java/CHANGELOG.md).

### Uso rápido

```java
// 1. Construir el cliente (una vez por emisor)
Ruc ruc = new Ruc("1710034065001");
IssuerProfile issuerProfile = new IssuerProfile(ruc, null, AccountingObligation.SI);
byte[] certificate = Files.readAllBytes(Path.of("firma.p12"));

OpenSRIClient client =
    OpenSRIClientBuilder.builder()
        .environment(Environment.PRUEBAS)
        .certificate(certificate)
        .certificatePassword("password")
        .certificateAlias("alias-de-la-firma")
        .issuerProfile(issuerProfile)
        .timeout(30)
        .build();

// 2. Construir una factura
TaxInfo taxInfo = new TaxInfo(1, new Issuer("Mi Empresa S.A.", ruc), "Av. Amazonas N24-03, Quito");

// 2 × 50.00 con 10.00 de descuento: precioTotalSinImpuesto = 90.00 (ya neto de descuento)
InvoiceItem item =
    new InvoiceItem(
        "PROD-001",
        null,
        "Producto A",
        new BigDecimal("2"),
        new BigDecimal("50.00"),
        new BigDecimal("10.00"),
        new BigDecimal("90.00"),
        List.of(),
        // IVA (código 2) al 15% (código de tarifa 4) sobre 90.00
        List.of(new Tax("2", "4", new BigDecimal("15"), new BigDecimal("90.00"))));

Invoice invoice =
    InvoiceBuilder.builder()
        .issueDate(IssueDate.now())
        .establishmentDirection("Av. Amazonas N24-03, Quito")
        .taxInfo(taxInfo)
        .documentNumber(new DocumentNumber("01", "001", "001", "000000001"))
        .documentVersion(DocumentVersion.VERSION_210)
        .client(new Client(new NationalId("1710034065"), "Juan Pérez"))
        .addItems(List.of(item))
        .addCurrency(Currency.USD)
        .addInfos(List.of(new AdditionalInfo("email", "cliente@example.com")))
        // Los totales se calculan solos: 90.00 + 13.50 de IVA = 103.50
        .addPayments(
            List.of(new ImmediatePayment(PaymentMethod.SIN_SISTEMA_FINANCIERO, new BigDecimal("103.50"))))
        .build();

// 3. Enviarla a recepción y consultar la autorización
SendDocumentResult result = client.sendInvoice(invoice);
System.out.println("Clave de acceso: " + result.accessKey());
System.out.println("Recepción:       " + result.response().status()); // RECIBIDA o DEVUELTA

AuthorizationResponse authorization = client.checkAuthorization(result.accessKey());
System.out.println("Autorización:    " + authorization.authorization().status());
```

### Requisitos

- Java 21+
- Certificado PKCS#12 emitido por el SRI (para pruebas, un certificado auto-firmado funciona)

---

## Playground (web)

Una UI interactiva donde puedes construir una factura desde el navegador, enviarla al entorno de pruebas
del SRI con el SDK real y revisar el pipeline, las trazas de la ejecución y la respuesta del SRI —
sin instalar nada.

**Frontend:** Next.js 16 · Tailwind CSS · Shadcn/UI · Vercel  
**Backend:** Spring Boot 4 · Spring WebFlux · Spring Security · Micrometer/OpenTelemetry · Railway

---

## Arquitectura

La carpeta [`docs/diagrams/`](docs/diagrams/README.md) tiene diagramas interactivos del proyecto, generados con
[archify](https://github.com/tt-a1i/archify). Cada diagrama es un HTML autocontenido con tema claro/oscuro,
zoom, vistas guiadas y exportación a PNG/SVG. GitHub muestra el código fuente de los `.html`, así que
clona el repo y ábrelos en tu navegador.

| Sección | Diagrama | Qué muestra |
|---|---|---|
| General | [Vista general del sistema](docs/diagrams/01-vista-general.html) | Navegador → Next.js → playground-service → SDK → SRI, más Redis y el release a Maven Central |
| General | [Ejecución de una sesión del playground](docs/diagrams/02-flujo-playground.html) | Secuencia completa: POST, Redis, SDK, SOAP y stream SSE |
| SDK | [Arquitectura hexagonal](docs/diagrams/03-sdk-arquitectura.html) | Builders y cliente → `OPENSRIApplication` → 4 puertos y sus adapters |
| SDK | [Pipeline de envío](docs/diagrams/04-sdk-pipeline.html) | Documento → clave de acceso → XML → firma XAdES-BES → `RecepcionComprobantes` |
| Playground | [Arquitectura interna](docs/diagrams/05-playground-arquitectura.html) | Controller, casos de uso, ejecutor del SDK, SSE, Redis y rate limit |
| Playground | [Ciclo de vida de una sesión](docs/diagrams/06-playground-sesion.html) | PENDING → RUNNING → COMPLETED / FAILED y expiración por TTL |
| Frontend | [Arquitectura Next.js](docs/diagrams/07-frontend-arquitectura.html) | Páginas, docs MDX, playground y los route handlers que hacen de proxy |
| Frontend | [Flujo de `usePlaygroundSession`](docs/diagrams/08-frontend-hook-playground.html) | POST, EventSource, actualización del pipeline y manejo de fallas |

Cada `.html` se genera a partir del `.json` que está a su lado. Edita el JSON y regenera el diagrama con archify
(los pasos están en [`docs/diagrams/README.md`](docs/diagrams/README.md)).

---

## Estructura del proyecto

```
Open-SRI/
├── sdk/sri-sdk-java/        # SDK Java — publicado en Maven Central
├── playground-service/      # Backend Spring Boot (WebFlux, Security, OTel)
├── frontend/                # Frontend Next.js 16
└── docs/diagrams/           # Diagramas de arquitectura (archify)
```

---

## Compilar desde el código fuente

**SDK**
```bash
cd sdk/sri-sdk-java
./gradlew build
```

**Backend**
```bash
cd playground-service
./gradlew bootRun
```

**Frontend**
```bash
cd frontend
bun install
bun dev
```

---

## Roadmap

- [x] SDK Java — publicado en Maven Central
- [x] SSE Backend reactivo con conexion a Redis
- [x] Conexión frontend ↔ backend
- [ ] SDK C#
- [ ] SDK Go

---

## Seguridad

El SDK procesa tu certificado PKCS#12 únicamente en memoria. La contraseña se maneja como `char[]`
y se limpia después de su uso. No se registran ni persisten certificados ni contraseñas en ningún momento.

El Playground es exclusivamente para el **entorno de pruebas del SRI** (sandbox). No uses certificados de producción.

---

## Contribuir

Issues y PRs son bienvenidos. Lee [CONTRIBUTING.md](CONTRIBUTING.md) para comenzar.

Si este proyecto te fue útil, puedes invitarme un café ☕

[![Ko-fi](https://img.shields.io/badge/Ko--fi-nulldoomer-FF5E5B?logo=ko-fi&logoColor=white)](https://ko-fi.com/nulldoomer)

## Licencia

[Apache 2.0](LICENSE) © 2026 Nulldoomer
