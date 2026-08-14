package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.domain.Bottle;
import be.kdg.rg.belroys.domain.Drink;
import be.kdg.rg.belroys.repository.BottleRepository;
import be.kdg.rg.belroys.repository.DrinkRepository;
import be.kdg.rg.belroys.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

/**
 * A drink is named first, then built one pour at a time. A single form that
 * grows ingredient rows would need JavaScript; this application is
 * server-rendered.
 */
@Controller
@RequestMapping("/drinks")
public class DrinkController {

    private final DrinkRepository drinks;
    private final BottleRepository bottles;
    private final MenuService menu;

    public DrinkController(DrinkRepository drinks, BottleRepository bottles, MenuService menu) {
        this.drinks = drinks;
        this.bottles = bottles;
        this.menu = menu;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("drink", new Drink());
        addList(model);
        return "drinks";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("drink") Drink drink,
                         BindingResult errors,
                         Model model) {

        if (errors.hasErrors()) {
            addList(model);
            return "drinks";
        }

        Drink saved = menu.saveDrink(drink);
        return "redirect:/drinks/" + saved.getId();
    }

    @GetMapping("/{id}")
    public String spec(@PathVariable Long id, Model model) {
        model.addAttribute("pour", new AddIngredientForm());
        addSpec(model, id);
        return "drink";
    }

    @PostMapping("/{id}/ingredients")
    public String addPour(@PathVariable Long id,
                          @Valid @ModelAttribute("pour") AddIngredientForm pour,
                          BindingResult errors,
                          Model model) {

        if (errors.hasErrors()) {
            addSpec(model, id);
            return "drink";
        }

        Drink drink = findOrThrow(id);
        Bottle bottle = bottles.findById(pour.getBottleId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such bottle"));

        drink.addIngredient(bottle, pour.getPourMl());
        menu.saveDrink(drink);

        return "redirect:/drinks/" + id;
    }

    @PostMapping("/{id}/ingredients/{ingredientId}/delete")
    public String removePour(@PathVariable Long id, @PathVariable Long ingredientId) {
        Drink drink = findOrThrow(id);
        drink.removeIngredient(ingredientId);
        menu.saveDrink(drink);
        return "redirect:/drinks/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id) {
        menu.deleteDrink(id);
        return "redirect:/drinks";
    }

    private void addList(Model model) {
        model.addAttribute("drinks", drinks.findAllWithIngredients());
    }

    private void addSpec(Model model, Long id) {
        model.addAttribute("drink", findOrThrow(id));
        model.addAttribute("bottles", bottles.findAllByOrderBySpiritAscNameAsc());
    }

    /** A drink id that is not in the database is a 404, not a 500. */
    private Drink findOrThrow(Long id) {
        return drinks.findByIdWithIngredients(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such drink"));
    }
}
