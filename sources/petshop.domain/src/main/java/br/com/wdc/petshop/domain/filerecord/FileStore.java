package br.com.wdc.petshop.domain.filerecord;

import java.util.concurrent.atomic.AtomicReference;

/**
 * The stored files' contents, apart from their records ({@link FileRecordRepository}): a photo, an attachment. The
 * bytes travel over the remote channel (framework ADR 0103); this is where they are kept. In the request's transaction,
 * as the repositories.
 */
public interface FileStore {

    AtomicReference<FileStore> BEAN = new AtomicReference<>();

    /** Stores {@code content} under its key; a second put of the same key writes it again. */
    void put(StoredContent content);

    /** The content of {@code fileId}; {@code null} when there is none. */
    StoredContent get(long fileId);

    /** Removes the content of {@code fileId}; answers whether there was one. */
    boolean remove(long fileId);
}
