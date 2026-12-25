// File: app/src/main/java/app/everley/lifaos/data/local/Migrations.kt
package app.everley.lifaos.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 資料庫升級：7.0.0（版本 1）→ 7.1（版本 2）。
 * 只新增欄位與資料表，不刪任何東西；已經在用的資料原封不動。
 */
object Migrations {
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            fun col(table: String, def: String) = db.execSQL("ALTER TABLE `$table` ADD COLUMN $def")

            col("player_state", "`savingsGoalTwd` INTEGER NOT NULL DEFAULT 5000")
            col("player_state", "`genderSpectrum` INTEGER NOT NULL DEFAULT 50")
            col("player_state", "`genderImageId` TEXT NOT NULL DEFAULT ''")
            col("player_state", "`mainQuestId` TEXT NOT NULL DEFAULT ''")
            col("player_state", "`carryCrystalId` TEXT NOT NULL DEFAULT ''")
            col("player_state", "`unseenStamps` INTEGER NOT NULL DEFAULT 0")
            col("player_state", "`guideStep` INTEGER NOT NULL DEFAULT 0")
            col("player_state", "`guideDone` INTEGER NOT NULL DEFAULT 0")

            col("game_rules", "`bellsName` TEXT NOT NULL DEFAULT '鈴錢'")
            col("game_rules", "`ticketsName` TEXT NOT NULL DEFAULT '扭蛋券'")
            col("game_rules", "`sealsName` TEXT NOT NULL DEFAULT '星輝印章'")
            col("game_rules", "`weeklySpendLimitTwd` INTEGER NOT NULL DEFAULT 1200")
            col("game_rules", "`defaultCoolingHours` INTEGER NOT NULL DEFAULT 24")
            col("game_rules", "`stampBells` INTEGER NOT NULL DEFAULT 30")

            col("tarot_cards", "`tag` TEXT NOT NULL DEFAULT ''")
            col("tarot_cards", "`art` TEXT NOT NULL DEFAULT ''")
            col("tarot_cards", "`minor` INTEGER NOT NULL DEFAULT 0")

            col("shift_scripts", "`folder` TEXT NOT NULL DEFAULT ''")
            col("shift_scripts", "`world` TEXT NOT NULL DEFAULT ''")
            col("shift_scripts", "`identity` TEXT NOT NULL DEFAULT ''")

            col("calendar_events", "`categoryId` TEXT NOT NULL DEFAULT ''")
            col("calendar_events", "`endTime` TEXT NOT NULL DEFAULT ''")
            col("calendar_events", "`allDay` INTEGER NOT NULL DEFAULT 0")

            col("crystals", "`linkedDomainId` TEXT NOT NULL DEFAULT ''")
            col("pets", "`icon` TEXT NOT NULL DEFAULT 'paw'")
            col("wonderland_cards", "`mood` TEXT NOT NULL DEFAULT ''")
            col("timer_presets", "`endAtMs` INTEGER NOT NULL DEFAULT 0")
            col("timer_presets", "`pausedLeftMs` INTEGER NOT NULL DEFAULT -1")
            col("tk_logs", "`direction` TEXT NOT NULL DEFAULT ''")
            col("tk_logs", "`feeling` TEXT NOT NULL DEFAULT ''")

            db.execSQL("CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `desc` TEXT NOT NULL, `icon` TEXT NOT NULL, `colorHex` TEXT NOT NULL, `stat` TEXT NOT NULL, `gte` INTEGER NOT NULL, `unlockedAt` TEXT NOT NULL, `seen` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `mail_rules` (`id` TEXT NOT NULL, `npcId` TEXT NOT NULL, `stat` TEXT NOT NULL, `gte` INTEGER NOT NULL, `subject` TEXT NOT NULL, `body` TEXT NOT NULL, `kind` TEXT NOT NULL, `sentAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `cal_categories` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `colorHex` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `cal_templates` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `title` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `allDay` INTEGER NOT NULL, `startTime` TEXT NOT NULL, `endTime` TEXT NOT NULL, `repeatDays` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `oc_trait_pools` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `items` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `gender_images` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `colorHex` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `shift_anchors` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `detail` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `ritual_templates` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `moon` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `ledger_categories` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `name` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
        }
    }

    /** 8.x（版本 2）→ 9.0（版本 3）：賽季節奏、休息存摺、花園、小屋。 */
    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            fun col(table: String, def: String) = db.execSQL("ALTER TABLE `$table` ADD COLUMN $def")
            col("calendar_events", "`repeatUntil` TEXT NOT NULL DEFAULT ''")
            col("player_state", "`passDayExp` INTEGER NOT NULL DEFAULT 0")
            col("player_state", "`restedExp` INTEGER NOT NULL DEFAULT 0")
            col("player_state", "`eventFlags` TEXT NOT NULL DEFAULT ''")
            col("player_state", "`avatar` TEXT NOT NULL DEFAULT ''")
            col("reality_overrides", "`anchorDate` TEXT NOT NULL DEFAULT ''")
            col("game_rules", "`passDailySoft` INTEGER NOT NULL DEFAULT 60")
            col("game_rules", "`passOverflowRate` REAL NOT NULL DEFAULT 0.4")
            col("game_rules", "`restedPerDay` INTEGER NOT NULL DEFAULT 30")
            col("game_rules", "`restedMax` INTEGER NOT NULL DEFAULT 240")
            db.execSQL("CREATE TABLE IF NOT EXISTS `garden_plots` (`id` TEXT NOT NULL, `seedId` TEXT NOT NULL, `growth` INTEGER NOT NULL, `plantedAt` TEXT NOT NULL, `wateredDay` TEXT NOT NULL, `harvests` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `room_items` (`id` TEXT NOT NULL, `defId` TEXT NOT NULL, `placed` INTEGER NOT NULL, `x` REAL NOT NULL, `y` REAL NOT NULL, `flip` INTEGER NOT NULL, `z` INTEGER NOT NULL, `obtainedAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
        }
    }
}
