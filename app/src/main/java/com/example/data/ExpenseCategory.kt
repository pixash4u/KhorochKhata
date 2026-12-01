package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material.icons.rounded.Work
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
  ),
  BILLS(
    bengaliName = "বিল",
    englishName = "Bills",
    bengaliNamePlaceholder = "যেমন: বিদ্যুৎ বিল, ইন্টারনেট",
    englishNamePlaceholder = "e.g. Electricity bill, internet",
    bengaliPlaceLabel = "কোম্পানি",
    englishPlaceLabel = "Company / Provider",
    bengaliPlacePlaceholder = "যেমন: ডেসকো, ওয়াসা, ব্রডব্যান্ড",
    englishPlacePlaceholder = "e.g. DESCO, WASA, ISP",
    icon = Icons.AutoMirrored.Rounded.ReceiptLong,
    accentColor = Color(0xFFD98A16),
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
    fun fromKey(key: String): ExpenseCategory =
      entries.firstOrNull {
        it.name == key || it.bengaliName == key || it.englishName.equals(key, ignoreCase = true)
      } ?: OTHER
  }
}

enum class CategoryIconChoice(val key: String, val icon: ImageVector) {
  SCHOOL("school", Icons.Rounded.School),
  BOOK("book", Icons.AutoMirrored.Rounded.MenuBook),
  PALETTE("palette", Icons.Rounded.Palette),
  BUS("bus", Icons.Rounded.DirectionsBus),
  RESTAURANT("restaurant", Icons.Rounded.Restaurant),
  BASKET("basket", Icons.Rounded.ShoppingBasket),
  RECEIPT("receipt", Icons.AutoMirrored.Rounded.ReceiptLong),
  MEDICAL("medical", Icons.Rounded.MedicalServices),
  MOVIE("movie", Icons.Rounded.Movie),
  HOME("home", Icons.Rounded.HomeWork),
  GIFT("gift", Icons.Rounded.CardGiftcard),
  WORK("work", Icons.Rounded.Work),
  COFFEE("coffee", Icons.Rounded.LocalCafe),
  SHOPPING("shopping", Icons.Rounded.ShoppingBag),
  FLIGHT("flight", Icons.Rounded.Flight),
  FITNESS("fitness", Icons.Rounded.FitnessCenter),
  PETS("pets", Icons.Rounded.Pets),
  CATEGORY("category", Icons.Rounded.Category);

  companion object {
    fun fromKey(key: String?): CategoryIconChoice =
      entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: CATEGORY
  }
}

