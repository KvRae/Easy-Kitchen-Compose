package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.domain.model.FoodFlag

/**
 * Detects meat, allergens, etc. from ingredient names with keyword rules.
 * Runs on-device, so diet filtering needs no network or AI calls. It is a best-effort
 * guide (labels like "stock" or "sausage" can vary), not a medical guarantee.
 */
object DietAnalyzer {

    private class Rule(keywords: List<String>, exceptions: List<String> = emptyList()) {
        // Tokenized once: matching runs for every ingredient of every recipe in a list.
        val keywordWords = keywords.map(IngredientMatcher::words)
        val exceptionWords = exceptions.map(IngredientMatcher::words)
    }

    /** Ingredient names repeat a lot across recipes ("Onion", "Salt"), so results are remembered. */
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Set<FoodFlag>>()
    private const val MAX_CACHE = 5_000

    private val MEAT_WORDS = listOf(
        "beef", "chicken", "lamb", "mutton", "veal", "turkey", "duck", "goose", "goat", "venison",
        "rabbit", "steak", "mince", "minced meat", "meatball", "sausage", "chorizo", "salami",
        "pepperoni", "bacon", "ham", "pork", "prosciutto", "pancetta", "lard", "gammon", "liver",
        "kidney", "oxtail", "brisket", "chicken stock", "beef stock", "gelatine", "gelatin",
        "suet", "black pudding", "merguez", "kielbasa", "frankfurter", "hot dog", "spare rib",
        "rib", "meat", "quail", "pheasant", "partridge", "pigeon", "bone marrow",
    )

