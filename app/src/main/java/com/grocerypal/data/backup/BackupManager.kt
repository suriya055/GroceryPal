package com.grocerypal.data.backup

import androidx.room.withTransaction
import com.grocerypal.data.local.GroceryPalDatabase
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.MealPlanEntryEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.local.entity.RecipeEntity
import com.grocerypal.data.local.entity.RecipeIngredientEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.local.entity.ShoppingTripEntity
import com.grocerypal.data.local.entity.TripItemEntity
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.grocerypal.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class UserPreferencesBackup(
    val daysBeforeExpiryToNotify: Int = 3,
    val defaultCurrencyCode: String = "USD",
    val roundCashChangeInr: Boolean = false
)

data class BackupPreview(
    val schemaVersion: Int,
    val exportedAtFormatted: String,
    val listCount: Int,
    val itemCount: Int,
    val pantryItemCount: Int,
    val recipeCount: Int,
    val tripCount: Int,
    val includesSettings: Boolean = false
)

data class BackupPayload(
    val schemaVersion: Int,
    val exportedAtEpochMs: Long,
    val shoppingLists: List<ShoppingListEntity>,
    val listItems: List<ListItemEntity>,
    val pantryItems: List<PantryItemEntity>,
    val recipes: List<RecipeEntity>,
    val recipeIngredients: List<RecipeIngredientEntity>,
    val mealPlanEntries: List<MealPlanEntryEntity>,
    val shoppingTrips: List<ShoppingTripEntity>,
    val tripItems: List<TripItemEntity>,
    val userPreferences: UserPreferencesBackup? = null
)

sealed class RestoreResult {
    object Success : RestoreResult()
    data class PartialSuccess(val message: String, val cause: Throwable? = null) : RestoreResult()
}

