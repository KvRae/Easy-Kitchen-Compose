package com.kvrae.easykitchen.domain.util

import com.kvrae.easykitchen.domain.model.FoodFlag

/**
 * Detects meat, allergens, etc. from ingredient names with keyword rules.
 * Runs on-device, so diet filtering needs no network or AI calls. It is a best-effort
 * guide (labels like "stock" or "sausage" can vary), not a medical guarantee.
 */
object DietAnalyzer {

    /**
     * [exceptions] are taken out before looking for [keywords], so "butter beans and butter" is still dairy.
     * Any of [cancels] means the ingredient is made without it, such as "gluten free bread".
     */
    private class Rule(keywords: List<String>, exceptions: List<String> = emptyList(), cancels: List<String> = emptyList()) {
        // Tokenized once: matching runs for every ingredient of every recipe in a list.
        private val keywordWords = keywords.map(IngredientMatcher::words)
        private val exceptionWords = exceptions.map(IngredientMatcher::words).sortedByDescending { it.size }
        private val cancelWords = cancels.map(IngredientMatcher::words)

        fun matches(words: List<String>): Boolean {
            if (cancelWords.any { IngredientMatcher.containsWords(words, it) }) return false
            val left = exceptionWords.fold(words) { rest, exception -> rest.without(exception) }
            return keywordWords.any { IngredientMatcher.containsWords(left, it) }
        }

        private fun List<String>.without(run: List<String>): List<String> {
            if (!IngredientMatcher.containsWords(this, run)) return this
            val start = (0..size - run.size).first { subList(it, it + run.size) == run }
            // The empty word keeps the words around it from becoming a phrase
            return (take(start) + "" + drop(start + run.size)).without(run)
        }
    }

    private val SEPARATORS = Regex("[^\\p{L}\\p{N}]+")

    /** Ingredient names repeat a lot across recipes ("Onion", "Salt"), so results are remembered. */
    private val cache = java.util.concurrent.ConcurrentHashMap<String, Set<FoodFlag>>()
    private const val MAX_CACHE = 5_000

    private val MEAT_WORDS = listOf(
        "beef", "chicken", "lamb", "mutton", "veal", "turkey", "duck", "goose", "goat", "venison", "rabbit",
        "steak", "mince", "minced meat", "meatball", "sausage", "chorizo", "salami", "pepperoni", "bacon",
        "ham", "pork", "prosciutto", "pancetta", "lard", "gammon", "liver", "kidney", "oxtail", "brisket",
        "chicken stock", "beef stock", "gelatine", "gelatin", "suet", "black pudding", "merguez", "kielbasa",
        "frankfurter", "hot dog", "spare rib", "rib", "meat", "quail", "pheasant", "partridge", "pigeon",
        "bone marrow", "guanciale", "speck", "snail", "escargot", "frog", "tripe", "trotter", "shank",
        "chuck", "jamon", "jamón", "morcilla", "mortadella", "kabanos", "kolbász", "kolbasz", "biltong",
        "jerky", "marshmallow", "fruit flavoured jelly", "jello", "char siu", "falukorv", "salsiccia",
        "ponmo", "cow", "pig", "giblet", "tongue", "sweetbread", "pastrami", "bresaola", "nduja", "lardon",
        "pâté", "foie gras", "haggis", "ox", "bison", "ostrich", "boar", "hare", "poultry", "bologna",
        "bratwurst", "andouille", "chicharron", "crackling", "tallow", "dripping", "guinea fowl", "sirloin",
        "ribeye", "luncheon meat",
    )

