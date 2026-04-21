package com.company.finance.dto;

import com.company.finance.model.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CategoryRequest {

    @NotBlank
    @Size(max = 64)
    private String name;

    @NotNull
    private TransactionType appliesTo;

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
