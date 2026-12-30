package com.simran.tallys.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Offline keyword-to-Material-Vector matcher (zero internet, zero bloat).
 * Exact counterpart to iOS SmartIconMatcher.swift.
 */
object SmartIconMatcher {
    private val rules: List<Pair<List<String>, String>> = listOf(
        listOf("coffee", "cafe", "latte", "espresso", "tea", "chai", "matcha", "starbucks") to "coffee",
        listOf("beer", "wine", "bar", "pub", "club", "alcohol", "cocktail", "drinks", "drink", "liquor") to "drink",
        listOf("grocery", "groceries", "supermarket", "veggies", "vegetable", "fruit", "milk", "market", "mart", "blinkit", "zepto") to "cart",
        listOf("food", "meal", "dinner", "lunch", "breakfast", "brunch", "snack", "restaurant", "pizza", "burger", "biryani", "zomato", "swiggy", "eat", "bakery", "cake") to "food",

        listOf("electricity", "electric", "power", "current", "energy") to "bolt",
        listOf("water", "aqua") to "water",
        listOf("wifi", "internet", "broadband", "fiber", "data") to "wifi",
        listOf("phone", "mobile", "recharge", "sim", "telecom", "airtel", "jio") to "phone",
        listOf("gas", "cylinder", "lpg") to "flame",
        listOf("bill", "bills", "utility", "utilities", "invoice", "receipt", "paper") to "bill",

        listOf("hotel", "resort", "airbnb", "hostel", "stay", "lodge", "villa", "room", "booking") to "hotel",
        listOf("rent", "home", "house", "apartment", "flat", "mortgage", "furniture", "decor", "repair", "laundry", "maid") to "home",

        listOf("flight", "fly", "airline", "airport", "plane", "airfare") to "flight",
        listOf("beach", "goa", "bali", "phuket", "island", "maldives", "vacation", "holiday") to "sun",
        listOf("trip", "travel", "tour", "luggage", "visa", "passport") to "luggage",

        listOf("fuel", "petrol", "diesel", "ev", "charging") to "fuel",
        listOf("train", "metro", "subway", "rail", "tram", "irctc") to "train",
        listOf("bus", "shuttle", "coach") to "bus",
        listOf("bike", "bicycle", "cycle", "scooter", "scooty", "vespa", "motorcycle") to "bike",
        listOf("cab", "uber", "ola", "taxi", "auto", "ride", "car", "parking", "toll", "drive", "transport", "commute") to "car",

        listOf("clothes", "clothing", "shirt", "dress", "fashion", "zara", "apparel", "wear", "shoes", "sneaker", "nike") to "clothes",
        listOf("gift", "gifts", "present", "birthday", "wedding", "donation", "charity") to "gift",
        listOf("tech", "laptop", "mac", "ipad", "charger", "headphone", "electronics", "gadget", "camera", "apple") to "laptop",
        listOf("shopping", "shop", "amazon", "flipkart", "myntra", "mall", "store", "order", "purchase", "buy") to "bag",

        listOf("medicine", "medicines", "meds", "pharmacy", "chemist", "tablet", "drug", "pill") to "pills",
        listOf("doctor", "hospital", "clinic", "checkup", "dentist", "dental", "medical", "health", "therapy") to "health",
        listOf("gym", "fitness", "workout", "yoga", "sport", "sports", "run", "running", "tennis", "swim") to "gym",

        listOf("movie", "movies", "cinema", "film", "theatre", "netflix", "prime", "disney", "hotstar", "ott") to "movie",
        listOf("music", "spotify", "concert", "festival", "song", "dj") to "music",
        listOf("game", "games", "gaming", "ps5", "steam", "xbox", "fun", "party", "event", "ticket", "tickets") to "game",
        listOf("salon", "hair", "haircut", "barber", "spa", "massage", "skincare", "beauty") to "salon",
        listOf("pet", "pets", "dog", "cat", "vet", "pup", "kitten") to "pet",

        listOf("book", "books", "stationery", "pen", "notebook", "study", "course", "udemy", "tuition", "class", "school", "college", "education", "exam", "fee") to "book",
        listOf("office", "work", "software", "saas", "app", "subscription", "cloud", "domain", "hosting") to "work",

        listOf("loan", "emi", "debt", "credit", "card", "bank", "atm", "interest", "finance") to "card",
        listOf("tax", "taxes", "gst", "insurance", "policy", "premium") to "shield",
        listOf("invest", "investment", "stock", "stocks", "mutual", "sip", "crypto", "saving", "savings") to "chart",
        listOf("cash", "wallet", "money", "tip", "tips", "other", "misc") to "cash",
    )