val CategoryColorPalette: List<Long> =
  listOf(
    0xFFE06D53L,
    0xFF2B7A9EL,
    0xFF15805BL,
    0xFFD98A16L,
    0xFFC84B6EL,
    0xFF7B57B8L,
    0xFF3F51B5L,
    0xFF00897BL,
    0xFF8D6E63L,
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
  val isCustom: Boolean,
  val isCustomizedBuiltIn: Boolean = false,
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

  fun defaultIconKey(category: ExpenseCategory): String =
    when (category) {
      ExpenseCategory.FOOD -> CategoryIconChoice.RESTAURANT.key
      ExpenseCategory.TRANSPORT -> CategoryIconChoice.BUS.key
      ExpenseCategory.GROCERIES -> CategoryIconChoice.BASKET.key
      ExpenseCategory.BILLS -> CategoryIconChoice.RECEIPT.key
      ExpenseCategory.HEALTH -> CategoryIconChoice.MEDICAL.key
      ExpenseCategory.ENTERTAINMENT -> CategoryIconChoice.MOVIE.key
      ExpenseCategory.OTHER -> CategoryIconChoice.CATEGORY.key
    }

  fun defaultColorHex(category: ExpenseCategory): Long =
    when (category) {
      ExpenseCategory.FOOD -> 0xFFE06D53L
      ExpenseCategory.TRANSPORT -> 0xFF2B7A9EL
      ExpenseCategory.GROCERIES -> 0xFF15805BL
      ExpenseCategory.BILLS -> 0xFFD98A16L
      ExpenseCategory.HEALTH -> 0xFFC84B6EL
      ExpenseCategory.ENTERTAINMENT -> 0xFF7B57B8L
      ExpenseCategory.OTHER -> 0xFF5C768DL
    }

  private fun fromBuiltIn(
    base: ExpenseCategory,
    overrideConfig: CustomCategoryConfig?,
  ): CategoryItem {
    if (overrideConfig == null) {
      return CategoryItem(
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
        iconKey = defaultIconKey(base),
        colorHex = defaultColorHex(base),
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
      key = base.name,
      bengaliName = bnName,
      englishName = enName,
      bengaliNamePlaceholder = bnExample,
      englishNamePlaceholder = enExample,
      bengaliPlaceLabel = bnPlace,
      englishPlaceLabel = enPlace,
      bengaliPlacePlaceholder = base.bengaliPlacePlaceholder,
      englishPlacePlaceholder = base.englishPlacePlaceholder,
      icon = CategoryIconChoice.fromKey(overrideConfig.iconKey).icon,
      accentColor = Color(overrideConfig.colorHex),
      iconKey = overrideConfig.iconKey,
      colorHex = overrideConfig.colorHex,
      isCustom = false,
      isCustomizedBuiltIn = true,
    )
  }

  private fun fromCustomConfig(cfg: CustomCategoryConfig): CategoryItem {
    val bnName = cfg.nameBn.trim()
    val enName = cfg.nameEn.ifBlank { bnName }
    val bnExample = cfg.namePlaceholder.ifBlank { "যেমন: $bnName" }
    val enExample = cfg.namePlaceholder.ifBlank { "e.g. $enName" }
    val bnPlace = cfg.placeLabel.ifBlank { "জায়গা / প্রতিষ্ঠান" }
    val enPlace = cfg.placeLabel.ifBlank { "Place / Institution" }
    return CategoryItem(
      key = cfg.key,
      bengaliName = bnName,
      englishName = enName,
      bengaliNamePlaceholder = bnExample,
      englishNamePlaceholder = enExample,
      bengaliPlaceLabel = bnPlace,
      englishPlaceLabel = enPlace,
      bengaliPlacePlaceholder = "যেমন: দোকান, প্রতিষ্ঠান বা জায়গা",
      englishPlacePlaceholder = "e.g. Shop, institution or place",
      icon = CategoryIconChoice.fromKey(cfg.iconKey).icon,
      accentColor = Color(cfg.colorHex),
      iconKey = cfg.iconKey,
      colorHex = cfg.colorHex,
      isCustom = true,
      isCustomizedBuiltIn = false,
    )
  }

  fun resolveAll(customConfigs: List<CustomCategoryConfig>): List<CategoryItem> {
    val byKey = customConfigs.associateBy { it.key }
    val builtInKeys = ExpenseCategory.entries.map { it.name }.toSet()
    val builtIns = ExpenseCategory.entries.map { fromBuiltIn(it, byKey[it.name]) }
    val customOnly =
      customConfigs
        .filter { !builtInKeys.contains(it.key) }
        .map { fromCustomConfig(it) }
    return builtIns + customOnly
  }

  fun resolve(
    keyOrName: String,
    customConfigs: List<CustomCategoryConfig> = emptyList(),
  ): CategoryItem {
    val all = resolveAll(customConfigs)
    val norm = keyOrName.trim()
    all.firstOrNull { it.key.equals(norm, ignoreCase = true) }?.let { return it }
    all.firstOrNull {
      it.bengaliName.equals(norm, ignoreCase = true) ||
        it.englishName.equals(norm, ignoreCase = true)
    }?.let { return it }
    return fromBuiltIn(ExpenseCategory.fromKey(norm), customConfigs.firstOrNull { it.key == ExpenseCategory.fromKey(norm).name })
  }

  fun newCustomKey(): String = "custom_${java.util.UUID.randomUUID().toString().take(8)}"
}
