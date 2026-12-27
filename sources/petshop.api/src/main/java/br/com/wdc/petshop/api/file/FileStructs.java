package br.com.wdc.petshop.api.file;

import java.util.List;
import java.util.Set;

import br.com.wdc.framework.api.ApiError;
import br.com.wdc.framework.api.Codecs;
import br.com.wdc.framework.api.JsonCodec;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectInput;
import br.com.wdc.framework.commons.serialization.ExtensibleObjectOutput;
import io.swagger.v3.oas.annotations.media.Schema;

/** What more than one action uses of the subject {@code file}: its errors, a file's record and a file to store. */
public final class FileStructs {

    /** The largest file, in bytes. */
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    /** The media types a file may have. */
    public static final Set<String> TYPES = Set.of("image/png", "image/jpeg", "image/gif", "image/webp",
            "image/svg+xml",
            "application/pdf", "text/csv", "text/plain");

    /** The media types a photo may have. */
    public static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/gif", "image/webp");

    private FileStructs() {
    }

    /** The failures of the subject {@code file}. */
    public enum Error implements ApiError {

        /** No such file. */
        FILE_NOT_FOUND(404, "No such file."),

        /** No file in the request. */
        NO_FILE(400, "No file was sent."),

        /** A type not accepted (its param {@code type}). */
        BAD_TYPE(400, "File type not accepted."),

        /** A file over {@link FileStructs#MAX_BYTES} (its param {@code name}). */
        TOO_LARGE(400, "The file exceeds 5 MB.");

        private final int status;

        private final String message;

        Error(int status, String message) {
            this.status = status;
            this.message = message;
        }

        @Override
        public String subject() {
            return "file";
        }

        @Override
        public int status() {
            return this.status;
        }

        @Override
        public String message() {
            return this.message;
        }
    }


    /**
     * A stored file: its record
     *
     * @param id the file's key
     * @param name the original name
     * @param type the media type
     * @param size the size, in bytes
     */
    @Schema(description = "A stored file: its record")
    public record FileSummary(
            @Schema(description = "The file's key") Long id,
            @Schema(description = "The original name") String name,
            @Schema(description = "The media type") String type,
            @Schema(description = "The size, in bytes") Integer size) {

        public static final JsonCodec<FileSummary> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, FileSummary value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("id");
                Codecs.LONG.write(out, value.id);
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("type");
                Codecs.STRING.write(out, value.type);
                out.name("size");
                Codecs.INT.write(out, value.size);
                out.endObject();
            }

            @Override
            public FileSummary read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                Long id = null;
                String name = null;
                String type = null;
                Integer size = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "id" -> id = Codecs.LONG.read(in);
                    case "name" -> name = Codecs.STRING.read(in);
                    case "type" -> type = Codecs.STRING.read(in);
                    case "size" -> size = Codecs.INT.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new FileSummary(id, name, type, size);
            }
        };
    }

    /**
     * A file to store
     *
     * @param name the original name
     * @param type the media type, as the client says
     * @param content the bytes (Base64), at most 5 MB
     */
    @Schema(description = "A file to store")
    public record NewFile(
            @Schema(description = "The original name") String name,
            @Schema(description = "The media type, as the client says") String type,
            @Schema(description = "The bytes (Base64), at most 5 MB") byte[] content) {

        public static final JsonCodec<NewFile> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, NewFile value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("name");
                Codecs.STRING.write(out, value.name);
                out.name("type");
                Codecs.STRING.write(out, value.type);
                out.name("content");
                Codecs.BYTES.write(out, value.content);
                out.endObject();
            }

            @Override
            public NewFile read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                String name = null;
                String type = null;
                byte[] content = null;
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "name" -> name = Codecs.STRING.read(in);
                    case "type" -> type = Codecs.STRING.read(in);
                    case "content" -> content = Codecs.BYTES.read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new NewFile(name, type, content);
            }
        };
    }

    /**
     * Files to store
     *
     * @param files the files, at least one
     */
    @Schema(description = "Files to store")
    public record Uploads(
            @Schema(description = "The files, at least one") List<NewFile> files) {

        public static final JsonCodec<Uploads> CODEC = new JsonCodec<>() {
            @Override
            public void write(ExtensibleObjectOutput out, Uploads value) {
                if (value == null) {
                    out.nullValue();
                    return;
                }
                out.beginObject();
                out.name("files");
                Codecs.listOf(NewFile.CODEC).write(out, value.files);
                out.endObject();
            }

            @Override
            public Uploads read(ExtensibleObjectInput in) {
                if (Codecs.isNull(in)) {
                    return null;
                }
                List<NewFile> files = List.of();
                in.beginObject();
                while (in.hasNext()) {
                    switch (in.nextName()) {
                    case "files" -> files = Codecs.listOf(NewFile.CODEC).read(in);
                    default -> in.skipValue();
                    }
                }
                in.endObject();
                return new Uploads(files);
            }
        };
    }
}
