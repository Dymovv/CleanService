package com.drycleaning.entity;
public enum OrderStatus {
    ACCEPTED("Принято"), CLEANING("В чистке"), READY("Готово"), ISSUED("Выдано");
    private final String label;
    OrderStatus(String label){this.label=label;}
    public String getLabel(){return label;}
    public boolean canChangeTo(OrderStatus next){return next==this || next.ordinal()==ordinal()+1;}
}
