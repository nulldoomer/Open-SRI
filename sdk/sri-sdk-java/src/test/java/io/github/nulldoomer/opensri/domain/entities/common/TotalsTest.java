package io.github.nulldoomer.opensri.domain.entities.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.nulldoomer.opensri.domain.entities.common.taxes.Tax;
import io.github.nulldoomer.opensri.domain.entities.invoice.InvoiceItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class TotalsTest {

  @Test
  void should_not_subtract_discount_twice() {
    // 2 × 50.00 = 100.00, descuento 10.00 → precioTotalSinImpuesto 90.00 (ya neto)
    InvoiceItem item =
        new InvoiceItem(
            "001",
            null,
            "Producto con descuento",
            new BigDecimal("2"),
            new BigDecimal("50.00"),
            new BigDecimal("10.00"),
            new BigDecimal("90.00"),
            List.of(),
            List.of(new Tax("2", "4", new BigDecimal("15"), new BigDecimal("90.00"))));

    Totals totals = Totals.from(List.of(item));

    assertEquals(new BigDecimal("90.00"), totals.totalWithoutTaxes());
    assertEquals(new BigDecimal("10.00"), totals.totalDiscount());
    assertEquals(new BigDecimal("13.50"), totals.totalTaxes().getFirst().value());
    assertEquals(new BigDecimal("103.50"), totals.totalValue());
  }
}
