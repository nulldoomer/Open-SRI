// SPDX-License-Identifier: Apache-2.0
// Copyright (c) 2026 Nulldoomer

package io.github.nulldoomer.opensri.api.builders.invoice.steps;

import io.github.nulldoomer.opensri.api.builders.invoice.InvoiceBuilder;
import io.github.nulldoomer.opensri.domain.entities.common.*;
import io.github.nulldoomer.opensri.domain.entities.common.Client;
import io.github.nulldoomer.opensri.domain.entities.common.DocumentNumber;
import io.github.nulldoomer.opensri.domain.entities.common.Totals;
import io.github.nulldoomer.opensri.domain.entities.common.payment.Payment;
import io.github.nulldoomer.opensri.domain.entities.common.taxes.TaxInfo;
import io.github.nulldoomer.opensri.domain.entities.invoice.*;
import io.github.nulldoomer.opensri.domain.enums.Currency;
import io.github.nulldoomer.opensri.domain.enums.DocumentVersion;
import io.github.nulldoomer.opensri.domain.valueobjects.IssueDate;
import io.github.nulldoomer.opensri.shared.exceptions.OpenSRIValidationException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Orchestrates the fluent construction of an {@link Invoice} through compile-time steps.
 *
 * <p>This builder implementation collects the mandatory tax data, XML document version, buyer
 * information, line items, and optional additional information required to assemble an invoice
 * entity. It accepts collections directly for variable-size sections and calculates {@link Totals}
 * automatically from the registered items during the final build step.
 *
 * <p>It backs {@link InvoiceBuilder} and centralizes the mutable state needed to enforce the
 * step-builder flow while keeping the resulting domain entity immutable.
 *
 * @see Invoice
 * @see Totals
 */
