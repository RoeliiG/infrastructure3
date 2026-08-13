public interface DrinkRepository extends JpaRepository<Drink, Long> {
    List<Drink> findByIngredientsBottleSpiritIgnoreCase(String spirit);
}