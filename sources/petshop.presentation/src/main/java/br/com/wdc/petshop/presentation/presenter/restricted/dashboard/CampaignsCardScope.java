package br.com.wdc.petshop.presentation.presenter.restricted.dashboard;

import java.util.List;
import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.Event;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;

/** The campaigns on air: their banners. */
public class CampaignsCardScope extends Scope {

    public static final String CLASS_ID = "26f87d22caba";

    /** First and last in the stack: the one does not move up, the other down. */
    public final Prop<Boolean> first = prop("first", false);

    public final Prop<Boolean> last = prop("last", false);

    /** Waiting for the dashboard's figures. */
    public final Prop<Boolean> loading = prop("loading", true);

    public final Event onMoveUp = event(1);

    public final Event onMoveDown = event(2);

    public final Event onRemove = event(3);

    public final Prop<List<BannerItem>> banners = prop("banners", List.of());

    /** A campaign, in its editor. */
    public final EventOf<Long> onOpenCampaign = eventOf(4, FormParam.asLong("p.campaignId"));

    /** A campaign on air */
    public static final class BannerItem {

        public Long id;

        public String title;

        /** Its banner */
        public Download picture;

        public BannerItem() {
        }

        public BannerItem(Long id, String title, Download picture) {
            this.id = id;
            this.title = title;
            this.picture = picture;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof BannerItem that && Objects.equals(this.id, that.id) && Objects.equals(this.title,
                    that.title) && Objects.equals(this.picture, that.picture);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.id, this.title, this.picture);
        }
    }
}
