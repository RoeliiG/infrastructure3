package be.kdg.rg.belroys.repository;

import be.kdg.rg.belroys.domain.Drink;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DrinkRepository extends JpaRepository<Drink, Long> {

    /** True if any drink pours the given bottle. Guards deletion of a bottle in use. */
    boolean existsByIngredientsBottleId(Long bottleId);

    /*
     * Drink.ingredients is lazy and this app runs with open-in-view=false, so
     * touching it in a template would throw LazyInitializationException. These
     * queries fetch the graph up front, which also avoids N+1 selects.
     */

    @Query("""
            select distinct d from Drink d
            left join fetch d.ingredients i
            left join fetch i.bottle
            order by d.name
            """)
    List<Drink> findAllWithIngredients();

    /*
     * Filtering on a fetch-joined collection also filters what lands IN it, so
     * the obvious WHERE would return a Negroni filtered by "Gin" holding only
     * its gin. The subquery picks the drinks; the fetch join still loads every
     * pour of them.
     */
    @Query("""
            select distinct d from Drink d
            left join fetch d.ingredients i
            left join fetch i.bottle
            where exists (
                select 1 from DrinkIngredient x
                where x.drink = d and lower(x.bottle.spirit) = lower(:spirit)
            )
            order by d.name
            """)
    List<Drink> findBySpiritWithIngredients(@Param("spirit") String spirit);

    @Query("""
            select d from Drink d
            left join fetch d.ingredients i
            left join fetch i.bottle
            where d.id = :id
            """)
    Optional<Drink> findByIdWithIngredients(@Param("id") Long id);
}
