package com.example.data.local

import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEntry
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.model.SquadMember
import com.example.domain.util.DateUtil
import java.util.UUID

object SeedDataProvider {
    const val SEED_VERSION = 5
    val LEGACY_DEFAULT_FAVORITE_IDS: Set<String> = setOf(
        "seed_haferflocken",
        "seed_vollkornbrot",
        "seed_skyr",
        "seed_eier",
        "seed_haehnchen"
    )
    private const val SEED_CREATED_AT = 1_700_000_000_000L

    private val SERVING_UNITS: Map<String, String> = mapOf(
        "seed_haferflocken" to "Portion",
        "seed_kernige_haferflocken" to "Portion",
        "seed_vollkornbrot" to "Scheibe",
        "seed_dinkelbrot" to "Scheibe",
        "seed_weizenbroetchen" to "Brötchen",
        "seed_koernerbroetchen" to "Brötchen",
        "seed_brezel" to "Brezel",
        "seed_laugenecke" to "Stück",
        "seed_croissant" to "Croissant",
        "seed_toastbrot" to "Scheibe",
        "seed_knaeckebrot" to "Scheibe",
        "seed_basismuesli" to "Portion",
        "seed_proteinmuesli" to "Portion",
        "seed_reiswaffeln" to "Stück",
        "seed_honig" to "EL",
        "seed_marmelade" to "EL",
        "seed_nussnougat" to "EL",
        "seed_skyr" to "Becher",
        "seed_magerquark" to "Portion",
        "seed_quark_20" to "Portion",
        "seed_joghurt_natur" to "Becher",
        "seed_griech_joghurt" to "Becher",
        "seed_koerniger_frischkaese" to "Becher",
        "seed_frischkaese_light" to "EL",
        "seed_mozzarella" to "Kugel",
        "seed_kaese" to "Scheibe",
        "seed_butter" to "TL",
        "seed_milch" to "Glas",
        "seed_buttermilch" to "Glas",
        "seed_haferdrink" to "Glas",
        "seed_mandeldrink" to "Glas",
        "seed_eier" to "Ei",
        "seed_haehnchenaufschnitt" to "Portion",
        "seed_kochschinken" to "Scheibe",
        "seed_salami" to "Portion",
        "seed_thunfisch" to "Dose",
        "seed_banane" to "Banane",
        "seed_apfel" to "Apfel",
        "seed_birne" to "Birne",
        "seed_orange" to "Orange",
        "seed_kiwi" to "Kiwi",
        "seed_avocado" to "Stück",
        "seed_olivenoel" to "EL",
        "seed_rapsoel" to "EL",
        "seed_erdnussbutter" to "EL",
        "seed_mandeln" to "Handvoll",
        "seed_walnuesse" to "Handvoll",
        "seed_cashews" to "Handvoll",
        "seed_chiasamen" to "EL",
        "seed_leinsamen" to "EL",
        "seed_pesto" to "EL",
        "seed_whey" to "Scoop",
        "seed_proteinriegel" to "Riegel",
        "seed_dunkelschokolade" to "Riegel",
        "seed_cappuccino" to "Tasse",
        "seed_apfelschorle" to "Flasche",
        "seed_orangensaft" to "Glas",
        "seed_doener" to "Döner",
        "seed_currywurst" to "Portion",
        "seed_pizza_margherita" to "Pizza",
        "seed_bagel" to "Bagel",
        "seed_ciabatta" to "Stück",
        "seed_baguette" to "Stück",
        "seed_pumpernickel" to "Scheibe",
        "seed_wrap_weizen" to "Wrap",
        "seed_wrap_vollkorn" to "Wrap",
        "seed_cornflakes" to "Portion",
        "seed_pfannkuchen" to "Stück",
        "seed_waffel" to "Waffel",
        "seed_ahornsirup" to "EL",
        "seed_apfelmus" to "Portion",
        "seed_leberwurst" to "Portion",
        "seed_vollmilch" to "Glas",
        "seed_schlagsahne" to "EL",
        "seed_schmand" to "EL",
        "seed_creme_fraiche" to "EL",
        "seed_saure_sahne" to "EL",
        "seed_kefir" to "Becher",
        "seed_ayran" to "Becher",
        "seed_ricotta" to "Portion",
        "seed_mascarpone" to "EL",
        "seed_cheddar" to "Scheibe",
        "seed_bergkaese" to "Scheibe",
        "seed_harzer" to "Rolle",
        "seed_ziegenkaese" to "Scheibe",
        "seed_tzatziki" to "EL",
        "seed_schweineschnitzel" to "Schnitzel",
        "seed_schnitzel_paniert" to "Schnitzel",
        "seed_bratwurst" to "Wurst",
        "seed_wiener_wuerstchen" to "Paar",
        "seed_leberkaese" to "Scheibe",
        "seed_frikadelle" to "Stück",
        "seed_mortadella" to "Scheibe",
        "seed_haehnchenschenkel" to "Keule",
        "seed_kabeljau" to "Filet",
        "seed_fischstaebchen" to "5 Stück",
        "seed_vegan_schnitzel" to "Schnitzel",
        "seed_kloesse" to "2 Klöße",
        "seed_aubergine" to "Stück",
        "seed_lauch" to "Stange",
        "seed_kohlrabi" to "Knolle",
        "seed_radieschen" to "Bund",
        "seed_knoblauch" to "2 Zehen",
        "seed_pfirsich" to "Stück",
        "seed_pflaume" to "2 Stück",
        "seed_mandarine" to "2 Stück",
        "seed_datteln" to "3 Stück",
        "seed_rosinen" to "Handvoll",
        "seed_brombeeren" to "Schale",
        "seed_mandelmus" to "EL",
        "seed_tahini" to "EL",
        "seed_haselnuesse" to "Handvoll",
        "seed_pistazien" to "Handvoll",
        "seed_sonnenblumenkerne" to "EL",
        "seed_sesam" to "EL",
        "seed_kokosoel" to "EL",
        "seed_ketchup" to "EL",
        "seed_mayonnaise" to "EL",
        "seed_senf" to "EL",
        "seed_sojasauce" to "EL",
        "seed_balsamico" to "EL",
        "seed_kartoffelchips" to "Handvoll",
        "seed_salzstangen" to "Portion",
        "seed_vollmilchschokolade" to "Reihe",
        "seed_gummibaerchen" to "Handvoll",
        "seed_butterkeks" to "5 Kekse",
        "seed_vanilleeis" to "2 Kugeln",
        "seed_schwarzkaffee" to "Tasse",
        "seed_latte_macchiato" to "Glas",
        "seed_cola" to "Dose",
        "seed_cola_zero" to "Dose",
        "seed_pils_bier" to "Flasche",
        "seed_rotwein" to "Glas",
        "seed_ruehrei" to "Portion"
    )

