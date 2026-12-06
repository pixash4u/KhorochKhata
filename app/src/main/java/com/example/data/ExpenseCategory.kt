package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AppLanguage
import org.json.JSONArray
import org.json.JSONObject

enum class ExpenseCategory(
  val bengaliName: String,
  val englishName: String,
  val bengaliNamePlaceholder: String,
  val englishNamePlaceholder: String,
  val bengaliPlaceLabel: String,
  val englishPlaceLabel: String,
  val bengaliPlacePlaceholder: String,
  val englishPlacePlaceholder: String,
  val icon: ImageVector,
  val accentColor: Color,
  val iconKey: String,
  val colorHex: Long,
) {
  FOOD(
    bengaliName = "খাবার",
    englishName = "Food",
    bengaliNamePlaceholder = "যেমন: ভাত, মুরগি",
    englishNamePlaceholder = "e.g. Rice, chicken",
    bengaliPlaceLabel = "রেস্টুরেন্ট / দোকান",
    englishPlaceLabel = "Restaurant / Shop",
    bengaliPlacePlaceholder = "যেমন: ঘরোয়া হোটেল, বেকারি",
    englishPlacePlaceholder = "e.g. Cafe, bakery, restaurant",
    icon = Icons.Rounded.Restaurant,
    accentColor = Color(0xFFE06D53),
    iconKey = "restaurant",
    colorHex = 0xFFE06D53L,
  ),
  TRANSPORT(
    bengaliName = "যাতায়াত",
    englishName = "Transport",
    bengaliNamePlaceholder = "যেমন: বাস ভাড়া, রিকশা",
    englishNamePlaceholder = "e.g. Bus fare, rickshaw",
    bengaliPlaceLabel = "কোথা থেকে → কোথায়",
    englishPlaceLabel = "From → To",
    bengaliPlacePlaceholder = "যেমন: মিরপুর → ফার্মগেট",
    englishPlacePlaceholder = "e.g. Mirpur → Farmgate",
    icon = Icons.Rounded.DirectionsBus,
    accentColor = Color(0xFF2B7A9E),
    iconKey = "bus",
    colorHex = 0xFF2B7A9EL,
  ),
  GROCERIES(
    bengaliName = "বাজার",
    englishName = "Groceries",
    bengaliNamePlaceholder = "যেমন: ডিম, ১ হালি",
    englishNamePlaceholder = "e.g. Eggs, 1 dozen",
    bengaliPlaceLabel = "দোকান / বাজার",
    englishPlaceLabel = "Shop / Market",
    bengaliPlacePlaceholder = "যেমন: কাঁচাবাজার, স্বপ্ন",
    englishPlacePlaceholder = "e.g. Local market, Swapno",
    icon = Icons.Rounded.ShoppingBasket,
    accentColor = Color(0xFF15805B),
    iconKey = "basket",
    colorHex = 0xFF15805BL,
  ),
  BILLS(
    bengaliName = "বিল",
    englishName = "Bills",
    bengaliNamePlaceholder = "যেমন: বিদ্যুৎ বিল, গ্যাস",
    englishNamePlaceholder = "e.g. Electricity bill, gas",
    bengaliPlaceLabel = "কোম্পানি",
    englishPlaceLabel = "Company / Provider",
    bengaliPlacePlaceholder = "যেমন: ডেসকো, ওয়াসা, তিতাস",
    englishPlacePlaceholder = "e.g. DESCO, WASA, Utility",
    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
    accentColor = Color(0xFFD98A16),
    iconKey = "receipt",
    colorHex = 0xFFD98A16L,
  ),
  HEALTH(
    bengaliName = "স্বাস্থ্য",
    englishName = "Health",
    bengaliNamePlaceholder = "যেমন: ওষুধ, ডাক্তার ফি",
    englishNamePlaceholder = "e.g. Medicine, doctor fee",
    bengaliPlaceLabel = "ফার্মেসি / হাসপাতাল",
    englishPlaceLabel = "Pharmacy / Hospital",
    bengaliPlacePlaceholder = "যেমন: লাজ ফার্মা, ক্লিনিক",
    englishPlacePlaceholder = "e.g. Lazz Pharma, Clinic",
    icon = Icons.Rounded.MedicalServices,
    accentColor = Color(0xFFC84B6E),
    iconKey = "medical",
    colorHex = 0xFFC84B6EL,
  ),
  ENTERTAINMENT(
    bengaliName = "বিনোদন",
    englishName = "Entertainment",
    bengaliNamePlaceholder = "যেমন: সিনেমা, গেম",
    englishNamePlaceholder = "e.g. Movie, game",
    bengaliPlaceLabel = "জায়গা",
    englishPlaceLabel = "Venue / Place",
    bengaliPlacePlaceholder = "যেমন: সিনেপ্লেক্স, পার্ক",
    englishPlacePlaceholder = "e.g. Cineplex, Park",
    icon = Icons.Rounded.Movie,
    accentColor = Color(0xFF7B57B8),
    iconKey = "movie",
    colorHex = 0xFF7B57B8L,
  ),
  EDUCATION(
    bengaliName = "শিক্ষা",
    englishName = "Education",
    bengaliNamePlaceholder = "যেমন: বই, খাতা, টিউশন ফি",
    englishNamePlaceholder = "e.g. Books, tuition fee",
    bengaliPlaceLabel = "প্রতিষ্ঠান / দোকান",
    englishPlaceLabel = "Institution / Shop",
    bengaliPlacePlaceholder = "যেমন: স্কুল, নীলক্ষেত",
    englishPlacePlaceholder = "e.g. School, Bookshop",
    icon = Icons.Rounded.School,
    accentColor = Color(0xFF3F51B5),
    iconKey = "school",
    colorHex = 0xFF3F51B5L,
  ),
  CLOTHING(
    bengaliName = "পোশাক",
    englishName = "Clothing",
    bengaliNamePlaceholder = "যেমন: শার্ট, জুতা",
    englishNamePlaceholder = "e.g. Shirt, shoes",
    bengaliPlaceLabel = "দোকান / মার্কেট",
    englishPlaceLabel = "Store / Market",
    bengaliPlacePlaceholder = "যেমন: আড়ং, নিউমার্কেট",
    englishPlacePlaceholder = "e.g. Aarong, New Market",
    icon = Icons.Rounded.Checkroom,
    accentColor = Color(0xFFAD1457),
    iconKey = "clothing",
    colorHex = 0xFFAD1457L,
  ),
  MOBILE_INTERNET(
    bengaliName = "মোবাইল ও ইন্টারনেট",
    englishName = "Mobile & Internet",
    bengaliNamePlaceholder = "যেমন: রিচার্জ, ওয়াইফাই বিল",
    englishNamePlaceholder = "e.g. Recharge, Wi-Fi bill",
    bengaliPlaceLabel = "অপারেটর / প্রোভাইডার",
    englishPlaceLabel = "Operator / ISP",
    bengaliPlacePlaceholder = "যেমন: জিপি, ব্রডব্যান্ড",
    englishPlacePlaceholder = "e.g. GP, Broadband",
    icon = Icons.Rounded.Smartphone,
    accentColor = Color(0xFF00838F),
    iconKey = "smartphone",
    colorHex = 0xFF00838FL,
  ),
  RENT(
    bengaliName = "বাসা ভাড়া",
    englishName = "House Rent",
    bengaliNamePlaceholder = "যেমন: মাসিক বাসা ভাড়া",
    englishNamePlaceholder = "e.g. Monthly house rent",
    bengaliPlaceLabel = "জায়গা / বাড়িওয়ালা",
    englishPlaceLabel = "Property / Landlord",
    bengaliPlacePlaceholder = "যেমন: মিরপুর বাসা",
    englishPlacePlaceholder = "e.g. Apartment",
    icon = Icons.Rounded.HomeWork,
    accentColor = Color(0xFF6D4C41),
    iconKey = "home",
    colorHex = 0xFF6D4C41L,
  ),
  GIFT_DONATION(
    bengaliName = "উপহার ও দান",
    englishName = "Gifts & Charity",
    bengaliNamePlaceholder = "যেমন: উপহার, দান",
    englishNamePlaceholder = "e.g. Gift, donation",
    bengaliPlaceLabel = "জায়গা / প্রাপক",
    englishPlaceLabel = "Recipient / Place",
    bengaliPlacePlaceholder = "যেমন: বন্ধু, মসজিদ",
    englishPlacePlaceholder = "e.g. Friend, Charity",
    icon = Icons.Rounded.CardGiftcard,
    accentColor = Color(0xFFD81B60),
    iconKey = "gift",
    colorHex = 0xFFD81B60L,
  ),
  FAMILY(
    bengaliName = "পরিবার",
    englishName = "Family",
    bengaliNamePlaceholder = "যেমন: বাসায় পাঠানো, বাজার",
    englishNamePlaceholder = "e.g. Family support",
    bengaliPlaceLabel = "জায়গা / সদস্য",
    englishPlaceLabel = "Member / Place",
    bengaliPlacePlaceholder = "যেমন: আম্মু, বাসা",
    englishPlacePlaceholder = "e.g. Parents, Home",
    icon = Icons.Rounded.FamilyRestroom,
    accentColor = Color(0xFF5E35B1),
    iconKey = "family",
    colorHex = 0xFF5E35B1L,
  ),
  PERSONAL_CARE(
    bengaliName = "ব্যক্তিগত যত্ন",
    englishName = "Personal Care",
    bengaliNamePlaceholder = "যেমন: সেলুন, সাবান, ক্রিম",
    englishNamePlaceholder = "e.g. Haircut, soap, skincare",
    bengaliPlaceLabel = "দোকান / সেলুন",
    englishPlaceLabel = "Shop / Salon",
    bengaliPlacePlaceholder = "যেমন: সেলুন, ফার্মেসি",
    englishPlacePlaceholder = "e.g. Salon, Pharmacy",
    icon = Icons.Rounded.Spa,
    accentColor = Color(0xFF00897B),
    iconKey = "spa",
    colorHex = 0xFF00897BL,
  ),
  SAVINGS(
    bengaliName = "সঞ্চয়",
    englishName = "Savings",
    bengaliNamePlaceholder = "যেমন: ডিপিএস, এফডিআর",
    englishNamePlaceholder = "e.g. DPS, savings deposit",
    bengaliPlaceLabel = "ব্যাংক / মাধ্যম",
    englishPlaceLabel = "Bank / Account",
    bengaliPlacePlaceholder = "যেমন: ইসলামী ব্যাংক, বিকাশ",
    englishPlacePlaceholder = "e.g. Bank, Savings Box",
    icon = Icons.Rounded.Savings,
    accentColor = Color(0xFF0F5C4A),
    iconKey = "savings",
    colorHex = 0xFF0F5C4AL,
  ),
  DEBT_REPAYMENT(
    bengaliName = "ঋণ পরিশোধ",
    englishName = "Debt Repayment",
    bengaliNamePlaceholder = "যেমন: ধার পরিশোধ, কিস্তি",
    englishNamePlaceholder = "e.g. Loan EMI, debt return",
    bengaliPlaceLabel = "ব্যক্তি / ব্যাংক",
    englishPlaceLabel = "Lender / Bank",
    bengaliPlacePlaceholder = "যেমন: বন্ধু, ব্যাংক",
    englishPlacePlaceholder = "e.g. Friend, Bank",
    icon = Icons.Rounded.AccountBalanceWallet,
    accentColor = Color(0xFFE65100),
    iconKey = "wallet",
    colorHex = 0xFFE65100L,
  ),
  OTHER(
    bengaliName = "অন্যান্য",
    englishName = "Other",
    bengaliNamePlaceholder = "যেমন: যেকোনো খরচ",
    englishNamePlaceholder = "e.g. Any expense",
    bengaliPlaceLabel = "জায়গা",
    englishPlaceLabel = "Place",
    bengaliPlacePlaceholder = "যেমন: অফিস, মার্কেট",
    englishPlacePlaceholder = "e.g. Office, Market",
    icon = Icons.Rounded.Category,
    accentColor = Color(0xFF5C768D),
    iconKey = "category",
    colorHex = 0xFF5C768DL,
  );

  fun label(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishName else bengaliName

  fun namePlaceholder(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishNamePlaceholder else bengaliNamePlaceholder

  fun placeLabel(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishPlaceLabel else bengaliPlaceLabel

  fun placePlaceholder(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishPlacePlaceholder else bengaliPlacePlaceholder

  companion object {
    fun fromKey(key: String?): ExpenseCategory {
      val norm = key?.trim().orEmpty()
      if (norm.isBlank()) return OTHER
      return entries.firstOrNull {
        it.name.equals(norm, ignoreCase = true) ||
          it.bengaliName == norm ||
          it.englishName.equals(norm, ignoreCase = true)
      } ?: OTHER
    }

    fun findDefaultMatchOrNull(keyOrName: String?): ExpenseCategory? {
      val norm = keyOrName?.trim().orEmpty()
      if (norm.isBlank()) return null
      return entries.firstOrNull {
        it.name.equals(norm, ignoreCase = true) ||
          it.bengaliName == norm ||
          it.englishName.equals(norm, ignoreCase = true)
      }
    }
  }
}

enum class IncomeCategory(
  val legacyKey: String,
  val bengaliName: String,
  val englishName: String,
  val bengaliSourcePlaceholder: String,
  val englishSourcePlaceholder: String,
  val iconKey: String,
  val colorHex: Long,
) {
  SALARY(
    legacyKey = "INCOME_SALARY",
    bengaliName = "বেতন",
    englishName = "Salary",
    bengaliSourcePlaceholder = "যেমন: মাসিক বেতন, ওভারটাইম",
    englishSourcePlaceholder = "e.g. Monthly salary, overtime",
    iconKey = "work",
    colorHex = 0xFF0F5C4AL,
  ),
  BUSINESS(
    legacyKey = "INCOME_BUSINESS",
    bengaliName = "ব্যবসা",
    englishName = "Business",
    bengaliSourcePlaceholder = "যেমন: ব্যবসা, ফ্রিল্যান্স",
    englishSourcePlaceholder = "e.g. Business, freelance",
    iconKey = "trending",
    colorHex = 0xFF2B7A9EL,
  ),
  GIFT(
    legacyKey = "INCOME_GIFT",
    bengaliName = "উপহার",
    englishName = "Gift",
    bengaliSourcePlaceholder = "যেমন: ঈদি, বোনাস, উপহার",
    englishSourcePlaceholder = "e.g. Gift, bonus",
    iconKey = "gift",
    colorHex = 0xFFD81B60L,
  ),
  OTHER_INCOME(
    legacyKey = "INCOME_OTHER",
    bengaliName = "অন্যান্য আয়",
    englishName = "Other Income",
    bengaliSourcePlaceholder = "যেমন: ভাড়া, ডিভিডেন্ড, অন্যান্য",
    englishSourcePlaceholder = "e.g. Rent, dividend, other",
    iconKey = "money_bag",
    colorHex = 0xFF15805BL,
  );

  fun label(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishName else bengaliName

  fun sourcePlaceholder(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishSourcePlaceholder else bengaliSourcePlaceholder

  companion object {
    fun fromKey(key: String?): IncomeCategory {
      val norm = key?.trim().orEmpty()
      if (norm.isBlank()) return OTHER_INCOME
      return entries.firstOrNull {
        it.legacyKey.equals(norm, ignoreCase = true) ||
          it.name.equals(norm, ignoreCase = true) ||
          it.bengaliName == norm ||
          it.englishName.equals(norm, ignoreCase = true)
      } ?: OTHER_INCOME
    }

    fun findDefaultMatchOrNull(keyOrName: String?): IncomeCategory? {
      val norm = keyOrName?.trim().orEmpty()
      if (norm.isBlank()) return null
      return entries.firstOrNull {
        it.legacyKey.equals(norm, ignoreCase = true) ||
          it.name.equals(norm, ignoreCase = true) ||
          it.bengaliName == norm ||
          it.englishName.equals(norm, ignoreCase = true)
      }
    }
  }
}

enum class CategoryIconChoice(val key: String, val icon: ImageVector) {
  SCHOOL("school", Icons.Rounded.School),
  BOOK("book", CategoryIconCatalog.resolveIcon("book")),
  PALETTE("palette", CategoryIconCatalog.resolveIcon("palette")),
  BUS("bus", Icons.Rounded.DirectionsBus),
  RESTAURANT("restaurant", Icons.Rounded.Restaurant),
  BASKET("basket", Icons.Rounded.ShoppingBasket),
  RECEIPT("receipt", Icons.AutoMirrored.Rounded.ReceiptLong),
  MEDICAL("medical", Icons.Rounded.MedicalServices),
  MOVIE("movie", Icons.Rounded.Movie),
  HOME("home", Icons.Rounded.HomeWork),
  GIFT("gift", Icons.Rounded.CardGiftcard),
  WORK("work", CategoryIconCatalog.resolveIcon("work")),
  COFFEE("coffee", CategoryIconCatalog.resolveIcon("coffee")),
  SHOPPING("shopping", CategoryIconCatalog.resolveIcon("shopping")),
  FLIGHT("flight", CategoryIconCatalog.resolveIcon("flight")),
  FITNESS("fitness", CategoryIconCatalog.resolveIcon("fitness")),
  PETS("pets", CategoryIconCatalog.resolveIcon("pets")),
  CATEGORY("category", Icons.Rounded.Category);

  companion object {
    fun fromKey(key: String?): CategoryIconChoice =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: CATEGORY
  }
}

val CategoryColorPalette: List<Long> =
  listOf(
    0xFF0F5C4AL,
    0xFFE06D53L,
    0xFF2B7A9EL,
    0xFF15805BL,
    0xFFD98A16L,
    0xFFC84B6EL,
    0xFF7B57B8L,
    0xFF3F51B5L,
    0xFFAD1457L,
    0xFF00838FL,
    0xFF6D4C41L,
    0xFFD81B60L,
    0xFF5E35B1L,
    0xFF00897BL,
    0xFFE65100L,
    0xFF5C768DL,
  )

data class CustomCategoryConfig(
  val key: String,
  val nameBn: String,
  val nameEn: String = "",
  val iconKey: String = CategoryIconChoice.CATEGORY.key,
  val colorHex: Long = 0xFF5C768DL,
  val placeLabel: String = "",
  val namePlaceholder: String = "",
)

object CustomCategoryCodec {
  fun encode(configs: List<CustomCategoryConfig>): String {
    val arr = JSONArray()
    configs.forEach { cfg ->
      arr.put(
        JSONObject().apply {
          put("key", cfg.key)
          put("nameBn", cfg.nameBn)
          put("nameEn", cfg.nameEn)
          put("iconKey", cfg.iconKey)
          put("colorHex", cfg.colorHex)
          put("placeLabel", cfg.placeLabel)
          put("namePlaceholder", cfg.namePlaceholder)
        }
      )
    }
    return arr.toString()
  }

  fun decode(rawJson: String?): List<CustomCategoryConfig> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching {
      val arr = JSONArray(rawJson)
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val key = obj.optString("key", "").trim()
          val nameBn = obj.optString("nameBn", "").trim()
          if (key.isBlank() || nameBn.isBlank()) continue
          add(
            CustomCategoryConfig(
              key = key,
              nameBn = nameBn,
              nameEn = obj.optString("nameEn", "").trim(),
              iconKey = obj.optString("iconKey", CategoryIconChoice.CATEGORY.key).trim(),
              colorHex = obj.optLong("colorHex", 0xFF5C768DL),
              placeLabel = obj.optString("placeLabel", "").trim(),
              namePlaceholder = obj.optString("namePlaceholder", "").trim(),
            )
          )
        }
      }
    }.getOrDefault(emptyList())
  }
}

data class CategoryItem(
  val id: Long = 0L,
  val key: String,
  val bengaliName: String,
  val englishName: String,
  val bengaliNamePlaceholder: String,
  val englishNamePlaceholder: String,
  val bengaliPlaceLabel: String,
  val englishPlaceLabel: String,
  val bengaliPlacePlaceholder: String,
  val englishPlacePlaceholder: String,
  val icon: ImageVector,
  val accentColor: Color,
  val iconKey: String,
  val colorHex: Long,
  val sortOrder: Int = 0,
  val isDefault: Boolean = false,
  val isHidden: Boolean = false,
  val isCustom: Boolean = !isDefault,
  val isCustomizedBuiltIn: Boolean = false,
  val isIncome: Boolean = false,
  val monthlyBudget: Double? = null,
) {
  fun label(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishName else bengaliName

  fun namePlaceholder(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishNamePlaceholder else bengaliNamePlaceholder

  fun placeLabel(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishPlaceLabel else bengaliPlaceLabel

  fun placePlaceholder(language: AppLanguage): String =
    if (language == AppLanguage.ENGLISH) englishPlacePlaceholder else bengaliPlacePlaceholder
}

object CategoryCatalog {

  fun defaultIconKey(category: ExpenseCategory): String = category.iconKey

  fun defaultColorHex(category: ExpenseCategory): Long = category.colorHex

  fun defaultEntities(): List<CategoryEntity> =
    ExpenseCategory.entries.mapIndexed { idx, cat ->
      CategoryEntity(
        id = (idx + 1).toLong(),
        name = cat.bengaliName,
        nameEn = cat.englishName,
        iconKey = cat.iconKey,
        colorHex = cat.colorHex,
        sortOrder = idx,
        isDefault = true,
        isHidden = false,
        legacyKey = cat.name,
        namePlaceholder = "",
        placeLabel = "",
        isIncome = false,
        monthlyBudget = null,
      )
    }

  fun defaultIncomeEntities(): List<CategoryEntity> {
    val startId = ExpenseCategory.entries.size
    return IncomeCategory.entries.mapIndexed { idx, cat ->
      CategoryEntity(
        id = (startId + idx + 1).toLong(),
        name = cat.bengaliName,
        nameEn = cat.englishName,
        iconKey = cat.iconKey,
        colorHex = cat.colorHex,
        sortOrder = idx,
        isDefault = true,
        isHidden = false,
        legacyKey = cat.legacyKey,
        namePlaceholder = "",
        placeLabel = "",
        isIncome = true,
        monthlyBudget = null,
      )
    }
  }

  fun allDefaultEntities(): List<CategoryEntity> = defaultEntities() + defaultIncomeEntities()

  fun fromEntity(entity: CategoryEntity): CategoryItem {
    val effectiveKey = entity.legacyKey.ifBlank { "cat_${entity.id}" }
    if (entity.isIncome) {
      val incomeBase = IncomeCategory.findDefaultMatchOrNull(entity.legacyKey.ifBlank { entity.name })
      val bnName = entity.name.trim().ifBlank { incomeBase?.bengaliName ?: IncomeCategory.OTHER_INCOME.bengaliName }
      val enName = entity.nameEn.trim().ifBlank { incomeBase?.englishName ?: bnName }
      val customPlaceholder = entity.namePlaceholder.trim()
      val bnPlaceholder =
        when {
          customPlaceholder.isNotBlank() -> customPlaceholder
          incomeBase != null -> incomeBase.bengaliSourcePlaceholder
          else -> "যেমন: বেতন, ওভারটাইম, ব্যবসা"
        }
      val enPlaceholder =
        when {
          customPlaceholder.isNotBlank() -> customPlaceholder
          incomeBase != null -> incomeBase.englishSourcePlaceholder
          else -> "e.g. Salary, overtime, business"
        }
      val isCustomizedBuiltIn =
        entity.isDefault &&
          incomeBase != null &&
          (bnName != incomeBase.bengaliName ||
            entity.iconKey != incomeBase.iconKey ||
            entity.colorHex != incomeBase.colorHex ||
            customPlaceholder.isNotBlank())
      return CategoryItem(
        id = entity.id,
        key = effectiveKey,
        bengaliName = bnName,
        englishName = enName,
        bengaliNamePlaceholder = bnPlaceholder,
        englishNamePlaceholder = enPlaceholder,
        bengaliPlaceLabel = "উৎস",
        englishPlaceLabel = "Source",
        bengaliPlacePlaceholder = bnPlaceholder,
        englishPlacePlaceholder = enPlaceholder,
        icon = CategoryIconCatalog.resolveIcon(entity.iconKey),
        accentColor = Color(entity.colorHex),
        iconKey = entity.iconKey,
        colorHex = entity.colorHex,
        sortOrder = entity.sortOrder,
        isDefault = entity.isDefault,
        isHidden = entity.isHidden,
        isCustom = !entity.isDefault,
        isCustomizedBuiltIn = isCustomizedBuiltIn,
        isIncome = true,
        monthlyBudget = null,
      )
    }

    val builtInBase = ExpenseCategory.findDefaultMatchOrNull(entity.legacyKey.ifBlank { entity.name })
    val bnName = entity.name.trim().ifBlank { builtInBase?.bengaliName ?: "অন্যান্য" }
    val enName = entity.nameEn.trim().ifBlank { builtInBase?.englishName ?: bnName }

    val customPlaceholder = entity.namePlaceholder.trim()
    val bnPlaceholder =
      when {
        customPlaceholder.isNotBlank() -> customPlaceholder
        builtInBase != null -> builtInBase.bengaliNamePlaceholder
        else -> "যেমন: খরচের নাম"
      }
    val enPlaceholder =
      when {
        customPlaceholder.isNotBlank() -> customPlaceholder
        builtInBase != null -> builtInBase.englishNamePlaceholder
        else -> "e.g. Expense name"
      }

    val customPlaceLabel = entity.placeLabel.trim()
    val bnPlaceLabel =
      when {
        customPlaceLabel.isNotBlank() -> customPlaceLabel
        builtInBase != null -> builtInBase.bengaliPlaceLabel
        else -> "জায়গা"
      }
    val enPlaceLabel =
      when {
        customPlaceLabel.isNotBlank() -> customPlaceLabel
        builtInBase != null -> builtInBase.englishPlaceLabel
        else -> "Place"
      }

    val isCustomizedBuiltIn =
      entity.isDefault &&
        builtInBase != null &&
        (bnName != builtInBase.bengaliName ||
          entity.iconKey != builtInBase.iconKey ||
          entity.colorHex != builtInBase.colorHex ||
          customPlaceholder.isNotBlank() ||
          customPlaceLabel.isNotBlank())

    return CategoryItem(
      id = entity.id,
      key = effectiveKey,
      bengaliName = bnName,
      englishName = enName,
      bengaliNamePlaceholder = bnPlaceholder,
      englishNamePlaceholder = enPlaceholder,
      bengaliPlaceLabel = bnPlaceLabel,
      englishPlaceLabel = enPlaceLabel,
      bengaliPlacePlaceholder =
        builtInBase?.bengaliPlacePlaceholder ?: "যেমন: দোকান বা জায়গা",
      englishPlacePlaceholder =
        builtInBase?.englishPlacePlaceholder ?: "e.g. Shop or place",
      icon = CategoryIconCatalog.resolveIcon(entity.iconKey),
      accentColor = Color(entity.colorHex),
      iconKey = entity.iconKey,
      colorHex = entity.colorHex,
      sortOrder = entity.sortOrder,
      isDefault = entity.isDefault,
      isHidden = entity.isHidden,
      isCustom = !entity.isDefault,
      isCustomizedBuiltIn = isCustomizedBuiltIn,
      isIncome = false,
      monthlyBudget = entity.monthlyBudget?.takeIf { it > 0.0 },
    )
  }

  private fun fromBuiltIn(
    base: ExpenseCategory,
    overrideConfig: CustomCategoryConfig?,
    sortOrder: Int = base.ordinal,
  ): CategoryItem {
    val defaultId = (base.ordinal + 1).toLong()
    if (overrideConfig == null) {
      return CategoryItem(
        id = defaultId,
        key = base.name,
        bengaliName = base.bengaliName,
        englishName = base.englishName,
        bengaliNamePlaceholder = base.bengaliNamePlaceholder,
        englishNamePlaceholder = base.englishNamePlaceholder,
        bengaliPlaceLabel = base.bengaliPlaceLabel,
        englishPlaceLabel = base.englishPlaceLabel,
        bengaliPlacePlaceholder = base.bengaliPlacePlaceholder,
        englishPlacePlaceholder = base.englishPlacePlaceholder,
        icon = base.icon,
        accentColor = base.accentColor,
        iconKey = base.iconKey,
        colorHex = base.colorHex,
        sortOrder = sortOrder,
        isDefault = true,
        isHidden = false,
        isCustom = false,
        isCustomizedBuiltIn = false,
      )
    }
    val bnName = overrideConfig.nameBn.ifBlank { base.bengaliName }
    val enName = overrideConfig.nameEn.ifBlank { bnName }
    val bnPlace = overrideConfig.placeLabel.ifBlank { base.bengaliPlaceLabel }
    val enPlace = overrideConfig.placeLabel.ifBlank { base.englishPlaceLabel }
    val bnExample = overrideConfig.namePlaceholder.ifBlank { base.bengaliNamePlaceholder }
    val enExample = overrideConfig.namePlaceholder.ifBlank { base.englishNamePlaceholder }
    return CategoryItem(
      id = defaultId,
      key = base.name,
      bengaliName = bnName,
      englishName = enName,
      bengaliNamePlaceholder = bnExample,
      englishNamePlaceholder = enExample,
      bengaliPlaceLabel = bnPlace,
      englishPlaceLabel = enPlace,
      bengaliPlacePlaceholder = base.bengaliPlacePlaceholder,
      englishPlacePlaceholder = base.englishPlacePlaceholder,
      icon = CategoryIconCatalog.resolveIcon(overrideConfig.iconKey),
      accentColor = Color(overrideConfig.colorHex),
      iconKey = overrideConfig.iconKey,
      colorHex = overrideConfig.colorHex,
      sortOrder = sortOrder,
      isDefault = true,
      isHidden = false,
      isCustom = false,
      isCustomizedBuiltIn = true,
    )
  }

  private fun fromCustomConfig(cfg: CustomCategoryConfig, sortOrder: Int = 100): CategoryItem {
    val bnName = cfg.nameBn.trim()
    val enName = cfg.nameEn.ifBlank { bnName }
    val bnExample = cfg.namePlaceholder.ifBlank { "যেমন: খরচের নাম" }
    val enExample = cfg.namePlaceholder.ifBlank { "e.g. Expense name" }
    val bnPlace = cfg.placeLabel.ifBlank { "জায়গা" }
    val enPlace = cfg.placeLabel.ifBlank { "Place" }
    return CategoryItem(
      id = 0L,
      key = cfg.key,
      bengaliName = bnName,
      englishName = enName,
      bengaliNamePlaceholder = bnExample,
      englishNamePlaceholder = enExample,
      bengaliPlaceLabel = bnPlace,
      englishPlaceLabel = enPlace,
      bengaliPlacePlaceholder = "যেমন: দোকান বা জায়গা",
      englishPlacePlaceholder = "e.g. Shop or place",
      icon = CategoryIconCatalog.resolveIcon(cfg.iconKey),
      accentColor = Color(cfg.colorHex),
      iconKey = cfg.iconKey,
      colorHex = cfg.colorHex,
      sortOrder = sortOrder,
      isDefault = false,
      isHidden = false,
      isCustom = true,
      isCustomizedBuiltIn = false,
    )
  }

  fun resolveAll(customConfigs: List<CustomCategoryConfig>): List<CategoryItem> {
    val byKey = customConfigs.associateBy { it.key }
    val builtInKeys = ExpenseCategory.entries.map { it.name }.toSet()
    val builtIns =
      ExpenseCategory.entries.mapIndexed { idx, cat -> fromBuiltIn(cat, byKey[cat.name], idx) }
    val customOnly =
      customConfigs
        .filter { !builtInKeys.contains(it.key) }
        .mapIndexed { idx, cfg -> fromCustomConfig(cfg, builtIns.size + idx) }
    return builtIns + customOnly
  }

  fun resolveForExpense(
    categoryId: Long,
    legacyKeyOrName: String,
    items: List<CategoryItem>,
  ): CategoryItem {
    if (categoryId > 0L) {
      items.firstOrNull { it.id == categoryId }?.let { return it }
    }
    val norm = legacyKeyOrName.trim()
    if (norm.isNotEmpty()) {
      items.firstOrNull { it.key.equals(norm, ignoreCase = true) }?.let { return it }
      items.firstOrNull {
        it.bengaliName.equals(norm, ignoreCase = true) ||
          it.englishName.equals(norm, ignoreCase = true)
      }?.let { return it }
    }
    items.firstOrNull { it.key == ExpenseCategory.OTHER.name }?.let { return it }
    return fromBuiltIn(ExpenseCategory.fromKey(norm), null)
  }

  fun resolve(
    keyOrName: String,
    customConfigs: List<CustomCategoryConfig> = emptyList(),
  ): CategoryItem {
    val all = resolveAll(customConfigs)
    return resolveForExpense(0L, keyOrName, all)
  }

  fun resolveForIncome(
    categoryId: Long,
    legacyKeyOrName: String,
    items: List<CategoryItem>,
  ): CategoryItem {
    val incomeItems = items.filter { it.isIncome }
    if (categoryId > 0L) {
      incomeItems.firstOrNull { it.id == categoryId }?.let { return it }
    }
    val norm = legacyKeyOrName.trim()
    if (norm.isNotEmpty()) {
      incomeItems.firstOrNull { it.key.equals(norm, ignoreCase = true) }?.let { return it }
      incomeItems.firstOrNull {
        it.bengaliName.equals(norm, ignoreCase = true) ||
          it.englishName.equals(norm, ignoreCase = true)
      }?.let { return it }
    }
    incomeItems.firstOrNull { it.key == IncomeCategory.OTHER_INCOME.legacyKey }?.let { return it }
    val fallbackEnum = IncomeCategory.fromKey(norm)
    return CategoryItem(
      id = (ExpenseCategory.entries.size + fallbackEnum.ordinal + 1).toLong(),
      key = fallbackEnum.legacyKey,
      bengaliName = fallbackEnum.bengaliName,
      englishName = fallbackEnum.englishName,
      bengaliNamePlaceholder = fallbackEnum.bengaliSourcePlaceholder,
      englishNamePlaceholder = fallbackEnum.englishSourcePlaceholder,
      bengaliPlaceLabel = "উৎস",
      englishPlaceLabel = "Source",
      bengaliPlacePlaceholder = fallbackEnum.bengaliSourcePlaceholder,
      englishPlacePlaceholder = fallbackEnum.englishSourcePlaceholder,
      icon = CategoryIconCatalog.resolveIcon(fallbackEnum.iconKey),
      accentColor = Color(fallbackEnum.colorHex),
      iconKey = fallbackEnum.iconKey,
      colorHex = fallbackEnum.colorHex,
      sortOrder = fallbackEnum.ordinal,
      isDefault = true,
      isHidden = false,
      isCustom = false,
      isCustomizedBuiltIn = false,
      isIncome = true,
      monthlyBudget = null,
    )
  }

  fun newCustomKey(): String = "custom_${java.util.UUID.randomUUID().toString().take(8)}"
}
