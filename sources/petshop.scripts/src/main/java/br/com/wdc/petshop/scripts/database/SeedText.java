package br.com.wdc.petshop.scripts.database;

import java.text.Normalizer;

/** The domain's text rules the seed draws with (the TypeScript domain's {@code util/text.ts}). */
final class SeedText {

    private SeedText() {
    }

    /** Without accents (the combining marks U+0300 to U+036F), in lower case, the spaces folded to one. */
    static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("[̀-ͯ]", "")
                .toLowerCase(java.util.Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    /** The CPF with its two check digits, from the first 9 digits. */
    static String cpfCheck(String base) {
        var digits = new StringBuilder(base);
        for (var start : new int[] { 10, 11 }) {
            var sum = 0;
            for (var i = 0; i < start - 1; i++) {
                sum += (digits.charAt(i) - '0') * (start - i);
            }
            var rest = (sum * 10) % 11;
            digits.append(rest == 10 ? 0 : rest);
        }
        return digits.toString();
    }

    /** A valid CPF: 11 digits, not all the same, with the right check digits. */
    static boolean isValidCpf(String cpf) {
        return cpf.length() == 11 && !cpf.matches("(\\d)\\1{10}") && cpfCheck(cpf.substring(0, 9)).equals(cpf);
    }

    /** A valid CPF drawn from {@code rng} (the seed's {@code documents.ts}). */
    static String randomCpf(SeedRng rng) {
        for (;;) {
            var cpf = cpfCheck(rng.digits(9));
            if (isValidCpf(cpf)) {
                return cpf;
            }
        }
    }

    /** The CNPJ with its two check digits, from the first 12 digits. */
    static String cnpjCheck(String base) {
        var digits = new StringBuilder(base);
        for (var weights : new int[][] { { 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 }, { 6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 } }) {
            var sum = 0;
            for (var i = 0; i < weights.length; i++) {
                sum += (digits.charAt(i) - '0') * weights[i];
            }
            var rest = sum % 11;
            digits.append(rest < 2 ? 0 : 11 - rest);
        }
        return digits.toString();
    }

    /** The EAN-13 with its check digit, from the first 12 digits. */
    static String eanCheck(String base) {
        var sum = 0;
        for (var i = 0; i < 12; i++) {
            sum += (base.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return base + ((10 - sum % 10) % 10);
    }

    /** A valid CNPJ of a head office ({@code 0001}) drawn from {@code rng}. */
    static String randomCnpj(SeedRng rng) {
        return cnpjCheck(rng.digits(8) + "0001");
    }

    /** A valid EAN-13 with Brazil's prefix (789) drawn from {@code rng}. */
    static String randomEan(SeedRng rng) {
        return eanCheck("789" + rng.digits(9));
    }
}
