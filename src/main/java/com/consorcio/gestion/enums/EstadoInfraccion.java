package com.consorcio.gestion.enums;

public enum EstadoInfraccion {
    PENDIENTE,
    PAGADA,
    ANULADA;

    /** Una multa pagada puede volver a pendiente para corregir un error; anulada, ya no cambia. */
    public boolean puedePasarA(EstadoInfraccion nuevo) {
        return switch (this) {
            case PENDIENTE -> nuevo == PAGADA || nuevo == ANULADA;
            case PAGADA -> nuevo == PENDIENTE;
            case ANULADA -> false;
        };
    }
}
