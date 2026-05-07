package com.sms.model;

/**
 * Registrar model class
 */
public class Registrar {
    private int registrarId;
    private String name;
    private String email;
    private String phone;
    private int userId;

    public Registrar() {
    }

    public Registrar(int registrarId, String name, String email, String phone, int userId) {
        this.registrarId = registrarId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.userId = userId;
    }

    public int getRegistrarId() {
        return registrarId;
    }

    public void setRegistrarId(int registrarId) {
        this.registrarId = registrarId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public int getUserId() {
        return userId;
    }

    public void setUserId(int userId) {
        this.userId = userId;
    }

    @Override
    public String toString() {
        return name;
    }
}
