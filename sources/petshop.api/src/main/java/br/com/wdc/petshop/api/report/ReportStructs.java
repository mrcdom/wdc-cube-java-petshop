package br.com.wdc.petshop.api.report;

import java.time.LocalDate;
import java.util.List;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code report} uses: the periods, the trees, the errors, and a tree's node.
 */
public final class ReportStructs {

    /** The period when none is asked. */
    public static final ReportPeriod DEFAULT_PERIOD = ReportPeriod.DAYS30;

    private ReportStructs() {
    }

    /** What a node of a report's tree stands for. */
    @Schema(description = "What a node of a report's tree stands for")
    public enum ReportNodeKind {

        /** The whole tree. */
        ROOT,

        /** A category of products. */
        CATEGORY,

        /** A product. */
        PRODUCT,

        /** A category of services. */
        SERVICE_CATEGORY,

        /** A service. */
        SERVICE,

        /** A service's price for a size. */
        SIZE,

        /** A species. */
        SPECIES,

        /** A breed. */
        BREED;

        public static final JsonCodec<ReportNodeKind> CODEC = Codecs.enumOf(ReportNodeKind::valueOf);

        public static final ParamType<ReportNodeKind> PARAM = ParamType.enumOf(values(), ReportNodeKind::valueOf);
    }

    /** A report's tree. */
    @Schema(description = "A report's tree")
    public enum ReportTree {

        /** The revenue over the catalog. */
        CATALOG,

        /** The top products in the top categories. */
        TOP_PRODUCTS,

        /** The stock's value over the catalog. */
        STOCK_VALUE,

        /** The visited pets by species and breed. */
        PETS_BY_SPECIES,

        /** The done services' revenue by category, service and size. */
        SERVICE_REVENUE;

        public static final JsonCodec<ReportTree> CODEC = Codecs.enumOf(ReportTree::valueOf);

        public static final ParamType<ReportTree> PARAM = ParamType.enumOf(values(), ReportTree::valueOf);
    }

    /** The days a report covers, from today back. */
    @Schema(description = "The days a report covers, from today back")
    public enum ReportPeriod {

        /** Today. */
        TODAY,

        /** The last 7 days, today included. */
        DAYS7,

        /** The last 30 days, today included. */
        DAYS30,

        /** The month so far. */
        MONTH,

        /** The last 90 days, today included. */
        DAYS90,

        /** The last 6 months, today included. */
        MONTHS6;

        public static final JsonCodec<ReportPeriod> CODEC = Codecs.enumOf(ReportPeriod::valueOf);

        public static final ParamType<ReportPeriod> PARAM = ParamType.enumOf(values(), ReportPeriod::valueOf);

        /** Its first day, the period ending {@code today}. */
        public LocalDate firstDay(LocalDate today) {
            return switch (this) {
            case TODAY -> today;
            case DAYS7 -> today.minusDays(6);
            case DAYS30 -> today.minusDays(29);
            case MONTH -> today.withDayOfMonth(1);
            case DAYS90 -> today.minusDays(89);
            case MONTHS6 -> today.minusDays(182);
            };
        }
    }

    /** The failures of the subject {@code report}. */
    public enum Error implements ApiError {

        /** A unit the user does not work at. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** A center product that does not exist, or no product sold in the period. */
        PRODUCT_NOT_FOUND(404, "No such product, or none sold in the period.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "report";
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
     * A node of a report's tree: its value is its own, or its children's sum
     *
     * @param id its id: root, c and a category's key, p and a product's, s and a service's...
     * @param kind what it stands for
     * @param name its name, in the request's language; the code for a service category and a size; empty for the root
     * @param value in cents, or a count of pets
     * @param customers A top category's different customers (top-products); null otherwise
     * @param children its children, the largest first; those of no value left out
     */
    @Schema(description = "A node of a report's tree: its value is its own, or its children's sum")
    public record ReportNode(
            @Schema(description = "Its id: root, c and a category's key, p and a product's, s and a service's...")
                    String id,
            @Schema(description = "What it stands for")
                    ReportNodeKind kind,
            @Schema(description = "Its name, in the request's language; the code for a service category and a size; empty for the root")
                    String name,
            @Schema(description = "In cents, or a count of pets") Long value,
            @Schema(description = "A top category's different customers (top-products); null otherwise") Long customers,
            @Schema(description = "Its children, the largest first; those of no value left out")
                    List<ReportNode> children) {

        public static final JsonCodec<ReportNode> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, ReportNode value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.STRING.write(out, value.id);
                out.name("kind");
                ReportNodeKind.CODEC.write(out, value.kind);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("value");
                Codecs.LONG.write(out, value.value);
                out.name("customers");
                Codecs.LONG.write(out, value.customers);
                out.name("children");
                Codecs.listOf(ReportNode.CODEC).write(out, value.children);
                out.endObject();
            }

            @Override
            public ReportNode read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String id = null;
                ReportNodeKind kind = null;
                String name = null;
                Long value = null;
                Long customers = null;
                List<ReportNode> children = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.STRING.read(in);
                    case "kind" -> kind = ReportNodeKind.CODEC.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "value" -> value = Codecs.LONG.read(in);
                    case "customers" -> customers = Codecs.LONG.read(in);
                    case "children" -> children = Codecs.listOf(ReportNode.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new ReportNode(id, kind, name, value, customers, children);
            }
        };
    }
}
