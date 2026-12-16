package com.homexa.app.models;

/**
 * One registered user, read from the "users" table.
 * It holds the password HASH and SALT only. The real password is never stored.
 */
public class User {

    private final long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String passwordHash;
    private final String passwordSalt;

    public User(long id, String fullName, String email, String phone,
                String passwordHash, String passwordSalt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
        this.passwordSalt = passwordSalt;
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPasswordSalt() {
        return passwordSalt;
    }
}
