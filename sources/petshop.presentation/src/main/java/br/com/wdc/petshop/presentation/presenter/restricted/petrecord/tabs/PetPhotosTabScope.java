package br.com.wdc.petshop.presentation.presenter.restricted.petrecord.tabs;

import java.util.List;

import br.com.wdc.framework.cube.ChosenFile;
import br.com.wdc.framework.cube.Download;
import br.com.wdc.framework.cube.ErrorProp;
import br.com.wdc.framework.cube.EventOf;
import br.com.wdc.framework.cube.FormParam;
import br.com.wdc.framework.cube.Prop;
import br.com.wdc.framework.cube.Scope;
import br.com.wdc.petshop.i18n.Message;
import br.com.wdc.petshop.presentation.presenter.restricted.structs.FileItem;

/** The pet record's Photos tab: the photos sent, the main one (the header's and the cards'), and sending more. */
public class PetPhotosTabScope extends Scope {

    public static final String CLASS_ID = "3d6b8f1e0c47";

    /** The photos, in their order. */
    public final Prop<List<FileItem>> photos = prop("photos", List.of());

    /** The main photo; {@code null}: the drawn portrait stands in. */
    public final Prop<Long> mainPhotoId = prop("mainPhotoId");

    /** The drawn portrait, shown while no photo was sent. */
    public final Prop<Download> portrait = prop("portrait");

    /** The profile sends photos and chooses the main one. */
    public final Prop<Boolean> canUpload = prop("canUpload", false);

    /** Photos are on their way. */
    public final Prop<Boolean> uploading = prop("uploading", false);

    /** Why the last change was refused. */
    public final ErrorProp<Message> error = errorProp("error");

    /** Sends the photos the user chose. */
    public final EventOf<List<ChosenFile>> onUpload = eventOf(1, FormParam.files("p.files"));

    /** Makes a photo the main one. */
    public final EventOf<Long> onMain = eventOf(2, FormParam.asLong("p.fileId"));

    /** Removes a photo. */
    public final EventOf<Long> onRemove = eventOf(3, FormParam.asLong("p.fileId"));
}
