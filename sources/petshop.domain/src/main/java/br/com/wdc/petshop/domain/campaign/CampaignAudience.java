package br.com.wdc.petshop.domain.campaign;

import java.util.List;
import java.util.function.Supplier;

import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * Who a campaign goes to: a selection of the customers, each part narrowing it, none of them set reaching every one.
 * A campaign keeps it in its {@code audience*} fields ({@link #of}, {@link #applyTo}); the customers it reaches are a
 * criterion over them ({@link #customers}).
 *
 * @param speciesId of the customers with a pet of this species; {@code null}: of any
 * @param unitId    of the customers of this unit; {@code null}: of any
 * @param marketing only of the customers who opted in to the e-mails
 * @param situation of the customers in this situation on the day it is worked out; {@code null}: in any
 */
public record CampaignAudience(String speciesId, Long unitId, boolean marketing, CustomerSituation situation) {

    /** Every customer. */
    public static final CampaignAudience EVERYONE = new CampaignAudience(null, null, false, null);

    /** The audience a campaign keeps; {@link #EVERYONE} when none of its parts was read. */
    public static CampaignAudience of(Campaign campaign) {
        var species = campaign.audienceSpecies();
        var unit = campaign.audienceUnit();
        var marketing = Boolean.TRUE.equals(campaign.audienceMarketing());
        return new CampaignAudience(species == null ? null : species.id(), unit == null ? null : unit.id(), marketing,
                campaign.audienceSituation());
    }

    /** Written into the campaign's {@code audience*} fields; answers the campaign. */
    public Campaign applyTo(Campaign campaign) {
        return campaign.withAudienceSpecies(this.speciesId == null ? null : new Species().withId(this.speciesId))
                .withAudienceUnit(this.unitId == null ? null : new Unit().withId(this.unitId))
                .withAudienceMarketing(this.marketing)
                .withAudienceSituation(this.situation);
    }

    /** The customers it reaches, as a criterion over them. */
    public CustomerCriteria customers() {
        var criteria = new CustomerCriteria()
                .withUnitId(this.unitId)
                .withSituation(this.situation)
                .withPetSpeciesId(this.speciesId);
        return this.marketing ? criteria.withMarketing(true) : criteria;
    }

    /**
     * Whether a customer is in it, over the customer's own values: what {@link #customers} asks of the database, for
     * the customers the database does not have yet (the seed's). The situation is asked only when the audience has
     * one.
     */
    public boolean includes(long unitId, boolean marketing, List<String> petSpecies,
            Supplier<CustomerSituation> situation) {
        if (this.unitId != null && unitId != this.unitId) {
            return false;
        }
        if (this.marketing && !marketing) {
            return false;
        }
        if (this.speciesId != null && !petSpecies.contains(this.speciesId)) {
            return false;
        }
        return this.situation == null || situation.get() == this.situation;
    }
}
