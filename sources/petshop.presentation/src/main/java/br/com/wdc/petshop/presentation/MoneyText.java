package br.com.wdc.petshop.presentation;

/**
 * An amount typed in reais (the payment, the cash register): the field's mask gives {@code 1234.56}; typed by hand it
 * may come as {@code 1.234,56} or {@code R$ 12,5}. As the TypeScript pet shop's money-text reads it.
 */
public final class MoneyText {

    private MoneyText() {
    }

    /** The cents of the text; {@code null} when it is no amount. Negatives are not taken. */
    public static Integer centsOf(String text) {
        var clean = (text == null ? "" : text).replaceAll("[^\\d.,]", "");
        if (!clean.matches(".*\\d.*")) {
            return null;
        }
        var normalized = clean.contains(",") ? clean.replace(".", "")
                .replace(',', '.') : clean;
        if (!normalized.matches("\\d*(\\.\\d*)?") || normalized.length() > 15) {
            return null;
        }
        var value = Double.parseDouble(normalized.startsWith(".") ? "0" + normalized : normalized);
        return (int) Math.round(value * 100);
    }
}