    private val rules: Map<FoodFlag, Rule> = mapOf(
        FoodFlag.MEAT to Rule(
            MEAT_WORDS,
            exceptions = listOf(
                "vegetable stock", "veggie sausage", "rib of celery", "kidney bean", "vegetarian sausage",
                "vegetarian mince", "soya mince", "rib celery", "celery rib", "beef tomato", "goat cheese",
                "goat milk", "goat butter", "goat yogurt", "chicken egg", "duck egg", "quail egg", "goose egg",
                "duck sauce", "tuna steak", "fish steak", "salmon steak", "cod steak", "swordfish steak",
                "halibut steak", "hot dog bun", "cauliflower steak",
            ),
            cancels = listOf("vegan", "quorn", "meat free", "plant based"),
        ),
        FoodFlag.PORK to Rule(
            listOf(
                "pork", "bacon", "ham", "prosciutto", "pancetta", "lard", "gammon", "chorizo", "salami", "pepperoni",
                "black pudding", "kielbasa", "spare rib", "guanciale", "speck", "sausage", "kabanos", "kolbász",
                "kolbasz", "jamon", "jamón", "morcilla", "mortadella", "char siu", "falukorv", "salsiccia",
                "trotter", "pig", "hot dog", "frankfurter", "bratwurst", "andouille", "lardon", "nduja", "boar",
                "crackling", "chicharron", "bologna", "luncheon meat", "gelatine", "gelatin", "marshmallow",
                "fruit flavoured jelly", "jello",
            ),
            exceptions = listOf(
                "turkey bacon", "turkey ham", "chicken ham", "beef bacon", "beef sausage", "chicken sausage",
                "lamb sausage", "turkey sausage", "veal sausage", "merguez sausage", "vegetarian sausage",
                "veggie sausage", "beef hot dog", "chicken hot dog", "hot dog bun", "beef frankfurter",
                "chicken frankfurter", "beef salami", "beef pepperoni", "beef gelatine", "beef gelatin",
                "fish gelatine",
            ),
            cancels = listOf("vegan", "quorn", "halal", "meat free", "plant based"),
        ),
        FoodFlag.FISH to Rule(
            listOf(
                "fish", "salmon", "tuna", "cod", "haddock", "mackerel", "sardine", "anchovy", "trout", "tilapia",
                "sea bass", "bass", "halibut", "monkfish", "herring", "kipper", "pollock", "sole", "plaice",
                "swordfish", "red snapper", "snapper", "fish sauce", "worcestershire sauce", "bonito", "caviar",
                "roe", "anchovie", "hake", "barramundi", "catfish", "codfish", "stockfish", "milkfish", "anglerfish",
                "saltfish", "kingfish", "pilchard", "katsuobushi", "saba", "nam pla", "fishball", "negitoro",
                "aekjeot", "turbot", "perch", "carp", "eel", "skate", "whiting", "bream", "branzino", "sprat", "lox",
                "gravlax", "surimi", "dashi", "mahi mahi", "grouper", "mullet", "pike", "whitebait", "seafood",
                "caesar dressing",
            ),
            cancels = listOf("vegan"),
        ),
        FoodFlag.SHELLFISH to Rule(
            listOf(
                "prawn", "shrimp", "crab", "lobster", "mussel", "clam", "oyster", "scallop", "squid", "calamari",
                "octopus", "crayfish", "langoustine", "oyster sauce", "cockle", "seafood", "conch", "periwinkle",
                "bagoong", "terasi", "belacan", "prahok", "crabmeat", "snail", "escargot", "whelk", "abalone",
                "cuttlefish", "winkle",
            ),
            exceptions = listOf(
                "oyster mushroom",
            ),
            cancels = listOf("vegan"),
        ),
        FoodFlag.DAIRY to Rule(
            listOf(
                "milk", "butter", "cheese", "cream", "yogurt", "yoghurt", "ghee", "parmesan", "mozzarella",
                "cheddar", "feta", "ricotta", "mascarpone", "creme fraiche", "crème fraîche", "buttermilk",
                "custard", "paneer", "brie", "gruyere", "gruyère", "halloumi", "condensed milk", "whey", "stilton",
                "pecorino", "goat cheese", "double cream", "single cream", "sour cream", "white chocolate",
                "milk chocolate", "chocolate bar", "mars bar", "nutella", "caramel", "dulce de leche",
                "fromage frais", "quark", "parmigiano", "manchego", "emmental", "emmenthal", "malai", "queso",
                "leche flan", "khoa", "khova", "mawa", "ashta", "half and half", "kefir", "curd", "béchamel",
                "bechamel", "white sauce", "ice cream", "camembert", "gouda", "provolone", "burrata", "labneh",
                "skyr", "toffee", "fudge", "ranch",
            ),
            exceptions = listOf(
                "coconut milk", "coconut cream", "almond milk", "soy milk", "soya milk", "oat milk", "rice milk",
                "peanut butter", "almond butter", "cocoa butter", "butter bean", "cream of tartar", "shea butter",
                "cashew milk", "cashew butter", "hazelnut milk", "coconut yogurt", "soy yogurt", "soya yogurt",
                "bean curd", "lemon curd", "custard powder", "cream sherry",
            ),
            cancels = listOf("vegan", "dairy free", "non dairy", "plant based"),
        ),
        FoodFlag.EGGS to Rule(
            listOf(
                "egg", "egg yolk", "egg white", "mayonnaise", "meringue", "aioli", "aïoli", "tartar sauce",
                "tartare sauce", "hollandaise", "custard", "brioche", "sponge", "swiss roll", "cake", "ladyfinger",
                "lady finger", "russian dressing", "caesar dressing", "leche flan",
            ),
            exceptions = listOf(
                "egg plant", "custard powder", "cake flour", "fish cake", "rice cake", "cake yeast", "cake tofu",
                "cake fresh yeast",
            ),
            cancels = listOf("vegan", "egg free", "eggless"),
        ),
        FoodFlag.GLUTEN to Rule(
            listOf(
                "flour", "plain flour", "bread", "breadcrumb", "pasta", "spaghetti", "penne", "linguine",
                "fettuccine", "tagliatelle", "lasagne", "lasagna", "macaroni", "noodle", "couscous", "bulgur",
                "semolina", "barley", "rye", "wheat", "spelt", "pastry", "puff pastry", "filo", "phyllo", "tortilla",
                "pitta", "pita", "naan", "baguette", "brioche", "biscuit", "cracker", "beer", "soy sauce", "seitan",
                "udon", "orzo", "farfalle", "rigatoni", "ravioli", "tortellini", "gnocchi", "digestive biscuit",
                "cake", "sponge", "stout", "ale", "lager", "christmas pudding", "wonton", "bun", "toast", "ciabatta",
                "pretzel", "muffin", "freekeh", "falafel", "knafeh", "kataifi", "hoisin", "cookie", "pie crust",
                "pizza crust", "pizza base", "cannoli", "baking mix", "pancake mix", "cornbread", "sourdough",
                "egg roll", "spring roll", "wafer", "maida", "atta", "ladyfinger", "lady finger", "panko", "dough",
                "vermicelli", "crouton", "matzo", "malt", "ramen", "okonomiyaki sauce", "teriyaki", "croissant",
                "doughnut", "donut", "scone", "waffle", "pancake", "crepe", "farro", "kamut", "triticale",
                "wheat bran", "oyster sauce", "béchamel", "bechamel", "white sauce", "roux", "farina", "sevaiiya",
                "oreo", "cannelloni", "conchiglie", "pappardelle", "fusilli", "ditalini", "bucatini", "capellini",
                "angel hair", "orecchiette", "chapati", "roti", "paratha", "flatbread", "panettone", "swiss roll",
                "grain of choice", "seeds and grains", "hamburger", "pie",
            ),
            exceptions = listOf(
                "rice flour", "corn flour", "cornflour", "almond flour", "coconut flour", "chickpea flour",
                "gram flour", "rice noodle", "corn tortilla", "tamari", "potato flour", "tapioca flour",
                "buckwheat flour", "buckwheat noodle", "rice stick noodle", "rice vermicelli",
                "vermicelli rice noodle", "glass noodle", "shirataki noodle", "cassava flour", "yam flour",
                "plantain flour", "maize flour", "corn meal", "baobab leaf flour", "manioc flour", "teff flour",
                "lentil flour", "okpa flour", "bean flour", "soya flour", "soy flour", "sorghum flour",
                "millet flour", "arrowroot flour", "oat flour", "cake fresh yeast", "cake yeast", "cake tofu",
                "rice cake", "pasta sauce", "spaghetti sauce", "spaghetti squash", "bread spice", "ginger ale",
                "tortilla chip", "rice cracker", "rice paper",
            ),
            cancels = listOf("gluten free", "without gluten"),
        ),
        FoodFlag.NUTS to Rule(
            listOf(
                "almond", "walnut", "cashew", "pecan", "pistachio", "hazelnut", "macadamia", "brazil nut",
                "pine nut", "chestnut", "nut", "praline", "marzipan", "frangipane", "nutella", "hazlenut",
                "candlenut", "kemiri", "kimiri", "nougat", "nougatine", "acorn", "turkish delight", "pesto",
                "baklava", "amaretto", "amaretti", "gianduja",
            ),
            exceptions = listOf(
                "ground nut", "grape nut", "water chestnut", "chestnut mushroom", "tiger nut", "pea nut",
            ),
            cancels = listOf("nut free"),
        ),
        FoodFlag.PEANUTS to Rule(
            listOf(
                "peanut", "peanut butter", "groundnut", "satay", "ground nut", "pea nut",
            ),
        ),
        FoodFlag.SOY to Rule(
            listOf(
                "soy", "soya", "soy sauce", "tofu", "tempeh", "edamame", "miso", "tamari", "soybean", "hoisin",
                "teriyaki", "okonomiyaki sauce", "ponzu", "doubanjiang", "gochujang", "black bean sauce", "natto",
                "bean curd",
            ),
            cancels = listOf("soy free"),
        ),
        FoodFlag.SESAME to Rule(
            listOf(
                "sesame", "sesame oil", "sesame seed", "tahini", "hummus", "houmous", "halva",
                "za atar", "zaatar", "furikake", "dukkah", "tahina", "gomasio",
            ),
        ),
        FoodFlag.ALCOHOL to Rule(
            listOf(
                "wine", "red wine", "white wine", "beer", "ale", "stout", "rum", "brandy", "cognac", "vodka",
                "whisky", "whiskey", "gin", "sherry", "port", "marsala", "mirin", "sake", "liqueur", "kirsch",
                "amaretto", "cointreau", "grand marnier", "bourbon", "calvados", "cider", "madeira", "vermouth",
                "sambuca", "ouzo", "limoncello", "baileys", "kahlua", "tequila", "champagne", "prosecco", "lager",
                "shaoxing", "schnapps", "absinthe", "pisco", "triple sec", "curaçao", "mistrà",
            ),
            exceptions = listOf(
                "wine vinegar", "red wine vinegar", "white wine vinegar", "cider vinegar", "apple cider vinegar",
                "sherry vinegar", "rice wine vinegar", "ginger ale", "stout vinegar", "malt vinegar", "root beer",
                "champagne vinegar", "alcohol free beer",
            ),
            cancels = listOf("alcohol free", "non alcoholic"),
        ),
        FoodFlag.HONEY to Rule(listOf("honey")),
    )

    /** Flags for one ingredient name. */
    fun flagsFor(ingredient: String): Set<FoodFlag> {
        val key = IngredientMatcher.normalize(ingredient)
        cache[key]?.let { return it }
        // "Eggs, beaten" and "curds/yogurt" are words with marks between them
        val words = IngredientMatcher.words(ingredient.replace(SEPARATORS, " "))
        val flags = rules.filter { (_, rule) -> rule.matches(words) }.keys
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
