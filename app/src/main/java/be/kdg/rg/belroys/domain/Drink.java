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

    @NotNull
    @Positive
    private BigDecimal menuPrice;

    @OneToMany(mappedBy = "drink", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DrinkIngredient> ingredients = new ArrayList<>();

    /** Both sides of the relationship are set here; the cascade saves the new row with the drink. */
    public void addIngredient(Bottle bottle, int pourMl) {
        DrinkIngredient ingredient = new DrinkIngredient();
        ingredient.setDrink(this);
        ingredient.setBottle(bottle);
        ingredient.setPourMl(pourMl);
        ingredients.add(ingredient);
    }

    /** orphanRemoval = true on the mapping is what turns this list removal into a DELETE. */
    public void removeIngredient(Long ingredientId) {
        ingredients.removeIf(ingredient -> ingredientId.equals(ingredient.getId()));
    }

    /** What the liquid costs as a percentage of what the guest pays. */
    public BigDecimal pourCostPercent() {
        if (menuPrice == null || menuPrice.signum() == 0) return BigDecimal.ZERO;
        return costPerServe()
                .divide(menuPrice, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100));
    }

    /** What is left of the menu price after the liquid. */
    public BigDecimal grossMargin() {
        if (menuPrice == null) return BigDecimal.ZERO;
        return menuPrice.subtract(costPerServe());
    }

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
