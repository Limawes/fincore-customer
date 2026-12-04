package br.com.fincore.customer.domain.model;

import br.com.fincore.customer.domain.exception.InvalidCpfException;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public class Cpf {
    private final String value;

    public Cpf(String value) {
        if (!isValid(value)) {
            throw new InvalidCpfException();
        }
        this.value = normalize(value);
    }

    public String getValue() {
        return value;
    }

    public String getLast4Digits() {
        if (value.length() >= 4) {
            return value.substring(value.length() - 4);
        }
        return value;
    }

    public String getHash(String pepper) {
        if (pepper == null || pepper.isBlank()) {
            throw new IllegalArgumentException("CPF pepper must not be blank");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(pepper.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA-256 algorithm not available", e);
        }
    }

    public String getLegacyHash() {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm is not available", e);
        }
    }

    private boolean isValid(String cpf){
        if (cpf == null) return false;
        if (!cpf.matches("[0-9./\\-\\s]+")) return false;
        cpf = normalize(cpf);
        if (!cpf.matches("[0-9]{11}") || cpf.matches("(\\d)\\1{10}")) {
            return false;
        }

        int sum = 0;
        int weight = 10;

        for (int i = 0; i < 9; i++) {
            sum += Integer.parseInt(String.valueOf(cpf.charAt(i))) * weight--;
        }
        int digit1 = (sum * 10) % 11;
        if (digit1 == 10) {
            digit1 = 0;
        }

        sum = 0;
        weight = 11;

        for (int i = 0; i < 10; i++) {
            sum += Integer.parseInt(String.valueOf(cpf.charAt(i))) * weight--;
        }
        int digit2 = (sum * 10) % 11;
        if (digit2 == 10) {
            digit2 = 0;
        }

        return digit1 == Integer.parseInt(String.valueOf(cpf.charAt(9)))
                && digit2 == Integer.parseInt(String.valueOf(cpf.charAt(10)));
    }

    private String normalize(String cpf) {
        return cpf.replaceAll("[.\\-/\\s]", "");
    }
}
