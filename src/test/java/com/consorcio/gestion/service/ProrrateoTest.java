package com.consorcio.gestion.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProrrateoTest {

    private static List<BigDecimal> importes(String... valores) {
        return Stream.of(valores).map(BigDecimal::new).toList();
    }

    @Test
    void losCentavosQueSobranVanALosMayoresRestos() {
        assertEquals(importes("33.33", "33.33", "33.34"), Prorrateo.repartir(new BigDecimal("100"),
                importes("0.33333333", "0.33333333", "0.33333334")));
        assertEquals(importes("0.01", "0.00", "0.00"), Prorrateo.repartir(new BigDecimal("0.01"), importes("0.5", "0.25", "0.25")));
    }

    @Test
    void laSumaSiempreCoincideConElTotal() {
        List<BigDecimal> coeficientes = importes("0.14285714", "0.14285714", "0.14285714", "0.14285714", "0.14285714",
                "0.14285714", "0.14285715");
        for (String total : List.of("0", "0.05", "1000000", "1234567.89", "99999999.99")) {
            BigDecimal suma = Prorrateo.repartir(new BigDecimal(total), coeficientes).stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertEquals(0, suma.compareTo(new BigDecimal(total)), total);
        }
    }
}
