package br.com.wdc.petshop.presentation.component.picture;

import java.util.LinkedHashMap;
import java.util.Map;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.petshop.api.campaign.CampaignBannerGet;
import br.com.wdc.petshop.api.file.FileGet;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.api.pet.PetImageGet;
import br.com.wdc.petshop.presentation.PetshopApplication;

/**
 * The pictures the page shows (a pet's main photo, or its drawn portrait; a photo; an attachment), each a
 * {@link Download} read only when the browser fetches it, off the turn of the actions. The same picture is the same
 * download while the page keeps showing it, so a scope drawn again offers no new address; the least recently asked
 * for go first, within what a session keeps offered.
 */
public final class Pictures {

    /** The most pictures kept: fewer than a remote session keeps offered (100). */
    static final int MOST = 80;

    private final PetshopApplication app;

    private final Map<String, Download> kept = new LinkedHashMap<>(MOST, 0.75f, true) {
        private static final long serialVersionUID = 1L;

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Download> eldest) {
            return size() > MOST;
        }
    };

    public Pictures(PetshopApplication app) {
        this.app = app;
    }

    /** A pet's picture: its main photo, when it has one, or its drawn portrait (pet shop D36). */
    public synchronized Download pet(long petId, Long mainPhotoId, String photoType) {
        if (mainPhotoId != null) {
            return file(mainPhotoId, "pet-" + petId, photoType == null || !photoType.startsWith("image/") ? "image/png"
                    : photoType, true);
        }
        return this.kept.computeIfAbsent("portrait:" + petId, _ -> {
            var actions = this.app.actions();
            return Download.of("pet-" + petId + ".svg", "image/svg+xml", () -> actions.run(new PetImageGet()
                    .withPetId(petId))
                    .image())
                    .inline();
        });
    }

    /**
     * A campaign's banner: its file, when its key names one, or its drawn banner (the demonstration's, whose keys name
     * no file); {@code null} when it has none.
     */
    public synchronized Download campaignBanner(long campaignId, Long bannerId, FileSummary file) {
        return bannerId == null && file == null ? null : campaignBanner(campaignId, file);
    }

    /** The banner of a campaign that has one: its file, or drawn when its key names no file. */
    public synchronized Download campaignBanner(long campaignId, FileSummary file) {
        if (file != null) {
            return file(file);
        }
        return this.kept.computeIfAbsent("banner:" + campaignId, _ -> {
            var actions = this.app.actions();
            return Download.of("campaign-" + campaignId + ".svg", "image/svg+xml", () -> actions.run(
                    new CampaignBannerGet().withCampaignId(campaignId))
                    .image())
                    .inline();
        });
    }

    /** A stored file: inline when it is an image, saved otherwise. */
    public synchronized Download file(FileSummary file) {
        return file(file.id(), file.name(), file.type(), file.type() != null && file.type()
                .startsWith("image/"));
    }

    private Download file(long fileId, String name, String type, boolean inline) {
        return this.kept.computeIfAbsent("file:" + fileId, _ -> {
            var actions = this.app.actions();
            var download = Download.of(name, type, () -> actions.run(new FileGet().withFileId(fileId))
                    .content());
            return inline ? download.inline() : download;
        });
    }
}
