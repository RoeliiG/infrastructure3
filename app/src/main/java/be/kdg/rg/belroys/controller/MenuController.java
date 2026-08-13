package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.repository.DrinkRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class MenuController {

    private final DrinkRepository drinks;

    public MenuController(DrinkRepository drinks) {
        this.drinks = drinks;
    }

    @GetMapping("/")
    public String menu(@RequestParam(required = false) String spirit, Model model) {
        model.addAttribute("drinks",
                spirit == null || spirit.isBlank()
                        ? drinks.findAll()
                        : drinks.findByIngredientsBottleSpiritIgnoreCase(spirit));
        model.addAttribute("selected", spirit);
        return "menu";
    }
}