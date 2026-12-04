package br.com.fincore.customer.domain.model;

import br.com.fincore.customer.domain.exception.InvalidCpfException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CpfTest {

    @Test
    void normalizesValidCpfAndReturnsOnlyLastFourDigits() {
        Cpf cpf = new Cpf("529.982.247-25");

        assertEquals("52998224725", cpf.getValue());
        assertEquals("4725", cpf.getLast4Digits());
    }

    @Test
    void hashesNormalizedCpfWithExternalPepper() {
        Cpf formattedCpf = new Cpf("529.982.247-25");
        Cpf plainCpf = new Cpf("52998224725");

        assertEquals(
                "0bcd801bc872ecfedeaaa4d05c27f020fe7e42c9800c80a6cbecc9d27ad2be3f",
                formattedCpf.getHash("test-customer-cpf-pepper-for-tests"));
        assertEquals(formattedCpf.getHash("test-customer-cpf-pepper-for-tests"),
                plainCpf.getHash("test-customer-cpf-pepper-for-tests"));
        assertNotEquals(formattedCpf.getHash("different-pepper"),
                formattedCpf.getHash("test-customer-cpf-pepper-for-tests"));
    }

    @Test
    void rejectsInvalidCpfAndNonCpfCharacters() {
        assertThrows(InvalidCpfException.class, () -> new Cpf("111.111.111-11"));
        assertThrows(InvalidCpfException.class, () -> new Cpf("CPF 52998224725"));
    }
}
