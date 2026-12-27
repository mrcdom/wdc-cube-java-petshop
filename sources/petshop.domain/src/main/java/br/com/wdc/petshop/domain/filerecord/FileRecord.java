package br.com.wdc.petshop.domain.filerecord;

import java.time.LocalDateTime;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.user.User;

/** The record of a stored file (a photo, an attachment, a banner); its content is stored apart. */
public class FileRecord implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public FileRecord withId(Long id) {
        this.id = id;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public FileRecord withName(String name) {
        this.name = name;
        return this;
    }

    /** The media type ({@code image/png}, ...). */
    private String type;

    public String type() {
        return type;
    }

    public FileRecord withType(String type) {
        this.type = type;
        return this;
    }

    /** In bytes. */
    private Integer size;

    public Integer size() {
        return size;
    }

    public FileRecord withSize(Integer size) {
        this.size = size;
        return this;
    }

    private LocalDateTime createdAt;

    public LocalDateTime createdAt() {
        return createdAt;
    }

    public FileRecord withCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
        return this;
    }

    /** Who stored it, by key; {@code null} for the seed's. */
    private User user;

    public User user() {
        return user;
    }

    public FileRecord withUser(User user) {
        this.user = user;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
