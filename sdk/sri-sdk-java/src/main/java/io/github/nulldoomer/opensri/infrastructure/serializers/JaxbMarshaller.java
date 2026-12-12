// SPDX-License-Identifier: Apache-2.0
// Copyright (c) 2026 Nulldoomer

package io.github.nulldoomer.opensri.infrastructure.serializers;

import io.github.nulldoomer.opensri.shared.exceptions.XmlSerializationException;
import jakarta.xml.bind.JAXBContext;
import jakarta.xml.bind.JAXBException;
import jakarta.xml.bind.Marshaller;
import java.io.StringWriter;

/**
 * Serializa los modelos JAXB del SRI reutilizando un {@link JAXBContext} por clase raíz.
 *
 * <p>Crear un {@code JAXBContext} es costoso y la instancia es thread-safe, así que se crea una vez
 * por tipo de comprobante. El {@link Marshaller} no es thread-safe y se crea en cada llamada.
 */
public final class JaxbMarshaller {

  private static final ClassValue<JAXBContext> CONTEXTS =
      new ClassValue<>() {
        @Override
        protected JAXBContext computeValue(Class<?> type) {
          try {
            return JAXBContext.newInstance(type);
          } catch (JAXBException e) {
            throw new XmlSerializationException(
                "No se pudo inicializar JAXB para " + type.getSimpleName(), e);
          }
        }
      };

  private JaxbMarshaller() {}

  /**
   * Convierte un modelo JAXB raíz en XML UTF-8 con formato.
   *
   * @param root modelo raíz anotado con {@code @XmlRootElement}
   * @param errorMessage mensaje de la excepción si la serialización falla
   * @return documento XML serializado
   * @throws XmlSerializationException si JAXB no puede serializar el modelo
   */
  public static String marshal(Object root, String errorMessage) {
    try {
      Marshaller marshaller = CONTEXTS.get(root.getClass()).createMarshaller();
      marshaller.setProperty(Marshaller.JAXB_FORMATTED_OUTPUT, Boolean.TRUE);
      marshaller.setProperty(Marshaller.JAXB_ENCODING, "UTF-8");

      StringWriter writer = new StringWriter();
      marshaller.marshal(root, writer);
      return writer.toString();
    } catch (JAXBException e) {
      throw new XmlSerializationException(errorMessage, e);
    }
  }
}
