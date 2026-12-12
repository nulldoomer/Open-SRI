package io.github.nulldoomer.opensri.domain.valueobjects;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nulldoomer.opensri.shared.exceptions.OpenSRIValidationException;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class IssueDateTest {

  private static final ZoneId ECUADOR = ZoneId.of("America/Guayaquil");

  @Test
  void should_accept_today_in_ecuador_regardless_of_server_zone() {
    assertDoesNotThrow(() -> new IssueDate(LocalDate.now(ECUADOR)));
    assertEquals(LocalDate.now(ECUADOR), IssueDate.now().date());
  }

  @Test
  void should_reject_tomorrow_in_ecuador() {
    LocalDate tomorrow = LocalDate.now(ECUADOR).plusDays(1);

    assertThrows(OpenSRIValidationException.class, () -> new IssueDate(tomorrow));
  }

  @Test
  void should_reject_impossible_date() {
    OpenSRIValidationException ex =
        assertThrows(OpenSRIValidationException.class, () -> IssueDate.from("2026-02-30"));

    assertEquals(true, ex.getMessage().startsWith("Invalid IssueDate format: "));
  }

  @Test
  void should_format_as_sri_date() {
    assertEquals("05/03/2026", IssueDate.from("2026-03-05").format());
  }
}
