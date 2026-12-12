# Comprobantes electrónicos del SRI

Emisión de comprobantes electrónicos ante el SRI (Servicio de Rentas Internas, Ecuador). El lenguaje
es común a todos los SDKs (Java, C#, ...); entre paréntesis, el nombre canónico usado en el código.

## Comprobantes

**Comprobante electrónico** (`ElectronicDocument`):
Documento tributario que el SRI recibe y autoriza: factura, nota de crédito, nota de débito,
liquidación de compra, guía de remisión o comprobante de retención.
_Avoid_: documento, factura (como término genérico)

**Factura** (`Invoice`):
Comprobante que respalda una venta de bienes o servicios.

**Nota de crédito** (`CreditNote`):
Comprobante que anula o reduce el valor de un comprobante ya emitido.

**Nota de débito** (`DebitNote`):
Comprobante que incrementa el valor de un comprobante ya emitido.

**Liquidación de compra** (`PurchaseSettlement`):
Comprobante que emite el comprador cuando el proveedor no puede emitir factura.

**Guía de remisión** (`RemissionGuide`):
Comprobante que respalda el traslado de mercadería.

**Comprobante de retención** (`WithholdingReceipt`):
Comprobante con el que el agente de retención registra los impuestos retenidos al sujeto retenido.
_Avoid_: retención (como documento; "retención" es cada impuesto retenido)

**Documento modificado** (`ModifiedDocument`):
Comprobante original al que hace referencia una nota de crédito o de débito.

**Documento sustento** (`SupportDocument`):
Comprobante que justifica una retención.

**Versión del esquema** (`DocumentVersion`):
Versión del XSD oficial con la que se construye un comprobante; determina qué secciones admite.

## Partes

**Emisor** (`Issuer`):
Contribuyente que emite el comprobante, identificado por su RUC.
_Avoid_: remitente, empresa

**Perfil del emisor** (`IssuerProfile`):
Condición tributaria del emisor que no cambia entre comprobantes: RUC, contribuyente especial y
obligación de llevar contabilidad.

**Comprador** (`Client`):
Destinatario de una factura, nota de crédito o nota de débito.
_Avoid_: cliente final, receptor

**Sujeto retenido** (`subject`):
Contribuyente al que se le practica una retención.

**Proveedor** (`Provider`):
Vendedor que recibe una liquidación de compra.

**Consumidor final** (`FinalConsumer`):
Comprador no identificado; se registra con la identificación fija 9999999999999.

**Contribuyente especial** (`SpecialTaxPayer`):
Calificación otorgada por el SRI a un emisor mediante número de resolución.

## Numeración e identificación

**Clave de acceso** (`accessKey`):
Identificador único de 49 dígitos de un comprobante, que se genera antes de enviarlo y que sirve
para consultar su autorización.
_Avoid_: número de autorización (es otro dato devuelto por el SRI)

**Numeración** (`DocumentNumber`):
Tipo de comprobante, establecimiento, punto de emisión y secuencial que identifican un comprobante
dentro de la serie del emisor.

**Establecimiento**:
Código de 3 dígitos del local del emisor desde el que se emite.

**Punto de emisión**:
Código de 3 dígitos de la caja o terminal dentro del establecimiento.

**Secuencial**:
Número de 9 dígitos del comprobante dentro de su serie.

**Tipo de emisión**:
Emisión normal o por indisponibilidad del sistema del SRI.

## Ciclo de vida

**Ambiente** (`Environment` / `SriEnvironment`):
Pruebas o Producción; cada ambiente tiene sus propios webservices y los comprobantes de pruebas no
tienen validez tributaria.

**Recepción**:
Primer paso en el SRI: valida la estructura y la firma del comprobante y responde RECIBIDA o DEVUELTA.

**Autorización**:
Segundo paso en el SRI, que se consulta por clave de acceso: responde AUTORIZADO o NO AUTORIZADO.
Un comprobante RECIBIDO todavía no tiene validez.
_Avoid_: aprobación

**Firma electrónica**:
Firma XAdES-BES aplicada al XML con el certificado .p12 del emisor.
