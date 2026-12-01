package br.com.byg.barbearia.seguranca.enums;

public enum Papel {
    CLIENTE,
    BARBEIRO;

    public String authority() {
        return "ROLE_" + name();
    }
}
