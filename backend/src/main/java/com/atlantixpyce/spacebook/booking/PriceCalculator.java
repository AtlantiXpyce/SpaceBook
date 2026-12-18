package com.atlantixpyce.spacebook.booking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class PriceCalculator {
    public BigDecimal calculate(BigDecimal hourlyRate, Instant start, Instant end) {
        long minutes = Duration.between(start, end).toMinutes();
        return hourlyRate.multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }
}