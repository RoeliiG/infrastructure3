package be.kdg.rg.belroys.repository;

import be.kdg.rg.belroys.domain.Bottle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BottleRepository extends JpaRepository<Bottle, Long> {
}