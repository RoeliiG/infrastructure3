package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.domain.Drink;
import be.kdg.rg.belroys.repository.DrinkRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * The number a bar manager actually opens: every drink, one row each, with
 * cost, price, margin and pour cost side by side so the whole list can be
 * scanned for the ones running over target.
 */
@Controller
public class CostingController {

    private final DrinkRepository drinks;

    public CostingController(DrinkRepository drinks) {
        this.drinks = drinks;
    }

    @GetMapping("/costing")
    public String costing(Model model) {
        model.addAttribute("drinks", drinks.findAllWithIngredients());
        model.addAttribute("target", Drink.POUR_COST_TARGET);
        return "costing";
    }
}
