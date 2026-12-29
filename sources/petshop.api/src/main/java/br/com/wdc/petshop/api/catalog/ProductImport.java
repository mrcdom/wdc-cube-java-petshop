package br.com.wdc.petshop.api.catalog;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionBody;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.Api;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.JsonRecord;
import br.com.wdc.petshop.api.user.UserStructs.Profile;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Imports products from a spreadsheet (profile MANAGER): a line with a SKU changes that product, its empty
 * columns kept; one with none registers a product. A line's errors do not stop the others: they come in the result.
 */
public final class ProductImport
        implements ApiAction.Reporting<ProductImport.Outcome, ProductImport.ImportProgress> {

    /** Who may carry it out. */
    public static final Set<String> ROLES = Profile.roles(CatalogStructs.WRITERS);

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final ImportFile file;

    public ProductImport() {
        this(null);
    }

    private ProductImport(ImportFile file) {
        this.file = file;
    }

    /** The spreadsheet. */
    public ProductImport withFile(ImportFile file) {
        return new ProductImport(file);
    }

    public ImportFile file() {
        return file;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param result what it did
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(ImportResult result, ApiTiming timing) {
    }

    /**
     * A spreadsheet of products
     *
     * @param csv its text: a header sku;name;category;price;cost;supplier;ean;tags, then a product per line
     */
    @Schema(description = "A spreadsheet of products")
    @JsonRecord
    public record ImportFile(
            @Schema(description = "A header (sku;name;category;price;cost;supplier;ean;tags) and products")
            String csv) {

        public static final JsonCodec<ImportFile> CODEC = ProductImportImportFileCodec.INSTANCE;
    }

    /**
     * What an import did
     *
     * @param created the products it registered
     * @param updated the products it changed
     * @param errors the lines it did not take
     */
    @Schema(description = "What an import did")
    @JsonRecord
    public record ImportResult(
            @Schema(description = "The products it registered") Integer created,
            @Schema(description = "The products it changed") Integer updated,
            @Schema(description = "The lines it did not take") List<ImportError> errors) {

        public static final JsonCodec<ImportResult> CODEC = ProductImportImportResultCodec.INSTANCE;
    }

    /**
     * A line the import did not take
     *
     * @param line its number in the file, from 1
     * @param message why, in the request's language
     */
    @Schema(description = "A line the import did not take")
    @JsonRecord
    public record ImportError(
            @Schema(description = "Its number in the file, from 1") Integer line,
            @Schema(description = "Why, in the request's language") String message) {

        public static final JsonCodec<ImportError> CODEC = ProductImportImportErrorCodec.INSTANCE;
    }

    /**
     * How far an import got: what it reports, line by line
     *
     * @param rows the lines done
     * @param total the lines there are
     */
    @Schema(description = "How far an import got: what it reports, line by line")
    @JsonRecord
    public record ImportProgress(
            @Schema(description = "The lines done") Integer rows,
            @Schema(description = "The lines there are") Integer total) {

        public static final JsonCodec<ImportProgress> CODEC = ProductImportImportProgressCodec.INSTANCE;
    }

    /** {@code POST /products/import}. */
    public static final class Contract extends ActionContract<ProductImport, ImportResult, Outcome> {

        private final ActionBody<ImportFile> file = body(ImportFile.CODEC, ImportFile.class, "The spreadsheet");

        private Contract() {
            super(HttpMethod.POST, "/products/import", "catalog",
                    "Imports products from a spreadsheet (profile MANAGER)",
                    ActionAnswer.of(ImportResult.CODEC, ImportResult.class),
                    Api.Error.FORBIDDEN,
                    CatalogStructs.Error.FILE_EMPTY,
                    CatalogStructs.Error.COLUMN_MISSING);
            reports(ImportProgress.CODEC, ImportProgress.class, "How far the import got, line by line");
        }

        @Override
        protected void write(ActionRequest request, ProductImport action) {
            request.setBody(this.file, action.file());
        }

        @Override
        protected ProductImport read(ActionRequest request) {
            return new ProductImport()
                    .withFile(request.body(this.file));
        }

        @Override
        protected Outcome outcome(ApiReply<ImportResult> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
