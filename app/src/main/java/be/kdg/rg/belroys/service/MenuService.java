package be.kdg.rg.belroys.service;

import be.kdg.rg.belroys.domain.Bottle;
import be.kdg.rg.belroys.domain.Drink;
import be.kdg.rg.belroys.domain.DrinkIngredient;
import be.kdg.rg.belroys.config.CacheConfig;
import be.kdg.rg.belroys.repository.BottleRepository;
import be.kdg.rg.belroys.repository.DrinkRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Reads for the guest menu, and the writes that invalidate them.
 *
 * Only the guest menu is cached. The staff screens read the repositories
 * directly and are never served from Redis: they are edited constantly and a
 * stale bottle price there would be worse than no cache at all.
 *
 * The write methods are thin wrappers over the repositories. They exist so
 * that every change to a bottle or a drink passes one @CacheEvict, instead of
 * the eviction rules being spread over the controllers.
 */
@Service
public class MenuService {

    private final DrinkRepository drinks;
    private final BottleRepository bottles;

    public MenuService(DrinkRepository drinks, BottleRepository bottles) {
        this.drinks = drinks;
        this.bottles = bottles;
    }

    @Cacheable(cacheNames = CacheConfig.MENU_CACHE, key = "'all'")
    public List<MenuItem> fullMenu() {
        return toMenuItems(drinks.findAllWithIngredients());
    }

    /*
     * The query matches the spirit case-insensitively, so ?spirit=Gin and
     * ?spirit=gin produce the same menu and must share one key. The prefix
     * keeps a category from ever colliding with the 'all' key above.
     */
    @Cacheable(cacheNames = CacheConfig.MENU_CACHE, key = "'spirit:' + #spirit.toLowerCase()")
    public List<MenuItem> menuBySpirit(String spirit) {
        return toMenuItems(drinks.findBySpiritWithIngredients(spirit));
    }

    /** The filter chips above the menu. Changes only when the back bar changes. */
    @Cacheable(cacheNames = CacheConfig.SPIRITS_CACHE, key = "'all'")
    public List<String> spiritFilters() {
        return bottles.findDistinctSpirits();
    }

    /*
     * A new or deleted bottle can add or remove a filter chip, so both caches
     * go. allEntries = true because one drink shows up under several spirit
     * keys and can move between them; clearing a single key would leave the
     * others stale. The cache holds a handful of keys, so this is cheap.
     */
    @CacheEvict(cacheNames = {CacheConfig.MENU_CACHE, CacheConfig.SPIRITS_CACHE}, allEntries = true)
    public void saveBottle(Bottle bottle) {
        bottles.save(bottle);
    }

    @CacheEvict(cacheNames = {CacheConfig.MENU_CACHE, CacheConfig.SPIRITS_CACHE}, allEntries = true)
    public void deleteBottle(Long id) {
        bottles.deleteById(id);
    }

    /** Covers creating a drink and adding or removing one of its pours. */
    @CacheEvict(cacheNames = CacheConfig.MENU_CACHE, allEntries = true)
    public Drink saveDrink(Drink drink) {
        return drinks.save(drink);
    }

    @CacheEvict(cacheNames = CacheConfig.MENU_CACHE, allEntries = true)
    public void deleteDrink(Long id) {
        drinks.deleteById(id);
    }

    /*
     * Called inside the cached methods, while the fetch-joined entities are
     * still loaded, so the lazy collection is read here and never reaches Redis.
     */
    private List<MenuItem> toMenuItems(List<Drink> found) {
        return found.stream().map(this::toMenuItem).toList();
    }

    private MenuItem toMenuItem(Drink drink) {
        List<String> pours = drink.getIngredients().stream()
                .map(DrinkIngredient::getBottle)
                .map(Bottle::getName)
                .toList();

        return new MenuItem(drink.getName(), drink.getDescription(), drink.getMenuPrice(), pours);
    }
}
