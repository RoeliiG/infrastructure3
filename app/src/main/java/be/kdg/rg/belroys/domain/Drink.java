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
}