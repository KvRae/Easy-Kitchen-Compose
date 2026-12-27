package com.kvrae.easykitchen.data.local.database

import com.kvrae.easykitchen.data.local.dao.WaterLogDao
import com.kvrae.easykitchen.data.local.entity.WaterLog
import android.content.Context
import androidx.room.Database
import androidx.room.Room.databaseBuilder
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kvrae.easykitchen.data.local.converters.MealTypeConverters
import com.kvrae.easykitchen.data.local.dao.CategoryDao
import com.kvrae.easykitchen.data.local.dao.IngredientDao
import com.kvrae.easykitchen.data.local.dao.MealDao
import com.kvrae.easykitchen.data.local.dao.MealPlanDao
import com.kvrae.easykitchen.data.local.dao.CookLogDao
import com.kvrae.easykitchen.data.local.dao.FoodLogDao
import com.kvrae.easykitchen.data.local.dao.PantryDao
import com.kvrae.easykitchen.data.local.dao.RecipeInfoDao
import com.kvrae.easykitchen.data.local.dao.SavedMealDao
import com.kvrae.easykitchen.data.local.entity.Category
import com.kvrae.easykitchen.data.local.entity.Ingredient
import com.kvrae.easykitchen.data.local.entity.Meal
import com.kvrae.easykitchen.data.local.entity.CookLog
import com.kvrae.easykitchen.data.local.entity.FoodLog
import com.kvrae.easykitchen.data.local.entity.PantryItem
import com.kvrae.easykitchen.data.local.entity.RecipeInfo
import com.kvrae.easykitchen.data.local.entity.PlannedMeal
import com.kvrae.easykitchen.data.local.entity.SavedMeal
import com.kvrae.easykitchen.data.local.entity.ShoppingExtra
import com.kvrae.easykitchen.data.local.entity.ShoppingChecked


@Database(
    entities = [
        SavedMeal::class,
        Meal::class,
        Ingredient::class,
        Category::class,
        PlannedMeal::class,
        ShoppingChecked::class,
        PantryItem::class,
        ShoppingExtra::class,
        RecipeInfo::class,
        CookLog::class,
        FoodLog::class,
        WaterLog::class,
    ],
    version = 12,
    exportSchema = false
)
@TypeConverters(MealTypeConverters::class)
abstract class EasyKitchenDb: RoomDatabase() {
    abstract val savedMealDao: SavedMealDao
    abstract val mealDao: MealDao
    abstract val ingredientDao: IngredientDao
    abstract val categoryDao: CategoryDao
    abstract val mealPlanDao: MealPlanDao
    abstract val pantryDao: PantryDao
    abstract val recipeInfoDao: RecipeInfoDao
    abstract val cookLogDao: CookLogDao
    abstract val foodLogDao: FoodLogDao
    abstract val waterLogDao: WaterLogDao

    companion object {
        private const val DATABASE_NAME = "easy_kitchen_db"

        @Volatile
        private var INSTANCE: EasyKitchenDb? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal` (
                        `idTable` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `idResponse` TEXT NOT NULL, 
                        `name` TEXT, 
                        `source` TEXT, 
                        `category` TEXT, 
                        `area` TEXT, 
                        `image` TEXT, 
                        `instructions` TEXT, 
                        `youtube` TEXT, 
                        `ingredients` TEXT NOT NULL, 
                        `measures` TEXT NOT NULL, 
                        `isFavorite` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ingredient` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT,
                        `description` TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT,
                        `image` TEXT,
                        `description` TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `planned_meal` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `slot` TEXT NOT NULL,
                        `mealId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `image` TEXT,
                        `ingredients` TEXT NOT NULL,
                        `measures` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_planned_meal_date_slot_mealId` " +
                        "ON `planned_meal` (`date`, `slot`, `mealId`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `shopping_checked` (`name` TEXT NOT NULL, PRIMARY KEY(`name`))"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_item` (
                        `key` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `ingredientId` TEXT,
                        `description` TEXT,
                        `addedAt` INTEGER NOT NULL,
                        `expiresOn` TEXT,
                        PRIMARY KEY(`key`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `shopping_extra` " +
                        "(`key` TEXT NOT NULL, `name` TEXT NOT NULL, `forMeal` TEXT, PRIMARY KEY(`key`))"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_info` (
                        `mealId` TEXT NOT NULL,
                        `totalMinutes` INTEGER,
                        `prepMinutes` INTEGER,
                        `cookMinutes` INTEGER,
                        `difficulty` TEXT,
                        `servings` INTEGER,
                        `caloriesPerServing` INTEGER,
                        `promptVersion` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`mealId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cook_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `mealId` TEXT NOT NULL,
                        `mealName` TEXT NOT NULL,
                        `image` TEXT,
                        `category` TEXT,
                        `area` TEXT,
                        `cookedOn` TEXT NOT NULL,
                        `rating` INTEGER,
                        `note` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cook_log_mealId` ON `cook_log` (`mealId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cook_log_cookedOn` ON `cook_log` (`cookedOn`)")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `meal` ADD COLUMN `credit` TEXT")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `food_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `time` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `mealId` TEXT,
                        `calories` REAL NOT NULL,
                        `protein` REAL,
                        `carbs` REAL,
                        `fat` REAL,
                        `fibre` REAL,
                        `sugar` REAL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_food_log_date` ON `food_log` (`date`)")
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `water_log` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `ml` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_water_log_date` ON `water_log` (`date`)")
            }
        }

        /** Protein, carbs, fat, fibre and sugar of recipes. */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("protein", "carbs", "fat", "fibre", "sugar").forEach {
                    db.execSQL("ALTER TABLE `recipe_info` ADD COLUMN `$it` REAL")
                }
            }
        }

        fun getInstance(context: Context): EasyKitchenDb {
            synchronized(this) {
                return INSTANCE ?: databaseBuilder(
                    context = context.applicationContext,
                    klass = EasyKitchenDb::class.java,
                    name = DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .fallbackToDestructiveMigration() // Force recreation if migration fails
                    .build().also { INSTANCE = it }
            }
        }
    }
}
