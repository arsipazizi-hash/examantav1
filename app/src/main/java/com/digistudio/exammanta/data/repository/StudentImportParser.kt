package com.digistudio.exammanta.data.repository

import com.digistudio.exammanta.data.local.StudentEntity
import com.digistudio.exammanta.data.model.GradeLevel
import com.digistudio.exammanta.data.remote.RemoteExamConfigBundleDto
import com.digistudio.exammanta.data.remote.RemoteStudentDto
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types

object StudentImportParser {

    private val moshi: Moshi = Moshi.Builder().build()
    private val studentListAdapter = moshi.adapter<List<RemoteStudentDto>>(
        Types.newParameterizedType(List::class.java, RemoteStudentDto::class.java)
    )
    private val bundleAdapter = moshi.adapter(RemoteExamConfigBundleDto::class.java)

    fun parseRawContent(rawText: String): List<StudentEntity> {
        val cleaned = rawText.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) return emptyList()

        if (cleaned.startsWith("[") || cleaned.startsWith("{")) {
            val fromJson = parseJsonStudents(cleaned)
            if (fromJson.isNotEmpty()) return fromJson
        }

        return parseDelimitedStudents(cleaned)
    }

    private fun parseJsonStudents(json: String): List<StudentEntity> {
        val dtos: List<RemoteStudentDto> = if (json.startsWith("[")) {
            runCatching { studentListAdapter.fromJson(json) }.getOrNull().orEmpty()
        } else {
            runCatching { bundleAdapter.fromJson(json)?.students }.getOrNull().orEmpty()
        }

        return dtos.mapNotNull { dto ->
            val nis = dto.nis.trim()
            val name = dto.name.trim()
            val className = dto.className.trim()
            if (nis.isEmpty() || name.isEmpty() || className.isEmpty()) return@mapNotNull null
            StudentEntity(
                nis = nis,
                name = name,
                gradeLevel = GradeLevel.fromString(dto.gradeLevel.ifBlank { className }).code,
                className = className,
                gender = normalizeGender(dto.gender),
                seatNumber = dto.seatNumber.trim(),
            )
        }
    }

    private fun parseDelimitedStudents(text: String): List<StudentEntity> {
        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val parsed = mutableListOf<StudentEntity>()
        for (line in lines) {
            val delimiter = detectDelimiter(line)
            val cols = splitRespectingQuotes(line, delimiter).map { unquote(it) }
            if (cols.size < 3) continue

            val firstColLower = cols[0].lowercase()
            if (firstColLower == "nis" || firstColLower == "no_induk" || firstColLower == "no induk" || firstColLower.startsWith("nomor")) {
                continue
            }

            val nis = cols[0]
            val name = cols[1]
            val className = cols[2]
            if (nis.isBlank() || name.isBlank() || className.isBlank()) continue

            val grade = if (cols.size >= 4 && cols[3].isNotBlank()) {
                GradeLevel.fromString(cols[3]).code
            } else {
                GradeLevel.fromString(className).code
            }
            val gender = if (cols.size >= 5 && cols[4].isNotBlank()) {
                normalizeGender(cols[4])
            } else {
                "Laki-laki"
            }
            val seat = if (cols.size >= 6) cols[5] else ""

            parsed.add(
                StudentEntity(
                    nis = nis,
                    name = name,
                    gradeLevel = grade,
                    className = className,
                    gender = gender,
                    seatNumber = seat,
                )
            )
        }
        return parsed
    }

    private fun detectDelimiter(line: String): Char {
        return when {
            line.contains('\t') -> '\t'
            line.contains(';') -> ';'
            else -> ','
        }
    }

    private fun splitRespectingQuotes(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> {
                    inQuotes = !inQuotes
                    current.append(ch)
                }
                ch == delimiter && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }

    private fun unquote(cell: String): String {
        val t = cell.trim()
        return if (t.length >= 2 && t.startsWith('"') && t.endsWith('"')) {
            t.substring(1, t.length - 1).replace("\"\"", "\"").trim()
        } else {
            t
        }
    }

    fun normalizeGender(raw: String): String {
        val g = raw.trim().lowercase()
        return if (g.startsWith("p") || g.contains("wanita") || g.contains("perempuan")) {
            "Perempuan"
        } else {
            "Laki-laki"
        }
    }
}
