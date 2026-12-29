package br.com.wdc.petshop.presentation.presenter.restricted.structs;

import java.util.Objects;

import br.com.wdc.framework.cube.Download;
import br.com.wdc.petshop.api.file.FileStructs.FileSummary;
import br.com.wdc.petshop.presentation.component.picture.Pictures;

/** A stored file as a screen offers it: a photo, an attachment; the file opens (an image) or is saved. */
public class FileItem {

    public Long id;

    public String name;

    /** The media type. */
    public String type;

    public Download file;

    public FileItem() {
        // a row the presenter fills field by field
    }

    public static FileItem of(FileSummary summary, Pictures pictures) {
        var item = new FileItem();
        item.id = summary.id();
        item.name = summary.name();
        item.type = summary.type();
        item.file = pictures.file(summary);
        return item;
    }

    /** Equal by value (the file by identity: the same file is the same download). */
    @Override
    public boolean equals(Object other) {
        return other instanceof FileItem that && Objects.equals(this.id, that.id)
                && Objects.equals(this.name, that.name)
                && Objects.equals(this.type, that.type) && this.file == that.file;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.name, this.type);
    }
}
