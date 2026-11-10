package com.grocerypal.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val iconName: String,
    val isSystemDefault: Boolean = false
) {
    companion object {
        /**
         * SAMPLE DATA: Initial starter categories for first launch.
         * The user can freely add, customize, or override these categories.
         */
        val SAMPLE_DATA_INITIAL_CATEGORIES = listOf(
            CategoryEntity("cat_produce", "Produce", "eco", isSystemDefault = true),
            CategoryEntity("cat_dairy", "Dairy & Eggs", "egg", isSystemDefault = true),
            CategoryEntity("cat_bakery", "Bakery", "bakery_dining", isSystemDefault = true),
            CategoryEntity("cat_meat", "Meat & Seafood", "set_meal", isSystemDefault = true),
            CategoryEntity("cat_pantry", "Pantry", "kitchen", isSystemDefault = true),
            CategoryEntity("cat_beverages", "Beverages", "local_cafe", isSystemDefault = true),
            CategoryEntity("cat_frozen", "Frozen Foods", "ac_unit", isSystemDefault = true),
            CategoryEntity("cat_household", "Household", "cleaning_services", isSystemDefault = true),
            CategoryEntity("cat_general", "General", "category", isSystemDefault = true)
        )
    }
}
