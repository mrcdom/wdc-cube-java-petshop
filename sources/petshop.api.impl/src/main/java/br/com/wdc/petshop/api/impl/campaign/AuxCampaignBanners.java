package br.com.wdc.petshop.api.impl.campaign;

import static br.com.wdc.framework.domain.projection.ProjectionValues.PV;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.impl.Blocks;
import br.com.wdc.petshop.api.impl.HtmlText;
import br.com.wdc.petshop.api.impl.Repos;
import br.com.wdc.petshop.api.impl.file.AuxFileStorage;
import br.com.wdc.petshop.domain.campaign.Campaign;
import br.com.wdc.petshop.domain.filerecord.FileRecord;
import br.com.wdc.petshop.domain.filerecord.FileRecordCriteria;

/**
 * A campaign's banner: the file its key names, when there is one; else drawn (an 800 × 240 SVG), ported from the
 * TypeScript pet shop's {@code images/svg.ts}, by the campaign's key and its title: the same campaign, the same
 * drawing. The demonstration's campaigns name banners no file holds, as the TypeScript seed's, which drew them all.
 */
// the drawing ported from svg.ts, its markup as written there: the attributes repeat as the SVG does
@SuppressWarnings("java:S1192")
public final class AuxCampaignBanners {

    private AuxCampaignBanners() {
    }

    /** The banner's key of a campaign read with its banner's key; {@code null} for none. */
    static Long keyOf(Campaign campaign) {
        return campaign.banner() == null ? null
                : campaign.banner()
                        .id();
    }

    /** The files the campaigns' banners' keys name, by key: a key that names none is not there. */
    public static Map<Long, FileSummary> filesOf(Repos repos, Collection<Campaign> campaigns) {
        var keys = new LinkedHashSet<Long>();
        campaigns.stream()
                .map(AuxCampaignBanners::keyOf)
                .filter(Objects::nonNull)
                .forEach(keys::add);
        var files = repos.files();
        var found = new HashMap<Long, FileSummary>();
        Blocks.ofKeys(new ArrayList<>(keys), block -> files.fetch(new FileRecordCriteria()
                .withFileId(fileId -> fileId.in(block))
                .withProjection(new FileRecord()
                        .withId(PV.i64)
                        .withName(PV.str)
                        .withType(PV.str)
                        .withSize(PV.i32))))
                .forEach(file -> found.put(file.id(), AuxFileStorage.summaryOf(file)));
        return found;
    }

    /** The drawn banner of a campaign, by its key and its title. */
    static byte[] svg(long campaignId, String title) {
        var hue = (campaignId * 47 + 20) % 360;
        var lines = new ArrayList<String>();
        lines.add("");
        for (var word : (title == null ? "" : title).split(" ", -1)) {
            var line = lines.getLast();
            if ((line + word).length() > 30 && !line.isEmpty()) {
                lines.add(word);
            } else {
                lines.set(lines.size() - 1, line.isEmpty() ? word : line + " " + word);
            }
        }
        var text = new StringBuilder();
        for (var i = 0; i < Math.min(2, lines.size()); i++) {
            text.append("<text x=\"48\" y=\"")
                    .append(110 + i * 52)
                    .append("\" font-family=\"Arial, sans-serif\" font-size=\"44\" font-weight=\"bold\" fill=\"#fff\">")
                    .append(HtmlText.escaped(lines.get(i)))
                    .append("</text>");
        }
        var label = HtmlText.escaped(title == null ? "" : title);
        var body = "<defs><linearGradient id=\"g" + campaignId
                + "\" x1=\"0\" y1=\"0\" x2=\"1\" y2=\"1\"><stop offset=\"0\""
                + " stop-color=\"" + hsl(hue, 70, 45) + "\"/><stop offset=\"1\" stop-color=\"" + hsl(hue + 40, 70, 60)
                + "\"/></linearGradient></defs><rect width=\"800\" height=\"240\" fill=\"url(#g" + campaignId + ")\"/>"
                + paw(660, 80, "2.2", "rgba(255,255,255,.25)") + paw(730, 170, "1.4", "rgba(255,255,255,.2)") + paw(590,
                        180, "1", "rgba(255,255,255,.18)")
                + text + "<text x=\"48\" y=\"212\" font-family=\"Arial, sans-serif\" font-size=\"20\""
                + " fill=\"rgba(255,255,255,.85)\">Patas &amp; Cia</text>";
        var svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 800 240\" width=\"800\" height=\"240\""
                + " role=\"img\" aria-label=\"" + label + "\"><title>" + label + "</title>" + body + "</svg>";
        return svg.getBytes(StandardCharsets.UTF_8);
    }

    private static String hsl(long hue, int saturation, int lightness) {
        return "hsl(" + hue + " " + saturation + "% " + lightness + "%)";
    }

    private static String paw(int x, int y, String scale, String fill) {
        return "<g transform=\"translate(" + x + " " + y + ") scale(" + scale + ")\" fill=\"" + fill + "\"><ellipse"
                + " cx=\"0\" cy=\"10\" rx=\"14\" ry=\"11\"/><circle cx=\"-14\" cy=\"-6\" r=\"6\"/><circle cx=\"-5\""
                + " cy=\"-14\" r=\"6\"/><circle cx=\"6\" cy=\"-14\" r=\"6\"/><circle cx=\"15\" cy=\"-6\" r=\"6\"/></g>";
    }

    /** The rows' banner: the key, and the file when it names one. */
    record Banner(Long key, FileSummary file) {

        static Banner of(Campaign campaign, Map<Long, FileSummary> files) {
            var key = keyOf(campaign);
            return new Banner(key, key == null ? null : files.get(key));
        }
    }

    /** The banners of {@code campaigns}, by the campaign's key. */
    static Map<Long, Banner> bannersOf(Repos repos, List<Campaign> campaigns) {
        var files = filesOf(repos, campaigns);
        var banners = new HashMap<Long, Banner>();
        campaigns.forEach(campaign -> banners.put(campaign.id(), Banner.of(campaign, files)));
        return banners;
    }
}
