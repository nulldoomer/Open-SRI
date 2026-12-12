// SPDX-License-Identifier: Apache-2.0
// Copyright (c) 2026 Nulldoomer

package io.github.nulldoomer.opensri.infrastructure.models.common;

/** Valores compartidos por el elemento raíz de todos los comprobantes del SRI. */
public final class RootElement {

  /**
   * Valor del atributo {@code id} del elemento raíz. La firma XAdES referencia el comprobante con
   * {@code #comprobante}, así que debe coincidir en todos los documentos.
   */
  public static final String ID = "comprobante";

  private RootElement() {}
}
