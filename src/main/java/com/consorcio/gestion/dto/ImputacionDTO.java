package com.consorcio.gestion.dto;

import java.math.BigDecimal;

public record ImputacionDTO(String concepto, BigDecimal capital, BigDecimal interes) {
}
