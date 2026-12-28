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
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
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
    public record ImportFile(
            @Schema(description = "A header (sku;name;category;price;cost;supplier;ean;tags) and products")
            String csv) {

        public static final JsonCodec<ImportFile> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ImportFile value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("csv");
                Codecs.STRING.write(out, value.csv);
                out.endObject();
            }

            @Override
            public ImportFile read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String csv = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "csv" -> csv = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ImportFile(csv);
            }
        };
    }

    /**
     * What an import did
     *
     * @param created the products it registered
     * @param updated the products it changed
     * @param errors the lines it did not take
     */
    @Schema(description = "What an import did")
    public record ImportResult(
            @Schema(description = "The products it registered") Integer created,
            @Schema(description = "The products it changed") Integer updated,
            @Schema(description = "The lines it did not take") List<ImportError> errors) {

        public static final JsonCodec<ImportResult> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ImportResult value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("created");
                Codecs.INT.write(out, value.created);
                out.name("updated");
                Codecs.INT.write(out, value.updated);
                out.name("errors");
                Codecs.listOf(ImportError.CODEC).write(out, value.errors);
                out.endObject();
            }

            @Override
            public ImportResult read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer created = null;
                Integer updated = null;
                List<ImportError> errors = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "created" -> created = Codecs.INT.read(in);
                    case "updated" -> updated = Codecs.INT.read(in);
                    case "errors" -> errors = Codecs.listOf(ImportError.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ImportResult(created, updated, errors);
            }
        };
    }

    /**
     * A line the import did not take
     *
     * @param line its number in the file, from 1
     * @param message why, in the request's language
     */
    @Schema(description = "A line the import did not take")
    public record ImportError(
            @Schema(description = "Its number in the file, from 1") Integer line,
            @Schema(description = "Why, in the request's language") String message) {

        public static final JsonCodec<ImportError> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ImportError value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("line");
                Codecs.INT.write(out, value.line);
                out.name("message");
                Codecs.STRING.write(out, value.message);
                out.endObject();
            }

            @Override
            public ImportError read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer line = null;
                String message = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "line" -> line = Codecs.INT.read(in);
                    case "message" -> message = Codecs.STRING.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ImportError(line, message);
            }
        };
    }

    /**
     * How far an import got: what it reports, line by line
     *
     * @param rows the lines done
     * @param total the lines there are
     */
    @Schema(description = "How far an import got: what it reports, line by line")
    public record ImportProgress(
            @Schema(description = "The lines done") Integer rows,
            @Schema(description = "The lines there are") Integer total) {

        public static final JsonCodec<ImportProgress> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ImportProgress value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("rows");
                Codecs.INT.write(out, value.rows);
                out.name("total");
                Codecs.INT.write(out, value.total);
                out.endObject();
            }

            @Override
            public ImportProgress read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Integer rows = null;
                Integer total = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "rows" -> rows = Codecs.INT.read(in);
                    case "total" -> total = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ImportProgress(rows, total);
            }
        };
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
