package com.consorcio.gestion.service;

import com.consorcio.gestion.entity.Archivo;
import com.consorcio.gestion.exception.BusinessException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** Convierte un archivo subido en un {@link Archivo}, mirando su contenido y no lo que dice el navegador. */
final class Adjuntos {

    private static final int NOMBRE_MAXIMO = 150;

    private Adjuntos() {
    }

    static Archivo leer(MultipartFile subido) {
        if (subido.isEmpty()) {
            throw new BusinessException("El archivo está vacío");
        }
        if (subido.getSize() > Archivo.TAMANIO_MAXIMO) {
            throw new BusinessException("El archivo no puede superar los 5 MB");
        }
        byte[] contenido;
        try {
            contenido = subido.getBytes();
        } catch (IOException e) {
            throw new BusinessException("No se pudo leer el archivo");
        }
        return Archivo.builder().nombre(limpiarNombre(subido.getOriginalFilename()))
                .tipoContenido(detectarTipo(contenido)).contenido(contenido).build();
    }

    private static String detectarTipo(byte[] contenido) {
        if (empiezaCon(contenido, "%PDF-".getBytes(StandardCharsets.US_ASCII))) {
            return "application/pdf";
        }
        if (empiezaCon(contenido, new byte[]{(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'})) {
            return "image/png";
        }
        if (empiezaCon(contenido, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return "image/jpeg";
        }
        throw new BusinessException("El archivo debe ser un PDF, JPG o PNG");
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma) {
        return contenido.length >= firma.length && Arrays.equals(contenido, 0, firma.length, firma, 0, firma.length);
    }

    private static String limpiarNombre(String original) {
        String nombre = original == null ? "" : original.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").trim();
        if (nombre.isEmpty()) {
            return "comprobante";
        }
        // Se recorta por delante para no perder la extensión.
        return nombre.substring(Math.max(0, nombre.length() - NOMBRE_MAXIMO));
    }
}
