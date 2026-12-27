package br.com.wdc.petshop.domain.campaign;

import java.util.List;
import java.util.function.Supplier;

import br.com.wdc.petshop.domain.customer.CustomerSituation;

/**
 * A campaign's audience, from its filter: {@code key=value;key=value} text with the keys {@code species} (a species'
 * id: {@code dog}, {@code cat}, ...), {@code unit} (a unit's id), {@code marketing} ({@code 1}: only those who opted
 * in) and {@code situation} ({@code active}, {@code inactive}, {@code debtor}). An unknown key, or a value it does not
 * take, is ignored.
 *
 * @param species   {@code null}: any
 * @param unitId    {@code null}: any
 * @param marketing {@code null} or {@code false}: whether or not they opted in
 * @param situation {@code null}: any
 */
public record CampaignAudience(String species, Long unitId, Boolean marketing, CustomerSituation situation) {

    /** The audience of {@code filter}. */
    public static CampaignAudience parse(String filter) {
        String species = null;
        Long unitId = null;
        Boolean marketing = null;
        CustomerSituation situation = null;
        for (var part : (filter == null ? "" : filter).split(";")) {
            var pair = part.split("=", -1);
            var key = pair[0].trim();
            var value = pair.length > 1 ? pair[1].trim() : "";
            if (value.isEmpty()) {
                continue;
            }
            switch (key) {
            case "species" -> species = value;
            case "unit" -> {
                if (value.matches("\\d+")) {
                    unitId = Long.valueOf(value);
                }
            }
            case "marketing" -> marketing = "1".equals(value);
            case "situation" -> {
                for (var candidate : CustomerSituation.values()) {
                    if (candidate.name()
                            .equalsIgnoreCase(value)) {
                        situation = candidate;
                    }
                }
            }
            default -> {
                // an unknown key is ignored
            }
            }
        }
        return new CampaignAudience(species, unitId, marketing, situation);
    }

    /**
     * Whether a customer is in the audience: of {@code unitId}, who opted in or not ({@code marketing}), with pets of
     * {@code petSpecies}; the situation is asked only when the audience has one.
     */
    public boolean includes(long unitId, boolean marketing, List<String> petSpecies,
            Supplier<CustomerSituation> situation) {
        if (this.unitId != null && unitId != this.unitId) {
            return false;
        }
        if (Boolean.TRUE.equals(this.marketing) && !marketing) {
            return false;
        }
        if (this.species != null && !petSpecies.contains(this.species)) {
            return false;
        }
        return this.situation == null || situation.get() == this.situation;
    }
}