    fun iconKeyFor(rawName: String, fallback: String = "tag"): String {
        val lower = rawName.trim().lowercase()
        if (lower.isEmpty()) return fallback

        val tokens = lower.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

        for ((keywords, key) in rules) {
            if (keywords.any { it == lower || tokens.contains(it) }) return key
        }

        val singulars = tokens.map { t ->
            when {
                t.endsWith("ies") && t.length > 4 -> t.dropLast(3) + "y"
                t.endsWith("s") && t.length > 3 -> t.dropLast(1)
                else -> t
            }
        }
        for ((keywords, key) in rules) {
            if (keywords.any { singulars.contains(it) }) return key
        }

        for ((keywords, key) in rules) {
            if (keywords.any { it.length >= 4 && lower.contains(it) }) return key
        }

        return fallback
    }

    fun vectorFor(key: String): ImageVector = when (key) {
        "coffee" -> Icons.Outlined.LocalCafe
        "drink" -> Icons.Outlined.LocalBar
        "cart" -> Icons.Outlined.ShoppingCart
        "food", "fork.knife" -> Icons.Outlined.Restaurant
        "bolt" -> Icons.Outlined.Bolt
        "water" -> Icons.Outlined.WaterDrop
        "wifi" -> Icons.Outlined.Wifi
        "phone" -> Icons.Outlined.PhoneAndroid
        "flame" -> Icons.Outlined.LocalFireDepartment
        "bill", "doc.text" -> Icons.Outlined.Description
        "hotel" -> Icons.Outlined.Hotel
        "home" -> Icons.Outlined.Home
        "flight", "airplane" -> Icons.Outlined.Flight
        "sun", "sun.max" -> Icons.Outlined.WbSunny
        "luggage", "suitcase" -> Icons.Outlined.Luggage
        "fuel", "fuelpump" -> Icons.Outlined.LocalGasStation
        "train", "tram" -> Icons.Outlined.Train
        "bus" -> Icons.Outlined.DirectionsBus
        "bike", "bicycle" -> Icons.Outlined.PedalBike
        "car" -> Icons.Outlined.DirectionsCar
        "clothes", "tshirt" -> Icons.Outlined.Checkroom
        "gift" -> Icons.Outlined.CardGiftcard
        "laptop", "laptopcomputer" -> Icons.Outlined.LaptopMac
        "bag" -> Icons.Outlined.ShoppingBag
        "pills" -> Icons.Outlined.Medication
        "health", "cross.case", "heart" -> Icons.Outlined.MedicalServices
        "gym", "dumbbell" -> Icons.Outlined.FitnessCenter
        "movie", "film" -> Icons.Outlined.Movie
        "music", "music.note" -> Icons.Outlined.MusicNote
        "game", "gamecontroller" -> Icons.Outlined.SportsEsports
        "salon", "scissors" -> Icons.Outlined.ContentCut
        "pet", "pawprint" -> Icons.Outlined.Pets
        "book", "graduationcap" -> Icons.AutoMirrored.Outlined.MenuBook
        "work", "briefcase" -> Icons.Outlined.WorkOutline
        "card", "creditcard" -> Icons.Outlined.CreditCard
        "shield" -> Icons.Outlined.Shield
        "chart" -> Icons.AutoMirrored.Outlined.TrendingUp
        "cash", "banknote" -> Icons.Outlined.Payments
        "repeat" -> Icons.Outlined.Repeat
        "circle.grid.2x2" -> Icons.Outlined.GridView
        else -> Icons.AutoMirrored.Outlined.Label
    }
}
