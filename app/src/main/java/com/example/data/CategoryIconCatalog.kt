package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.DirectionsRun
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryIconEntry(
  val key: String,
  val icon: ImageVector,
  val topicBn: String,
  val topicEn: String,
  val searchTerms: String,
)

object CategoryIconCatalog {

  private const val TOPIC_FOOD = "খাবার ও পানীয়"
  private const val TOPIC_FOOD_EN = "Food & Drink"
  private const val TOPIC_TRANSPORT = "যাতায়াত ও গাড়ি"
  private const val TOPIC_TRANSPORT_EN = "Transport & Travel"
  private const val TOPIC_SHOPPING = "কেনাকাটা ও বাজার"
  private const val TOPIC_SHOPPING_EN = "Shopping & Groceries"
  private const val TOPIC_HOME = "বাড়ি ও বিল"
  private const val TOPIC_HOME_EN = "Home & Utilities"
  private const val TOPIC_HEALTH = "স্বাস্থ্য ও যত্ন"
  private const val TOPIC_HEALTH_EN = "Health & Care"
  private const val TOPIC_EDU = "শিক্ষা ও অফিস"
  private const val TOPIC_EDU_EN = "Education & Work"
  private const val TOPIC_FUN = "বিনোদন ও শখ"
  private const val TOPIC_FUN_EN = "Entertainment & Hobby"
  private const val TOPIC_FINANCE = "টাকা, সঞ্চয় ও ঋণ"
  private const val TOPIC_FINANCE_EN = "Finance & Savings"
  private const val TOPIC_FAMILY = "পরিবার ও উপহার"
  private const val TOPIC_FAMILY_EN = "Family & Gifts"
  private const val TOPIC_TECH = "মোবাইল, টেক ও অন্যান্য"
  private const val TOPIC_TECH_EN = "Tech & Misc"

