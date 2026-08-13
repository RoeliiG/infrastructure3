package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.repository.BottleRepository;
import be.kdg.rg.belroys.repository.DrinkRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The guest menu. Shows no cost, margin or pour cost - those are staff numbers.
 */
@Controller
public class MenuController {

    private final DrinkRepository drinks;
    private final BottleRepository bottles;

    public MenuController(DrinkRepository drinks, BottleRepository bottles) {
        this.drinks = drinks;
        this.bottles = bottles;
    }

    @GetMapping("/")
    public String menu(@RequestParam(required = false) String spirit, Model model) {

        model.addAttribute("drinks",
                spirit == null || spirit.isBlank()
                        ? drinks.findAllWithIngredients()
                        : drinks.findBySpiritWithIngredients(spirit));

        model.addAttribute("selected", spirit);

        model.addAttribute("spirits", bottles.findDistinctSpirits());

        return "menu";
    }
}
