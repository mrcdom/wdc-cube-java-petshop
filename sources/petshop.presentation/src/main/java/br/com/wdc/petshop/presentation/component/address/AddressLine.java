package br.com.wdc.petshop.presentation.component.address;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * The address as the registration keeps it, in one line: {@code Rua, 123, apto 4 — Bairro}. Reading it into its parts
 * and writing them back live here, in a single place.
 *
 * @param street     the street
 * @param number     the number
 * @param complement the rest of the line before the district ({@code apto 4})
 * @param district   the district
 */
public record AddressLine(String street, String number, String complement, String district) {

    private static final String SEPARATOR = " — ";

    /** The parts of {@code line}; what does not follow the shape goes to the street. */
    public static AddressLine parse(String line) {
        var text = line == null ? "" : line;
        var cut = text.indexOf(SEPARATOR);
        var left = cut < 0 ? text : text.substring(0, cut);
        var district = cut < 0 ? ""
                : text.substring(cut + SEPARATOR.length())
                        .trim();
        var parts = Arrays.stream(left.split(",", -1))
                .map(String::trim)
                .toList();
        var street = parts.isEmpty() ? "" : parts.get(0);
        var number = parts.size() > 1 ? parts.get(1) : "";
        var complement = parts.size() > 2 ? String.join(", ", parts.subList(2, parts.size())) : "";
        return new AddressLine(street, number, complement, district);
    }

    /** The registration's line: the empty parts left out. */
    public String compose() {
        var left = new ArrayList<String>();
        for (var part : new String[] { this.street, this.number, this.complement }) {
            var trimmed = part == null ? "" : part.trim();
            if (!trimmed.isEmpty()) {
                left.add(trimmed);
            }
        }
        var joined = String.join(", ", left);
        var district = this.district == null ? "" : this.district.trim();
        return district.isEmpty() ? joined : joined + SEPARATOR + district;
    }
}
