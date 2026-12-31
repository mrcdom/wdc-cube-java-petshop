package br.com.wdc.petshop.presentation.presenter.restricted.reports;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;

/** The basket's tab: a product, and those sold with it. */
public class BasketReportScope extends Scope {

    public static final String CLASS_ID = "27b7c907c53e";

    public final Prop<Boolean> loading = prop("loading", true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop("ready", false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp("error");

    public final Event onRetry = event(1);

    public final Prop<List<BasketNode>> nodes = prop("nodes", List.of());

    public final Prop<String> centerName = prop("centerName", "");

    /** Another product to the center, by its key. */
    public final EventOf<Long> onCenter = eventOf(2, FormParam.asLong("p.productId"));

    /** A product of the basket */
    public static final class BasketNode {

        public Long id;

        public String name;

        public Boolean center;

        /** The item lines it shared with the center; 0 for the center */
        public Long weight;

        public BasketNode() {
        }

        public BasketNode(Long id, String name, Boolean center, Long weight) {
            this.id = id;
            this.name = name;
            this.center = center;
            this.weight = weight;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof BasketNode that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.name, that.name)
                    && Objects.equals(this.center, that.center)
                    && Objects.equals(this.weight, that.weight);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.center, this.weight);
        }
    }
}
