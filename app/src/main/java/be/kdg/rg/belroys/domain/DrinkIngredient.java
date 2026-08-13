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
}