@Singleton
class BackupManager @Inject constructor(
    private val database: GroceryPalDatabase,
    private val preferencesRepository: UserPreferencesRepository? = null
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
        const val CSV_HEADER = "Trip Date,Store Name,List Name,Item Name,Category,Quantity,Unit,Unit Price,Pricing Unit,Line Total,Currency"

        fun formatCsvRow(
            dateStr: String,
            storeName: String,
            listName: String,
            itemName: String,
            categoryName: String,
            quantity: String,
            quantityUnit: String,
            unitPrice: String,
            pricingUnit: String,
            lineTotal: String,
            currency: String
        ): String {
            fun escape(field: String): String = "\"" + field.replace("\"", "\"\"") + "\""
            return "${escape(dateStr)},${escape(storeName)},${escape(listName)},${escape(itemName)},${escape(categoryName)},$quantity,$quantityUnit,$unitPrice,$pricingUnit,$lineTotal,$currency"
        }

        fun parseAndValidateBackup(jsonString: String): Pair<BackupPreview, BackupPayload> {
            val root = try {
                JSONObject(jsonString)
            } catch (e: Exception) {
                throw IllegalArgumentException("Invalid backup file: Not a valid JSON document", e)
            }

            if (!root.has("schemaVersion")) {
                throw IllegalArgumentException("Invalid backup file: Missing schemaVersion")
            }

            val schemaVersion = root.getInt("schemaVersion")
            if (schemaVersion > CURRENT_SCHEMA_VERSION || schemaVersion < 1) {
                throw IllegalArgumentException(
                    "Unsupported backup schema version: $schemaVersion. This version of GroceryPal only supports up to schema version $CURRENT_SCHEMA_VERSION."
                )
            }

            val exportedAtEpochMs = root.optLong("exportedAtEpochMs", System.currentTimeMillis())
            val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())
            val formattedDate = dateFormat.format(Date(exportedAtEpochMs))

            // Parse Lists
            val listsList = mutableListOf<ShoppingListEntity>()
            val listsArray = root.optJSONArray("shoppingLists") ?: JSONArray()
            for (i in 0 until listsArray.length()) {
                val o = listsArray.getJSONObject(i)
                listsList.add(
                    ShoppingListEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        colorHex = o.optString("colorHex", "#2E7D32"),
                        isArchived = o.optBoolean("isArchived", false),
                        taxMode = o.optString("taxMode", "TAX_EXCLUSIVE"),
                        taxRatePercent = o.optString("taxRatePercent", "0.00"),
                        budgetMinorUnits = if (o.has("budgetMinorUnits") && !o.isNull("budgetMinorUnits")) o.getLong("budgetMinorUnits") else null,
                        currencyCode = o.optString("currencyCode", "USD"),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Items
            val itemsList = mutableListOf<ListItemEntity>()
            val itemsArray = root.optJSONArray("listItems") ?: JSONArray()
            for (i in 0 until itemsArray.length()) {
                val o = itemsArray.getJSONObject(i)
                itemsList.add(
                    ListItemEntity(
                        id = o.getString("id"),
                        listId = o.getString("listId"),
                        name = o.getString("name"),
                        quantity = o.getString("quantity"),
                        quantityUnit = o.getString("quantityUnit"),
                        pricePerUnitMinorUnits = if (o.has("pricePerUnitMinorUnits") && !o.isNull("pricePerUnitMinorUnits")) o.getLong("pricePerUnitMinorUnits") else null,
                        pricingUnit = o.optString("pricingUnit", o.getString("quantityUnit")),
                        categoryId = o.optString("categoryId", "general"),
                        categoryName = o.optString("categoryName", "General"),
                        notes = o.optString("notes", ""),
                        isChecked = o.optBoolean("isChecked", false),
                        discountType = o.optString("discountType", "NONE"),
                        discountValue = o.optString("discountValue", ""),
                        taxRateOverride = if (o.has("taxRateOverride") && !o.isNull("taxRateOverride")) o.getString("taxRateOverride") else null,
                        sortOrder = o.optInt("sortOrder", 0),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Pantry
            val pantryList = mutableListOf<PantryItemEntity>()
            val pantryArray = root.optJSONArray("pantryItems") ?: JSONArray()
            for (i in 0 until pantryArray.length()) {
                val o = pantryArray.getJSONObject(i)
                pantryList.add(
                    PantryItemEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        quantity = o.getString("quantity"),
                        quantityUnit = o.optString("quantityUnit", o.optString("unit", "pc")),
                        categoryId = o.optString("categoryId", "general"),
                        categoryName = o.optString("categoryName", "General"),
                        expiryDateEpochMs = if (o.has("expiryDateEpochMs") && !o.isNull("expiryDateEpochMs")) o.getLong("expiryDateEpochMs") else null,
                        lowStockThreshold = if (o.has("lowStockThreshold") && !o.isNull("lowStockThreshold")) o.getString("lowStockThreshold") else null,
                        notes = o.optString("notes", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Recipes
            val recipesList = mutableListOf<RecipeEntity>()
            val recipesArray = root.optJSONArray("recipes") ?: JSONArray()
            for (i in 0 until recipesArray.length()) {
                val o = recipesArray.getJSONObject(i)
                recipesList.add(
                    RecipeEntity(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        servings = o.optInt("servings", o.optInt("defaultServings", 4)),
                        instructions = o.optString("instructions", ""),
                        prepTimeMinutes = if (o.has("prepTimeMinutes") && !o.isNull("prepTimeMinutes")) o.getInt("prepTimeMinutes") else null,
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Recipe Ingredients
            val ingredientsList = mutableListOf<RecipeIngredientEntity>()
            val ingredientsArray = root.optJSONArray("recipeIngredients") ?: JSONArray()
            for (i in 0 until ingredientsArray.length()) {
                val o = ingredientsArray.getJSONObject(i)
                ingredientsList.add(
                    RecipeIngredientEntity(
                        id = o.getString("id"),
                        recipeId = o.getString("recipeId"),
                        name = o.getString("name"),
                        quantity = o.optString("quantity", o.optString("amount", "1")),
                        quantityUnit = o.optString("quantityUnit", o.optString("unit", "pc")),
                        categoryId = o.optString("categoryId", "general"),
                        categoryName = o.optString("categoryName", "General")
                    )
                )
            }

            // Parse Meal Plan
            val mealPlanList = mutableListOf<MealPlanEntryEntity>()
            val mealPlanArray = root.optJSONArray("mealPlanEntries") ?: JSONArray()
            for (i in 0 until mealPlanArray.length()) {
                val o = mealPlanArray.getJSONObject(i)
                mealPlanList.add(
                    MealPlanEntryEntity(
                        id = o.getString("id"),
                        dayOfWeek = o.optInt("dayOfWeek", 1),
                        mealType = o.getString("mealType"),
                        recipeId = o.optString("recipeId", ""),
                        servings = o.optInt("servings", 4)
                    )
                )
            }

            // Parse Shopping Trips
            val tripsList = mutableListOf<ShoppingTripEntity>()
            val tripsArray = root.optJSONArray("shoppingTrips") ?: JSONArray()
            for (i in 0 until tripsArray.length()) {
                val o = tripsArray.getJSONObject(i)
                tripsList.add(
                    ShoppingTripEntity(
                        id = o.getString("id"),
                        originalListId = if (o.has("originalListId") && !o.isNull("originalListId")) o.getString("originalListId") else null,
                        listName = o.getString("listName"),
                        storeName = if (o.has("storeName") && !o.isNull("storeName")) o.getString("storeName") else null,
                        tripDateEpochMs = o.optLong("tripDateEpochMs", o.optLong("completedAt", System.currentTimeMillis())),
                        subtotalMinorUnits = o.getLong("subtotalMinorUnits"),
                        discountMinorUnits = o.optLong("discountMinorUnits", o.optLong("discountsMinorUnits", 0L)),
                        taxMinorUnits = o.getLong("taxMinorUnits"),
                        grandTotalMinorUnits = o.getLong("grandTotalMinorUnits"),
                        currencyCode = o.optString("currencyCode", "USD"),
                        itemCount = o.getInt("itemCount"),
                        priceMissingCount = o.optInt("priceMissingCount", o.optInt("unpricedItemCount", 0)),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            // Parse Trip Items
            val tripItemsList = mutableListOf<TripItemEntity>()
            val tripItemsArray = root.optJSONArray("tripItems") ?: JSONArray()
            for (i in 0 until tripItemsArray.length()) {
                val o = tripItemsArray.getJSONObject(i)
                tripItemsList.add(
                    TripItemEntity(
                        id = o.getString("id"),
                        tripId = o.getString("tripId"),
                        itemId = o.optString("itemId", o.getString("id")),
                        name = o.getString("name"),
                        quantity = o.getString("quantity"),
                        quantityUnit = o.getString("quantityUnit"),
                        pricePerUnitMinorUnits = if (o.has("pricePerUnitMinorUnits") && !o.isNull("pricePerUnitMinorUnits")) o.getLong("pricePerUnitMinorUnits") else null,
                        pricingUnit = o.getString("pricingUnit"),
                        lineTotalMinorUnits = if (o.has("lineTotalMinorUnits") && !o.isNull("lineTotalMinorUnits")) o.getLong("lineTotalMinorUnits") else null,
                        categoryId = o.optString("categoryId", "general"),
                        categoryName = o.optString("categoryName", "General")
                    )
                )
            }

            val userPrefsBackup = if (root.has("userPreferences") && !root.isNull("userPreferences")) {
                val p = root.getJSONObject("userPreferences")
                UserPreferencesBackup(
                    daysBeforeExpiryToNotify = p.optInt("daysBeforeExpiryToNotify", 3),
                    defaultCurrencyCode = p.optString("defaultCurrencyCode", "USD"),
                    roundCashChangeInr = p.optBoolean("roundCashChangeInr", false)
                )
            } else null

            val preview = BackupPreview(
                schemaVersion = schemaVersion,
                exportedAtFormatted = formattedDate,
                listCount = listsList.size,
                itemCount = itemsList.size,
                pantryItemCount = pantryList.size,
                recipeCount = recipesList.size,
                tripCount = tripsList.size,
                includesSettings = userPrefsBackup != null
            )

            val payload = BackupPayload(
                schemaVersion = schemaVersion,
                exportedAtEpochMs = exportedAtEpochMs,
                shoppingLists = listsList,
                listItems = itemsList,
                pantryItems = pantryList,
                recipes = recipesList,
                recipeIngredients = ingredientsList,
                mealPlanEntries = mealPlanList,
                shoppingTrips = tripsList,
                tripItems = tripItemsList,
                userPreferences = userPrefsBackup
            )

            return Pair(preview, payload)
        }
    }

    fun parseAndValidateBackup(jsonString: String): Pair<BackupPreview, BackupPayload> =
        Companion.parseAndValidateBackup(jsonString)

    suspend fun exportToJson(): String {
        val lists = database.shoppingListDao().getAllListsSync()
        val allItems = mutableListOf<ListItemEntity>()
        lists.forEach { list ->
            allItems.addAll(database.listItemDao().getItemsForListSync(list.id))
        }
        val pantry = database.pantryItemDao().getAllPantryItemsSync()
        val recipes = database.recipeDao().getAllRecipesSync()
        val allIngredients = mutableListOf<RecipeIngredientEntity>()
        recipes.forEach { r ->
            allIngredients.addAll(database.recipeDao().getIngredientsForRecipeSync(r.id))
        }
        val mealPlans = database.mealPlanDao().getAllEntriesSync()
        val trips = database.shoppingTripDao().getAllTripsSync()
        val tripItems = database.shoppingTripDao().getAllTripItemsSync()

        val root = JSONObject()
        root.put("app", "GroceryPal")
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAtEpochMs", System.currentTimeMillis())

        val listsArray = JSONArray()
        lists.forEach { l ->
            val obj = JSONObject()
            obj.put("id", l.id)
            obj.put("name", l.name)
            obj.put("colorHex", l.colorHex)
            obj.put("isArchived", l.isArchived)
            obj.put("taxMode", l.taxMode)
            obj.put("taxRatePercent", l.taxRatePercent)
            if (l.budgetMinorUnits != null) obj.put("budgetMinorUnits", l.budgetMinorUnits)
            obj.put("currencyCode", l.currencyCode)
            obj.put("createdAt", l.createdAt)
            obj.put("updatedAt", l.updatedAt)
            listsArray.put(obj)
        }
        root.put("shoppingLists", listsArray)

        val itemsArray = JSONArray()
        allItems.forEach { itm ->
            val obj = JSONObject()
            obj.put("id", itm.id)
            obj.put("listId", itm.listId)
            obj.put("name", itm.name)
            obj.put("quantity", itm.quantity)
            obj.put("quantityUnit", itm.quantityUnit)
            if (itm.pricePerUnitMinorUnits != null) obj.put("pricePerUnitMinorUnits", itm.pricePerUnitMinorUnits)
            obj.put("pricingUnit", itm.pricingUnit)
            obj.put("categoryId", itm.categoryId)
            obj.put("categoryName", itm.categoryName)
            obj.put("notes", itm.notes)
            obj.put("isChecked", itm.isChecked)
            obj.put("discountType", itm.discountType)
            obj.put("discountValue", itm.discountValue)
            if (itm.taxRateOverride != null) obj.put("taxRateOverride", itm.taxRateOverride)
            obj.put("sortOrder", itm.sortOrder)
            obj.put("createdAt", itm.createdAt)
            itemsArray.put(obj)
        }
        root.put("listItems", itemsArray)

        val pantryArray = JSONArray()
        pantry.forEach { p ->
            val obj = JSONObject()
            obj.put("id", p.id)
            obj.put("name", p.name)
            obj.put("quantity", p.quantity)
            obj.put("quantityUnit", p.quantityUnit)
            obj.put("categoryId", p.categoryId)
            obj.put("categoryName", p.categoryName)
            if (p.expiryDateEpochMs != null) obj.put("expiryDateEpochMs", p.expiryDateEpochMs)
            if (p.lowStockThreshold != null) obj.put("lowStockThreshold", p.lowStockThreshold)
            obj.put("notes", p.notes)
            obj.put("createdAt", p.createdAt)
            obj.put("updatedAt", p.updatedAt)
            pantryArray.put(obj)
        }
        root.put("pantryItems", pantryArray)

        val recipesArray = JSONArray()
        recipes.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("name", r.name)
            obj.put("servings", r.servings)
            obj.put("instructions", r.instructions)
            if (r.prepTimeMinutes != null) obj.put("prepTimeMinutes", r.prepTimeMinutes)
            obj.put("createdAt", r.createdAt)
            obj.put("updatedAt", r.updatedAt)
            recipesArray.put(obj)
        }
        root.put("recipes", recipesArray)

        val ingredientsArray = JSONArray()
        allIngredients.forEach { ing ->
            val obj = JSONObject()
            obj.put("id", ing.id)
            obj.put("recipeId", ing.recipeId)
            obj.put("name", ing.name)
            obj.put("quantity", ing.quantity)
            obj.put("quantityUnit", ing.quantityUnit)
            obj.put("categoryId", ing.categoryId)
            obj.put("categoryName", ing.categoryName)
            ingredientsArray.put(obj)
        }
        root.put("recipeIngredients", ingredientsArray)

        val mealPlanArray = JSONArray()
        mealPlans.forEach { mp ->
            val obj = JSONObject()
            obj.put("id", mp.id)
            obj.put("dayOfWeek", mp.dayOfWeek)
            obj.put("mealType", mp.mealType)
            obj.put("recipeId", mp.recipeId)
            obj.put("servings", mp.servings)
            mealPlanArray.put(obj)
        }
        root.put("mealPlanEntries", mealPlanArray)

        val tripsArray = JSONArray()
        trips.forEach { t ->
            val obj = JSONObject()
            obj.put("id", t.id)
            if (t.originalListId != null) obj.put("originalListId", t.originalListId)
            obj.put("listName", t.listName)
            if (t.storeName != null) obj.put("storeName", t.storeName)
            obj.put("tripDateEpochMs", t.tripDateEpochMs)
            obj.put("subtotalMinorUnits", t.subtotalMinorUnits)
            obj.put("discountMinorUnits", t.discountMinorUnits)
            obj.put("taxMinorUnits", t.taxMinorUnits)
            obj.put("grandTotalMinorUnits", t.grandTotalMinorUnits)
            obj.put("currencyCode", t.currencyCode)
            obj.put("itemCount", t.itemCount)
            obj.put("priceMissingCount", t.priceMissingCount)
            obj.put("createdAt", t.createdAt)
            tripsArray.put(obj)
        }
        root.put("shoppingTrips", tripsArray)

        val tripItemsArray = JSONArray()
        tripItems.forEach { ti ->
            val obj = JSONObject()
            obj.put("id", ti.id)
            obj.put("tripId", ti.tripId)
            obj.put("itemId", ti.itemId)
            obj.put("name", ti.name)
            obj.put("quantity", ti.quantity)
            obj.put("quantityUnit", ti.quantityUnit)
            if (ti.pricePerUnitMinorUnits != null) obj.put("pricePerUnitMinorUnits", ti.pricePerUnitMinorUnits)
            obj.put("pricingUnit", ti.pricingUnit)
            if (ti.lineTotalMinorUnits != null) obj.put("lineTotalMinorUnits", ti.lineTotalMinorUnits)
            obj.put("categoryId", ti.categoryId)
            obj.put("categoryName", ti.categoryName)
            tripItemsArray.put(obj)
        }
        root.put("tripItems", tripItemsArray)

        if (preferencesRepository != null) {
            val prefs = preferencesRepository.userPreferencesFlow.first()
            val prefsObj = JSONObject()
            prefsObj.put("daysBeforeExpiryToNotify", prefs.daysBeforeExpiryToNotify)
            prefsObj.put("defaultCurrencyCode", prefs.defaultCurrencyCode)
            prefsObj.put("roundCashChangeInr", prefs.roundCashChangeInr)
            root.put("userPreferences", prefsObj)
        }

        return root.toString(2)
    }

    suspend fun exportToCsv(): String {
        val trips = database.shoppingTripDao().getAllTripsSync().associateBy { it.id }
        val tripItems = database.shoppingTripDao().getAllTripItemsSync()

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.append(CSV_HEADER).append("\n")

        tripItems.forEach { ti ->
            val trip = trips[ti.tripId]
            val dateStr = if (trip != null) dateFormat.format(Date(trip.tripDateEpochMs)) else ""
            val storeName = trip?.storeName ?: ""
            val listName = trip?.listName ?: ""
            val currency = trip?.currencyCode ?: "USD"

            val unitPrice = ti.pricePerUnitMinorUnits?.let {
                BigDecimal(it).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP).toPlainString()
            } ?: ""
            val lineTotal = ti.lineTotalMinorUnits?.let {
                BigDecimal(it).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP).toPlainString()
            } ?: ""

            sb.append(
                formatCsvRow(
                    dateStr = dateStr,
                    storeName = storeName,
                    listName = listName,
                    itemName = ti.name,
                    categoryName = ti.categoryName,
                    quantity = ti.quantity,
                    quantityUnit = ti.quantityUnit,
                    unitPrice = unitPrice,
                    pricingUnit = ti.pricingUnit,
                    lineTotal = lineTotal,
                    currency = currency
                )
            ).append("\n")
        }

        return sb.toString()
    }

    suspend fun restoreBackup(payload: BackupPayload): RestoreResult {
        // Step 1: Database wipe and entity restore runs inside a single atomic transaction.
        // If any error occurs during this transaction, all changes are automatically rolled back.
        database.withTransaction {
            // Wipe existing data
            database.shoppingTripDao().deleteAllTripItems()
            database.shoppingTripDao().deleteAllTrips()
            database.mealPlanDao().deleteAll()
            database.recipeDao().deleteAllIngredients()
            database.recipeDao().deleteAllRecipes()
            database.pantryItemDao().deleteAll()
            val existingLists = database.shoppingListDao().getAllListsSync()
            existingLists.forEach { l ->
                database.shoppingListDao().deleteListById(l.id)
            }

            // Restore from payload
            payload.shoppingLists.forEach { l ->
                database.shoppingListDao().insertList(l)
            }
            if (payload.listItems.isNotEmpty()) {
                database.listItemDao().insertItems(payload.listItems)
            }
            payload.pantryItems.forEach { p ->
                database.pantryItemDao().insertPantryItem(p)
            }
            payload.recipes.forEach { r ->
                database.recipeDao().insertRecipe(r)
            }
            if (payload.recipeIngredients.isNotEmpty()) {
                database.recipeDao().insertIngredients(payload.recipeIngredients)
            }
            payload.mealPlanEntries.forEach { mp ->
                database.mealPlanDao().insertEntry(mp)
            }
            payload.shoppingTrips.forEach { t ->
                database.shoppingTripDao().insertTrip(t)
            }
            if (payload.tripItems.isNotEmpty()) {
                database.shoppingTripDao().insertTripItems(payload.tripItems)
            }
        }

        // Step 2: Restore user preferences ONLY AFTER database transaction succeeds.
        // If updating preferences encounters an exception, report partial failure so the user knows
        // the database was restored but preferences could not be applied.
        if (payload.userPreferences != null && preferencesRepository != null) {
            try {
                val prefs = payload.userPreferences
                preferencesRepository.updateDaysBeforeExpiry(prefs.daysBeforeExpiryToNotify)
                preferencesRepository.updateDefaultCurrency(prefs.defaultCurrencyCode)
                preferencesRepository.updateRoundCashChangeInr(prefs.roundCashChangeInr)
            } catch (e: Exception) {
                return RestoreResult.PartialSuccess(
                    message = "Database data was restored successfully, but settings could not be updated: ${e.message}",
                    cause = e
                )
            }
        }

        return RestoreResult.Success
    }
}
