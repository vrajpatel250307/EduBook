package com.vraj.edubook.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.vraj.edubook.data.local.dao.AnnotationDao
import com.vraj.edubook.data.local.dao.BookDao
import com.vraj.edubook.data.local.dao.ProgressDao
import com.vraj.edubook.data.local.entity.AnnotationEntity
import com.vraj.edubook.data.local.entity.BookEntity
import com.vraj.edubook.data.local.entity.ProgressEntity

@Database(
    entities = [BookEntity::class, ProgressEntity::class, AnnotationEntity::class],
    version = 2,   // bumped: BookEntity/ProgressEntity/AnnotationEntity.bookId Long → String
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun progressDao(): ProgressDao
    abstract fun annotationDao(): AnnotationDao
}
