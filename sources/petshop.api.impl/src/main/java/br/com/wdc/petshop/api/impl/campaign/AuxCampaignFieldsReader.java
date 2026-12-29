package br.com.wdc.petshop.api.impl.campaign;


import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.impl.Codes;
import br.com.wdc.petshop.api.impl.pet.AuxNoteHtml;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignAudience;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;

/**
 * What a campaign's save writes, read from what was sent: checked, the e-mail sanitized, the audience one the pet
 * shop has, the banner's file there. The recipients are not read here: {@link #writeRecipients} writes them in the
 * database once the campaign is saved.
 */
final class AuxCampaignFieldsReader {

    static final int MIN_TITLE = 3;

    static final int MAX_TITLE = 120;

    static final int MAX_HTML = 200_000;

    private final FileRecordRepository files = FileRecordRepository.BEAN.get();

    private final AuxAudienceReader audiences = new AuxAudienceReader();

    private final CampaignRepository campaigns;

    AuxCampaignFieldsReader(PetshopAmbient ambient) {
        this.campaigns = CampaignRepository.BEAN.get()
                .with(ambient);
    }

    /** The recipients of a campaign saved: its audience's customers when it is scheduled, none for a draft. */
    void writeRecipients(Campaign saved) {
        this.campaigns.writeRecipients(saved.id(), saved.status() == CampaignStatus.DRAFT ? null
                : CampaignAudience.of(saved)
                        .customers());
    }

    /**
     * Every field, written into {@code into}; {@code keptBanner}: the banner's key the campaign has (none for a new one),
     * taken again even when it names no file (the demonstration's, drawn). Any other key names a file there is.
     */
    Campaign read(CampaignFields fields, Campaign into, Long keptBanner) {
        if (fields == null) {
            throw new ApiException(CampaignStructs.Error.INVALID_TITLE);
        }
        var title = fields.title() == null ? ""
                : fields.title()
                        .strip();
        if (title.length() < MIN_TITLE || title.length() > MAX_TITLE) {
            throw new ApiException(CampaignStructs.Error.INVALID_TITLE);
        }
        var status = fields.status() == null ? CampaignStatus.DRAFT : Codes.as(CampaignStatus.class, fields.status());
        if (status == CampaignStatus.SENT) {
            throw new ApiException(CampaignStructs.Error.INVALID_STATUS);
        }
        var html = fields.html() == null ? "" : fields.html();
        if (html.length() > MAX_HTML) {
            throw new ApiException(CampaignStructs.Error.INVALID_CONTENT);
        }
        var audience = this.audiences.read(fields.audience());
        if (fields.bannerId() != null && !fields.bannerId()
                .equals(keptBanner) && this.files.fetchById(fields.bannerId(), new FileRecord().withId(
                ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CampaignStructs.Error.BANNER_MISSING);
        }
        return audience.applyTo(into)
                .withTitle(title)
                .withHtml(AuxNoteHtml.sanitized(html))
                .withStatus(status)
                .withBanner(new FileRecord().withId(fields.bannerId()));
    }
}
