package com.consorcio.gestion.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** Reparte un importe por coeficientes sin perder ni inventar centavos. */
final class Prorrateo {

    private static final BigDecimal CENTAVO = new BigDecimal("0.01");
    private static final int PRECISION = 20;

    private Prorrateo() {
    }

    /** Trunca cada parte a centavos y entrega los que sobran a las partes con mayor resto. */
    static List<BigDecimal> repartir(BigDecimal importe, List<BigDecimal> coeficientes) {
        BigDecimal total = importe.setScale(2, RoundingMode.HALF_UP);
        BigDecimal suma = coeficientes.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        List<BigDecimal> exactas = coeficientes.stream()
                .map(coeficiente -> total.multiply(coeficiente).divide(suma, PRECISION, RoundingMode.DOWN))
                .toList();
        List<BigDecimal> partes = new ArrayList<>(exactas.stream()
                .map(exacta -> exacta.setScale(2, RoundingMode.DOWN))
                .toList());

        BigDecimal repartido = partes.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        int sobrantes = total.subtract(repartido).divide(CENTAVO, 0, RoundingMode.UNNECESSARY).intValueExact();
        IntStream.range(0, partes.size()).boxed()
                .sorted(Comparator.comparing((Integer i) -> exactas.get(i).subtract(partes.get(i))).reversed())
                .limit(sobrantes)
                .toList()
                .forEach(i -> partes.set(i, partes.get(i).add(CENTAVO)));
        return partes;
    }
}
