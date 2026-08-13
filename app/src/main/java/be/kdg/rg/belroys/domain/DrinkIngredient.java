package be.kdg.rg.belroys.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
public class DrinkIngredient {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Drink drink;

    @ManyToOne(optional = false)
    private Bottle bottle;

    @Positive
    private int pourMl;

    public BigDecimal cost() {
        return bottle.costPerMl().multiply(BigDecimal.valueOf(pourMl));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Drink getDrink() {
        return drink;
    }

    public void setDrink(Drink drink) {
        this.drink = drink;
    }

    public Bottle getBottle() {
        return bottle;
    }

    public void setBottle(Bottle bottle) {
        this.bottle = bottle;
    }

    public int getPourMl() {
        return pourMl;
    }

    public void setPourMl(int pourMl) {
        this.pourMl = pourMl;
    }
}
