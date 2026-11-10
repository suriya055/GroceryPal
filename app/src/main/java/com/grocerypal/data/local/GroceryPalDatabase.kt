package com.grocerypal.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.grocerypal.data.local.dao.CategoryDao
import com.grocerypal.data.local.dao.ListItemDao
import com.grocerypal.data.local.dao.MealPlanDao
import com.grocerypal.data.local.dao.PantryItemDao
import com.grocerypal.data.local.dao.RecipeDao
import com.grocerypal.data.local.dao.ShoppingListDao
import com.grocerypal.data.local.dao.ShoppingTripDao
import com.grocerypal.data.local.entity.CategoryEntity
import com.grocerypal.data.local.entity.ListItemEntity
import com.grocerypal.data.local.entity.MealPlanEntryEntity
import com.grocerypal.data.local.entity.PantryItemEntity
import com.grocerypal.data.local.entity.RecipeEntity
import com.grocerypal.data.local.entity.RecipeIngredientEntity
import com.grocerypal.data.local.entity.ShoppingListEntity
import com.grocerypal.data.local.entity.ShoppingTripEntity
import com.grocerypal.data.local.entity.TripItemEntity

@Database(
    entities = [
        ShoppingListEntity::class,
        ListItemEntity::class,
        CategoryEntity::class,
        PantryItemEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        MealPlanEntryEntity::class,
        ShoppingTripEntity::class,
        TripItemEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class GroceryPalDatabase : RoomDatabase() {

    abstract fun shoppingListDao(): ShoppingListDao
    abstract fun listItemDao(): ListItemDao
    abstract fun categoryDao(): CategoryDao
    abstract fun pantryItemDao(): PantryItemDao
    abstract fun recipeDao(): RecipeDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingTripDao(): ShoppingTripDao

    companion object {
        const val DATABASE_NAME = "grocerypal_db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_items` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` TEXT NOT NULL,
                        `quantityUnit` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        `expiryDateEpochMs` INTEGER,
                        `lowStockThreshold` TEXT,
                        `notes` TEXT NOT NULL DEFAULT '',
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pantry_items_categoryId` ON `pantry_items` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pantry_items_expiryDateEpochMs` ON `pantry_items` (`expiryDateEpochMs`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipes` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `servings` INTEGER NOT NULL,
                        `instructions` TEXT NOT NULL,
                        `prep_time_minutes` INTEGER,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                        `id` TEXT NOT NULL,
                        `recipe_id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` TEXT NOT NULL,
                        `quantity_unit` TEXT NOT NULL,
                        `category_id` TEXT NOT NULL,
                        `category_name` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipe_id` ON `recipe_ingredients` (`recipe_id`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_plan_entries` (
                        `id` TEXT NOT NULL,
                        `day_of_week` INTEGER NOT NULL,
                        `meal_type` TEXT NOT NULL,
                        `recipe_id` TEXT NOT NULL,
                        `servings` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_meal_plan_entries_recipe_id` ON `meal_plan_entries` (`recipe_id`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shopping_trips` (
                        `id` TEXT NOT NULL,
                        `originalListId` TEXT,
                        `listName` TEXT NOT NULL,
                        `storeName` TEXT,
                        `tripDateEpochMs` INTEGER NOT NULL,
                        `subtotalMinorUnits` INTEGER NOT NULL,
                        `discountMinorUnits` INTEGER NOT NULL,
                        `taxMinorUnits` INTEGER NOT NULL,
                        `grandTotalMinorUnits` INTEGER NOT NULL,
                        `currencyCode` TEXT NOT NULL,
                        `itemCount` INTEGER NOT NULL,
                        `priceMissingCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_trips_tripDateEpochMs` ON `shopping_trips` (`tripDateEpochMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_shopping_trips_originalListId` ON `shopping_trips` (`originalListId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `trip_items` (
                        `id` TEXT NOT NULL,
                        `tripId` TEXT NOT NULL,
                        `itemId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` TEXT NOT NULL,
                        `quantityUnit` TEXT NOT NULL,
                        `pricePerUnitMinorUnits` INTEGER,
                        `pricingUnit` TEXT NOT NULL,
                        `lineTotalMinorUnits` INTEGER,
                        `categoryId` TEXT NOT NULL,
                        `categoryName` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`tripId`) REFERENCES `shopping_trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_items_tripId` ON `trip_items` (`tripId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_items_categoryId` ON `trip_items` (`categoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_items_name` ON `trip_items` (`name`)")
            }
        }

        @Volatile
        private var INSTANCE: GroceryPalDatabase? = null

        fun getInstance(context: Context): GroceryPalDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }
        }

        fun build(context: Context): GroceryPalDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                GroceryPalDatabase::class.java,
                DATABASE_NAME
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    super.onCreate(db)
                    val sql = "INSERT OR REPLACE INTO categories (id, name, iconName, isSystemDefault) VALUES (?, ?, ?, ?)"
                    val statement = db.compileStatement(sql)
                    db.beginTransaction()
                    try {
                        CategoryEntity.SAMPLE_DATA_INITIAL_CATEGORIES.forEach { category ->
                            statement.clearBindings()
                            statement.bindString(1, category.id)
                            statement.bindString(2, category.name)
                            statement.bindString(3, category.iconName)
                            statement.bindLong(4, if (category.isSystemDefault) 1L else 0L)
                            statement.executeInsert()
                        }
                        db.setTransactionSuccessful()
                    } finally {
                        db.endTransaction()
                    }
                }
            }).build()
        }
    }
}
