package br.com.wdc.petshop.api.campaign;

import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.framework.api.ParamType;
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
     * @param unitId    of the customers of this unit; null: of any
     * @param marketing only of the customers who opted in to the e-mails
     * @param situation of the customers in this situation on the day it is worked out; null: in any
     */
    @Schema(description = "Who a campaign goes to: the customers each part narrows it to; none set, every customer")
    @JsonRecord
    public record Audience(
            @Schema(description = "Of the customers with a pet of this species (SpeciesQuery); null: of any") String speciesId,
            @Schema(description = "Of the customers of this unit; null: of any") Long unitId,
            @Schema(description = "Only of the customers who opted in to the e-mails") Boolean marketing,
            @Schema(description = "Of the customers in this situation on the day it is worked out; null: in any") CustomerSituation situation) {

        /** Every customer. */
        public static final Audience EVERYONE = new Audience(null, null, false, null);

        public static final JsonCodec<Audience> CODEC = CampaignStructsAudienceCodec.INSTANCE;
    }

    /**
     * A campaign of the list
     *
     * @param id             the campaign's key
     * @param title          its title, in the request's language
     * @param status         where it is
     * @param audience       its audience
     * @param recipientCount its recipients, fixed once scheduled; 0 for a draft
     * @param bannerId       its banner's key; null for none
     * @param banner         its banner's file; null for none, or when the key names no file (the demonstration's:
     *                       drawn)
     */
    @Schema(description = "A campaign of the list")
    @JsonRecord
    public record CampaignSummary(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "Where it is") CampaignStatus status,
            @Schema(description = "Its audience") Audience audience,
            @Schema(description = "Its recipients, fixed once scheduled; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner's key; null for none") Long bannerId,
            @Schema(description = "Its banner's file; null for none, or when the key names no file") FileSummary banner) {

        public static final JsonCodec<CampaignSummary> CODEC = CampaignStructsCampaignSummaryCodec.INSTANCE;
    }

    /**
     * A campaign, with its content
     *
     * @param id             the campaign's key
     * @param title          its title, in the request's language
     * @param html           its e-mail, HTML, in the request's language
     * @param status         where it is
     * @param audience       its audience
     * @param recipientCount its recipients; 0 for a draft
     * @param bannerId       its banner's key; null for none
     * @param banner         its banner's file; null for none, or when the key names no file (the demonstration's:
     *                       drawn)
     */
    @Schema(description = "A campaign, with its content")
    @JsonRecord
    public record CampaignRow(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, in the request's language") String html,
            @Schema(description = "Where it is") CampaignStatus status,
            @Schema(description = "Its audience") Audience audience,
            @Schema(description = "Its recipients; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner's key; null for none") Long bannerId,
            @Schema(description = "Its banner's file; null for none, or when the key names no file") FileSummary banner) {

        public static final JsonCodec<CampaignRow> CODEC = CampaignStructsCampaignRowCodec.INSTANCE;
    }

    /**
     * What a campaign's save writes: every field
     *
     * @param title    its title, 3 to 120 letters, in the request's language
     * @param html     its e-mail, HTML, up to 200,000 letters; sanitized
     * @param audience its audience; null: every customer
     * @param status   dRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent
     * @param bannerId its banner, a stored file, or the key the campaign has; null for none
     */
    @Schema(description = "What a campaign's save writes: every field")
    @JsonRecord
    public record CampaignFields(
            @Schema(description = "Its title, 3 to 120 letters, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, up to 200,000 letters; sanitized") String html,
            @Schema(description = "Its audience; null: every customer") Audience audience,
            @Schema(description = "DRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent") CampaignStatus status,
            @Schema(description = "Its banner, a stored file, or the key the campaign has; null for none") Long bannerId) {

        public static final JsonCodec<CampaignFields> CODEC = CampaignStructsCampaignFieldsCodec.INSTANCE;
    }
}