  val entries: List<CategoryIconEntry> =
    listOf(
      // 1. Food & Drink (14)
      CategoryIconEntry("restaurant", Icons.Rounded.Restaurant, TOPIC_FOOD, TOPIC_FOOD_EN, "খাবার হোটেল রেস্টুরেন্ট ভাত food restaurant meal"),
      CategoryIconEntry("coffee", Icons.Rounded.LocalCafe, TOPIC_FOOD, TOPIC_FOOD_EN, "চা কফি ক্যাফে tea coffee cafe"),
      CategoryIconEntry("fastfood", Icons.Rounded.Fastfood, TOPIC_FOOD, TOPIC_FOOD_EN, "ফাস্টফুড বার্গার নাস্তা snack burger fastfood"),
      CategoryIconEntry("pizza", Icons.Rounded.LocalPizza, TOPIC_FOOD, TOPIC_FOOD_EN, "পিৎজা নাস্তা pizza"),
      CategoryIconEntry("bakery", Icons.Rounded.BakeryDining, TOPIC_FOOD, TOPIC_FOOD_EN, "বেকারি কেক রুটি bakery cake bread"),
      CategoryIconEntry("breakfast", Icons.Rounded.BreakfastDining, TOPIC_FOOD, TOPIC_FOOD_EN, "সকালের নাস্তা breakfast"),
      CategoryIconEntry("lunch", Icons.Rounded.LunchDining, TOPIC_FOOD, TOPIC_FOOD_EN, "দুপুরের খাবার lunch"),
      CategoryIconEntry("dinner", Icons.Rounded.DinnerDining, TOPIC_FOOD, TOPIC_FOOD_EN, "রাতের খাবার dinner"),
      CategoryIconEntry("icecream", Icons.Rounded.Icecream, TOPIC_FOOD, TOPIC_FOOD_EN, "আইসক্রিম মিষ্টি dessert icecream"),
      CategoryIconEntry("cake", Icons.Rounded.Cake, TOPIC_FOOD, TOPIC_FOOD_EN, "কেক জন্মদিন উৎসব cake party"),
      CategoryIconEntry("drink", Icons.Rounded.LocalBar, TOPIC_FOOD, TOPIC_FOOD_EN, "পানীয় জুস drink juice"),
      CategoryIconEntry("water", Icons.Rounded.WaterDrop, TOPIC_FOOD, TOPIC_FOOD_EN, "পানি জল water"),
      CategoryIconEntry("takeout", Icons.Rounded.TakeoutDining, TOPIC_FOOD, TOPIC_FOOD_EN, "পার্সেল ডেলিভারি takeout delivery"),
      CategoryIconEntry("rice", Icons.Rounded.RiceBowl, TOPIC_FOOD, TOPIC_FOOD_EN, "ভাত বিরিয়ানি খাবার rice bowl"),

      // 2. Transport & Travel (14)
      CategoryIconEntry("bus", Icons.Rounded.DirectionsBus, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "বাস ভাড়া যাতায়াত bus transport"),
      CategoryIconEntry("car", Icons.Rounded.DirectionsCar, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "গাড়ি প্রাইভেট কার উবার পাঠাও car taxi"),
      CategoryIconEntry("taxi", Icons.Rounded.LocalTaxi, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "ট্যাক্সি সিএনজি রিকশা cng taxi cab"),
      CategoryIconEntry("bike", Icons.AutoMirrored.Rounded.DirectionsBike, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "সাইকেল বাইক রিকশা bike cycle"),
      CategoryIconEntry("motorcycle", Icons.Rounded.TwoWheeler, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "মোটরসাইকেল বাইক পাঠাও motorcycle"),
      CategoryIconEntry("train", Icons.Rounded.Train, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "ট্রেন মেট্রোরেল রেল train metro"),
      CategoryIconEntry("subway", Icons.Rounded.Subway, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "মেট্রোরেল subway metro"),
      CategoryIconEntry("flight", Icons.Rounded.Flight, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "বিমান ভ্রমণ টিকেট flight plane travel"),
      CategoryIconEntry("ship", Icons.Rounded.DirectionsBoat, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "লঞ্চ নৌকা ফেরি boat launch ship"),
      CategoryIconEntry("fuel", Icons.Rounded.LocalGasStation, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "তেল অকটেন গ্যাস জ্বালানি fuel petrol gas"),
      CategoryIconEntry("ev", Icons.Rounded.EvStation, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "চার্জ ইভি charging"),
      CategoryIconEntry("parking", Icons.Rounded.LocalParking, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "পার্কিং টোল parking"),
      CategoryIconEntry("luggage", Icons.Rounded.Luggage, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "ভ্রমণ ব্যাগ ট্যুর luggage trip"),
      CategoryIconEntry("map", Icons.Rounded.Map, TOPIC_TRANSPORT, TOPIC_TRANSPORT_EN, "ম্যাপ রুট ভ্রমণ map route"),

      // 3. Shopping & Groceries (14)
      CategoryIconEntry("basket", Icons.Rounded.ShoppingBasket, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "বাজার কাঁচাবাজার মুদি grocery basket market"),
      CategoryIconEntry("shopping", Icons.Rounded.ShoppingBag, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "শপিং ব্যাগ কেনাকাটা shopping bag"),
      CategoryIconEntry("cart", Icons.Rounded.ShoppingCart, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "সুপারশপ কার্ট বাজার cart superstore"),
      CategoryIconEntry("store", Icons.Rounded.Storefront, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "দোকান শোরুম store shop"),
      CategoryIconEntry("clothing", Icons.Rounded.Checkroom, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "পোশাক জামা কাপড় শার্ট শাড়ি clothing dress"),
      CategoryIconEntry("diamond", Icons.Rounded.Diamond, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "গয়না ঘড়ি ফ্যাশন jewelry watch"),
      CategoryIconEntry("laundry", Icons.Rounded.DryCleaning, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "লন্ড্রি ধোপা কাপড় laundry"),
      CategoryIconEntry("eco", Icons.Rounded.Eco, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "সবজি ফল গাছ organic vegetable fruit"),
      CategoryIconEntry("kitchen", Icons.Rounded.Kitchen, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "রান্নাঘর বাজার ফ্রিজ kitchen fridge"),
      CategoryIconEntry("sell", Icons.Rounded.Sell, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "দাম অফার কেনা price tag offer"),
      CategoryIconEntry("package", Icons.Rounded.Inventory2, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "পার্সেল পণ্য ডেলিভারি package box"),
      CategoryIconEntry("local_shipping", Icons.Rounded.LocalShipping, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "কুরিয়ার ডেলিভারি ট্রাক shipping courier"),
      CategoryIconEntry("eyeglasses", Icons.Rounded.Visibility, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "চশমা ফ্যাশন glasses"),
      CategoryIconEntry("umbrella", Icons.Rounded.BeachAccess, TOPIC_SHOPPING, TOPIC_SHOPPING_EN, "ছাতা ট্যুর অবকাশ umbrella"),

      // 4. Home & Utilities (14)
      CategoryIconEntry("home", Icons.Rounded.HomeWork, TOPIC_HOME, TOPIC_HOME_EN, "বাসা ভাড়া বাড়ি ফ্ল্যাট rent house apartment"),
      CategoryIconEntry("house", Icons.Rounded.House, TOPIC_HOME, TOPIC_HOME_EN, "বাড়ি ঘর সংস্কার house home"),
      CategoryIconEntry("receipt", Icons.AutoMirrored.Rounded.ReceiptLong, TOPIC_HOME, TOPIC_HOME_EN, "বিল রসিদ পেমেন্ট bill receipt invoice"),
      CategoryIconEntry("electric", Icons.Rounded.ElectricBolt, TOPIC_HOME, TOPIC_HOME_EN, "বিদ্যুৎ কারেন্ট বিল electricity power"),
      CategoryIconEntry("water_bill", Icons.Rounded.Plumbing, TOPIC_HOME, TOPIC_HOME_EN, "পানি ওয়াসা প্লাম্বিং মিস্ত্রি water plumbing"),
      CategoryIconEntry("gas_fire", Icons.Rounded.LocalFireDepartment, TOPIC_HOME, TOPIC_HOME_EN, "গ্যাস সিলিন্ডার তিতাস রান্না gas fire"),
      CategoryIconEntry("wifi", Icons.Rounded.Wifi, TOPIC_HOME, TOPIC_HOME_EN, "ওয়াইফাই ব্রডব্যান্ড ইন্টারনেট wifi internet"),
      CategoryIconEntry("cleaning", Icons.Rounded.CleaningServices, TOPIC_HOME, TOPIC_HOME_EN, "পরিষ্কার বুয়া গৃহকর্মী cleaning maid"),
      CategoryIconEntry("chair", Icons.Rounded.Chair, TOPIC_HOME, TOPIC_HOME_EN, "আসবাবপত্র ফার্নিচার সোফা furniture chair"),
      CategoryIconEntry("bed", Icons.Rounded.Bed, TOPIC_HOME, TOPIC_HOME_EN, "বিছানা হোটেল ঘুম bed hotel"),
      CategoryIconEntry("build", Icons.Rounded.Build, TOPIC_HOME, TOPIC_HOME_EN, "মেরামত টুলস টেকনিশিয়ান repair tools"),
      CategoryIconEntry("lightbulb", Icons.Rounded.Lightbulb, TOPIC_HOME, TOPIC_HOME_EN, "লাইট বাল্ব ইলেকট্রনিক্স bulb light"),
      CategoryIconEntry("security_home", Icons.Rounded.Security, TOPIC_HOME, TOPIC_HOME_EN, "নিরাপত্তা গার্ড দারোয়ান security"),
      CategoryIconEntry("apartment", Icons.Rounded.Apartment, TOPIC_HOME, TOPIC_HOME_EN, "অ্যাপার্টমেন্ট সার্ভিস চার্জ apartment"),

      // 5. Health & Personal Care (13)
      CategoryIconEntry("medical", Icons.Rounded.MedicalServices, TOPIC_HEALTH, TOPIC_HEALTH_EN, "স্বাস্থ্য ডাক্তার চিকিৎসা medical doctor"),
      CategoryIconEntry("medication", Icons.Rounded.Medication, TOPIC_HEALTH, TOPIC_HEALTH_EN, "ওষুধ ফার্মেসি ট্যাবলেট medicine pharmacy"),
      CategoryIconEntry("hospital", Icons.Rounded.LocalHospital, TOPIC_HEALTH, TOPIC_HEALTH_EN, "হাসপাতাল ক্লিনিক টেস্ট hospital clinic"),
      CategoryIconEntry("heart", Icons.Rounded.Favorite, TOPIC_HEALTH, TOPIC_HEALTH_EN, "স্বাস্থ্য ভালোবাসা কেয়ার heart health"),
      CategoryIconEntry("spa", Icons.Rounded.Spa, TOPIC_HEALTH, TOPIC_HEALTH_EN, "ব্যক্তিগত যত্ন পার্লার সেলুন ত্বক spa salon care"),
      CategoryIconEntry("fitness", Icons.Rounded.FitnessCenter, TOPIC_HEALTH, TOPIC_HEALTH_EN, "জিম ব্যায়াম ফিটনেস gym fitness"),
      CategoryIconEntry("run", Icons.AutoMirrored.Rounded.DirectionsRun, TOPIC_HEALTH, TOPIC_HEALTH_EN, "খেলাধুলা দৌড় ব্যায়াম sports run"),
      CategoryIconEntry("cut", Icons.Rounded.ContentCut, TOPIC_HEALTH, TOPIC_HEALTH_EN, "সেলুন চুল কাটা নাপিত haircut barber"),
      CategoryIconEntry("soap", Icons.Rounded.Sanitizer, TOPIC_HEALTH, TOPIC_HEALTH_EN, "সাবান শ্যাম্পু হাইজিন soap hygiene"),
      CategoryIconEntry("vaccines", Icons.Rounded.Vaccines, TOPIC_HEALTH, TOPIC_HEALTH_EN, "টিকা ইনজেকশন চিকিৎসা vaccine"),
      CategoryIconEntry("healing", Icons.Rounded.Healing, TOPIC_HEALTH, TOPIC_HEALTH_EN, "ব্যান্ডেজ চিকিৎসা healing bandage"),
      CategoryIconEntry("monitor_heart", Icons.Rounded.MonitorHeart, TOPIC_HEALTH, TOPIC_HEALTH_EN, "চেকআপ হৃদরোগ health monitor"),
      CategoryIconEntry("psychology", Icons.Rounded.SelfImprovement, TOPIC_HEALTH, TOPIC_HEALTH_EN, "মানসিক স্বাস্থ্য ইয়োগা meditation yoga"),

      // 6. Education & Work (12)
      CategoryIconEntry("school", Icons.Rounded.School, TOPIC_EDU, TOPIC_EDU_EN, "শিক্ষা স্কুল কলেজ বিশ্ববিদ্যালয় কোচিং school study"),
      CategoryIconEntry("book", Icons.AutoMirrored.Rounded.MenuBook, TOPIC_EDU, TOPIC_EDU_EN, "বই খাতা পড়ালেখা বইমেলা book study"),
      CategoryIconEntry("work", Icons.Rounded.Work, TOPIC_EDU, TOPIC_EDU_EN, "অফিস কাজ ব্যবসা ব্রিফকেস work office business"),
      CategoryIconEntry("edit_note", Icons.Rounded.EditNote, TOPIC_EDU, TOPIC_EDU_EN, "কলম স্টেশনারি কাগজ pen stationery"),
      CategoryIconEntry("calculate", Icons.Rounded.Calculate, TOPIC_EDU, TOPIC_EDU_EN, "হিসাব ক্যালকুলেটর ফর্ম calculator"),
      CategoryIconEntry("laptop", Icons.Rounded.LaptopMac, TOPIC_EDU, TOPIC_EDU_EN, "ল্যাপটপ কম্পিউটার সফটওয়্যার laptop computer"),
      CategoryIconEntry("print", Icons.Rounded.Print, TOPIC_EDU, TOPIC_EDU_EN, "প্রিন্ট ফটোকপি কাগজ print photocopy"),
      CategoryIconEntry("science", Icons.Rounded.Science, TOPIC_EDU, TOPIC_EDU_EN, "গবেষণা ল্যাব বিজ্ঞান science lab"),
      CategoryIconEntry("language", Icons.Rounded.Translate, TOPIC_EDU, TOPIC_EDU_EN, "কোর্স ভাষা প্রশিক্ষণ course language"),
      CategoryIconEntry("workspace", Icons.Rounded.WorkspacePremium, TOPIC_EDU, TOPIC_EDU_EN, "সার্টিফিকেট পরীক্ষা ফি exam fee"),
      CategoryIconEntry("badge", Icons.Rounded.Badge, TOPIC_EDU, TOPIC_EDU_EN, "আইডি কার্ড ফর্ম আবেদন id badge"),
      CategoryIconEntry("folder", Icons.Rounded.Folder, TOPIC_EDU, TOPIC_EDU_EN, "কাগজপত্র ডকুমেন্ট ফাইল folder document"),

      // 7. Entertainment & Hobby (12)
      CategoryIconEntry("movie", Icons.Rounded.Movie, TOPIC_FUN, TOPIC_FUN_EN, "বিনোদন সিনেমা মুভি স্ট্রিমিং movie cinema"),
      CategoryIconEntry("palette", Icons.Rounded.Palette, TOPIC_FUN, TOPIC_FUN_EN, "শখ আর্ট রঙ ছবি আঁকা palette art hobby"),
      CategoryIconEntry("music", Icons.Rounded.MusicNote, TOPIC_FUN, TOPIC_FUN_EN, "গান মিউজিক কনসার্ট স্পটিফাই music"),
      CategoryIconEntry("games", Icons.Rounded.SportsEsports, TOPIC_FUN, TOPIC_FUN_EN, "গেম খেলা ই-স্পোর্টস game"),
      CategoryIconEntry("camera", Icons.Rounded.PhotoCamera, TOPIC_FUN, TOPIC_FUN_EN, "ক্যামেরা ছবি ফটোগ্রাফি camera photo"),
      CategoryIconEntry("tv", Icons.Rounded.LiveTv, TOPIC_FUN, TOPIC_FUN_EN, "টিভি নেটফ্লিক্স কেবল সাবস্ক্রিপশন tv"),
      CategoryIconEntry("headphones", Icons.Rounded.Headphones, TOPIC_FUN, TOPIC_FUN_EN, "হেডফোন অডিও গ্যাজেট headphones"),
      CategoryIconEntry("ticket", Icons.Rounded.ConfirmationNumber, TOPIC_FUN, TOPIC_FUN_EN, "টিকেট কনসার্ট পার্ক ticket event"),
      CategoryIconEntry("sports", Icons.Rounded.SportsSoccer, TOPIC_FUN, TOPIC_FUN_EN, "ক্রিকেট ফুটবল খেলা sports"),
      CategoryIconEntry("camping", Icons.Rounded.Park, TOPIC_FUN, TOPIC_FUN_EN, "পার্ক প্রকৃতি পিকনিক ঘুরতে যাওয়া park picnic"),
      CategoryIconEntry("celebration", Icons.Rounded.Celebration, TOPIC_FUN, TOPIC_FUN_EN, "পার্টি উৎসব আনন্দ celebration party"),
      CategoryIconEntry("theater", Icons.Rounded.TheaterComedy, TOPIC_FUN, TOPIC_FUN_EN, "থিয়েটার নাটক অনুষ্ঠান theater"),

      // 8. Finance, Savings & Debt (12)
      CategoryIconEntry("savings", Icons.Rounded.Savings, TOPIC_FINANCE, TOPIC_FINANCE_EN, "সঞ্চয় ডিপিএস জমা ব্যাংক savings piggybank"),
      CategoryIconEntry("wallet", Icons.Rounded.AccountBalanceWallet, TOPIC_FINANCE, TOPIC_FINANCE_EN, "ঋণ পরিশোধ কিস্তি ধার ওয়ালেট debt loan wallet"),
      CategoryIconEntry("bank", Icons.Rounded.AccountBalance, TOPIC_FINANCE, TOPIC_FINANCE_EN, "ব্যাংক ফি ট্যাক্স ভ্যাট bank tax"),
      CategoryIconEntry("payments", Icons.Rounded.Payments, TOPIC_FINANCE, TOPIC_FINANCE_EN, "নগদ টাকা পেমেন্ট চার্জ cash payment"),
      CategoryIconEntry("credit_card", Icons.Rounded.CreditCard, TOPIC_FINANCE, TOPIC_FINANCE_EN, "কার্ড ক্রেডিট কার্ড ব্যাংকিং card"),
      CategoryIconEntry("currency", Icons.Rounded.CurrencyExchange, TOPIC_FINANCE, TOPIC_FINANCE_EN, "লেনদেন বিনিময় বিকাশ নগদ transfer exchange"),
      CategoryIconEntry("trending", Icons.Rounded.TrendingUp, TOPIC_FINANCE, TOPIC_FINANCE_EN, "বিনিয়োগ শেয়ার ব্যবসা invest"),
      CategoryIconEntry("percent", Icons.Rounded.Percent, TOPIC_FINANCE, TOPIC_FINANCE_EN, "সুদ চার্জ ট্যাক্স percent interest"),
      CategoryIconEntry("shield", Icons.Rounded.VerifiedUser, TOPIC_FINANCE, TOPIC_FINANCE_EN, "বীমা ইন্স্যুরেন্স সুরক্ষা insurance"),
      CategoryIconEntry("money_bag", Icons.Rounded.MonetizationOn, TOPIC_FINANCE, TOPIC_FINANCE_EN, "আয় ব্যয় টাকা কয়েন coin money"),
      CategoryIconEntry("qr", Icons.Rounded.QrCode2, TOPIC_FINANCE, TOPIC_FINANCE_EN, "কিউআর পেমেন্ট স্ক্যান qr pay"),
      CategoryIconEntry("send_money", Icons.AutoMirrored.Rounded.Send, TOPIC_FINANCE, TOPIC_FINANCE_EN, "টাকা পাঠানো রেমিট্যান্স send money"),

      // 9. Family, Gifts & Charity (11)
      CategoryIconEntry("family", Icons.Rounded.FamilyRestroom, TOPIC_FAMILY, TOPIC_FAMILY_EN, "পরিবার বাবা মা সংসার family home"),
      CategoryIconEntry("gift", Icons.Rounded.CardGiftcard, TOPIC_FAMILY, TOPIC_FAMILY_EN, "উপহার দান সদকা যাকাত গিফট gift charity donation"),
      CategoryIconEntry("volunteer", Icons.Rounded.VolunteerActivism, TOPIC_FAMILY, TOPIC_FAMILY_EN, "দান সাহায্য যাকাত চ্যারিটি charity donate"),
      CategoryIconEntry("child", Icons.Rounded.ChildCare, TOPIC_FAMILY, TOPIC_FAMILY_EN, "বাচ্চা শিশু ডায়াপার খেলনা baby kids"),
      CategoryIconEntry("toys", Icons.Rounded.Toys, TOPIC_FAMILY, TOPIC_FAMILY_EN, "খেলনা বাচ্চা toys"),
      CategoryIconEntry("elderly", Icons.Rounded.Elderly, TOPIC_FAMILY, TOPIC_FAMILY_EN, "মা বাবা বয়স্ক পিতামাতা parents"),
      CategoryIconEntry("pets", Icons.Rounded.Pets, TOPIC_FAMILY, TOPIC_FAMILY_EN, "পোষা প্রাণী বিড়াল কুকুর পাখি pets"),
      CategoryIconEntry("mosque", Icons.Rounded.Mosque, TOPIC_FAMILY, TOPIC_FAMILY_EN, "মসজিদ ধর্মীয় দান ঈদ ইফতার mosque eid zakat"),
      CategoryIconEntry("groups", Icons.Rounded.Groups, TOPIC_FAMILY, TOPIC_FAMILY_EN, "বন্ধু আড্ডা দল অনুষ্ঠান friends group"),
      CategoryIconEntry("handshake", Icons.Rounded.Handshake, TOPIC_FAMILY, TOPIC_FAMILY_EN, "সাহায্য চুক্তি লেনদেন help"),
      CategoryIconEntry("ring", Icons.Rounded.FavoriteBorder, TOPIC_FAMILY, TOPIC_FAMILY_EN, "বিয়ে দাওয়াত পরিবার wedding invitation"),

      // 10. Mobile, Tech & Miscellaneous (12)
      CategoryIconEntry("smartphone", Icons.Rounded.Smartphone, TOPIC_TECH, TOPIC_TECH_EN, "মোবাইল ও ইন্টারনেট রিচার্জ এমবি ডাটা phone recharge"),
      CategoryIconEntry("sim", Icons.Rounded.SimCard, TOPIC_TECH, TOPIC_TECH_EN, "সিম কার্ড প্যাকেজ মিনিট sim card"),
      CategoryIconEntry("router", Icons.Rounded.Router, TOPIC_TECH, TOPIC_TECH_EN, "রাউটার মডেম ইন্টারনেট router"),
      CategoryIconEntry("cloud", Icons.Rounded.Cloud, TOPIC_TECH, TOPIC_TECH_EN, "ক্লাউড সাবস্ক্রিপশন স্টোরেজ cloud"),
      CategoryIconEntry("phone_call", Icons.Rounded.Call, TOPIC_TECH, TOPIC_TECH_EN, "কল কথা ব্যালেন্স call"),
      CategoryIconEntry("bolt", Icons.Rounded.FlashOn, TOPIC_TECH, TOPIC_TECH_EN, "চার্জার ব্যাটারি পাওয়ার ব্যাংক charger power"),
      CategoryIconEntry("watch", Icons.Rounded.Watch, TOPIC_TECH, TOPIC_TECH_EN, "স্মার্টওয়াচ ঘড়ি watch"),
      CategoryIconEntry("star", Icons.Rounded.Star, TOPIC_TECH, TOPIC_TECH_EN, "বিশেষ গুরুত্বপূর্ণ তারা star special"),
      CategoryIconEntry("bookmark", Icons.Rounded.Bookmark, TOPIC_TECH, TOPIC_TECH_EN, "বুকমার্ক চিহ্নিত bookmark"),
      CategoryIconEntry("flag", Icons.Rounded.Flag, TOPIC_TECH, TOPIC_TECH_EN, "লক্ষ্য জরুরি flag"),
      CategoryIconEntry("subscriptions", Icons.Rounded.Subscriptions, TOPIC_TECH, TOPIC_TECH_EN, "সাবস্ক্রিপশন অ্যাপ মেম্বারশিপ subscription"),
      CategoryIconEntry("category", Icons.Rounded.Category, TOPIC_TECH, TOPIC_TECH_EN, "অন্যান্য সাধারণ বিবিধ other misc category"),
    )

  private val byKey: Map<String, CategoryIconEntry> = entries.associateBy { it.key.lowercase() }

  fun resolveEntry(key: String?): CategoryIconEntry {
    val clean = key?.trim()?.lowercase()
    return byKey[clean] ?: byKey["category"] ?: entries.last()
  }

  fun resolveIcon(key: String?): ImageVector = resolveEntry(key).icon

  fun topicLabel(entry: CategoryIconEntry, isEnglish: Boolean): String =
    if (isEnglish) entry.topicEn else entry.topicBn

  fun search(query: String): List<CategoryIconEntry> {
    if (query.isBlank()) return entries
    val q = query.trim().lowercase()
    return entries.filter { entry ->
      entry.key.lowercase().contains(q) ||
        entry.topicBn.lowercase().contains(q) ||
        entry.topicEn.lowercase().contains(q) ||
        entry.searchTerms.lowercase().contains(q)
    }
  }
}
