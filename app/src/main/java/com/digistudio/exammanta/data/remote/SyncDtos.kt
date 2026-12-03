package com.digistudio.exammanta.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RemoteStudentDto(
    val nis: String,
    val name: String,
    val gradeLevel: String,
    val className: String,
    val gender: String = "Laki-laki",
    val seatNumber: String = "",
)

@JsonClass(generateAdapter = true)
data class RemoteMoodleUrlsDto(
    val offlineX: String,
    val offlineXI: String,
    val offlineXII: String,
    val onlineX: String,
    val onlineXI: String,
    val onlineXII: String,
)

@JsonClass(generateAdapter = true)
data class RemoteExamConfigBundleDto(
    val configVersion: Int = 1,
    val schoolName: String,
    val logoUrl: String? = null,
    val moodleUrls: RemoteMoodleUrlsDto,
    val students: List<RemoteStudentDto> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class CheatLogUploadDto(
    val timestamp: Long,
    val nis: String,
    val studentName: String,
    val className: String,
    val roomInfo: String = "",
    val violationType: String,
    val severity: String,
    val details: String,
    val examMode: String,
)

@JsonClass(generateAdapter = true)
data class CheatLogBatchPayloadDto(
    val schoolName: String,
    val exportedAt: Long = System.currentTimeMillis(),
    val logs: List<CheatLogUploadDto>,
)
