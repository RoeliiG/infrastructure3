package be.kdg.rg.belroys.config;

import be.kdg.rg.belroys.domain.Bottle;
import be.kdg.rg.belroys.domain.Drink;
import be.kdg.rg.belroys.repository.BottleRepository;
import be.kdg.rg.belroys.repository.DrinkRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * Seeds the back bar and a handful of drinks on first startup, so the app is
 * never empty during a demo. Runs once: both repositories are checked, and
 * nothing is written if either already holds data - a redeploy or a restart
 * must never duplicate rows.
 *
 * Drink names, descriptions and menu prices for the BelRoy's-branded entries
 * are taken from the live menu at belroyscocktails.wixsite.com/cocktailbar.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final BottleRepository bottles;
    private final DrinkRepository drinks;

    public DataInitializer(BottleRepository bottles, DrinkRepository drinks) {
        this.bottles = bottles;
        this.drinks = drinks;
    }

    /*
     * Redis is a separate container with its own lifecycle. If the database is
     * ever recreated while Redis keeps running, the cache would still hold the
     * previous menu, so the seeder clears it on the way in.
     */
    @CacheEvict(cacheNames = {CacheConfig.MENU_CACHE, CacheConfig.SPIRITS_CACHE}, allEntries = true)
    @Override
    public void run(String... args) {
        if (bottles.count() > 0 || drinks.count() > 0) {
            return;
        }

        // --- original back bar ---
        Bottle beefeater = bottle("Beefeater", "Gin", 700, "18.40");
        Bottle houseGin = bottle("BelRoy's London Dry Gin", "Gin", 700, "31.00");
        Bottle campari = bottle("Campari", "Bitter", 700, "17.20");
        Bottle vermouth = bottle("Noilly Prat Dry", "Vermouth", 750, "12.90");
        Bottle havanaClub = bottle("Havana Club 7", "Rum", 700, "26.50");
        Bottle plantation = bottle("Plantation 3 Stars", "Rum", 700, "19.90");
        Bottle maraschino = bottle("Luxardo Maraschino", "Liqueur", 700, "27.40");
        Bottle violette = bottle("Crème de violette", "Liqueur", 500, "22.00");

        // --- BelRoy's menu additions (belroyscocktails.wixsite.com/cocktailbar) ---
        Bottle houseVodka = bottle("BelRoy's Vodka", "Vodka", 700, "28.00");
        Bottle eldorado12 = bottle("El Dorado 12YO", "Rum", 700, "34.90");
        Bottle plantationOftd = bottle("Plantation OFTD", "Rum", 700, "24.50");
        Bottle buffaloTrace = bottle("Buffalo Trace Bourbon", "Whiskey", 700, "23.90");
        Bottle ardbeg10 = bottle("Ardbeg 10YO", "Whiskey", 700, "39.90");
        Bottle burnsSingleMalt = bottle("Burns Single Malt", "Whiskey", 700, "27.00");
        Bottle michtersUs1 = bottle("Michter's US*1 Bourbon", "Whiskey", 700, "32.00");
        Bottle michtersRye = bottle("Michter's US*1 Rye", "Whiskey", 700, "34.00");
        Bottle pierreFerrand1840 = bottle("Pierre Ferrand 1840 Cognac", "Cognac", 700, "36.50");
        Bottle italianVermouth = bottle("Italian Vermouth", "Vermouth", 750, "13.50");
        Bottle kinaVermouth = bottle("Kina Vermouth", "Vermouth", 750, "16.90");
        Bottle dryCuracao = bottle("Dry Curaçao", "Liqueur", 700, "21.00");
        Bottle orgeat = bottle("Orgeat Syrup", "Syrup", 700, "9.50");
        Bottle coffeeLiqueur = bottle("Coffee Liqueur", "Liqueur", 700, "18.50");

        bottles.saveAll(List.of(
                beefeater, houseGin, campari, vermouth, havanaClub, plantation, maraschino, violette,
                houseVodka, eldorado12, plantationOftd, buffaloTrace, ardbeg10, burnsSingleMalt,
                michtersUs1, michtersRye, pierreFerrand1840, italianVermouth, kinaVermouth,
                dryCuracao, orgeat, coffeeLiqueur));

        // --- original drinks ---
        Drink negroni = new Drink();
        negroni.setName("Negroni");
        negroni.setDescription("Bitter, stirred, orange twist");
        negroni.setMenuPrice(new BigDecimal("13.00"));
        negroni.addIngredient(beefeater, 30);
        negroni.addIngredient(campari, 30);
        negroni.addIngredient(vermouth, 30);

        Drink aviation = new Drink();
        aviation.setName("Aviation");
        aviation.setDescription("BelRoy's London Dry Gin | Crème de violette | Maraschino | lemon");
        aviation.setMenuPrice(new BigDecimal("15.00"));
        aviation.addIngredient(houseGin, 45);
        aviation.addIngredient(violette, 15);
        aviation.addIngredient(maraschino, 10);

        Drink daiquiri = new Drink();
        daiquiri.setName("House Daiquiri");
        daiquiri.setDescription("Rum, lime, sugar. Shaken hard.");
        daiquiri.setMenuPrice(new BigDecimal("6.50"));
        daiquiri.addIngredient(havanaClub, 50);

        Drink oldCuban = new Drink();
        oldCuban.setName("Old Cuban");
        oldCuban.setDescription("Rum, lime, mint, sugar, Champagne");
        oldCuban.setMenuPrice(new BigDecimal("14.00"));
        oldCuban.addIngredient(plantation, 45);

        // --- BelRoy's Bar Classics ---
        Drink espressoMartini = new Drink();
        espressoMartini.setName("Espresso Martini");
        espressoMartini.setDescription("BelRoy's Vodka | coffee liqueur | espresso");
        espressoMartini.setMenuPrice(new BigDecimal("15.00"));
        espressoMartini.addIngredient(houseVodka, 40);
        espressoMartini.addIngredient(coffeeLiqueur, 20);

        Drink maiTai = new Drink();
        maiTai.setName("Mai Tai");
        maiTai.setDescription("BelRoy's Rum | dry Curaçao | orgeat | lime. Contains nuts.");
        maiTai.setMenuPrice(new BigDecimal("16.00"));
        maiTai.addIngredient(havanaClub, 45);
        maiTai.addIngredient(dryCuracao, 15);
        maiTai.addIngredient(orgeat, 10);

        Drink whiskeySour = new Drink();
        whiskeySour.setName("Whiskey Sour");
        whiskeySour.setDescription("Buffalo Trace Bourbon | Liefmans Kriek Brut syrup | lemon | walnut bitters | aquafaba");
        whiskeySour.setMenuPrice(new BigDecimal("15.00"));
        whiskeySour.addIngredient(buffaloTrace, 50);

        Drink penicillin = new Drink();
        penicillin.setName("Penicillin");
        penicillin.setDescription("Ardbeg 10YO & Burns Single Malt Whisky | ginger | honey | lemon");
        penicillin.setMenuPrice(new BigDecimal("15.00"));
        penicillin.addIngredient(ardbeg10, 35);
        penicillin.addIngredient(burnsSingleMalt, 15);

        // --- Highballs ---
        Drink moscowMule = new Drink();
        moscowMule.setName("Moscow Mule");
        moscowMule.setDescription("BelRoy's Vodka | Fever Tree ginger beer | lime | lemongrass");
        moscowMule.setMenuPrice(new BigDecimal("15.00"));
        moscowMule.addIngredient(houseVodka, 45);

        // --- Bottle Aged Cocktails ---
        Drink vesperMartini = new Drink();
        vesperMartini.setName("BelRoy's Vesper Martini");
        vesperMartini.setDescription("BelRoy's London Dry Gin | BelRoy's Vodka | Kina vermouth");
        vesperMartini.setMenuPrice(new BigDecimal("15.00"));
        vesperMartini.addIngredient(houseGin, 40);
        vesperMartini.addIngredient(houseVodka, 10);
        vesperMartini.addIngredient(kinaVermouth, 15);

        Drink boulevardier = new Drink();
        boulevardier.setName("Boulevardier");
        boulevardier.setDescription("Michter's US*1 Whiskeys | Italian vermouths | bitters");
        boulevardier.setMenuPrice(new BigDecimal("16.00"));
        boulevardier.addIngredient(michtersUs1, 30);
        boulevardier.addIngredient(italianVermouth, 30);

        Drink oldFashioned = new Drink();
        oldFashioned.setName("Old-Fashioned");
        oldFashioned.setDescription("Michter's US*1 & Buffalo Trace Kentucky Straight Bourbon | Michter's US*1 Rye | sugar | bitters");
        oldFashioned.setMenuPrice(new BigDecimal("16.00"));
        oldFashioned.addIngredient(michtersUs1, 25);
        oldFashioned.addIngredient(buffaloTrace, 25);
        oldFashioned.addIngredient(michtersRye, 10);

        Drink vieuxCarre = new Drink();
        vieuxCarre.setName("Vieux Carré");
        vieuxCarre.setDescription("Pierre Ferrand 1840 Cognac | Michter's Rye | Bénédictine | Italian vermouth | Peychaud's | absinthe");
        vieuxCarre.setMenuPrice(new BigDecimal("16.00"));
        vieuxCarre.addIngredient(pierreFerrand1840, 25);
        vieuxCarre.addIngredient(michtersRye, 25);
        vieuxCarre.addIngredient(italianVermouth, 15);

        drinks.saveAll(List.of(
                negroni, aviation, daiquiri, oldCuban,
                espressoMartini, maiTai, whiskeySour, penicillin,
                moscowMule, vesperMartini, boulevardier, oldFashioned, vieuxCarre));
    }

    private Bottle bottle(String name, String spirit, int volumeMl, String purchasePrice) {
        Bottle bottle = new Bottle();
        bottle.setName(name);
        bottle.setSpirit(spirit);
        bottle.setVolumeMl(volumeMl);
        bottle.setPurchasePrice(new BigDecimal(purchasePrice));
        return bottle;
    }
}
