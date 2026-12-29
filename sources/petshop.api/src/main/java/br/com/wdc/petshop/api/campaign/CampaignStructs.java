package br.com.wdc.petshop.api.campaign;

import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.customer.CustomerStructs.CustomerSituation;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code campaign} uses: who writes campaigns, the audience's vocabulary, the
 * errors, an audience, a campaign's row and what a save writes.
 */
public final class CampaignStructs {

    /** Who writes campaigns. */
    public static final Set<Profile> WRITERS = Set.of(Profile.MANAGER);

    /** The most customers an audience's sample brings. */
    public static final int SAMPLE = 50;

    private CampaignStructs() {
    }

    /** Where a campaign is. */
    @Schema(description = "Where a campaign is")
    public enum CampaignStatus {

        /** Being written: no recipients yet. */
        DRAFT,

        /** To go out: its recipients fixed. */
        SCHEDULED,

        /** Gone out: it changes no more. */
        SENT;

        public static final JsonCodec<CampaignStatus> CODEC = Codecs.enumOf(CampaignStatus::valueOf);

        public static final ParamType<CampaignStatus> PARAM = ParamType.enumOf(values(), CampaignStatus::valueOf);
    }

    /** The failures of the subject {@code campaign}. */
    public enum Error implements ApiError {

        /** No such campaign. */
        CAMPAIGN_NOT_FOUND(404, "No such campaign."),

        /** Changing a sent campaign. */
        SENT_READ_ONLY(409, "A sent campaign does not change."),

        /** Deleting a sent campaign. */
        SENT_DELETE(409, "A sent campaign stays."),

        /** A title missing, too short or too long. */
        INVALID_TITLE(400, "A title has 3 to 120 letters."),

        /** A status a save does not take. */
        INVALID_STATUS(400, "A campaign is saved as DRAFT or SCHEDULED."),

        /** An e-mail over its length. */
        INVALID_CONTENT(400, "The e-mail is too long."),

        /** An audience of a species, a unit or a situation the pet shop does not have. */
        INVALID_AUDIENCE(400, "No such species, unit or situation for an audience."),