    fun createSeedFoods(): List<FoodProduct> = rawSeedFoods().map { food ->
        val unit = SERVING_UNITS[food.id]
        if (unit != null) food.copy(servingUnitLabel = unit) else food
    }

    private fun rawSeedFoods(): List<FoodProduct> = listOf(
        // Frühstück, Brot & Backwaren
        FoodProduct("seed_haferflocken", "Zarte Haferflocken", "Kölln", "4000540006203", 372.0, 13.5, 58.7, 7.0, 10.0, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kernige_haferflocken", "Kernige Haferflocken", "Kölln", "4000540006104", 368.0, 13.5, 58.7, 7.0, 10.0, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_vollkornbrot", "Roggen-Vollkornbrot", "Lieken Urkorn", "4000417014009", 215.0, 6.5, 41.0, 1.4, 7.8, 55, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_dinkelbrot", "Dinkel-Vollkornbrot", "Harry", "4004400210105", 224.0, 7.9, 41.5, 1.9, 6.9, 55, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_weizenbroetchen", "Weizenbrötchen (Bäcker)", null, null, 255.0, 8.2, 51.0, 1.5, 2.8, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_koernerbroetchen", "Mehrkornbrötchen", null, null, 268.0, 9.5, 44.5, 4.8, 5.6, 70, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_brezel", "Laugenbrezel", null, null, 288.0, 8.8, 56.5, 2.5, 2.4, 85, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_laugenecke", "Laugenecke", null, null, 338.0, 8.2, 42.0, 14.8, 2.3, 90, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_croissant", "Buttercroissant", null, null, 406.0, 8.2, 45.8, 21.0, 2.2, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_toastbrot", "Sandwichtoast Weizen", "Golden Toast", "4004400101205", 262.0, 8.5, 48.0, 3.5, 3.0, 38, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_knaeckebrot", "Knäckebrot Roggen", "Wasa", "7300400112109", 334.0, 9.0, 61.0, 1.5, 19.0, 26, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_basismuesli", "Früchtemüsli ohne Zuckerzusatz", "Alnatura", "4104420051102", 349.0, 9.5, 62.0, 5.2, 8.8, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_proteinmuesli", "Protein-Müsli Beeren", "Seitenbacher", "4014405012345", 376.0, 27.0, 44.0, 8.0, 9.2, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_reiswaffeln", "Reiswaffeln ungesalzen", "Alnatura", "4104420023451", 387.0, 7.8, 81.5, 2.8, 2.5, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_honig", "Blütenhonig", "Langnese", "4005471001019", 304.0, 0.4, 75.5, 0.0, 0.0, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_marmelade", "Erdbeerkonfitüre Extra", "Schwartau", "4007100101011", 232.0, 0.4, 56.0, 0.1, 1.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_nussnougat", "Nuss-Nougat-Creme", "Nutella", "4008400401621", 539.0, 6.3, 57.5, 30.9, 3.4, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Milchprodukte, Käse & Pflanzliche Alternativen
        FoodProduct("seed_skyr", "Skyr Natur", "Arla", "5711953084751", 63.0, 11.0, 4.0, 0.2, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_magerquark", "Speisequark Magerstufe", "Milbona", "2001234567890", 67.0, 12.0, 4.1, 0.2, 0.0, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_quark_20", "Speisequark 20% Fett", "Exquisa", "4006643001012", 104.0, 10.5, 3.8, 5.1, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_joghurt_natur", "Naturjoghurt 3,5% Fett", "Weihenstephan", "4008452014106", 69.0, 4.2, 4.8, 3.5, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_griech_joghurt", "Griechischer Joghurt 10%", "Fage", "5201054020111", 118.0, 5.5, 3.8, 9.5, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_koerniger_frischkaese", "Körniger Frischkäse (Hüttenkäse)", "Exquisa", "4006643002101", 98.0, 12.5, 2.5, 4.3, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_frischkaese_light", "Frischkäse Balance", "Philadelphia", "7622210101013", 148.0, 7.6, 4.5, 11.0, 0.3, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mozzarella", "Mozzarella Light", "Galbani", "8000430133102", 158.0, 20.5, 1.5, 8.0, 0.0, 125, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_feta", "Original Griechischer Feta", "Patros", "4000405001103", 276.0, 16.5, 0.7, 23.0, 0.0, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kaese", "Gouda jung (48% i.Tr.)", null, null, 356.0, 24.0, 0.0, 28.5, 0.0, 35, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_emmentaler", "Emmentaler gerieben", "Milbona", null, 382.0, 28.5, 0.0, 29.8, 0.0, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_parmesan", "Parmigiano Reggiano", null, null, 402.0, 32.0, 0.0, 30.0, 0.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_camembert", "Camembert 45% i.Tr.", "Géramont", "4000405012017", 295.0, 20.0, 0.5, 24.0, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_butter", "Deutsche Markenbutter", "Kerrygold", "4000400101105", 741.0, 0.7, 0.6, 82.0, 0.0, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_milch", "H-Milch 1,5% Fett", "Weihenstephan", "4008452011204", 47.0, 3.4, 4.9, 1.5, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_buttermilch", "Reine Buttermilch", "Müller", "4025500010115", 38.0, 3.5, 4.8, 0.5, 0.0, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_haferdrink", "Haferdrink Barista", "Oatly", "7394376616037", 59.0, 1.0, 6.6, 3.0, 0.8, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mandeldrink", "Mandeldrink ungesüßt", "Alpro", "5411188110835", 13.0, 0.4, 0.1, 1.1, 0.4, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sojajoghurt", "Soja-Joghurtalternative Natur", "Alpro", "5411188115472", 46.0, 4.0, 2.1, 2.3, 0.9, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Eier, Fleisch, Fisch & Pflanzliche Proteine
        FoodProduct("seed_eier", "Hühnerei (Größe M)", null, null, 143.0, 12.6, 0.7, 9.5, 0.0, 58, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_eiweiss", "Eiklar flüssig", null, null, 48.0, 10.8, 0.7, 0.1, 0.0, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_haehnchen", "Hähnchenbrustfilet", "Landjunker", null, 110.0, 23.0, 0.0, 1.8, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_haehnchenaufschnitt", "Hähnchenbrust-Aufschnitt", "Gutfried", "4000412011102", 102.0, 21.0, 1.0, 1.5, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_putenbrust", "Putenbrustfilet", null, null, 107.0, 24.0, 0.0, 1.0, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rinderhack_mager", "Rinderhackfleisch fettarm", null, null, 158.0, 21.0, 0.0, 8.0, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rindersteak", "Rinderhüftsteak", null, null, 134.0, 22.5, 0.0, 4.8, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schweinefilet", "Schweinefilet mager", null, null, 118.0, 22.0, 0.0, 3.0, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kochschinken", "Kochschinken mager", "Herta", "4001421001012", 108.0, 19.5, 1.0, 3.0, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_salami", "Salami klassisch", null, null, 378.0, 21.0, 1.0, 32.0, 0.0, 25, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_lachs", "Lachsfilet frisch", "Nordsee", null, 208.0, 20.4, 0.0, 13.4, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_raeucherlachs", "Räucherlachs", null, null, 185.0, 21.0, 0.5, 11.0, 0.0, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_forelle", "Forellenfilet geräuchert", null, null, 148.0, 22.5, 0.0, 6.5, 0.0, 125, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_garnelen", "Garnelen geschält", null, null, 85.0, 18.5, 0.5, 0.8, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_thunfisch", "Thunfisch im eigenen Saft", "Saupiquet", "8004030001012", 109.0, 25.5, 0.0, 0.8, 0.0, 140, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tofu", "Naturtofu fest", "Taifun", "4012359111011", 144.0, 15.8, 1.2, 8.4, 1.5, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_raeuchertofu", "Räuchertofu Mandel-Sesam", "Taifun", "4012359111103", 198.0, 18.5, 2.5, 12.2, 1.8, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tempeh", "Tempeh Natur", null, null, 193.0, 19.0, 7.6, 10.8, 5.2, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_seitan", "Seitan Natur", null, null, 148.0, 28.0, 4.5, 1.6, 0.5, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Sättigungsbeilagen, Getreide & Hülsenfrüchte
        FoodProduct("seed_reis", "Basmati Reis (roh)", "Oryza", "4000446010126", 352.0, 8.2, 77.5, 0.8, 1.3, 75, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_reis_gekocht", "Basmati Reis (gekocht)", null, null, 128.0, 2.8, 28.0, 0.3, 0.4, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_vollkornpasta", "Vollkorn Penne (roh)", "Barilla", "8076809513753", 348.0, 13.0, 65.0, 2.5, 6.5, 90, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pasta_gekocht", "Spaghetti / Nudeln (gekocht)", null, null, 148.0, 5.2, 29.0, 0.9, 1.8, 220, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kartoffeln", "Kartoffeln festkochend", null, null, 77.0, 2.0, 17.5, 0.1, 2.2, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_suesskartoffel", "Süßkartoffel", null, null, 86.0, 1.6, 20.1, 0.1, 3.0, 220, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_quinoa", "Quinoa (roh)", "Alnatura", null, 368.0, 14.1, 64.2, 6.1, 7.0, 70, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_couscous", "Couscous (roh)", null, null, 356.0, 12.8, 72.4, 1.2, 4.0, 75, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_linsen", "Rote Linsen (trocken)", "Alnatura", "4104420056121", 344.0, 24.5, 52.0, 1.5, 10.8, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kichererbsen", "Kichererbsen (Abtropfgewicht)", "Bonduelle", null, 128.0, 6.8, 17.5, 2.1, 5.4, 130, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kidneybohnen", "Kidneybohnen (Abtropfgewicht)", null, null, 105.0, 7.5, 15.0, 0.6, 6.5, 130, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_edamame", "Edamame geschält", null, null, 122.0, 11.9, 8.9, 5.2, 5.2, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Gemüse, Salate & Pilze
        FoodProduct("seed_brokkoli", "Brokkoli frisch", null, null, 34.0, 2.8, 6.6, 0.4, 2.6, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_paprika", "Paprika rot", null, null, 31.0, 1.0, 6.0, 0.3, 2.1, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tomaten", "Rispentomaten", null, null, 18.0, 0.9, 3.5, 0.2, 1.2, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_gurke", "Salatgurke", null, null, 15.0, 0.6, 2.2, 0.2, 0.7, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_karotten", "Karotten / Möhren", null, null, 41.0, 0.9, 9.6, 0.2, 2.8, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_zucchini", "Zucchini", null, null, 19.0, 1.6, 2.2, 0.4, 1.1, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_spinat", "Blattspinat frisch", null, null, 23.0, 2.9, 1.4, 0.4, 2.2, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_champignons", "Champignons braun", null, null, 22.0, 3.1, 0.6, 0.3, 1.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_spargel", "Grüner Spargel", null, null, 20.0, 2.2, 3.9, 0.1, 2.1, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rucola", "Rucola / Eisbergsalat", null, null, 20.0, 1.8, 2.4, 0.4, 1.5, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_zwiebeln", "Speisezwiebeln", null, null, 40.0, 1.1, 9.3, 0.1, 1.7, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sauerkraut", "Sauerkraut mild", "Hengstenberg", null, 19.0, 1.5, 2.5, 0.2, 2.4, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Obst & Avocado
        FoodProduct("seed_banane", "Banane", null, null, 89.0, 1.1, 22.8, 0.3, 2.6, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_apfel", "Apfel (Elstar)", null, null, 52.0, 0.3, 13.8, 0.2, 2.4, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_birne", "Birne", null, null, 57.0, 0.4, 15.2, 0.1, 3.1, 160, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_beeren", "Heidelbeeren frisch", null, null, 57.0, 0.7, 14.5, 0.3, 2.4, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_erdbeeren", "Erdbeeren frisch", null, null, 32.0, 0.7, 7.7, 0.3, 2.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_himbeeren", "Himbeeren", null, null, 52.0, 1.2, 11.9, 0.7, 6.5, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_orange", "Orange", null, null, 47.0, 0.9, 11.8, 0.1, 2.4, 160, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kiwi", "Kiwi", null, null, 61.0, 1.1, 14.7, 0.5, 3.0, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_trauben", "Weintrauben kernlos", null, null, 69.0, 0.7, 18.1, 0.2, 0.9, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mango", "Mango frisch", null, null, 60.0, 0.8, 15.0, 0.4, 1.6, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_wassermelone", "Wassermelone", null, null, 30.0, 0.6, 7.6, 0.2, 0.4, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_avocado", "Avocado Hass", null, null, 160.0, 2.0, 8.5, 14.7, 6.7, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Nüsse, Samen, Öle & Saucen
        FoodProduct("seed_olivenoel", "Natives Olivenöl Extra", "Bertolli", "8000320001012", 884.0, 0.0, 0.0, 100.0, 0.0, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rapsoel", "Rapsöl kaltgepresst", null, null, 884.0, 0.0, 0.0, 100.0, 0.0, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_erdnussbutter", "100% Erdnussbutter", "KoRo", "4260654780019", 594.0, 26.0, 12.0, 49.0, 8.5, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mandeln", "Mandeln naturbelassen", "Seeberger", "4008167113019", 579.0, 21.2, 21.6, 49.9, 12.5, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_walnuesse", "Walnusskerne", "Seeberger", null, 654.0, 15.2, 13.7, 65.2, 6.7, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cashews", "Cashewkerne naturbelassen", "Seeberger", null, 553.0, 18.2, 30.2, 43.8, 3.3, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_chiasamen", "Chiasamen", "Alnatura", null, 486.0, 16.5, 42.1, 30.7, 34.4, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_leinsamen", "Leinsamen geschrotet", "Alnatura", null, 476.0, 24.4, 7.7, 31.0, 28.0, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kuerbiskerne", "Kürbiskerne", null, null, 559.0, 30.2, 10.7, 49.0, 6.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_hummus", "Hummus Natur", "Popp", "4001815024107", 236.0, 6.8, 12.5, 16.8, 4.5, 50, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pesto", "Pesto alla Genovese", "Barilla", "8076809513722", 478.0, 4.5, 8.0, 47.0, 1.5, 25, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tomatensauce", "Passierte Tomaten / Sugo", "Mutti", "8005110000105", 36.0, 1.6, 5.2, 0.2, 1.5, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Fitness, Snacks, Getränke & Bistro-Klassiker
        FoodProduct("seed_whey", "Whey Protein Vanille", "ESN", "4260434770016", 392.0, 78.0, 6.2, 5.4, 0.8, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_proteinriegel", "Proteinriegel (60 g)", "ESN", null, 370.0, 34.0, 32.0, 14.0, 6.0, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_dunkelschokolade", "Zartbitter Schokolade 85%", "Lindt", "4000539111204", 584.0, 10.0, 22.0, 48.0, 14.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cappuccino", "Cappuccino (1,5% Milch)", null, null, 38.0, 2.5, 3.8, 1.2, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_apfelschorle", "Apfelschorle naturtrüb", null, null, 24.0, 0.1, 5.8, 0.0, 0.0, 330, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_orangensaft", "Orangensaft 100%", null, null, 45.0, 0.7, 9.5, 0.2, 0.2, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_doener", "Döner Kebab im Fladenbrot", null, null, 215.0, 12.0, 19.5, 9.5, 1.8, 350, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_currywurst", "Currywurst mit Sauce", null, null, 245.0, 10.5, 11.0, 17.5, 0.8, 220, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pommes", "Pommes Frites (Backofen)", null, null, 182.0, 3.0, 27.0, 6.2, 2.8, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pizza_margherita", "Pizza Margherita (Steinofen)", null, null, 242.0, 10.2, 31.0, 8.2, 2.1, 320, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // 105 weitere Alltags-Lebensmittel: Brot, Backwaren & Frühstück
        FoodProduct("seed_bagel", "Bagel Natur", null, null, 258.0, 9.5, 51.0, 1.5, 2.4, 85, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ciabatta", "Ciabatta", null, null, 265.0, 8.5, 50.0, 3.2, 2.5, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_baguette", "Baguette (Bäcker)", null, null, 270.0, 8.8, 55.0, 1.4, 2.7, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pumpernickel", "Pumpernickel Vollkorn", "Mestemacher", null, 195.0, 5.5, 38.0, 1.1, 8.5, 50, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_wrap_weizen", "Tortilla Wrap Weizen", "Santa Maria", null, 305.0, 8.2, 52.0, 6.5, 2.8, 62, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_wrap_vollkorn", "Tortilla Wrap Vollkorn", null, null, 285.0, 9.0, 45.0, 6.2, 6.5, 62, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cornflakes", "Cornflakes knusprig", "Kellogg's", null, 378.0, 7.0, 84.0, 0.9, 3.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pfannkuchen", "Pfannkuchen / Eierkuchen", null, null, 227.0, 6.4, 28.0, 9.7, 1.1, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_waffel", "Belgische Waffel", null, null, 310.0, 6.5, 42.0, 13.0, 1.5, 90, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ahornsirup", "Ahornsirup Grad A", "Alnatura", null, 260.0, 0.0, 67.0, 0.0, 0.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_apfelmus", "Apfelmus ohne Zuckerzusatz", "Odenwald", null, 52.0, 0.3, 12.0, 0.2, 1.6, 125, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_leberwurst", "Kalbsleberwurst fein", "Rügenwalder", null, 312.0, 13.5, 1.2, 28.0, 0.0, 25, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weitere Milchprodukte, Käse & Aufstriche
        FoodProduct("seed_vollmilch", "Frische Vollmilch 3,5% Fett", "Weihenstephan", null, 64.0, 3.3, 4.8, 3.5, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schlagsahne", "Schlagsahne 30% Fett", "Weihenstephan", null, 292.0, 2.4, 3.2, 30.0, 0.0, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schmand", "Schmand 24% Fett", null, null, 240.0, 2.8, 3.3, 24.0, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_creme_fraiche", "Crème fraîche", "Dr. Oetker", null, 292.0, 2.4, 2.9, 30.0, 0.0, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_saure_sahne", "Saure Sahne 10% Fett", null, null, 115.0, 3.1, 3.6, 10.0, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kefir", "Kefir mild 1,5%", "Kalinka", null, 45.0, 3.3, 4.4, 1.5, 0.0, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ayran", "Ayran", "Gazi", null, 37.0, 1.9, 2.7, 2.0, 0.0, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ricotta", "Ricotta", "Galbani", null, 152.0, 9.5, 3.5, 11.0, 0.0, 80, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mascarpone", "Mascarpone", "Galbani", null, 398.0, 4.8, 3.8, 41.0, 0.0, 50, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cheddar", "Cheddar gereift", "Kerrygold", null, 404.0, 25.0, 1.3, 33.0, 0.0, 35, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_bergkaese", "Allgäuer Bergkäse", null, null, 396.0, 28.0, 0.0, 31.5, 0.0, 35, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_harzer", "Harzer Käse / Handkäse", "Loose", null, 125.0, 30.0, 0.0, 0.5, 0.0, 50, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ziegenkaese", "Ziegenfrischkäse", "Chavroux", null, 245.0, 14.0, 2.0, 20.0, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tzatziki", "Tzatziki / Zaziki", "Apostels", null, 118.0, 3.8, 4.2, 9.5, 0.4, 60, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weitere Fleisch-, Wurst-, Fisch- & Veggie-Proteine
        FoodProduct("seed_rinderhack_klassik", "Rinderhackfleisch klassisch", null, null, 212.0, 19.5, 0.0, 15.0, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schweineschnitzel", "Schweineschnitzel natur", null, null, 112.0, 22.0, 0.0, 2.4, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schnitzel_paniert", "Schweineschnitzel paniert", null, null, 260.0, 18.0, 16.0, 13.5, 1.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_bratwurst", "Rostbratwurst", null, null, 295.0, 13.5, 1.0, 26.0, 0.0, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_wiener_wuerstchen", "Wiener Würstchen", "Meica", null, 258.0, 12.0, 1.0, 23.0, 0.0, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_leberkaese", "Fleischkäse / Leberkäse", null, null, 282.0, 12.5, 1.5, 25.0, 0.0, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_frikadelle", "Frikadelle / Boulette", null, null, 245.0, 15.0, 10.5, 15.8, 0.8, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_speck", "Schinkenspeck / Bacon gewürfelt", null, null, 290.0, 19.0, 0.5, 23.5, 0.0, 50, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mortadella", "Mortadella klassisch", null, null, 288.0, 13.0, 1.5, 25.5, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_haehnchenschenkel", "Hähnchenkeule ohne Knochen", null, null, 155.0, 19.5, 0.0, 8.5, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kabeljau", "Kabeljaufilet / Seelachs", null, null, 78.0, 17.5, 0.0, 0.7, 0.0, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_fischstaebchen", "Fischstäbchen", "Iglo", null, 224.0, 12.5, 19.5, 10.5, 1.2, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_matjes", "Matjesfilet", null, null, 228.0, 16.5, 0.5, 17.5, 0.0, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_falafel", "Falafel-Bällchen", null, null, 265.0, 11.5, 26.0, 11.5, 6.5, 140, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_vegan_schnitzel", "Veganes Mühlen Schnitzel", "Rügenwalder Mühle", null, 218.0, 14.0, 15.5, 10.5, 3.5, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ruehrei", "Rührei", null, null, 166.0, 11.5, 1.2, 12.8, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weitere Beilagen, Pasta, Reis & Hülsenfrüchte
        FoodProduct("seed_jasminreis", "Jasminreis (roh)", "Oryza", null, 351.0, 7.5, 78.5, 0.6, 1.2, 75, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_penne", "Penne / Fusilli Weizenpasta (roh)", "Barilla", null, 355.0, 12.0, 72.0, 1.5, 3.0, 90, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_gnocchi", "Kartoffel-Gnocchi", "Rana", null, 162.0, 4.2, 33.5, 0.8, 2.1, 220, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_spaetzle", "Eierspätzle frisch", "Bürger", null, 158.0, 5.8, 28.0, 2.2, 1.5, 220, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_bulgur", "Bulgur (trocken)", "Alnatura", null, 342.0, 12.3, 69.0, 1.3, 12.5, 75, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_polenta", "Polenta / Maisgrieß (trocken)", null, null, 354.0, 8.5, 75.5, 1.2, 3.8, 70, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kartoffelpueree", "Kartoffelpüree zubereitet", null, null, 88.0, 2.1, 14.5, 2.4, 1.6, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_bratkartoffeln", "Bratkartoffeln", null, null, 135.0, 2.5, 19.5, 5.0, 2.4, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_weisse_bohnen", "Weiße Bohnen (Abtropfgewicht)", null, null, 108.0, 7.8, 16.2, 0.5, 6.0, 130, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schwarze_bohnen", "Schwarze Bohnen (Abtropfgewicht)", null, null, 114.0, 8.0, 17.5, 0.6, 7.2, 130, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kloesse", "Kartoffelklöße halb & halb", "Pfanni", null, 122.0, 2.4, 26.5, 0.4, 1.8, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weiteres Alltags-Gemüse
        FoodProduct("seed_blumenkohl", "Blumenkohl frisch", null, null, 25.0, 1.9, 4.9, 0.3, 2.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rosenkohl", "Rosenkohl", null, null, 43.0, 3.4, 8.9, 0.3, 3.8, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rotkohl", "Apfelrotkohl", "Kühne", null, 56.0, 1.4, 10.5, 0.5, 2.5, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_gruene_bohnen", "Grüne Bohnen / Brechbohnen", null, null, 31.0, 1.8, 7.0, 0.2, 2.7, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_erbsen", "Junge Erbsen (TK)", "Iglo", null, 72.0, 5.0, 10.5, 0.5, 4.5, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mais", "Sonnenmais (Dose)", "Bonduelle", null, 86.0, 3.0, 16.5, 1.2, 2.5, 140, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_aubergine", "Aubergine", null, null, 25.0, 1.0, 5.9, 0.2, 3.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_lauch", "Lauch / Porree", null, null, 31.0, 1.5, 6.2, 0.3, 2.2, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sellerie", "Staudensellerie", null, null, 16.0, 0.7, 3.0, 0.2, 1.6, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kohlrabi", "Kohlrabi", null, null, 27.0, 1.7, 6.2, 0.1, 3.6, 180, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_radieschen", "Radieschen", null, null, 16.0, 0.7, 3.4, 0.1, 1.6, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rote_bete", "Rote Bete gekocht", null, null, 44.0, 1.7, 9.6, 0.2, 2.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kuerbis", "Hokkaido-Kürbis", null, null, 63.0, 1.7, 13.5, 0.5, 2.4, 250, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_knoblauch", "Knoblauch frisch", null, null, 149.0, 6.4, 33.1, 0.5, 2.1, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cherrytomaten", "Cherry- / Cocktailtomaten", null, null, 21.0, 0.9, 4.2, 0.2, 1.2, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weiteres Obst & Trockenfrüchte
        FoodProduct("seed_ananas", "Ananas frisch", null, null, 50.0, 0.5, 13.1, 0.1, 1.4, 160, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pfirsich", "Pfirsich / Nektarine", null, null, 42.0, 0.9, 9.5, 0.3, 1.5, 140, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pflaume", "Pflaume / Zwetschge", null, null, 46.0, 0.7, 11.4, 0.3, 1.4, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kirschen", "Süßkirschen", null, null, 63.0, 1.1, 16.0, 0.2, 2.1, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mandarine", "Mandarine / Clementine", null, null, 53.0, 0.8, 13.3, 0.3, 1.8, 120, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_zitrone", "Zitrone / Zitronensaft", null, null, 29.0, 1.1, 9.3, 0.3, 2.8, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_granatapfel", "Granatapfelkerne", null, null, 83.0, 1.7, 18.7, 1.2, 4.0, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_datteln", "Datteln getrocknet", "Seeberger", null, 282.0, 2.5, 75.0, 0.4, 8.0, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rosinen", "Rosinen / Sultaninen", "Seeberger", null, 299.0, 3.1, 79.2, 0.5, 3.7, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_brombeeren", "Brombeeren frisch", null, null, 43.0, 1.4, 9.6, 0.5, 5.3, 125, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weitere Nüsse, Nussmuse, Öle & Saucen
        FoodProduct("seed_mandelmus", "Weißes Mandelmus", "Rapunzel", null, 615.0, 22.0, 10.5, 53.0, 10.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_tahini", "Tahini / Sesammus", "Alnatura", null, 595.0, 17.0, 21.0, 53.8, 9.3, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_haselnuesse", "Haselnusskerne", "Seeberger", null, 628.0, 15.0, 16.7, 60.8, 9.7, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pistazien", "Pistazien geröstet", null, null, 562.0, 20.6, 27.5, 45.3, 10.3, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sonnenblumenkerne", "Sonnenblumenkerne", null, null, 584.0, 20.8, 20.0, 51.5, 8.6, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sesam", "Sesamsamen", null, null, 573.0, 17.7, 23.4, 49.7, 11.8, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kokosoel", "Kokosöl nativ", null, null, 862.0, 0.0, 0.0, 100.0, 0.0, 10, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_ketchup", "Tomatenketchup", "Heinz", "8715700407760", 102.0, 1.2, 23.2, 0.1, 0.8, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_mayonnaise", "Delikatess Mayonnaise", "Thomy", null, 725.0, 1.2, 1.8, 79.0, 0.0, 20, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_senf", "Mittelscharfer Senf", "Löwensenf", null, 108.0, 6.0, 6.5, 5.5, 3.5, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_sojasauce", "Sojasauce klassisch", "Kikkoman", null, 77.0, 10.0, 3.2, 0.0, 0.8, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_balsamico", "Aceto Balsamico di Modena", "Kühne", null, 98.0, 0.5, 20.0, 0.0, 0.0, 15, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_kokosmilch", "Kokosmilch", "Aroy-D", null, 190.0, 1.8, 3.2, 18.5, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_oliven", "Oliven ohne Stein", null, null, 145.0, 1.0, 3.8, 14.0, 3.2, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),

        // Weitere Snacks, Süßes & Getränke
        FoodProduct("seed_kartoffelchips", "Kartoffelchips Ungarisch", "Funny-Frisch", "4001242001018", 534.0, 5.8, 49.0, 34.0, 4.4, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_salzstangen", "Salzstangen", "Lorenz", null, 385.0, 10.5, 75.0, 3.5, 3.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_popcorn", "Popcorn salzig", null, null, 450.0, 9.0, 58.0, 20.0, 10.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_vollmilchschokolade", "Alpenvollmilch Schokolade", "Milka", "7622210100115", 530.0, 6.3, 59.0, 29.5, 1.8, 25, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_gummibaerchen", "Goldbären", "Haribo", "4001686301234", 343.0, 6.9, 77.0, 0.5, 0.0, 40, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_butterkeks", "Butterkeks", "Leibniz", "4017100110119", 437.0, 8.5, 73.0, 12.0, 2.5, 30, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_vanilleeis", "Vanilleeis Bourbon", "Mövenpick", null, 207.0, 3.5, 24.0, 11.0, 0.5, 100, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_schwarzkaffee", "Kaffee schwarz / Espresso", null, null, 2.0, 0.1, 0.0, 0.0, 0.0, 200, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_latte_macchiato", "Latte Macchiato (1,5% Milch)", null, null, 42.0, 2.6, 3.8, 1.3, 0.0, 280, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cola", "Cola klassisch", "Coca-Cola", "5449000000996", 42.0, 0.0, 10.6, 0.0, 0.0, 330, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_cola_zero", "Cola Zero", "Coca-Cola", "5449000131805", 0.0, 0.0, 0.0, 0.0, 0.0, 330, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_pils_bier", "Pils Bier", null, null, 43.0, 0.5, 3.1, 0.0, 0.0, 330, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT),
        FoodProduct("seed_rotwein", "Rotwein / Weißwein trocken", null, null, 82.0, 0.1, 2.0, 0.0, 0.0, 150, isCustom = false, isFavorite = false, createdAt = SEED_CREATED_AT)
    )

    data class DemoBundle(
        val entries: List<DiaryEntry>,
        val measurements: List<BodyMeasurement>,
        val activities: List<ActivityEntry>,
        val squadMembers: List<SquadMember>
    )

    fun createDemoWeek(): DemoBundle {
        val entries = mutableListOf<DiaryEntry>()
        val measurements = mutableListOf<BodyMeasurement>()
        val activities = mutableListOf<ActivityEntry>()
        val now = System.currentTimeMillis()
        val foods = createSeedFoods().associateBy { it.id }

        fun addFoodEntry(daysAgo: Int, meal: MealType, foodId: String, grams: Int, offsetMin: Long) {
            val f = foods[foodId] ?: return
            val factor = grams / 100.0
            entries += DiaryEntry(
                id = "demo_entry_${UUID.randomUUID()}",
                dateKey = DateUtil.daysAgoKey(daysAgo),
                meal = meal.id,
                productId = f.id,
                name = f.name,
                brand = f.brand,
                barcode = f.barcode,
                grams = grams,
                kcal = kotlin.math.round(f.kcalPer100g * factor).toInt(),
                protein = kotlin.math.round(f.proteinPer100g * factor * 10.0) / 10.0,
                carbs = kotlin.math.round(f.carbsPer100g * factor * 10.0) / 10.0,
                fat = kotlin.math.round(f.fatPer100g * factor * 10.0) / 10.0,
                fiber = kotlin.math.round(f.fiberPer100g * factor * 10.0) / 10.0,
                isQuickAdd = false,
                isCustomEntry = false,
                isDemo = true,
                createdAt = now - daysAgo * 86_400_000L + offsetMin * 60_000L
            )
        }

        for (day in 0..13) {
            val dateKey = DateUtil.daysAgoKey(day)
            // Breakfast variation
            addFoodEntry(day, MealType.FRUEHSTUECK, "seed_haferflocken", 60, 10)
            addFoodEntry(day, MealType.FRUEHSTUECK, "seed_skyr", 200, 12)
            addFoodEntry(day, MealType.FRUEHSTUECK, "seed_beeren", 80, 14)

            // Lunch variation
            if (day % 2 == 0) {
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_haehnchen", 180, 120)
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_reis", 80, 122)
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_brokkoli", 200, 124)
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_olivenoel", 10, 126)
            } else {
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_lachs", 160, 120)
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_kartoffeln", 260, 122)
                addFoodEntry(day, MealType.MITTAGESSEN, "seed_paprika", 150, 124)
            }

            // Dinner variation
            if (day % 3 == 0) {
                addFoodEntry(day, MealType.ABENDESSEN, "seed_vollkornbrot", 110, 360)
                addFoodEntry(day, MealType.ABENDESSEN, "seed_eier", 116, 362)
                addFoodEntry(day, MealType.ABENDESSEN, "seed_avocado", 80, 364)
            } else {
                addFoodEntry(day, MealType.ABENDESSEN, "seed_magerquark", 250, 360)
                addFoodEntry(day, MealType.ABENDESSEN, "seed_banane", 120, 362)
                addFoodEntry(day, MealType.ABENDESSEN, "seed_mandeln", 25, 364)
            }

            // Snacks
            if (day % 2 == 0) {
                addFoodEntry(day, MealType.SNACKS, "seed_apfel", 150, 480)
                addFoodEntry(day, MealType.SNACKS, "seed_whey", 30, 482)
            } else {
                addFoodEntry(day, MealType.SNACKS, "seed_dunkelschokolade", 20, 480)
                addFoodEntry(day, MealType.SNACKS, "seed_erdnussbutter", 20, 482)
            }

            // Body weight trend (gentle -0.8 kg loss over 14 days)
            if (day % 2 == 0 || day == 0) {
                val weight = kotlin.math.round((78.4 + day * 0.06) * 10.0) / 10.0
                measurements += BodyMeasurement(
                    id = "demo_body_$day",
                    dateKey = dateKey,
                    weightKg = weight,
                    heightCm = 176.0,
                    note = if (day == 0) "Morgens nüchtern" else null,
                    isDemo = true,
                    createdAt = now - day * 86_400_000L
                )
            }

            // Activities 4x per week
            when (day % 4) {
                0 -> activities += ActivityEntry(
                    id = "demo_act_$day",
                    dateKey = dateKey,
                    name = "Krafttraining Oberkörper",
                    category = ActivityCategory.KRAFTTRAINING.id,
                    durationMin = 55,
                    kcalBurned = 340,
                    isDemo = true,
                    createdAt = now - day * 86_400_000L + 300_000L
                )
                2 -> activities += ActivityEntry(
                    id = "demo_act_$day",
                    dateKey = dateKey,
                    name = "Laufen am Fluss (6,5 km)",
                    category = ActivityCategory.LAUFEN.id,
                    durationMin = 38,
                    kcalBurned = 410,
                    isDemo = true,
                    createdAt = now - day * 86_400_000L + 300_000L
                )
            }
        }

        val squadMembers = listOf(
            SquadMember("demo_squad_1", "demo-lena-01", "Lena M.", "GW-LENA92", isDemo = true, cheersCount = 7),
            SquadMember("demo_squad_2", "demo-jonas-02", "Jonas K.", "GW-JONAS4", isDemo = true, cheersCount = 4)
        )

        return DemoBundle(entries, measurements, activities, squadMembers)
    }
}
