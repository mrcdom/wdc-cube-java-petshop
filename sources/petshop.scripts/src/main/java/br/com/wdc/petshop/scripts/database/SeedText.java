package br.com.wdc.petshop.scripts.database;

import java.text.Normalizer;

import br.com.wdc.petshop.api.BrDocuments;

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

    /** A valid CPF drawn from {@code rng} (the seed's {@code documents.ts}). */
    static String randomCpf(SeedRng rng) {
        for (;;) {
            var cpf = BrDocuments.cpfCheckDigits(rng.digits(9));
            if (BrDocuments.validCpf(cpf)) {
                return cpf;
            }
        }
    }

    /** A valid CNPJ of a head office ({@code 0001}) drawn from {@code rng}. */
    static String randomCnpj(SeedRng rng) {
        return BrDocuments.cnpjCheckDigits(rng.digits(8) + "0001");
    }

    /** A valid EAN-13 with Brazil's prefix (789) drawn from {@code rng}. */
    static String randomEan(SeedRng rng) {
        return BrDocuments.ean13CheckDigit("789" + rng.digits(9));
    }
}
