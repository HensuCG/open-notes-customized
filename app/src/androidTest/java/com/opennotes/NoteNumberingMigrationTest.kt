package com.opennotes

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.opennotes.notes.data.datasource.NoteDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteNumberingMigrationTest {
    @Test
    fun upgradesVersion6() = verifyMigration(version = 6, forkSchema = false, upstreamSchema = false)

    @Test
    fun upgradesForkVersion7() = verifyMigration(version = 7, forkSchema = true, upstreamSchema = false)

    @Test
    fun upgradesUpstreamVersion7() = verifyMigration(version = 7, forkSchema = false, upstreamSchema = true)

    private fun verifyMigration(version: Int, forkSchema: Boolean, upstreamSchema: Boolean) {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val name = "numbering-migration-test.db"
            context.deleteDatabase(name)
            val helper =
                FrameworkSQLiteOpenHelperFactory().create(
                    SupportSQLiteOpenHelper.Configuration
                        .builder(context)
                        .name(name)
                        .callback(
                            object : SupportSQLiteOpenHelper.Callback(version) {
                                override fun onCreate(db: SupportSQLiteDatabase) {
                                    db.execSQL("CREATE TABLE Note (title TEXT NOT NULL, content TEXT NOT NULL, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL, color INTEGER NOT NULL, isPinned INTEGER NOT NULL, reminderTime INTEGER, repeatInterval INTEGER, repeatUnit TEXT, id INTEGER, PRIMARY KEY(id))")
                                    db.execSQL("INSERT INTO Note VALUES ('Existing', 'Keep this text', 1, 2, 0, 1, 100, 2, 'DAYS', 7)")
                                    if (forkSchema) {
                                        db.execSQL("ALTER TABLE Note ADD COLUMN autoNumberLines INTEGER NOT NULL DEFAULT 0")
                                        db.execSQL("UPDATE Note SET autoNumberLines = 1")
                                    }
                                    if (upstreamSchema) {
                                        db.execSQL("ALTER TABLE Note ADD COLUMN deletedAt INTEGER")
                                        db.execSQL("INSERT INTO Note VALUES ('Trashed', 'Keep this too', 3, 4, 0, 0, NULL, NULL, NULL, 8, 999)")
                                    }
                                }

                                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                            },
                        ).build(),
                )
            helper.use { it.writableDatabase }

            val database = Room.databaseBuilder(context, NoteDatabase::class.java, name)
                .addMigrations(NoteDatabase.MIGRATION_6_7, NoteDatabase.MIGRATION_7_8)
                .build()
            try {
                val dao = database.noteDao
                val note = requireNotNull(dao.getNoteById(7))
                assertEquals("Keep this text", note.content)
                assertEquals(1L, note.createdAt)
                assertEquals(2L, note.updatedAt)
                assertEquals(100L, note.reminderTime)
                assertEquals(2L, note.repeatInterval)
                assertEquals("DAYS", note.repeatUnit)
                assertTrue(note.isPinned)
                assertNull(note.deletedAt)
                assertEquals(forkSchema, note.autoNumberLines)
                dao.updateActiveNoteContent(
                    id = 7,
                    title = note.title,
                    content = note.content,
                    color = note.color,
                    updatedAt = note.updatedAt,
                    isPinned = note.isPinned,
                    autoNumberLines = !forkSchema,
                )
                assertEquals(!forkSchema, requireNotNull(dao.getNoteById(7)).autoNumberLines)
                if (upstreamSchema) {
                    assertNull(dao.getNoteById(8))
                    val trashed = dao.getTrashedNotes().first().single()
                    assertEquals(999L, trashed.deletedAt)
                    assertEquals("Keep this too", trashed.content)
                    assertFalse(trashed.autoNumberLines)
                }
            } finally {
                database.close()
                context.deleteDatabase(name)
            }
        }
    }
}