    private val rules: Map<FoodFlag, Rule> = mapOf(
        FoodFlag.MEAT to Rule(
            MEAT_WORDS,
            exceptions = listOf(
                "vegetable stock", "vegan sausage", "veggie sausage", "rib of celery", "kidney bean",
                "vegetarian sausage", "vegetarian mince", "soya mince", "quorn",
            )
        ),
        FoodFlag.PORK to Rule(
            listOf(
                "pork", "bacon", "ham", "prosciutto", "pancetta", "lard", "gammon", "chorizo",
                "salami", "pepperoni", "black pudding", "kielbasa", "spare rib", "guanciale", "speck",
            ),
            exceptions = listOf("turkey bacon", "turkey ham", "chicken ham")
        ),
        FoodFlag.FISH to Rule(
            listOf(
                "fish", "salmon", "tuna", "cod", "haddock", "mackerel", "sardine", "anchovy", "trout",
                "tilapia", "sea bass", "bass", "halibut", "monkfish", "herring", "kipper", "pollock",
                "sole", "plaice", "swordfish", "red snapper", "snapper", "fish sauce", "worcestershire sauce",
                "bonito", "caviar", "roe",
            )
        ),
        FoodFlag.SHELLFISH to Rule(
            listOf(
                "prawn", "shrimp", "crab", "lobster", "mussel", "clam", "oyster", "scallop", "squid",
                "calamari", "octopus", "crayfish", "langoustine", "oyster sauce", "cockle",
            )
        ),
        FoodFlag.DAIRY to Rule(
            listOf(
                "milk", "butter", "cheese", "cream", "yogurt", "yoghurt", "ghee", "parmesan", "mozzarella",
                "cheddar", "feta", "ricotta", "mascarpone", "creme fraiche", "crème fraîche", "buttermilk",
                "custard", "paneer", "brie", "gruyere", "gruyère", "halloumi", "condensed milk", "whey",
                "stilton", "pecorino", "goat cheese", "double cream", "single cream", "sour cream",
            ),
            exceptions = listOf(
                "coconut milk", "coconut cream", "almond milk", "soy milk", "soya milk", "oat milk",
                "rice milk", "peanut butter", "almond butter", "cocoa butter", "butter bean",
                "butternut", "butternut squash", "cream of tartar", "vegan butter", "vegan cheese",
                "dairy free",
            )
        ),
        FoodFlag.EGGS to Rule(
            listOf("egg", "egg yolk", "egg white", "mayonnaise", "meringue", "aioli"),
            exceptions = listOf("vegan mayonnaise", "egg free")
        ),
        FoodFlag.GLUTEN to Rule(
            listOf(
                "flour", "plain flour", "bread", "breadcrumb", "pasta", "spaghetti", "penne", "linguine",
                "fettuccine", "tagliatelle", "lasagne", "lasagna", "macaroni", "noodle", "couscous",
                "bulgur", "semolina", "barley", "rye", "wheat", "spelt", "pastry", "puff pastry",
                "filo", "phyllo", "tortilla", "pitta", "pita", "naan", "baguette", "brioche", "biscuit",
                "cracker", "beer", "soy sauce", "seitan", "udon", "orzo", "farfalle", "rigatoni",
                "ravioli", "tortellini", "gnocchi", "digestive biscuit", "cake", "sponge",
            ),
            exceptions = listOf(
                "rice flour", "corn flour", "cornflour", "almond flour", "coconut flour", "chickpea flour",
                "gram flour", "buckwheat", "gluten free", "rice noodle", "corn tortilla", "tamari",
                "potato flour", "tapioca flour",
            )
        ),
        FoodFlag.NUTS to Rule(
            listOf(
                "almond", "walnut", "cashew", "pecan", "pistachio", "hazelnut", "macadamia", "brazil nut",
                "pine nut", "chestnut", "nut", "praline", "marzipan", "frangipane", "nutella",
            ),
            exceptions = listOf("coconut", "nutmeg", "butternut", "peanut", "peanut butter", "donut")
        ),
        FoodFlag.PEANUTS to Rule(listOf("peanut", "peanut butter", "groundnut", "satay")),
        FoodFlag.SOY to Rule(
            listOf("soy", "soya", "soy sauce", "tofu", "tempeh", "edamame", "miso", "tamari", "soybean")
        ),
        FoodFlag.SESAME to Rule(listOf("sesame", "sesame oil", "sesame seed", "tahini")),
        FoodFlag.ALCOHOL to Rule(
            listOf(
                "wine", "red wine", "white wine", "beer", "ale", "stout", "rum", "brandy", "cognac",
                "vodka", "whisky", "whiskey", "gin", "sherry", "port", "marsala", "mirin", "sake",
                "liqueur", "kirsch", "amaretto", "cointreau", "grand marnier", "bourbon", "calvados", "cider",
            ),
            exceptions = listOf(
                "wine vinegar", "red wine vinegar", "white wine vinegar", "cider vinegar",
                "apple cider vinegar", "sherry vinegar", "rice wine vinegar", "ginger ale",
            )
        ),
        FoodFlag.HONEY to Rule(listOf("honey")),
    )

    /** Flags for one ingredient name. */
    fun flagsFor(ingredient: String): Set<FoodFlag> {
        val key = IngredientMatcher.normalize(ingredient)
        cache[key]?.let { return it }
        val words = IngredientMatcher.words(ingredient)
        val flags = rules.filter { (_, rule) ->
            rule.keywordWords.any { IngredientMatcher.containsWords(words, it) } &&
                rule.exceptionWords.none { IngredientMatcher.containsWords(words, it) }
        }.keys
        if (cache.size < MAX_CACHE) cache[key] = flags
        return flags
    }

    /** All flags for a recipe, with the ingredients behind each. */
    fun analyze(ingredients: List<String>): Map<FoodFlag, List<String>> {
        val result = linkedMapOf<FoodFlag, MutableList<String>>()
        ingredients.filter { it.isNotBlank() }.forEach { ingredient ->
            flagsFor(ingredient).forEach { result.getOrPut(it) { mutableListOf() }.add(ingredient.trim()) }
        }
        return result
    }
}
