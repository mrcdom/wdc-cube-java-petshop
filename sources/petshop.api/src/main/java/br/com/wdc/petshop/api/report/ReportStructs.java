package br.com.wdc.petshop.api.report;

import java.util.List;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * What more than one action of the subject {@code report} uses: the periods, the trees, the errors, and a tree's node.
 */
public final class ReportStructs {

    /** The periods, from today back. */
    public static final List<String> PERIODS = List.of("today", "7d", "30d", "month", "90d", "6m");

    /** The period when none is asked. */
    public static final String DEFAULT_PERIOD = "30d";

    /**
     * The trees: the revenue over the catalog, the top products in the top categories, the stock's value over the
     * catalog, the visited pets by species and breed, the done services' revenue by category, service and size.
     */
    public static final List<String> TREES = List.of("catalog", "top-products", "stock-value", "pets-by-species",
            "service-revenue");

    private ReportStructs() {
    }

    /** The failures of the subject {@code report}. */
    public enum Error implements ApiError {

        /** A unit the user does not work at. */
        UNIT_NOT_YOURS(403, "The unit is not one of the user's."),

        /** A tree the reports do not have. */
        TREE_NOT_FOUND(404, "No such report."),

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
     * @param kind root, category, product, serviceCategory, service, size, species or breed
     * @param name its name, in the request's language; the code for a service category and a size; empty for the root
     * @param value in cents, or a count of pets
     * @param customers A top category's different customers (top-products); null otherwise
     * @param children its children, the largest first; those of no value left out
     */
    @Schema(description = "A node of a report's tree: its value is its own, or its children's sum")
    public record ReportNode(
            @Schema(description = "Its id: root, c and a category's key, p and a product's, s and a service's...")
                    String id,
            @Schema(description = "root, category, product, serviceCategory, service, size, species or breed")
                    String kind,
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
                Codecs.STRING.write(out, value.kind);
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
                String kind = null;
                String name = null;
                Long value = null;
                Long customers = null;
                List<ReportNode> children = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.STRING.read(in);
                    case "kind" -> kind = Codecs.STRING.read(in);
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
