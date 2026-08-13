package be.kdg.rg.belroys.repository;

import be.kdg.rg.belroys.domain.Bottle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface BottleRepository extends JpaRepository<Bottle, Long> {

    List<Bottle> findAllByOrderBySpiritAscNameAsc();

    /** One column, distinct in the database - the menu filter does not need whole bottles. */
    @Query("select distinct b.spirit from Bottle b order by b.spirit")
    List<String> findDistinctSpirits();
}
