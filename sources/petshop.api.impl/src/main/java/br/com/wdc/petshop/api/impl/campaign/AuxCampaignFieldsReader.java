package br.com.wdc.petshop.api.impl.campaign;

import java.util.ArrayList;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.impl.pet.AuxNoteHtml;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;

/**
 * What a campaign's save writes, read from what was sent: checked, the e-mail sanitized, the banner's file there, and
 * the recipients fixed when it is scheduled (none for a draft).
 */
final class AuxCampaignFieldsReader {

    static final int MIN_TITLE = 3;

    static final int MAX_TITLE = 120;

    static final int MAX_HTML = 200_000;

    private final FileRecordRepository files = FileRecordRepository.BEAN.get();

    private final AuxAudienceResolver audiences;

    AuxCampaignFieldsReader(PetshopAmbient ambient) {
        this.audiences = new AuxAudienceResolver(ambient);
    }

    /** Every field, written into {@code into}. */
    Campaign read(CampaignFields fields, Campaign into) {
        if (fields == null) {
            throw new ApiException(CampaignStructs.Error.INVALID_TITLE);
        }
        var title = fields.title() == null ? ""
                : fields.title()
                        .strip();
        if (title.length() < MIN_TITLE || title.length() > MAX_TITLE) {
            throw new ApiException(CampaignStructs.Error.INVALID_TITLE);
        }
        CampaignStatus status;
        try {
            status = fields.status() == null ? CampaignStatus.DRAFT : CampaignStatus.valueOf(fields.status());
        } catch (IllegalArgumentException wrong) {
            throw new ApiException(CampaignStructs.Error.INVALID_STATUS);
        }
        if (status == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.INVALID_STATUS);
        }
        var html = fields.html() == null ? "" : fields.html();
        var audience = fields.audienceFilter() == null ? ""
                : fields.audienceFilter()
                        .strip();
        if (html.length() > MAX_HTML || audience.length() > AuxAudienceResolver.MAX_FILTER) {
            throw new ApiException(CampaignStructs.Error.INVALID_CONTENT);
        }
        if (fields.bannerId() != null && this.files.fetchById(fields.bannerId(), new FileRecord().withId(
                ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CampaignStructs.Error.BANNER_MISSING);
        }
        var recipients = new ArrayList<CampaignRecipient>();
        if (status != CampaignStatus.DRAFT) {
            for (var id : this.audiences.customersOf(audience)) {
                recipients.add(new CampaignRecipient().withCustomer(new Customer().withId(id)));
            }
        }
        return into.withTitle(title)
                .withHtml(AuxNoteHtml.sanitized(html))
                .withAudienceFilter(audience)
                .withStatus(status)
                .withBanner(new FileRecord().withId(fields.bannerId()))
                .withRecipients(recipients);
    }
}
