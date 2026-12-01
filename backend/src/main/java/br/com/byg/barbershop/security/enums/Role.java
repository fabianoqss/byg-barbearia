package br.com.byg.barbershop.security.enums;

public enum Role {
    CUSTOMER,
    BARBER;

    public String authority() {
        return "ROLE_" + name();
    }
}
