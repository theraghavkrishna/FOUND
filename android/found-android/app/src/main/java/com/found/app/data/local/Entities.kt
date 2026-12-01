package com.found.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "device_profiles")
data class DeviceProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val macAddress: String,
    val isActive: Boolean,
    val capabilityTierLevel: Int,
    val separateBudDetection: String,
    val caseDetection: String,
    val bleLiveScan: String,
    val batteryReporting: String,
    val ringSupported: String,
    val capabilityNotes: String,
    val createdAtMillis: Long
)

@Entity(tableName = "object_custody")
data class ObjectCustodyEntity(
    @PrimaryKey val partId: String,
    val state: String,
    val confidence: String,
    val risk: String,
    val batteryPercent: Int?,
    val rssi: Int?,
    val isDetectable: Boolean,
    val lastSeenMillis: Long,
    val lastSeenPlaceLabel: String,
    val lastSeenLat: Double?,
    val lastSeenLng: Double?,
    val isLocationApproximate: Boolean,
    val exceptionType: String,
    val exceptionExpiresAtMillis: Long,
    val exceptionAnchorPlace: String?,
    val statusDetail: String
)

@Entity(tableName = "memory_events")
data class MemoryEventEntity(
    @PrimaryKey val id: String,
    val timestampMillis: Long,
    val partId: String?,
    val kind: String,
    val title: String,
    val detail: String,
    val placeLabel: String,
    val lat: Double?,
    val lng: Double?,
    val confidence: String
)

@Entity(tableName = "checklist_progress")
data class ChecklistProgressEntity(
    @PrimaryKey val itemKey: String,
    val checked: Boolean,
    val updatedAtMillis: Long
)
