package br.com.wdc.petshop.presentation.presenter.restricted.customers.detail;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.api.sale.SaleStructs.PaymentMethod;
import br.com.wdc.petshop.api.sale.SaleStructs.SaleStatus;
import br.com.wdc.petshop.api.visit.VisitStructs.VisitStatus;
import br.com.wdc.petshop.i18n.Message;

/** The record's History tab: the pets' visits and the purchases in one list, the most recent first. */
public class CustomerHistoryTabScope extends Scope {

    public static final String CLASS_ID = "b7c3e05f1d94";

    public final Prop<List<HistoryEvent>> events = prop("events", List.of());

    public final Prop<Boolean> loading = prop("loading", false);

    public final ErrorProp<Message> error = errorProp("error");

    /** The paid purchases' sum, in cents. */
    public final Prop<Integer> spent = prop("spent", 0);

    /** The visits that already took place (not cancelled). */
    public final Prop<Integer> visitCount = prop("visitCount", 0);

    /** When the last of them started, {@code YYYY-MM-DDTHH:MM}; {@code null} when none. */
    public final Prop<String> lastVisit = prop("lastVisit");

    public final Event onRetry = event(1);

    /** What an event of the history is. */
    public enum HistoryKind {

        /** A visit. */
        VISIT,

        /** A purchase. */
        SALE;
    }

    /** A visit or a purchase. */
    public static final class HistoryEvent {

        /** Unique in the list: {@code a<id>} for a visit, {@code v<id>} for a purchase. */
        public String key;

        /** {@code YYYY-MM-DDTHH:MM}. */
        public String at;

        /** A visit or a purchase. */
        public HistoryKind kind;

        /** A visit's pet; empty for a purchase. */
        public String petName;

        /** A visit's services; empty for a purchase. */
        public List<String> serviceNames;

        /** Who serves a visit; empty when no one, or a purchase. */
        public String professionalName;

        /** A purchase's items; 0 for a visit. */
        public Integer itemCount;

        /** A purchase's payment methods; empty for a visit. */
        public List<PaymentMethod> methods;

        /** A visit's status; null for a purchase. */
        public VisitStatus visitStatus;

        /** A purchase's status; null for a visit. */
        public SaleStatus saleStatus;

        /** In cents. */
        public Integer amount;

        public HistoryEvent() {
        }

        public HistoryEvent(String key, String at, HistoryKind kind, String petName, List<String> serviceNames,
                String professionalName, Integer itemCount, List<PaymentMethod> methods, VisitStatus visitStatus,
                SaleStatus saleStatus,
                Integer amount) {
            this.key = key;
            this.at = at;
            this.kind = kind;
            this.petName = petName;
            this.serviceNames = List.copyOf(serviceNames);
            this.professionalName = professionalName;
            this.itemCount = itemCount;
            this.methods = List.copyOf(methods);
            this.visitStatus = visitStatus;
            this.saleStatus = saleStatus;
            this.amount = amount;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof HistoryEvent that && Objects.equals(this.key, that.key) && Objects.equals(this.at,
                    that.at) && Objects.equals(this.kind, that.kind) && Objects.equals(this.petName, that.petName)
                    && Objects.equals(this.serviceNames, that.serviceNames) && Objects.equals(this.professionalName,
                            that.professionalName)
                    && Objects.equals(this.itemCount, that.itemCount) && Objects
                            .equals(this.methods, that.methods)
                    && Objects.equals(this.visitStatus, that.visitStatus) && Objects.equals(this.saleStatus,
                            that.saleStatus)
                    && Objects.equals(this.amount, that.amount);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.key, this.at, this.kind, this.petName, this.serviceNames, this.professionalName,
                    this.itemCount, this.methods, this.visitStatus, this.saleStatus, this.amount);
        }
    }
}
