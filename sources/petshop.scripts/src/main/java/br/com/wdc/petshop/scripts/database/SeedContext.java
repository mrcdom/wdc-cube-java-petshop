package br.com.wdc.petshop.scripts.database;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * What every part of the seed receives (the TypeScript seed's {@code context.ts}): the anchor, the database's "today";
 * the generated period; one generator per domain.
 *
 * @param anchor the database's today
 * @param now    the anchor at 11:00: the day has begun, and there are still free slots
 * @param first  the first generated day, 182 days before the anchor
 * @param last   the last day of the schedule, 31 days after it
 */
record SeedContext(LocalDate anchor, LocalDateTime now, LocalDate first, LocalDate last, String seed) {

    /** The demonstration's seed. */
    static final String SEED = "patas-e-cia";

    /** The generation's version, the TypeScript seed's: a database of another version is loaded again. */
    static final int SEED_VERSION = 9;

    static SeedContext of(LocalDate anchor) {
        return new SeedContext(anchor, anchor.atTime(LocalTime.of(11, 0)), anchor.minusDays(182),
                anchor.plusDays(31), SEED);
    }

    /** The generator of a domain ({@code tutores}, {@code pets}, ...). */
    SeedRng rng(String domain) {
        return new SeedRng(this.seed + ":" + domain);
    }
}
