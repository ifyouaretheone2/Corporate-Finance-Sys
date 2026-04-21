package com.company.finance.model;

public class Category {

    private String id;
    private String name;
    private TransactionType appliesTo;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public TransactionType getAppliesTo() {
        return appliesTo;
    }

    public void setAppliesTo(TransactionType appliesTo) {
        this.appliesTo = appliesTo;
    }
}
