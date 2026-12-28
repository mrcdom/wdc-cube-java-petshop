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

/**
 * The referrals' tab: the networks of three customers or more, the largest first, up to 70 customers; and those who
 * referred the most.
 */
public class ReferralsReportScope extends Scope {

    public static final String CLASS_ID = "79354f62119d";

    public final Prop<Boolean> loading = prop(true);

    /** The first load came: the next ones do not take the charts away. */
    public final Prop<Boolean> ready = prop(false);

    /** Why the last load failed. */
    public final ErrorProp<Message> error = errorProp();

    public final Event onRetry = event(1);

    public final Prop<List<ReferralNode>> nodes = prop(List.of());

    /** The 5 who referred the most. */
    public final Prop<List<TopReferrer>> top = prop(List.of());

    /** The referrals, the customers in them, and those the graph shows. */
    public final Prop<Integer> links = prop(0);

    public final Prop<Integer> people = prop(0);

    public final Prop<Integer> shown = prop(0);

    /** A customer of the networks shown */
    public static final class ReferralNode {

        public Long id;

        public String name;

        /** How many they referred */
        public Long referrals;

        /** Who they referred */
        public List<Long> targets;

        public ReferralNode() {
        }

        public ReferralNode(Long id, String name, Long referrals, List<Long> targets) {
            this.id = id;
            this.name = name;
            this.referrals = referrals;
            this.targets = targets;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ReferralNode that && Objects.equals(this.id, that.id)
                    && Objects.equals(this.name, that.name)
                    && Objects.equals(this.referrals, that.referrals)
                    && Objects.equals(this.targets, that.targets);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.name, this.referrals, this.targets);
        }
    }
    /** One who referred the most */
    public static final class TopReferrer {

        public String name;

        public Long referrals;

        public TopReferrer() {
        }

        public TopReferrer(String name, Long referrals) {
            this.name = name;
            this.referrals = referrals;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof TopReferrer that && Objects.equals(this.name, that.name)
                    && Objects.equals(this.referrals, that.referrals);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.name, this.referrals);
        }
    }
}
