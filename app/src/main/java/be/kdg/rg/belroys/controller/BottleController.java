package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.domain.Bottle;
import be.kdg.rg.belroys.repository.BottleRepository;
import be.kdg.rg.belroys.repository.DrinkRepository;
import be.kdg.rg.belroys.service.MenuService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/bottles")
public class BottleController {

    private final BottleRepository bottles;
    private final DrinkRepository drinks;
    private final MenuService menu;

    public BottleController(BottleRepository bottles, DrinkRepository drinks, MenuService menu) {
        this.bottles = bottles;
        this.drinks = drinks;
        this.menu = menu;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("bottle", new Bottle());
        addBackBar(model);
        return "bottles";
    }

    /** BindingResult must follow the validated object directly, or Spring throws instead of handing us the errors. */
    @PostMapping
    public String add(@Valid @ModelAttribute("bottle") Bottle bottle,
                      BindingResult errors,
                      Model model) {

        if (errors.hasErrors()) {
            // Re-render instead of redirecting, so the typed values and the errors survive.
            addBackBar(model);
            return "bottles";
        }

        menu.saveBottle(bottle);
        return "redirect:/bottles";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes flash) {
        // A bottle still poured in a drink cannot go: that drink would silently lose an ingredient.
        if (drinks.existsByIngredientsBottleId(id)) {
            flash.addFlashAttribute("error",
                    "That bottle is poured in a drink. Remove it from the drink first.");
            return "redirect:/bottles";
        }

        menu.deleteBottle(id);
        return "redirect:/bottles";
    }

    private void addBackBar(Model model) {
        List<Bottle> all = bottles.findAllByOrderBySpiritAscNameAsc();

        // LinkedHashMap keeps the order the query already sorted into.
        Map<String, List<Bottle>> byCategory = all.stream().collect(
                Collectors.groupingBy(Bottle::getSpirit, LinkedHashMap::new, Collectors.toList()));

        model.addAttribute("byCategory", byCategory);
    }
}
