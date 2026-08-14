package be.kdg.rg.belroys.service;

import java.math.BigDecimal;
import java.util.List;

/**
 * One line on the guest menu, flattened for caching.
 *
 * Deliberately carries no purchase price, cost or margin: those are staff
 * figures and this object is written to Redis, so anything on it leaves the
 * application. It also holds plain Strings instead of Bottle entities, which
 * is what makes it safe to serialise.
 *
 * @param pours the bottle names printed under the drink, in pour order
 */
public record MenuItem(
        String name,
        String description,
        BigDecimal menuPrice,
        List<String> pours) {
}
