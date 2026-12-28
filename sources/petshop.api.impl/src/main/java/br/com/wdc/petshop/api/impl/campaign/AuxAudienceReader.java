package br.com.wdc.petshop.api.impl.campaign;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs.Audience;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.unit.Unit;
import br.com.wdc.petshop.domain.unit.UnitRepository;

/**
 * An audience sent, read into the domain's: a species of the vocabulary ({@link CampaignStructs#SPECIES}), a unit the
 * pet shop has; anything else refused ({@code INVALID_AUDIENCE}), none of it left out unsaid.
 */
final class AuxAudienceReader {

    private final UnitRepository units = UnitRepository.BEAN.get();

    /** The audience; {@code null}: every customer. */
    CampaignAudience read(Audience sent) {
        if (sent == null) {
            return CampaignAudience.EVERYONE;
        }
        var species = sent.speciesId();
        if (species != null && !CampaignStructs.SPECIES.contains(species)) {
            throw new ApiException(CampaignStructs.Error.INVALID_AUDIENCE);
        }
        var unitId = sent.unitId();
        if (unitId != null && this.units.fetchById(unitId, new Unit().withId(ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CampaignStructs.Error.INVALID_AUDIENCE);
        }
        return new CampaignAudience(species, unitId, Boolean.TRUE.equals(sent.marketing()), Codes.as(
                CustomerSituation.class, sent.situation()));
    }
}
