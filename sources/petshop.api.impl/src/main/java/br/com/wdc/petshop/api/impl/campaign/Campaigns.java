package br.com.wdc.petshop.api.impl.campaign;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.BiFunction;

import br.com.wdc.framework.api.ApiException;
import br.com.wdc.framework.domain.projection.ProjectionValues;
import br.com.wdc.petshop.api.campaign.CampaignStructs;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignFields;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignRow;
import br.com.wdc.petshop.api.campaign.CampaignStructs.CampaignSummary;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.pet.NoteHtml;
import br.com.wdc.petshop.domain.PetshopAmbient;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.campaign.CampaignRecipient;
import br.com.wdc.petshop.domain.campaign.CampaignRepository;
import br.com.wdc.petshop.domain.campaign.CampaignStatus;
import br.com.wdc.petshop.domain.customer.Customer;
import br.com.wdc.petshop.domain.customer.CustomerCriteria;
import br.com.wdc.petshop.domain.customer.CustomerRepository;
import br.com.wdc.petshop.domain.customer.CustomerSituation;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordRepository;
import br.com.wdc.petshop.domain.pet.Pet;
import br.com.wdc.petshop.domain.pet.PetCriteria;
import br.com.wdc.petshop.domain.pet.PetRepository;

/**
 * A campaign as the actions of the subject {@code campaign} read and write it, as the TypeScript pet shop's
 * {@code campaign_mapping}: its projections and rows, what a save writes, and an audience's customers.
 */
final class Campaigns {

    static final int BLOCK = 1000;

    static final int MIN_TITLE = 3;

    static final int MAX_TITLE = 120;

    static final int MAX_HTML = 200_000;

    static final int MAX_AUDIENCE = 200;

    private Campaigns() {
    }

    /** The fields a row reads: the content, the banner's file, the recipients' count. */
    static Campaign projection(boolean withHtml) {
        var pv = ProjectionValues.INSTANCE;
        var campaign = new Campaign().withId(pv.i64)
                .withTitle(pv.str)
                .withAudienceFilter(pv.str)
                .withStatus(CampaignStatus.DRAFT)
                .withRecipientCount(pv.i32)
                .withBanner(new FileRecord().withId(pv.i64)
                        .withName(pv.str)
                        .withType(pv.str)
                        .withSize(pv.i32));
        return withHtml ? campaign.withHtml(pv.str) : campaign;
    }

    /** What a write compares: the scalars, the banner's key and the recipients. */
    static Campaign recordProjection() {
        var pv = ProjectionValues.INSTANCE;
        return new Campaign().withId(pv.i64)
                .withTitle(pv.str)
                .withHtml(pv.str)
                .withAudienceFilter(pv.str)
                .withStatus(CampaignStatus.DRAFT)
                .withBanner(new FileRecord().withId(pv.i64))
                .withRecipients(pv.singletonList(new CampaignRecipient().withCustomer(new Customer().withId(pv.i64)),
                        null));
    }

    static FileSummary bannerOf(Campaign campaign) {
        var banner = campaign.banner();
        return banner == null || banner.id() == null ? null
                : new FileSummary(banner.id(), banner.name(), banner.type(), banner.size());
    }

