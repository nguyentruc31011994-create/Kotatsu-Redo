package org.koitharu.kotatsu.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Migration30To31 : Migration(30, 31) {

	override fun migrate(db: SupportSQLiteDatabase) {
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_manga_source` ON `manga` (`source`)")
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_manga_public_url` ON `manga` (`public_url`)")
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_history_deleted_at_updated_at` ON `history` (`deleted_at`, `updated_at`)")
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_track_logs_created_at` ON `track_logs` (`created_at`)")
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_track_logs_unread` ON `track_logs` (`unread`)")
		db.execSQL("CREATE INDEX IF NOT EXISTS `index_scrobblings_manga_id` ON `scrobblings` (`manga_id`)")
	}
}
