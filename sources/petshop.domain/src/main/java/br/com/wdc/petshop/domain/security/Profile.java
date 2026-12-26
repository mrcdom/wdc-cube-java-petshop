package br.com.wdc.petshop.domain.security;

import java.util.Locale;

/**
 * What a member of the staff does, and so what they may do: each user has one, and their session carries it as its
 * only role (framework ADR 0050). The sections of the store each profile reaches are the presentation's
 * ({@code Sections}); an action for some profiles declares them and checks them in its implementation.
 */
public enum Profile {

    /** Runs a unit, or several: every section. */
    MANAGER,
    /** The front desk: the schedule, customers and pets, the point of sale and the sales. */
    RECEPTIONIST,
    /** Consultations and vaccines: the schedule, customers and pets, the medical records. */
    VETERINARIAN,
    /** Bath and grooming: the schedule and the pets. */
    GROOMER,
    /** The point of sale, the sales and the cash register. */
    CASHIER;

    /** The profile a role names; {@code null} for none, or for a name that is no profile. */
    public static Profile of(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        try {
            return valueOf(role.trim()
                    .toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
    }
}
