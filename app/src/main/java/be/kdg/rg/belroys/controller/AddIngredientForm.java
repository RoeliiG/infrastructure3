package be.kdg.rg.belroys.controller;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;


public class AddIngredientForm {

    @NotNull
    private Long bottleId;


    @NotNull
    @Positive
    private Integer pourMl;

    public Long getBottleId() {
        return bottleId;
    }

    public void setBottleId(Long bottleId) {
        this.bottleId = bottleId;
    }

    public Integer getPourMl() {
        return pourMl;
    }

    public void setPourMl(Integer pourMl) {
        this.pourMl = pourMl;
    }
}
