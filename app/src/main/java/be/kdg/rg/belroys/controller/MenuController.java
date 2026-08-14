package be.kdg.rg.belroys.controller;

import be.kdg.rg.belroys.service.MenuService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * The guest menu. Shows no cost, margin or pour cost - those are staff numbers.
 */
@Controller
public class MenuController {

    private final MenuService menu;

    public MenuController(MenuService menu) {
        this.menu = menu;
    }

    @GetMapping("/")
    public String menu(@RequestParam(required = false) String spirit, Model model) {

        /*
         * Branching here rather than inside the service keeps both calls going
         * through the proxy. A service method calling its own @Cacheable method
         * would bypass it and never hit the cache.
         */
        model.addAttribute("drinks",
                spirit == null || spirit.isBlank()
                        ? menu.fullMenu()
                        : menu.menuBySpirit(spirit));

        model.addAttribute("selected", spirit);

        model.addAttribute("spirits", menu.spiritFilters());

        return "menu";
    }
}
