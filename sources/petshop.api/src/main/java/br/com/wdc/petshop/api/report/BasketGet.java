package br.com.wdc.petshop.api.report;

import java.util.List;

import br.com.wdc.framework.api.ActionAnswer;
import br.com.wdc.framework.api.ActionContract;
import br.com.wdc.framework.api.ActionParam;
import br.com.wdc.framework.api.ActionRequest;
import br.com.wdc.framework.api.ApiAction;
import br.com.wdc.framework.api.ApiReply;
import br.com.wdc.framework.api.ApiTiming;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.HttpMethod;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.api.ParamType;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import br.com.wdc.petshop.api.report.ReportStructs.ReportPeriod;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The products sold with one in a period (90d when absent), on its paid sales: by default, the one on the most item
 * lines.
 */
public final class BasketGet implements ApiAction<BasketGet.Outcome> {

    /** How it goes over REST. */
    public static final Contract CONTRACT = new Contract();

    private final Long unitId;

    private final ReportPeriod period;

    private final Long productId;

    public BasketGet() {
        this(null, null, null);
    }

    private BasketGet(Long unitId, ReportPeriod period, Long productId) {
        this.unitId = unitId;
        this.period = period;
        this.productId = productId;
    }

    /** The unit; every one of the user's when absent. */
    public BasketGet withUnitId(Long unitId) {
        return new BasketGet(unitId, period, productId);
    }

    public Long unitId() {
        return unitId;
    }

    /** The period, ending today; DAYS90 when absent. */
    public BasketGet withPeriod(ReportPeriod period) {
        return new BasketGet(unitId, period, productId);
    }

    public ReportPeriod period() {
        return period;
    }

    /** The center product; the one on the most item lines when absent. */
    public BasketGet withProductId(Long productId) {
        return new BasketGet(unitId, period, productId);
    }

    public Long productId() {
        return productId;
    }

    @Override
    public Contract contract() {
        return CONTRACT;
    }

    /**
     * What it answers.
     *
     * @param graph the basket
     * @param timing how long the server took to carry it out, and the call as a whole
     */
    public record Outcome(BasketGraph graph, ApiTiming timing) {
    }

    /**
     * The products sold with one
     *
     * @param nodes the center product, then up to 12 others
     * @param links each other one's link to the center
     */
    @Schema(description = "The products sold with one")
    public record BasketGraph(
            @Schema(description = "The center product, then up to 12 others") List<BasketNode> nodes,
            @Schema(description = "Each other one's link to the center") List<BasketLink> links) {

        public static final JsonCodec<BasketGraph> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, BasketGraph value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("nodes");
                Codecs.listOf(BasketNode.CODEC).write(out, value.nodes);
                out.name("links");
                Codecs.listOf(BasketLink.CODEC).write(out, value.links);
                out.endObject();
            }

            @Override
            public BasketGraph read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<BasketNode> nodes = List.of();
                List<BasketLink> links = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "nodes" -> nodes = Codecs.listOf(BasketNode.CODEC).read(in);
                    case "links" -> links = Codecs.listOf(BasketLink.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new BasketGraph(nodes, links);
            }
        };
    }

    /**
     * A product of the basket
     *
     * @param id the product
     * @param name its name, in the request's language
     * @param center the product the others sell with
     */
    @Schema(description = "A product of the basket")
    public record BasketNode(
            @Schema(description = "The product") Long id,
            @Schema(description = "Its name, in the request's language") String name,
            @Schema(description = "The product the others sell with") Boolean center) {

        public static final JsonCodec<BasketNode> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, BasketNode value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("center");
                Codecs.BOOLEAN.write(out, value.center);
                out.endObject();
            }

            @Override
            public BasketNode read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                Boolean center = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "center" -> center = Codecs.BOOLEAN.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new BasketNode(id, name, center);
            }
        };
    }

    /**
     * A product sold with the center one
     *
     * @param source the center product
     * @param target the other
     * @param weight the item lines of it on the center's sales
     */
    @Schema(description = "A product sold with the center one")
    public record BasketLink(
            @Schema(description = "The center product") Long source,
            @Schema(description = "The other") Long target,
            @Schema(description = "The item lines of it on the center's sales") Long weight) {

        public static final JsonCodec<BasketLink> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, BasketLink value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("source");
                Codecs.LONG.write(out, value.source);
                out.name("target");
                Codecs.LONG.write(out, value.target);
                out.name("weight");
                Codecs.LONG.write(out, value.weight);
                out.endObject();
            }

            @Override
            public BasketLink read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long source = null;
                Long target = null;
                Long weight = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "source" -> source = Codecs.LONG.read(in);
                    case "target" -> target = Codecs.LONG.read(in);
                    case "weight" -> weight = Codecs.LONG.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new BasketLink(source, target, weight);
            }
        };
    }

    /** {@code GET /reports/bought-together}. */
    public static final class Contract extends ActionContract<BasketGet, BasketGraph, Outcome> {

        private final ActionParam<Long> unitId = query("unit", ParamType.LONG,
                "The unit; every one of the user's when absent").atLeast(1);
        private final ActionParam<ReportPeriod> period = query("period", ReportPeriod.PARAM,
                "The period, ending today; DAYS90 when absent");
        private final ActionParam<Long> productId = query("product", ParamType.LONG,
                "The center product; the one on the most item lines when absent").atLeast(1);

        private Contract() {
            super(HttpMethod.GET, "/reports/bought-together", "report",
                    "The products bought together with one",
                    ActionAnswer.of(BasketGraph.CODEC, BasketGraph.class),
                    ReportStructs.Error.PRODUCT_NOT_FOUND,
                    ReportStructs.Error.UNIT_NOT_YOURS);
        }

        @Override
        protected void write(ActionRequest request, BasketGet action) {
            request.set(this.unitId, action.unitId());
            request.set(this.period, action.period());
            request.set(this.productId, action.productId());
        }

        @Override
        protected BasketGet read(ActionRequest request) {
            return new BasketGet()
                    .withUnitId(request.get(this.unitId))
                    .withPeriod(request.get(this.period))
                    .withProductId(request.get(this.productId));
        }

        @Override
        protected Outcome outcome(ApiReply<BasketGraph> reply) {
            return new Outcome(reply.body(), reply.timing());
        }
    }
}