public final class Steps
    implements IssueDateStep,
        EstablishmentDirectionStep,
        TaxInfoStep,
        DocumentNumberStep,
        DocumentVersionStep,
        ClientStep,
        ItemsStep,
        PaymentStep {

  /** Creates a new Steps builder instance. */
  public Steps() {}

  private IssueDate issueDate;
  private String establishmentDirection;
  private TaxInfo taxInfo;
  private DocumentNumber documentNumber;
  private DocumentVersion documentVersion;
  private Client client;
  private final List<InvoiceItem> items = new ArrayList<>();
  private final List<AdditionalInfo> additionalInfos = new ArrayList<>();
  private final List<Payment> payments = new ArrayList<>();
  private Currency currency;
  private final List<Retention> retenciones = new ArrayList<>();
  private RemisionGuideSubstituteInfo remisionGuideSubstituteInfo;
  private final List<OtherThirdCategory> otrosRubrosTerceros = new ArrayList<>();

  /**
   * Stores the issue date of the invoice being built.
   *
   * @param issueDate validated issue date of the document
   * @return next step that requires the establishment address
   */
  @Override
  public EstablishmentDirectionStep issueDate(IssueDate issueDate) {
    this.issueDate = Objects.requireNonNull(issueDate, "IssueDate is required");
    return this;
  }

  /**
   * Stores the establishment address printed in the invoice.
   *
   * @param establishmentDirection address of the issuing establishment
   * @return next step that requires reusable tax information
   */
  @Override
  public TaxInfoStep establishmentDirection(String establishmentDirection) {
    this.establishmentDirection =
        Objects.requireNonNull(establishmentDirection, "Establishment direction is required");
    return this;
  }

  /**
   * Stores the reusable tax information of the issuer.
   *
   * @param taxInfo issuer tax data required by the invoice
   * @return next step that requires the document number
   */
  @Override
  public DocumentNumberStep taxInfo(TaxInfo taxInfo) {
    this.taxInfo = Objects.requireNonNull(taxInfo, "TaxInfo is required");
    return this;
  }

  /**
   * Stores the document numbering data for the invoice.
   *
   * @param documentNumber document code, establishment, emission point, and sequential number
   * @return next step that requires the XML document version
   */
  @Override
  public DocumentVersionStep documentNumber(DocumentNumber documentNumber) {
    this.documentNumber = Objects.requireNonNull(documentNumber, "DocumentNumber is required");
    return this;
  }

  /**
   * Stores the XML document version associated with the invoice.
   *
   * @param documentVersion target SRI XML version for the final document
   * @return next step that requires the buyer information
   */
  @Override
  public ClientStep documentVersion(DocumentVersion documentVersion) {
    this.documentVersion = Objects.requireNonNull(documentVersion, "DocumentVersion is required");
    return this;
  }

  /**
   * Stores the buyer data associated with the invoice.
   *
   * @param client buyer tax identification and display name
   * @return step that accepts invoice items and optional additional information
   */
  @Override
  public ItemsStep client(Client client) {
    this.client = Objects.requireNonNull(client, "Client is required");
    return this;
  }

  /**
   * Adds a collection of line items to the invoice being built.
   *
   * <p>This method can be called multiple times to append additional batches of items. At least one
   * item must be registered before the invoice can be built.
   *
   * @param items invoice items to include in the final document
   * @return same step so more item batches or additional information can be appended
   */
  @Override
  public ItemsStep addItems(List<InvoiceItem> items) {
    addAllRequired(items, this.items, "Invoice items are required", "InvoiceItem cannot be null");
    return this;
  }

  /**
   * Adds a collection of optional additional information fields to the invoice.
   *
   * <p>This method can be skipped entirely when the invoice does not require an {@code
   * infoAdicional} section in the resulting XML.
   *
   * @param infos additional invoice fields to append
   * @return same step so more fields or build can follow
   */
  @Override
  public ItemsStep addInfos(List<AdditionalInfo> infos) {
    addAllRequired(
        infos,
        this.additionalInfos,
        "Additional information list is required",
        "AdditionalInfo cannot be null");
    return this;
  }

  /**
   * Adds a collection of retentions to the invoice being built.
   *
   * <p>Only serialized for schema versions 1.1.0 and 2.1.0.
   *
   * @param retenciones retention entries to register
   * @return same step so more configuration can follow
   */
  @Override
  public ItemsStep addRetenciones(List<Retention> retenciones) {
    addAllRequired(
        retenciones, this.retenciones, "Retenciones list is required", "Retention cannot be null");
    return this;
  }

  /**
   * Sets the substitutive shipping guide data for the invoice being built.
   *
   * <p>Only serialized for schema versions 2.0.0 and 2.1.0.
   *
   * @param info shipping guide data to register
   * @return same step so more configuration can follow
   */
  @Override
  public ItemsStep addInfoSustitutivaGuiaRemision(RemisionGuideSubstituteInfo info) {
    this.remisionGuideSubstituteInfo =
        Objects.requireNonNull(info, "RemisionGuideSubstituteInfo is required");
    return this;
  }

  /**
   * Adds a collection of third-party charges to the invoice being built.
   *
   * <p>Only serialized for schema versions 2.0.0 and 2.1.0.
   *
   * @param rubros third-party charge entries to register
   * @return same step so more configuration can follow
   */
  @Override
  public ItemsStep addOtrosRubrosTerceros(List<OtherThirdCategory> rubros) {
    addAllRequired(
        rubros,
        this.otrosRubrosTerceros,
        "OtrosRubrosTerceros list is required",
        "OtherThirdCategory cannot be null");
    return this;
  }

  /**
   * Adds the payment methods that cover the invoice total.
   *
   * <p>At least one payment must be registered before the invoice can be built. The sum of all
   * payment totals must equal the invoice total calculated from the registered items.
   *
   * @param payments list of payment entries to include in the final document
   * @return next step that allows building the invoice
   */
  @Override
  public PaymentStep addPayments(List<Payment> payments) {
    addAllRequired(payments, this.payments, "Payments are required", "Payments cannot be null");
    return this;
  }

  /**
   * Sets the currency in which the invoice amounts are expressed.
   *
   * <p>When omitted, the resulting invoice will have a {@code null} currency field, which is
   * accepted by the SRI schema when the default currency (USD) applies.
   *
   * @param currency currency to associate with the invoice
   * @return same step so more configuration can follow
   */
  @Override
  public ItemsStep addCurrency(Currency currency) {
    this.currency = Objects.requireNonNull(currency);
    return this;
  }

  /**
   * Creates an immutable {@link Invoice} and calculates its totals from the added items.
   *
   * <p>The build step derives {@link Totals} automatically, preserving the builder contract that
   * invoice totals are consistent with the registered detail lines.
   *
   * @return invoice entity populated with mandatory data, derived totals, items, and optional
   *     additional information
   * @throws OpenSRIValidationException if no items have been added
   */
  @Override
  public Invoice build() {

    if (items.isEmpty()) {
      throw new OpenSRIValidationException("Invoice must contain at least one item");
    }

    Totals totals = Totals.from(items);

    validatePayments(totals);

    return new Invoice(
        issueDate,
        establishmentDirection,
        taxInfo,
        documentNumber,
        documentVersion,
        client,
        totals,
        List.copyOf(items),
        List.copyOf(additionalInfos),
        List.copyOf(payments),
        currency,
        List.copyOf(retenciones),
        remisionGuideSubstituteInfo,
        List.copyOf(otrosRubrosTerceros));
  }

  private static <T> void addAllRequired(
      List<T> source, List<T> target, String nullListMessage, String nullItemMessage) {
    Objects.requireNonNull(source, nullListMessage);

    for (T item : source) {
      target.add(Objects.requireNonNull(item, nullItemMessage));
    }
  }

  private void validatePayments(Totals totals) {

    if (payments.isEmpty()) {
      throw new OpenSRIValidationException("Invoice must contain at least one payment");
    }

    BigDecimal total =
        payments.stream().map(Payment::total).reduce(BigDecimal.ZERO, BigDecimal::add);

    if (total.compareTo(totals.totalValue()) != 0) {
      throw new OpenSRIValidationException("The total payment doesn't match the total value");
    }
  }
}
