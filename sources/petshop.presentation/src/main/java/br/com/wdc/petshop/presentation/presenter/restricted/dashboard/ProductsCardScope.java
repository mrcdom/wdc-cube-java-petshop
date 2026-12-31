package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The period's best sellers, as a cloud. */
public class ProductsCardScope extends Scope {

    public static final String CLASS_ID = "b58db4499716";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop("first", false);

    public final Prop<Boolean> last = prop("last", false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop("loading", true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    public final Prop<List<ProductItem>> products = prop("products", List.of());

    public final EventOf<Long> onOpenProduct = eventOf(4, FormParam.asLong("p.productId"));

    /** A best seller of the cloud */
    public static final class ProductItem {

        public Long id;

        public String name;

        /** Its line, or its name when two of the cloud share the line */
        public String shortName;

        public Long quantity;

        /** In cents */
        public Long revenue;

        /** Its size in the cloud, 1 to 5 */
        public Integer weight;

        public ProductItem() {
        }

        public ProductItem(Long id, String name, String shortName, Long quantity, Long revenue, Integer weight) {
            this.id = id;
            this.name = name;
            this.shortName = shortName;
            this.quantity = quantity;
            this.revenue = revenue;
            this.weight = weight;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ProductItem that && Objects.equals(this.id, that.id) && Objects.equals(this.name,
                    that.name) && Objects.equals(this.shortName, that.shortName)
                    && Objects.equals(this.quantity,
                            that.quantity)
                    && Objects.equals(this.revenue,
                            that.revenue)
                    && Objects.equals(this.weight, that.weight);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.shortName, this.quantity, this.revenue, this.weight);
        }
    }
}
