package be.kdg.rg.belroys.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

@Entity
public class Bottle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String name;

    @NotBlank
    private String spirit;         

    @Positive
    private int volumeMl;          

    @Positive
    private BigDecimal purchasePrice;

    /** the basis of every drink calculation */
    public BigDecimal costPerMl() {
        return purchasePrice.divide(BigDecimal.valueOf(volumeMl), 6, java.math.RoundingMode.HALF_UP);
    }

}