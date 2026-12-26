package br.com.wdc.petshop.domain.user;

import java.util.List;

import br.com.wdc.framework.commons.serialization.KeyedEntity;
import br.com.wdc.petshop.domain.security.Profile;
import br.com.wdc.petshop.domain.unit.Unit;

/**
 * A member of the staff: who signs in, with one {@link Profile}, working in one or more units. The password is kept as
 * its SCRAM verifier, never as typed ({@code PasswordVerifiers}).
 */
public class User implements KeyedEntity {

    private Long id;

    public Long id() {
        return id;
    }

    public User withId(Long id) {
        this.id = id;
        return this;
    }

    private String login;

    public String login() {
        return login;
    }

    public User withLogin(String login) {
        this.login = login;
        return this;
    }

    private String name;

    public String name() {
        return name;
    }

    public User withName(String name) {
        this.name = name;
        return this;
    }

    /** The SCRAM verifier of the password. */
    private String password;

    public String password() {
        return password;
    }

    public User withPassword(String password) {
        this.password = password;
        return this;
    }

    private Profile profile;

    public Profile profile() {
        return profile;
    }

    public User withProfile(Profile profile) {
        this.profile = profile;
        return this;
    }

    /** The units the user works in, by key. */
    private List<Unit> units;

    public List<Unit> units() {
        return units;
    }

    public User withUnits(List<Unit> units) {
        this.units = units;
        return this;
    }

    @Override
    public Long key() {
        return id;
    }
}
