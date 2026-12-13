package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "worlds")
data class WorldEntity(
    @PrimaryKey val id: String,
    val name: String,
    val seed: Long,
    val worldType: String,
    val gameMode: String,
    val difficulty: String,
    val playerX: Float,
    val playerY: Float,
    val playerZ: Float,
    val worldTime: Float,
    val health: Float,
    val hunger: Float,
    val inventoryJson: String,
    val armorJson: String = "[]",
    val tombsJson: String = "[]",
    val lastPlayedAt: Long
)

@Entity(tableName = "custom_assets")
data class CustomAssetEntity(
    @PrimaryKey val id: String,
    val runtimeId: Int,
    val name: String,
    val kind: String,
    val jsonPayload: String,
    val createdAt: Long
)

@Entity(tableName = "script_programs")
data class ScriptProgramEntity(
    @PrimaryKey val id: String,
    val name: String,
    val jsonPayload: String,
    val enabled: Boolean,
    val updatedAt: Long
)
