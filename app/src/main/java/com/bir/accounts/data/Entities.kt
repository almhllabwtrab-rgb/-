package com.bir.accounts.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

const val TYPE_HOURLY = 0
const val TYPE_AJAL = 1

/** رعوي. openingBalance = المتبقي السابق عليه (بالريال) إن وجد. */
@Entity(tableName = "farmers")
data class Farmer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val openingBalance: Long = 0,
    val notes: String = ""
)

/** عملية سقي: بالساعة (type=0) أو بالأجلة (type=1). */
@Entity(
    tableName = "irrigations",
    foreignKeys = [ForeignKey(Farmer::class, ["id"], ["farmerId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("farmerId")]
)
data class Irrigation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmerId: Long,
    val type: Int,
    val date: Long,
    val minutes: Long = 0,
    val ajalCount: Int = 0,
    val unitPrice: Long,
    val total: Long,
    val paid: Long,
    val note: String = ""
)

/** سند سداد لاحق. */
@Entity(
    tableName = "payments",
    foreignKeys = [ForeignKey(Farmer::class, ["id"], ["farmerId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("farmerId")]
)
data class Payment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmerId: Long,
    val date: Long,
    val amount: Long,
    val note: String = ""
)

/** شقاء العامل: جدول مستقل تماماً (بلا ربط بجداول الماء والمديونية). */
@Entity(tableName = "wages")
data class Wage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val farmerId: Long? = null,
    val farmerName: String = "",
    val date: Long,
    val amount: Long,
    val received: Long = 0,
    val note: String = ""
)
