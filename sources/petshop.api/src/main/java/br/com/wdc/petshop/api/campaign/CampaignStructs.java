package br.com.wdc.petshop.api.campaign;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code campaign} uses: who writes campaigns, the audience's vocabulary, the
 * errors, a campaign's row and what a save writes.
 */
public final class CampaignStructs {

    /** Who writes campaigns. */
    public static final Set<String> WRITERS = Set.of("MANAGER");

    /** The species an audience takes. */
    public static final List<String> SPECIES = List.of("dog", "cat", "bird", "rodent", "reptile", "fish");

    /** The customers' situations an audience takes. */
    public static final List<String> SITUATIONS = List.of("ACTIVE", "INACTIVE", "DEBTOR");

    /** The most customers an audience's sample brings. */
    public static final int SAMPLE = 50;

    private CampaignStructs() {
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

        /** An e-mail or an audience over its length. */
        INVALID_CONTENT(400, "The e-mail or the audience is too long."),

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
     * A campaign of the list
     *
     * @param id the campaign's key
     * @param title its title, in the request's language
     * @param status DRAFT, SCHEDULED or SENT
     * @param audienceFilter its audience: species=dog;unit=1;marketing=1;situation=ACTIVE
     * @param recipientCount its recipients, fixed once scheduled; 0 for a draft
     * @param banner its banner; null for none
     */
    @Schema(description = "A campaign of the list")
    public record CampaignSummary(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "DRAFT, SCHEDULED or SENT") String status,
            @Schema(description = "Its audience: species=dog;unit=1;marketing=1;situation=ACTIVE")
                    String audienceFilter,
            @Schema(description = "Its recipients, fixed once scheduled; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner; null for none") FileSummary banner) {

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
                Codecs.STRING.write(out, value.status);
                out.name("audienceFilter");
                Codecs.STRING.write(out, value.audienceFilter);
                out.name("recipientCount");
                Codecs.INT.write(out, value.recipientCount);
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
                String status = null;
                String audienceFilter = null;
                Integer recipientCount = null;
                FileSummary banner = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "title" -> title = Codecs.STRING.read(in);
                    case "status" -> status = Codecs.STRING.read(in);
                    case "audienceFilter" -> audienceFilter = Codecs.STRING.read(in);
                    case "recipientCount" -> recipientCount = Codecs.INT.read(in);
                    case "banner" -> banner = FileSummary.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignSummary(id, title, status, audienceFilter, recipientCount, banner);
            }
        };
    }

    /**
     * A campaign, with its content
     *
     * @param id the campaign's key
     * @param title its title, in the request's language
     * @param html its e-mail, HTML, in the request's language
     * @param status DRAFT, SCHEDULED or SENT
     * @param audienceFilter its audience
     * @param recipientCount its recipients; 0 for a draft
     * @param banner its banner; null for none
     */
    @Schema(description = "A campaign, with its content")
    public record CampaignRow(
            @Schema(description = "The campaign's key") Long id,
            @Schema(description = "Its title, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, in the request's language") String html,
            @Schema(description = "DRAFT, SCHEDULED or SENT") String status,
            @Schema(description = "Its audience") String audienceFilter,
            @Schema(description = "Its recipients; 0 for a draft") Integer recipientCount,
            @Schema(description = "Its banner; null for none") FileSummary banner) {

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
                Codecs.STRING.write(out, value.status);
                out.name("audienceFilter");
                Codecs.STRING.write(out, value.audienceFilter);
                out.name("recipientCount");
                Codecs.INT.write(out, value.recipientCount);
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
                String status = null;
                String audienceFilter = null;
                Integer recipientCount = null;
                FileSummary banner = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "title" -> title = Codecs.STRING.read(in);
                    case "html" -> html = Codecs.STRING.read(in);
                    case "status" -> status = Codecs.STRING.read(in);
                    case "audienceFilter" -> audienceFilter = Codecs.STRING.read(in);
                    case "recipientCount" -> recipientCount = Codecs.INT.read(in);
                    case "banner" -> banner = FileSummary.CODEC.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignRow(id, title, html, status, audienceFilter, recipientCount, banner);
            }
        };
    }

    /**
     * What a campaign's save writes: every field
     *
     * @param title its title, 3 to 120 letters, in the request's language
     * @param html its e-mail, HTML, up to 200,000 letters; sanitized
     * @param audienceFilter its audience, up to 200 letters
     * @param status DRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent
     * @param bannerId its banner, a stored file; null for none
     */
    @Schema(description = "What a campaign's save writes: every field")
    public record CampaignFields(
            @Schema(description = "Its title, 3 to 120 letters, in the request's language") String title,
            @Schema(description = "Its e-mail, HTML, up to 200,000 letters; sanitized") String html,
            @Schema(description = "Its audience, up to 200 letters") String audienceFilter,
            @Schema(description = "DRAFT, or SCHEDULED, which fixes its recipients; DRAFT when absent") String status,
            @Schema(description = "Its banner, a stored file; null for none") Long bannerId) {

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
                out.name("audienceFilter");
                Codecs.STRING.write(out, value.audienceFilter);
                out.name("status");
                Codecs.STRING.write(out, value.status);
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
                String audienceFilter = null;
                String status = null;
                Long bannerId = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "title" -> title = Codecs.STRING.read(in);
                    case "html" -> html = Codecs.STRING.read(in);
                    case "audienceFilter" -> audienceFilter = Codecs.STRING.read(in);
                    case "status" -> status = Codecs.STRING.read(in);
                    case "bannerId" -> bannerId = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new CampaignFields(title, html, audienceFilter, status, bannerId);
            }
        };
    }
}
