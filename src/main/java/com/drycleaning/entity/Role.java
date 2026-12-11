package com.drycleaning.entity;
public enum Role {
    CLIENT("Клиент"), MANAGER("Приёмщик"), ADMIN("Администратор");
    private final String label;
    Role(String label){this.label=label;}
    public String getLabel(){return label;}
}
