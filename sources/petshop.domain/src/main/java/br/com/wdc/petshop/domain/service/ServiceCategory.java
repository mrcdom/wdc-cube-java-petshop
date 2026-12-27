package br.com.wdc.petshop.domain.service;

import br.com.wdc.petshop.domain.security.Profile;

/** The services' categories, the schedule's "type": each one's color on the schedule, and who handles it. */
public enum ServiceCategory {
    BATH("#4f9bd9", Profile.GROOMER),
    GROOMING("#8c6bc8", Profile.GROOMER),
    BATH_GROOMING("#3bb3a0", Profile.GROOMER),
    BEAUTY_CARE("#e07bb0", Profile.GROOMER),
    CONSULTATION("#e0803a", Profile.VETERINARIAN),
    VACCINATION("#d9534f", Profile.VETERINARIAN),
    BOARDING("#8aa83b", Profile.RECEPTIONIST);

    private final String color;

    private final Profile handledBy;

    ServiceCategory(String color, Profile handledBy) {
        this.color = color;
        this.handledBy = handledBy;
    }

    public String color() {
        return this.color;
    }

    /** The profile that handles it. */
    public Profile handledBy() {
        return this.handledBy;
    }
}
