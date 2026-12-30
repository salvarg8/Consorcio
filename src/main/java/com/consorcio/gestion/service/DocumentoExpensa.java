package com.consorcio.gestion.service;

import com.consorcio.gestion.entity.Consorcio;
import com.consorcio.gestion.entity.Gasto;
import com.consorcio.gestion.entity.Infraccion;
import com.consorcio.gestion.entity.LiquidacionUnidad;
import com.consorcio.gestion.entity.ReservaAmenity;
import com.consorcio.gestion.enums.RubroGasto;
import com.consorcio.gestion.enums.TipoGasto;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.HeaderFooter;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Arma el PDF de la expensa de una unidad: los gastos del consorcio y cómo se llega a lo que paga. */
final class DocumentoExpensa {

    private static final Locale ARGENTINA = new Locale("es", "AR");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("MMMM 'de' yyyy", ARGENTINA);
    private static final Color AZUL = new Color(0x03, 0x5D, 0xCA);
    private static final Color GRIS = new Color(0x55, 0x60, 0x70);
    private static final Color LINEA = new Color(0xD5, 0xDD, 0xE8);

    private static final Font TITULO = fuente(18, Font.BOLD, AZUL);
    private static final Font SUBTITULO = fuente(12, Font.BOLD, Color.BLACK);
    private static final Font TEXTO = fuente(9, Font.NORMAL, Color.BLACK);
    private static final Font NEGRITA = fuente(9, Font.BOLD, Color.BLACK);
    private static final Font SECUNDARIO = fuente(9, Font.NORMAL, GRIS);
    private static final Font TOTAL = fuente(13, Font.BOLD, AZUL);

    private DocumentoExpensa() {
    }

    static byte[] generar(LiquidacionUnidad detalle, List<Gasto> gastos, List<Infraccion> infracciones,
                          List<ReservaAmenity> reservas, LocalDate vencimiento) {
        String mes = mes(detalle.getLiquidacionMensual().getPeriodo());
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 42, 42, 42, 42);
        PdfWriter.getInstance(documento, salida);
        documento.addTitle("Expensas de " + mes + ", unidad " + detalle.getUnidadFuncional().getIdentificador());
        HeaderFooter pie = new HeaderFooter(new Phrase("Página ", SECUNDARIO), true);
        pie.setBorder(Rectangle.NO_BORDER);
        pie.setAlignment(Element.ALIGN_RIGHT);
        documento.setFooter(pie);
        documento.open();

