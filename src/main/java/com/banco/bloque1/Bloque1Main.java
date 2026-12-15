package com.banco.bloque1;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;


interface OperacionBancaria {
    boolean depositar(BigDecimal monto);

    boolean retirar(BigDecimal monto);
}

abstract class CuentaBancaria implements OperacionBancaria {
    private static final int ESCALA_MONEDA = 2;
    private static final RoundingMode MODO_REDONDEO = RoundingMode.HALF_EVEN;

    private final String numeroCuenta;
    private final String titular;
    private BigDecimal saldo;

    protected CuentaBancaria(String numeroCuenta, String titular, BigDecimal saldoInicial) {
        if (numeroCuenta == null || numeroCuenta.isBlank()) {
            throw new IllegalArgumentException("El número de cuenta es obligatorio.");
        }
        if (titular == null || titular.isBlank()) {
            throw new IllegalArgumentException("El titular es obligatorio.");
        }
        if (saldoInicial == null || saldoInicial.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo inicial no puede ser nulo ni negativo.");
        }

        this.numeroCuenta = numeroCuenta.trim();
        this.titular = titular.trim();
        this.saldo = normalizarMonto(saldoInicial);
    }

    public String getNumeroCuenta() {
        return numeroCuenta;
    }

    public String getTitular() {
        return titular;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    protected BigDecimal normalizarMonto(BigDecimal monto) {
        return monto.setScale(ESCALA_MONEDA, MODO_REDONDEO);
    }

    protected boolean esMontoValido(BigDecimal monto) {
        return monto != null && monto.compareTo(BigDecimal.ZERO) > 0;
    }

    protected void actualizarSaldo(BigDecimal nuevoSaldo) {
        if (nuevoSaldo == null || nuevoSaldo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El saldo resultante no puede ser nulo ni negativo.");
        }
        this.saldo = normalizarMonto(nuevoSaldo);
    }

    @Override
    public boolean depositar(BigDecimal monto) {
        if (!esMontoValido(monto)) {
            return false;
        }
        actualizarSaldo(this.saldo.add(monto));
        return true;
    }

    @Override
    public boolean retirar(BigDecimal monto) {
        if (!esMontoValido(monto)) {
            return false;
        }
        BigDecimal montoNormalizado = normalizarMonto(monto);
        if (this.saldo.compareTo(montoNormalizado) < 0) {
            return false;
        }
        actualizarSaldo(this.saldo.subtract(montoNormalizado));
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        CuentaBancaria que = (CuentaBancaria) o;
        return Objects.equals(numeroCuenta, que.numeroCuenta);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numeroCuenta);
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{" +
                "numeroCuenta='" + numeroCuenta + '\'' +
                ", titular='" + titular + '\'' +
                ", saldo=" + saldo +
                '}';
    }
}

class CuentaAhorros extends CuentaBancaria {
    public CuentaAhorros(String numeroCuenta, String titular, BigDecimal saldoInicial) {
        super(numeroCuenta, titular, saldoInicial);
    }
}

public class Bloque1Main {
    public static void main(String[] args) {
        System.out.println("=== BANCO: BLOQUE 1 (FUNDAMENTOS Y POO) ===");

        CuentaBancaria cta1 = new CuentaAhorros("CTA-101", "Ana Gómez", new BigDecimal("500.00"));
        imprimirResultado("Depósito $150.25", cta1.depositar(new BigDecimal("150.25")), cta1);
        imprimirResultado("Retiro $700.00", cta1.retirar(new BigDecimal("700.00")), cta1);
        imprimirResultado("Retiro $-50.00", cta1.retirar(new BigDecimal("-50.00")), cta1);
        imprimirResultado("Retiro $200.00", cta1.retirar(new BigDecimal("200.00")), cta1);

        System.out.println("Estado final: " + cta1);
    }

    private static void imprimirResultado(String operacion, boolean exitosa, CuentaBancaria cuenta) {
        String estado = exitosa ? "✅ OK" : "❌ RECHAZADA";
        System.out.println(estado + " | " + operacion + " | Saldo actual: $" + cuenta.getSaldo());
    }
}
