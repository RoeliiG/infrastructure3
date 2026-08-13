package be.kdg.rg.belroys.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Drink {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    private String description;

    @Positive
    private BigDecimal menuPrice;

    @OneToMany(mappedBy = "drink", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DrinkIngredient> ingredients = new ArrayList<>();

    public BigDecimal costPerServe() {
        return ingredients.stream()
                .map(DrinkIngredient::cost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal marginPercent() {
        if (menuPrice == null || menuPrice.signum() == 0) return BigDecimal.ZERO;
        return menuPrice.subtract(costPerServe())
                .divide(menuPrice, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getMenuPrice() {
        return menuPrice;
    }

    public void setMenuPrice(BigDecimal menuPrice) {
        this.menuPrice = menuPrice;
    }

    public List<DrinkIngredient> getIngredients() {
        return ingredients;
    }

    public void setIngredients(List<DrinkIngredient> ingredients) {
        this.ingredients = ingredients;
    }
}
