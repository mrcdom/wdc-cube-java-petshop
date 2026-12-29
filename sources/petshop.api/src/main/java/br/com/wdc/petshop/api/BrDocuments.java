package br.com.wdc.petshop.api;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The Brazilian documents and contacts as the pet shop takes them, one rule for the screens, the actions and the seed:
 * a CPF, a CNPJ (numeric or, since July 2026, alphanumeric: IN RFB 2.229/2024), an EAN-13, a phone, a CEP and an
 * e-mail. Each has its reading of a text ({@code cnpjOf(...)}: what an action takes, the punctuation off), what a field
 * keeps of the keystrokes ({@code cnpj(...)}: the same, cut to the length) and its check ({@code validCnpj}); the check
 * digits are computed once ({@code cnpjCheckDigits(...)}), and the seed draws by them.
 */
public final class BrDocuments {

    /** The length of a CPF, of a CNPJ, of a CEP. */
    public static final int CPF_LENGTH = 11;
    public static final int CNPJ_LENGTH = 14;
    public static final int CEP_LENGTH = 8;

    /** The most digits a phone has: the area code and nine digits. */
    public static final int PHONE_MAX = 11;

    private static final Pattern NOT_DIGIT = Pattern.compile("\\D");

    private static final Pattern NOT_CNPJ = Pattern.compile("[^0-9A-Z]");

    /** A CNPJ: twelve letters or digits, then two check digits. */
    private static final Pattern CNPJ = Pattern.compile("[0-9A-Z]{12}\\d{2}");

    private static final Pattern EAN13 = Pattern.compile("\\d{13}");

    private static final int[] CNPJ_WEIGHTS = { 6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2 };

    private BrDocuments() {
    }

    /** The digits of a text; empty for none. */
    public static String digits(String text) {
        return text == null ? ""
                : NOT_DIGIT.matcher(text)
                        .replaceAll("");
    }

    // :: CPF

    /** What a CPF field keeps of what was typed: its digits, at most 11. */
    public static String cpf(String typed) {
        return cut(digits(typed), CPF_LENGTH);
    }

    /** A CPF with its two check digits right: 11 digits, not all the same. */
    public static boolean validCpf(String cpf) {
        return cpf != null && cpf.length() == CPF_LENGTH && digits(cpf).equals(cpf) && !same(cpf)
                && cpf.equals(cpfCheckDigits(cpf.substring(0, 9)));
    }

    /** The CPF of 9 digits with its two check digits (mod 11). */
    public static String cpfCheckDigits(String base) {
        var cpf = new StringBuilder(base);
        for (var length = 9; length <= 10; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (cpf.charAt(i) - '0') * (length + 1 - i);
            }
            var rest = sum * 10 % 11;
            cpf.append(rest == 10 ? 0 : rest);
        }
        return cpf.toString();
    }

    // :: CNPJ

    /** A CNPJ's letters, in capitals, and digits: the punctuation off; empty for none. */
    public static String cnpjOf(String text) {
        return text == null ? ""
                : NOT_CNPJ.matcher(text.toUpperCase(Locale.ROOT))
                        .replaceAll("");
    }

    /** What a CNPJ field keeps of what was typed: {@link #cnpjOf}, at most 14. */
    public static String cnpj(String typed) {
        return cut(cnpjOf(typed), CNPJ_LENGTH);
    }

    /**
     * A CNPJ with its two check digits right: twelve letters or digits, two digits, not all the same. A character
     * counts for its code less 48 ({@code '0'} is 0, {@code 'A'} is 17), as the Receita Federal reads the alphanumeric
     * one; a numeric CNPJ is read as always.
     */
    public static boolean validCnpj(String cnpj) {
        return cnpj != null && CNPJ.matcher(cnpj)
                .matches() && !same(cnpj) && cnpj.equals(cnpjCheckDigits(cnpj.substring(0, 12)));
    }

    /** The CNPJ of 12 letters or digits with its two check digits (mod 11). */
    public static String cnpjCheckDigits(String base) {
        var cnpj = new StringBuilder(base);
        for (var length = 12; length <= 13; length++) {
            var sum = 0;
            for (var i = 0; i < length; i++) {
                sum += (cnpj.charAt(i) - '0') * CNPJ_WEIGHTS[CNPJ_WEIGHTS.length - length + i];
            }
            var rest = sum % 11;
            cnpj.append(rest < 2 ? 0 : 11 - rest);
        }
        return cnpj.toString();
    }

    // :: EAN-13

    /** An EAN-13 whose check digit holds. */
    public static boolean validEan13(String ean) {
        return ean != null && EAN13.matcher(ean)
                .matches() && ean.equals(ean13CheckDigit(ean.substring(0, 12)));
    }

    /** The EAN-13 of 12 digits with its check digit. */
    public static String ean13CheckDigit(String base) {
        var sum = 0;
        for (var i = 0; i < 12; i++) {
            sum += (base.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return base + (10 - sum % 10) % 10;
    }

    // :: Phone, CEP, e-mail

    /** A phone's digits without the country's code ({@code +55 11 98765-4321} is {@code 11987654321}). */
    public static String phoneOf(String text) {
        var digits = digits(text);
        return digits.length() > PHONE_MAX && digits.startsWith("55") ? digits.substring(2) : digits;
    }

    /** What a phone field keeps of what was typed: {@link #phoneOf}, at most 11. */
    public static String phone(String typed) {
        return cut(phoneOf(typed), PHONE_MAX);
    }

    /** A phone: the area code and 8 digits (a landline) or 9 (a mobile). */
    public static boolean validPhone(String phone) {
        return phone != null && (phone.length() == 10 || phone.length() == PHONE_MAX) && digits(phone).equals(phone);
    }

    /** What a CEP field keeps of what was typed: its digits, at most 8. */
    public static String cep(String typed) {
        return cut(digits(typed), CEP_LENGTH);
    }

    /** A CEP: 8 digits. */
    public static boolean validCep(String cep) {
        return cep != null && cep.length() == CEP_LENGTH && digits(cep).equals(cep);
    }

    /** An e-mail in its form (whether it exists is the mail's to say). */
    public static boolean validEmail(String email) {
        // something, one at sign, a domain with a dot inside it; no space (read once, with no backtracking)
        if (email == null || email.chars()
                .anyMatch(Character::isWhitespace)) {
            return false;
        }
        var at = email.indexOf('@');
        if (at <= 0 || at != email.lastIndexOf('@')) {
            return false;
        }
        var dot = email.indexOf('.', at + 2);
        return dot > 0 && dot < email.length() - 1;
    }

    private static boolean same(String text) {
        return text.chars()
                .allMatch(c -> c == text.charAt(0));
    }

    private static String cut(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }
}
