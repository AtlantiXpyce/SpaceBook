package com.atlantixpyce.spacebook.booking;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PriceCalculatorTest {

    private static final Instant START = Instant.parse("2027-01-15T10:00:00Z");

    private final PriceCalculator calculator = new PriceCalculator();

    @ParameterizedTest(name = "{0}/h for {1} min = {2}")
    @CsvSource({
        "25.00,  60, 25.00",
        "25.00,  30, 12.50",
        "25.00,  90, 37.50",
        "12.35,  30,  6.18" // 6.175 redondea hacia arriba (HALF_UP)
    })
    void calculatesPriceFromHourlyRate(BigDecimal rate, long minutes, BigDecimal expected) {
        BigDecimal price = calculator.calculate(rate, START, START.plus(Duration.ofMinutes(minutes)));

        assertThat(price).isEqualTo(expected);
    }
}