    static CampaignSummary summaryOf(Campaign campaign) {
        return new CampaignSummary(campaign.id(), campaign.title(), campaign.status()
                .name(), campaign.audienceFilter(), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }

    static CampaignRow rowOf(Campaign campaign) {
        return new CampaignRow(campaign.id(), campaign.title(), campaign.html(), campaign.status()
                .name(), campaign.audienceFilter(), campaign.recipientCount() == null ? 0 : campaign.recipientCount(),
                bannerOf(campaign));
    }

    /** The campaign's row; {@code CAMPAIGN_NOT_FOUND} when there is none. */
    static CampaignRow row(Long campaignId, PetshopAmbient ambient) {
        var campaign = campaignId == null ? null
                : CampaignRepository.BEAN.get()
                        .with(ambient)
                        .fetchById(campaignId, projection(true));
        if (campaign == null) {
            throw new ApiException(CampaignStructs.Error.CAMPAIGN_NOT_FOUND);
        }
        return rowOf(campaign);
    }

    /** What a save writes into {@code into}: checked, the e-mail sanitized, the recipients fixed when scheduled. */
    static Campaign read(CampaignFields fields, Campaign into, PetshopAmbient ambient) {
        if (fields == null) {
            throw new ApiException(CampaignStructs.Error.INVALID_TITLE);
        }
        var title = fields.title() == null ? "" : fields.title()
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
        var audience = fields.audienceFilter() == null ? "" : fields.audienceFilter()
                .strip();
        if (html.length() > MAX_HTML || audience.length() > MAX_AUDIENCE) {
            throw new ApiException(CampaignStructs.Error.INVALID_CONTENT);
        }
        if (fields.bannerId() != null && FileRecordRepository.BEAN.get()
                .fetchById(fields.bannerId(), new FileRecord().withId(ProjectionValues.INSTANCE.i64)) == null) {
            throw new ApiException(CampaignStructs.Error.BANNER_MISSING);
        }
        var recipients = new ArrayList<CampaignRecipient>();
        if (status != CampaignStatus.DRAFT) {
            for (var id : audienceOf(audience, ambient)) {
                recipients.add(new CampaignRecipient().withCustomer(new Customer().withId(id)));
            }
        }
        return into.withTitle(title)
                .withHtml(NoteHtml.sanitized(html))
                .withAudienceFilter(audience)
                .withStatus(status)
                .withBanner(new FileRecord().withId(fields.bannerId()))
                .withRecipients(recipients);
    }

    /** An audience, read: unknown keys and values left out. */
    record Audience(String species, Long unitId, boolean marketing, CustomerSituation situation) {

        static Audience of(String filter) {
            String species = null;
            Long unitId = null;
            var marketing = false;
            CustomerSituation situation = null;
            for (var part : (filter == null ? "" : filter).split(";")) {
                var pair = part.split("=", 2);
                if (pair.length < 2 || pair[1].isBlank()) {
                    continue;
                }
                var key = pair[0].trim();
                var value = pair[1].trim();
                switch (key) {
                case "species" -> species = CampaignStructs.SPECIES.contains(value) ? value : species;
                case "unit" -> unitId = value.matches("\\d{1,6}") ? Long.valueOf(value) : unitId;
                case "marketing" -> marketing = "1".equals(value);
                case "situation" -> {
                    var upper = value.toUpperCase(java.util.Locale.ROOT);
                    situation = CampaignStructs.SITUATIONS.contains(upper) ? CustomerSituation.valueOf(upper)
                            : situation;
                }
                default -> {
                }
                }
            }
            return new Audience(species, unitId, marketing, situation);
        }
    }

    /** The keys of the customers an audience reaches, by key. */
    static List<Long> audienceOf(String filter, PetshopAmbient ambient) {
        var audience = Audience.of(filter);
        var pv = ProjectionValues.INSTANCE;
        var criteria = new CustomerCriteria().withUnitId(audience.unitId())
                .withSituation(audience.situation());
        if (audience.marketing()) {
            criteria.withMarketing(true);
        }
        var customers = CustomerRepository.BEAN.get()
                .with(ambient);
        var ids = all((offset, limit) -> customers.fetch(criteria.withProjection(new Customer().withId(pv.i64)),
                offset, limit)).stream()
                .map(Customer::id)
                .toList();
        if (audience.species() == null) {
            return ids;
        }
        var owners = new HashSet<Long>();
        var pets = PetRepository.BEAN.get()
                .with(ambient);
        all((offset, limit) -> pets.fetch(new PetCriteria().withSpeciesId(audience.species())
                .withProjection(new Pet().withId(pv.i64)
                        .withCustomer(new Customer().withId(pv.i64))), offset, limit))
                .forEach(pet -> owners.add(pet.customer()
                        .id()));
        return ids.stream()
                .filter(owners::contains)
                .toList();
    }

    static <E> List<E> all(BiFunction<Integer, Integer, List<E>> fetch) {
        var rows = new ArrayList<E>();
        for (var offset = 0;; offset += BLOCK) {
            var block = fetch.apply(offset, BLOCK);
            rows.addAll(block);
            if (block.size() < BLOCK) {
                return rows;
            }
        }
    }
}
