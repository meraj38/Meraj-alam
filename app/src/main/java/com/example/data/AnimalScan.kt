package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "animal_scans")
data class AnimalScan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val commonName: String,
    val scientificName: String,
    val confidenceClassified: String,
    val kingdom: String,
    val phylum: String,
    val clazz: String,
    val order: String,
    val family: String,
    val genus: String,
    val species: String,
    val diet: String,
    val habitat: String,
    val conservationStatus: String,
    val description: String,
    val funFactsJson: String, // Storing serialized list as JSON string
    val localImagePath: String, // Absolute path to cached image
    val timestamp: Long = System.currentTimeMillis()
)
