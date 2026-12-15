package com.banco.bloque2;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;

enum TipoOperacion {
    DEPOSITO("Depósito"),
    RETIRO("Retiro"),
    TRANSFERENCIA("Transferencia");

    private final String etiqueta;

    TipoOperacion(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}

// DTO Inmutable con Record
record TransaccionAuditDTO(
        String idTx,
        String cuenta,
        BigDecimal monto,
        TipoOperacion tipo,
        ZonedDateTime timestamp
) {
    TransaccionAuditDTO {
        if (idTx == null || idTx.isBlank()) {
            throw new IllegalArgumentException("El idTx es obligatorio.");
        }
        if (cuenta == null || cuenta.isBlank()) {
            throw new IllegalArgumentException("La cuenta es obligatoria.");
        }
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor que cero.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de operación es obligatorio.");
        }
        if (timestamp == null) {
            throw new IllegalArgumentException("El timestamp es obligatorio.");
        }
    }
}

public class Bloque2Main {

    private static final String TRANSFORMACION_GCM = "AES/GCM/NoPadding";
    private static final int TAMANIO_CLAVE_BITS = 128;
    private static final int TAMANIO_IV_BYTES = 12; // Estándar recomendado para GCM
    private static final int TAMANIO_TAG_BITS = 128;

    public static void main(String[] args) throws Exception {
        System.out.println("=== BANCO: BLOQUE 2 (AUDITORÍA Y CRIPTOGRAFÍA) ===");

        ZoneId zonaBanco = ZoneId.of("America/Bogota");
        ZonedDateTime ahoraUtc = ZonedDateTime.now(ZoneId.of("UTC"));

        TransaccionAuditDTO tx = new TransaccionAuditDTO(
                "TX-8821",
                "CTA-101",
                new BigDecimal("1250.00"),
                TipoOperacion.TRANSFERENCIA,
                ahoraUtc
        );

        Path txtFile = Paths.get("auditoria_banco.txt");
        Path encFile = Paths.get("auditoria_banco.enc");

        // 1. Escritura en UTF-8 con buffer, try-with-resources y monto exacto
        String lineaLog = String.join("|",
                tx.idTx(),
                tx.cuenta(),
                tx.monto().toPlainString(),
                tx.tipo().name(),
                tx.timestamp().format(DateTimeFormatter.ISO_ZONED_DATE_TIME)
        );

        try (BufferedWriter writer = Files.newBufferedWriter(
                txtFile,
                StandardCharsets.UTF_8,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING
        )) {
            writer.write(lineaLog);
            writer.newLine();
            System.out.println("📝 Log plano generado en UTF-8.");
        }

        // 2. Generación de clave y cifrado autenticado AES-GCM (IV aleatorio al inicio del archivo)
        SecretKey secretKey = generarClaveAes(TAMANIO_CLAVE_BITS);
        byte[] payloadCifrado = cifrarAesGcm(Files.readAllBytes(txtFile), secretKey);
        Files.write(encFile, payloadCifrado, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        System.out.println("🔒 Log cifrado con AES/GCM/NoPadding exitosamente.");

        // 3. Verificación: descifrar y comprobar integridad
        byte[] bytesDescifrados = descifrarAesGcm(Files.readAllBytes(encFile), secretKey);
        String contenidoDescifrado = new String(bytesDescifrados, StandardCharsets.UTF_8).strip();
        System.out.println("🔓 Verificación descifrado coincide con el log: " + lineaLog.equals(contenidoDescifrado));

        // 4. Lectura explícita en UTF-8 con salto de línea limpio
        System.out.println("📖 Lectura del log plano:");
        try (BufferedReader reader = Files.newBufferedReader(txtFile, StandardCharsets.UTF_8)) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                System.out.println(" -> " + linea);
            }
        }

        // 5. Cálculo de mora con ZoneId explícito y sin días negativos
        LocalDate fechaVencimiento = LocalDate.of(2026, 10, 1);
        LocalDate fechaPago = LocalDate.now(zonaBanco);
        long diasTranscurridos = ChronoUnit.DAYS.between(fechaVencimiento, fechaPago);
        long diasMora = Math.max(0L, diasTranscurridos);
        System.out.println("📅 Días de mora calculados (" + zonaBanco + "): " + diasMora + " días.");
    }

    private static SecretKey generarClaveAes(int tamanioBits) throws Exception {
        KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
        keyGenerator.init(tamanioBits, new SecureRandom());
        return keyGenerator.generateKey();
    }

    private static byte[] cifrarAesGcm(byte[] textoPlano, SecretKey key) throws Exception {
        byte[] iv = new byte[TAMANIO_IV_BYTES];
        new SecureRandom().nextBytes(iv);

        Cipher cipher = Cipher.getInstance(TRANSFORMACION_GCM);
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAMANIO_TAG_BITS, iv));
        byte[] cifrado = cipher.doFinal(textoPlano);

        // Guardamos [IV (12 bytes)][Ciphertext + GCM Tag]
        byte[] salida = new byte[iv.length + cifrado.length];
        System.arraycopy(iv, 0, salida, 0, iv.length);
        System.arraycopy(cifrado, 0, salida, iv.length, cifrado.length);
        return salida;
    }

    private static byte[] descifrarAesGcm(byte[] payload, SecretKey key) throws Exception {
        if (payload.length < TAMANIO_IV_BYTES) {
            throw new IllegalArgumentException("Datos cifrados inválidos: longitud insuficiente para el IV.");
        }
        byte[] iv = Arrays.copyOfRange(payload, 0, TAMANIO_IV_BYTES);
        byte[] cifrado = Arrays.copyOfRange(payload, TAMANIO_IV_BYTES, payload.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMACION_GCM);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAMANIO_TAG_BITS, iv));
        return cipher.doFinal(cifrado);
    }
}
