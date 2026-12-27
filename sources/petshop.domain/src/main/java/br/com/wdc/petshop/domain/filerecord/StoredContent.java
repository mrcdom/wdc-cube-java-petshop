package br.com.wdc.petshop.domain.filerecord;

/**
 * A stored file's content: its bytes and their media type, under the key of its record ({@link FileRecord}).
 *
 * @param id the record's key
 */
public record StoredContent(long id, String type, byte[] data) {
}