        /** A banner that is no stored file. */
        BANNER_MISSING(400, "No such banner.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "campaign";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }

    /**
     * Who a campaign goes to: the customers each part narrows it to; none set, every customer
     *
     * @param speciesId of the customers with a pet of this species (SpeciesQuery); null: of any
     * @param unitId of the customers of this unit; null: of any
     * @param marketing only of the customers who opted in to the e-mails
     * @param situation of the customers in this situation on the day it is worked out; null: in any
     */
    @Schema(description = "Who a campaign goes to: the customers each part narrows it to; none set, every customer")
    public record Audience(
            @Schema(description = "Of the customers with a pet of this species (SpeciesQuery); null: of any") String speciesId,
            @Schema(description = "Of the customers of this unit; null: of any") Long unitId,
            @Schema(description = "Only of the customers who opted in to the e-mails") Boolean marketing,
            @Schema(description = "Of the customers in this situation on the day it is worked out; null: in any")
                    CustomerSituation situation) {

        /** Every customer. */
        public static final Audience EVERYONE = new Audience(null, null, false, null);

        public static final JsonCodec<Audience> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Audience value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("speciesId");
                Codecs.STRING.write(out, value.speciesId);
                out.name("unitId");
                Codecs.LONG.write(out, value.unitId);
                out.name("marketing");
                Codecs.BOOLEAN.write(out, value.marketing);
                out.name("situation");
                CustomerSituation.CODEC.write(out, value.situation);
                out.endObject();
            }

            @Override
            public Audience read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String speciesId = null;
                Long unitId = null;
                Boolean marketing = null;
                CustomerSituation situation = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "speciesId" -> speciesId = Codecs.STRING.read(in);
                    case "unitId" -> unitId = Codecs.LONG.read(in);
                    case "marketing" -> marketing = Codecs.BOOLEAN.read(in);
                    case "situation" -> situation = CustomerSituation.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Audience(speciesId, unitId, marketing, situation);
            }
        };
    }

    /**
     * A campaign of the list
     *
     * @param id the campaign's key
     * @param title its title, in the request's language
     * @param status where it is
     * @param audience its audience
     * @param recipientCount its recipients, fixed once scheduled; 0 for a draft
     * @param bannerId its banner's key; null for none
     * @param banner its banner's file; null for none, or when the key names no file (the demonstration's: drawn)
     */
    @Schema(description = "A campaign of the list")
    public record CampaignSummary(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "Where it is") CampaignStatus status,
            @Schema(description = "Its audience") Audience audience,
            @Schema(description = "Its recipients, fixed once scheduled; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner's key; null for none") Long bannerId,
            @Schema(description = "Its banner's file; null for none, or when the key names no file") FileSummary banner) {

        public static final JsonCodec<CampaignSummary> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CampaignSummary value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("title");
                Codecs.STRING.write(out, value.title);
                out.name("status");
                CampaignStatus.CODEC.write(out, value.status);
                out.name("audience");
                Audience.CODEC.write(out, value.audience);
                out.name("recipientCount");
                Codecs.INT.write(out, value.recipientCount);
                out.name("bannerId");
                Codecs.LONG.write(out, value.bannerId);
                out.name("banner");
                FileSummary.CODEC.write(out, value.banner);
                out.endObject();
            }

            @Override
            public CampaignSummary read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String title = null;
                CampaignStatus status = null;
                Audience audience = null;
                Integer recipientCount = null;
                Long bannerId = null;
                FileSummary banner = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "title" -> title = Codecs.STRING.read(in);
                    case "status" -> status = CampaignStatus.CODEC.read(in);
                    case "audience" -> audience = Audience.CODEC.read(in);
                    case "recipientCount" -> recipientCount = Codecs.INT.read(in);
                    case "bannerId" -> bannerId = Codecs.LONG.read(in);
                    case "banner" -> banner = FileSummary.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignSummary(id, title, status, audience, recipientCount, bannerId, banner);
            }
        };
    }

    /**
     * A campaign, with its content
     *
     * @param id the campaign's key
     * @param title its title, in the request's language
     * @param html its e-mail, HTML, in the request's language
     * @param status where it is
     * @param audience its audience
     * @param recipientCount its recipients; 0 for a draft
     * @param bannerId its banner's key; null for none
     * @param banner its banner's file; null for none, or when the key names no file (the demonstration's: drawn)
     */
    @Schema(description = "A campaign, with its content")
    public record CampaignRow(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, in the request's language") String html,
            @Schema(description = "Where it is") CampaignStatus status,
            @Schema(description = "Its audience") Audience audience,
            @Schema(description = "Its recipients; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner's key; null for none") Long bannerId,
            @Schema(description = "Its banner's file; null for none, or when the key names no file") FileSummary banner) {

        public static final JsonCodec<CampaignRow> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CampaignRow value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("title");
                Codecs.STRING.write(out, value.title);
                out.name("html");
                Codecs.STRING.write(out, value.html);
                out.name("status");
                CampaignStatus.CODEC.write(out, value.status);
                out.name("audience");
                Audience.CODEC.write(out, value.audience);
                out.name("recipientCount");
                Codecs.INT.write(out, value.recipientCount);
                out.name("bannerId");
                Codecs.LONG.write(out, value.bannerId);
                out.name("banner");
                FileSummary.CODEC.write(out, value.banner);
                out.endObject();
            }

            @Override
            public CampaignRow read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String title = null;
                String html = null;
                CampaignStatus status = null;
                Audience audience = null;
                Integer recipientCount = null;
                Long bannerId = null;
                FileSummary banner = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "title" -> title = Codecs.STRING.read(in);
                    case "html" -> html = Codecs.STRING.read(in);
                    case "status" -> status = CampaignStatus.CODEC.read(in);
                    case "audience" -> audience = Audience.CODEC.read(in);
                    case "recipientCount" -> recipientCount = Codecs.INT.read(in);
                    case "bannerId" -> bannerId = Codecs.LONG.read(in);
                    case "banner" -> banner = FileSummary.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignRow(id, title, html, status, audience, recipientCount, bannerId, banner);
            }
        };
    }

    /**
     * What a campaign's save writes: every field
     *
     * @param title its title, 3 to 120 letters, in the request's language
     * @param html its e-mail, HTML, up to 200,000 letters; sanitized
     * @param audience its audience; null: every customer
     * @param status dRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent
     * @param bannerId its banner, a stored file, or the key the campaign has; null for none
     */
    @Schema(description = "What a campaign's save writes: every field")
    public record CampaignFields(
            @Schema(description = "Its title, 3 to 120 letters, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, up to 200,000 letters; sanitized") String html,
            @Schema(description = "Its audience; null: every customer") Audience audience,
            @Schema(description = "DRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent") CampaignStatus status,
            @Schema(description = "Its banner, a stored file, or the key the campaign has; null for none") Long bannerId) {

        public static final JsonCodec<CampaignFields> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, CampaignFields value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("title");
                Codecs.STRING.write(out, value.title);
                out.name("html");
                Codecs.STRING.write(out, value.html);
                out.name("audience");
                Audience.CODEC.write(out, value.audience);
                out.name("status");
                CampaignStatus.CODEC.write(out, value.status);
                out.name("bannerId");
                Codecs.LONG.write(out, value.bannerId);
                out.endObject();
            }

            @Override
            public CampaignFields read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String title = null;
                String html = null;
                Audience audience = null;
                CampaignStatus status = null;
                Long bannerId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "title" -> title = Codecs.STRING.read(in);
                    case "html" -> html = Codecs.STRING.read(in);
                    case "audience" -> audience = Audience.CODEC.read(in);
                    case "status" -> status = CampaignStatus.CODEC.read(in);
                    case "bannerId" -> bannerId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignFields(title, html, audience, status, bannerId);
            }
        };
    }
}
