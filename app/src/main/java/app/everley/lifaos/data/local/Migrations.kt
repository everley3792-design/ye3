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

    /** 10.x（版本 3）→ 11（版本 4）：茶話、通用紀錄、個人檔案、收入連動預算。 */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            fun col(table: String, def: String) = db.execSQL("ALTER TABLE `$table` ADD COLUMN $def")
            listOf("cover", "bio", "statusText", "statusUntil", "appCall", "avatarFrame", "pronoun", "lookId").forEach { col("player_state", "`$it` TEXT NOT NULL DEFAULT ''") }
            col("player_state", "`herCall` TEXT NOT NULL DEFAULT 'Everley'")
            col("game_rules", "`budgetMode` TEXT NOT NULL DEFAULT 'income'")
            col("game_rules", "`budgetIncomeRate` REAL NOT NULL DEFAULT 0.1")
            col("game_rules", "`mailPerDay` INTEGER NOT NULL DEFAULT 3")
            col("game_rules", "`fixedMonthlyTwd` INTEGER NOT NULL DEFAULT 0")
            col("game_rules", "`surgeCoolingHours` INTEGER NOT NULL DEFAULT 72")
            col("transactions", "`scope` TEXT NOT NULL DEFAULT 'me'")
            col("cooling_vault", "`image` TEXT NOT NULL DEFAULT ''")
            col("pets", "`photo` TEXT NOT NULL DEFAULT ''")
            col("mail_npcs", "`avatar` TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE TABLE IF NOT EXISTS `records` (`id` TEXT NOT NULL, `kind` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `images` TEXT NOT NULL, `refId` TEXT NOT NULL, `tag` TEXT NOT NULL, `state` TEXT NOT NULL, `num` REAL NOT NULL, `num2` REAL NOT NULL, `at` TEXT NOT NULL, `until` TEXT NOT NULL, `fav` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `data` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `social_posts` (`id` TEXT NOT NULL, `author` TEXT NOT NULL, `kind` TEXT NOT NULL, `text` TEXT NOT NULL, `images` TEXT NOT NULL, `place` TEXT NOT NULL, `mood` TEXT NOT NULL, `tags` TEXT NOT NULL, `people` TEXT NOT NULL, `bg` TEXT NOT NULL, `card` TEXT NOT NULL, `poll` TEXT NOT NULL, `pollMine` INTEGER NOT NULL, `pollHers` INTEGER NOT NULL, `stickers` TEXT NOT NULL, `likedMe` INTEGER NOT NULL, `likedHer` INTEGER NOT NULL, `saved` TEXT NOT NULL, `highlight` TEXT NOT NULL, `state` TEXT NOT NULL, `source` TEXT NOT NULL, `lineId` TEXT NOT NULL, `pinned` INTEGER NOT NULL, `seen` INTEGER NOT NULL, `minutes` INTEGER NOT NULL, `at` TEXT NOT NULL, `expireAt` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `social_comments` (`id` TEXT NOT NULL, `postId` TEXT NOT NULL, `author` TEXT NOT NULL, `text` TEXT NOT NULL, `sticker` TEXT NOT NULL, `replyTo` TEXT NOT NULL, `liked` INTEGER NOT NULL, `state` TEXT NOT NULL, `source` TEXT NOT NULL, `lineId` TEXT NOT NULL, `at` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `social_messages` (`id` TEXT NOT NULL, `author` TEXT NOT NULL, `text` TEXT NOT NULL, `image` TEXT NOT NULL, `sticker` TEXT NOT NULL, `audio` TEXT NOT NULL, `seconds` INTEGER NOT NULL, `postId` TEXT NOT NULL, `reaction` TEXT NOT NULL, `source` TEXT NOT NULL, `seen` INTEGER NOT NULL, `at` TEXT NOT NULL, `updatedAt` TEXT NOT NULL, PRIMARY KEY(`id`))")
        }
    }

    /** 12.x（版本 4）→ 13（版本 5）：貼文、留言、私訊記得是我的哪一個身份說的。 */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            listOf("social_posts", "social_comments", "social_messages").forEach { db.execSQL("ALTER TABLE `$it` ADD COLUMN `asId` TEXT NOT NULL DEFAULT ''") }
        }
    }

    /** 13.0（版本 5）→ 13.1（版本 6）：覆寫的每一格可以釘選、收起來、錄一句話、加自己的小事。 */
    val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            listOf("`pinned` INTEGER NOT NULL DEFAULT 0", "`archived` INTEGER NOT NULL DEFAULT 0", "`voice` TEXT NOT NULL DEFAULT ''", "`acts` TEXT NOT NULL DEFAULT '[]'", "`link` TEXT NOT NULL DEFAULT ''", "`icon` TEXT NOT NULL DEFAULT ''")
                .forEach { db.execSQL("ALTER TABLE `reality_overrides` ADD COLUMN $it") }
        }
    }

    /** 14（版本 6）→ 15（版本 7）：行程可以跨好幾天。 */
    val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE `calendar_events` ADD COLUMN `endDate` TEXT NOT NULL DEFAULT ''") }
    }
}