        agregarEncabezado(documento, detalle, mes, vencimiento);
        agregarExpensa(documento, detalle, infracciones, reservas);
        // Las liquidaciones anteriores a la carga de gastos no tienen detalle.
        if (!gastos.isEmpty()) {
            agregarGastos(documento, gastos);
        }
        documento.close();
        return salida.toByteArray();
    }

    /** "2026-03" como "marzo de 2026". */
    static String mes(String periodo) {
        return YearMonth.parse(periodo).format(MES);
    }

    static String pesos(BigDecimal monto) {
        return NumberFormat.getCurrencyInstance(ARGENTINA).format(monto);
    }

    private static void agregarEncabezado(Document documento, LiquidacionUnidad detalle, String mes, LocalDate vencimiento) {
        Consorcio consorcio = detalle.getLiquidacionMensual().getConsorcio();
        documento.add(new Paragraph(consorcio.getNombre(), SUBTITULO));
        String datos = Stream.of(consorcio.getDireccion(), consorcio.getCiudad(),
                        consorcio.getCuit() == null ? null : "CUIT " + consorcio.getCuit())
                .filter(dato -> dato != null && !dato.isBlank()).collect(Collectors.joining(", "));
        if (!datos.isEmpty()) {
            documento.add(new Paragraph(datos, SECUNDARIO));
        }
        Paragraph titulo = new Paragraph("Expensas de " + mes, TITULO);
        titulo.setSpacingBefore(14);
        documento.add(titulo);
        documento.add(new Paragraph("Unidad " + detalle.getUnidadFuncional().getIdentificador()
                + (vencimiento == null ? "" : ". Vence el " + vencimiento.format(FECHA)), SUBTITULO));
    }

    private static void agregarExpensa(Document documento, LiquidacionUnidad detalle, List<Infraccion> infracciones,
                                       List<ReservaAmenity> reservas) {
        PdfPTable tabla = tabla("Lo que paga la unidad", documento, 4, 1);
        fila(tabla, "Gastos del consorcio en el mes", pesos(detalle.getLiquidacionMensual().getGastoComunMes()), SECUNDARIO);
        fila(tabla, "Coeficiente de la unidad", porcentaje(detalle.getCoeficienteAplicado()), SECUNDARIO);
        if (detalle.getTotalOrdinarias() == null) {
            fila(tabla, "Expensa", pesos(detalle.getExpensaBaseCalculada()), TEXTO);
        } else {
            filaSiHay(tabla, "Expensas ordinarias", detalle.getTotalOrdinarias());
            filaSiHay(tabla, "Expensas extraordinarias", detalle.getTotalExtraordinarias());
            filaSiHay(tabla, "Fondo de reserva", detalle.getTotalFondoReserva());
        }
        filaSiHay(tabla, "Multas" + entreParentesis(infracciones.stream()
                .map(multa -> multa.getMotivo() + ", " + multa.getFecha().format(FECHA))), detalle.getTotalInfraccionesMes());
        filaSiHay(tabla, "Reservas" + entreParentesis(reservas.stream()
                .map(reserva -> reserva.getAmenity().getNombre() + ", " + reserva.getFecha().format(FECHA))),
                detalle.getTotalAmenitiesMes());
        fila(tabla, "Total del mes", pesos(detalle.getTotalPagar()), NEGRITA);

        BigDecimal anterior = detalle.getSaldoAnterior() == null ? BigDecimal.ZERO : detalle.getSaldoAnterior();
        if (anterior.signum() != 0) {
            fila(tabla, anterior.signum() > 0 ? "Deuda anterior al publicar, con intereses" : "Saldo a favor anterior",
                    pesos(anterior), TEXTO);
        }
        BigDecimal total = detalle.getTotalPagar().add(anterior);
        fila(tabla, total.signum() < 0 ? "Queda a favor" : "Total a pagar", pesos(total.abs()), TOTAL);
        documento.add(tabla);

        if (detalle.getTotalPropietario() != null) {
            documento.add(new Paragraph("De la expensa, " + pesos(detalle.getTotalPropietario()) + " están a cargo del propietario y "
                    + pesos(detalle.getExpensaBaseCalculada().subtract(detalle.getTotalPropietario()))
                    + " del inquilino, si la unidad está alquilada.", SECUNDARIO));
        }
    }

    private static void agregarGastos(Document documento, List<Gasto> gastos) {
        PdfPTable tabla = tabla("Gastos del consorcio", documento, 5, 2, 1.6f);
        tabla.setHeaderRows(1);
        Stream.of("Detalle", "Tipo").forEach(texto -> tabla.addCell(celda(texto, SECUNDARIO, Element.ALIGN_LEFT)));
        tabla.addCell(celda("Importe", SECUNDARIO, Element.ALIGN_RIGHT));
        for (RubroGasto rubro : RubroGasto.values()) {
            List<Gasto> delRubro = gastos.stream().filter(gasto -> gasto.getRubro() == rubro)
                    .sorted(Comparator.comparing(Gasto::getFecha).thenComparing(Gasto::getId)).toList();
            if (delRubro.isEmpty()) {
                continue;
            }
            PdfPCell nombre = celda(nombre(rubro), NEGRITA, Element.ALIGN_LEFT);
            nombre.setColspan(2);
            tabla.addCell(nombre);
            tabla.addCell(celda(pesos(sumar(delRubro)), NEGRITA, Element.ALIGN_RIGHT));
            for (Gasto gasto : delRubro) {
                String proveedor = gasto.getProveedor() == null ? "" : " (" + gasto.getProveedor().getNombre() + ")";
                PdfPCell descripcion = celda(gasto.getDescripcion() + proveedor, TEXTO, Element.ALIGN_LEFT);
                descripcion.setPaddingLeft(12);
                tabla.addCell(descripcion);
                tabla.addCell(celda(nombre(gasto.getTipo()), TEXTO, Element.ALIGN_LEFT));
                tabla.addCell(celda(pesos(gasto.getMonto()), TEXTO, Element.ALIGN_RIGHT));
            }
        }
        PdfPCell total = celda("Total", NEGRITA, Element.ALIGN_LEFT);
        total.setColspan(2);
        tabla.addCell(total);
        tabla.addCell(celda(pesos(sumar(gastos)), NEGRITA, Element.ALIGN_RIGHT));
        documento.add(tabla);
    }

    private static BigDecimal sumar(List<Gasto> gastos) {
        return gastos.stream().map(Gasto::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static PdfPTable tabla(String titulo, Document documento, float... anchos) {
        Paragraph parrafo = new Paragraph(titulo, SUBTITULO);
        parrafo.setSpacingBefore(18);
        parrafo.setSpacingAfter(6);
        documento.add(parrafo);
        PdfPTable tabla = new PdfPTable(anchos);
        tabla.setWidthPercentage(100);
        tabla.setSpacingAfter(6);
        return tabla;
    }

    private static void filaSiHay(PdfPTable tabla, String texto, BigDecimal monto) {
        if (monto.signum() != 0) {
            fila(tabla, texto, pesos(monto), TEXTO);
        }
    }

    private static void fila(PdfPTable tabla, String texto, String valor, Font fuente) {
        tabla.addCell(celda(texto, fuente, Element.ALIGN_LEFT));
        tabla.addCell(celda(valor, fuente, Element.ALIGN_RIGHT));
    }

    private static PdfPCell celda(String texto, Font fuente, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(alineacion);
        celda.setBorder(Rectangle.BOTTOM);
        celda.setBorderColor(LINEA);
        celda.setPaddingTop(4);
        celda.setPaddingBottom(6);
        return celda;
    }

    private static String entreParentesis(Stream<String> partes) {
        String texto = partes.collect(Collectors.joining("; "));
        return texto.isEmpty() ? "" : " (" + texto + ")";
    }

    private static String porcentaje(BigDecimal coeficiente) {
        NumberFormat formato = NumberFormat.getNumberInstance(ARGENTINA);
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(6);
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return formato.format(coeficiente.movePointRight(2)) + " %";
    }

    private static Font fuente(float tamano, int estilo, Color color) {
        return FontFactory.getFont(FontFactory.HELVETICA, tamano, estilo, color);
    }

    private static String nombre(TipoGasto tipo) {
        return switch (tipo) {
            case ORDINARIO -> "Ordinaria";
            case EXTRAORDINARIO -> "Extraordinaria";
            case FONDO_RESERVA -> "Fondo de reserva";
        };
    }

    private static String nombre(RubroGasto rubro) {
        return switch (rubro) {
            case SUELDOS -> "Sueldos y cargas sociales";
            case SERVICIOS_PUBLICOS -> "Servicios públicos";
            case MANTENIMIENTO -> "Mantenimiento";
            case REPARACIONES -> "Reparaciones";
            case LIMPIEZA -> "Limpieza";
            case SEGUROS -> "Seguros";
            case IMPUESTOS -> "Impuestos y tasas";
            case ADMINISTRACION -> "Administración";
            case BANCARIOS -> "Gastos bancarios";
            case OTROS -> "Otros";
        };
    }
}
