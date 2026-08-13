package be.kdg.rg.belroys.repository;

import be.kdg.rg.belroys.domain.Drink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DrinkRepository extends JpaRepository<Drink, Long> {
    List<Drink> findByIngredientsBottleSpiritIgnoreCase(String spirit);
}