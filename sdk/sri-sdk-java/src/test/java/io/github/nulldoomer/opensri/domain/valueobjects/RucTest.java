package io.github.nulldoomer.opensri.domain.valueobjects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.nulldoomer.opensri.shared.exceptions.OpenSRIValidationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RucTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "1710034065001", // persona natural
        "1791248678001", // sociedad privada
        "1760001550001" // entidad pública (RUC del SRI)
      })
  void should_accept_valid_ruc(String number) {
    assertEquals(number, new Ruc(number).value());
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "171003406500", // 12 dígitos
        "2510034065001", // provincia 25
        "1770034065001", // tercer dígito 7
        "1710034066001", // verificador natural incorrecto
        "1791248679001", // verificador privada incorrecto
        "1760001560001", // verificador pública incorrecto
        "1710034065000", // establecimiento 000
        "1760001550000" // establecimiento pública 0000
      })
  void should_reject_invalid_ruc(String number) {
    assertThrows(OpenSRIValidationException.class, () -> new Ruc(number));
  }
}
