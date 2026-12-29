package br.com.wdc.petshop.domain.campaign;

import java.util.concurrent.atomic.AtomicReference;

import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.framework.domain.repository.Repository;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.AmbientRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.species.Species;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * The campaigns. The title and the content are translated. The recipients are owned: an insert writes them, an update
 * rewrites them when projected and changed, {@link #writeRecipients} writes an audience's in the database, a delete
 * takes them along. The recipient count is derived (read-only). By
 * key. A delete needs a criterion; whether a sent campaign may go is the caller's rule.
 */
public interface CampaignRepository
        extends Repository<Campaign, CampaignCriteria, Long>, AmbientRepository<CampaignRepository> {

    AtomicReference<CampaignRepository> BEAN = new AtomicReference<>();

    @Override
    default Campaign newProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Campaign()
                .withId(pv.i64)
                .withTitle(pv.str)
                .withHtml(pv.str)
                .withBanner(new FileRecord().withId(pv.i64))
                .withAudienceSpecies(new Species().withId(pv.str))
                .withAudienceUnit(new Unit().withId(pv.i64))
                .withAudienceMarketing(pv.bool)
                .withAudienceSituation(CustomerSituation.ACTIVE)
                .withStatus(CampaignStatus.DRAFT);
    }

    /**
     * Writes the campaign's recipients again, in the database: the customers {@code audience} picks, by key; none for
     * {@code null}. Answers how many it has.
     */
    int writeRecipients(long campaignId, CustomerCriteria audience);

    @Override
    default Campaign fetchById(Long campaignId, Campaign projection) {
        if (campaignId == null) {
            return null;
        }
        var found = fetch(new CampaignCriteria()
                .withCampaignId(campaignId)
                .withProjection(projection != null ? projection : newProjection()), 0, 1);
        return found.isEmpty() ? null : found.get(0);
    }
}
