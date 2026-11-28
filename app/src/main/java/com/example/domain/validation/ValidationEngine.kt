package com.example.domain.validation

import com.example.domain.model.ClubEntity
import com.example.domain.model.FmvDocument
import com.example.domain.model.PatchOperation
import com.example.domain.model.PlayerEntity
import com.example.domain.model.SaveValidationStatus

data class ValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

object ValidationEngine {

    const val FM_ATTR_MIN = 1
    const val FM_ATTR_MAX = 20
    const val FM_REP_MIN = 0
    const val FM_REP_MAX = 10000
    const val FM_FACILITY_MIN = 1
    const val FM_FACILITY_MAX = 20

    fun validateAttribute(value: Int, strict: Boolean = true): ValidationResult {
        if (value < FM_ATTR_MIN || value > FM_ATTR_MAX) {
            return ValidationResult(
                isValid = !strict,
                errors = if (strict) listOf("Attribute must be between $FM_ATTR_MIN and $FM_ATTR_MAX (got $value)") else emptyList(),
                warnings = if (!strict) listOf("Value $value is outside standard 1–20 FM attribute scale") else emptyList()
            )
        }
        return ValidationResult(isValid = true)
    }

    fun validateReputation(value: Int): ValidationResult {
        return if (value in FM_REP_MIN..FM_REP_MAX) {
            ValidationResult(isValid = true)
        } else {
            ValidationResult(false, errors = listOf("Reputation must be between $FM_REP_MIN and $FM_REP_MAX"))
        }
    }

    fun validatePlayer(player: PlayerEntity, strict: Boolean = true): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (player.id <= 0) errors.add("Player ID must be positive")
        if (player.fullName.isBlank()) errors.add("Player full name cannot be blank")
        if (player.age !in 14..65) warnings.add("Unusual player age: ${player.age}")
        if (player.wagePerWeek < 0) errors.add("Weekly wage cannot be negative")
        if (player.transferValue < 0) errors.add("Transfer value cannot be negative")
        if (player.releaseClause < 0) errors.add("Release clause cannot be negative")
        if (player.reputation !in FM_REP_MIN..FM_REP_MAX) {
            errors.add("Player reputation out of bounds ($FM_REP_MIN..$FM_REP_MAX)")
        }

        val allAttrs = player.technical.asMap() + player.mental.asMap() + player.physical.asMap() + player.hidden.asMap()
        allAttrs.forEach { (name, value) ->
            val res = validateAttribute(value, strict)
            errors.addAll(res.errors.map { "$name: $it" })
            warnings.addAll(res.warnings.map { "$name: $it" })
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors,
            warnings = warnings
        )
    }

    fun validateClub(club: ClubEntity, strict: Boolean = true): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (club.id <= 0) errors.add("Club ID must be positive")
        if (club.name.isBlank()) errors.add("Club name cannot be blank")
        if (club.reputation !in FM_REP_MIN..FM_REP_MAX) {
            errors.add("Club reputation must be between $FM_REP_MIN and $FM_REP_MAX")
        }
        if (club.transferBudget < 0) errors.add("Transfer budget cannot be negative")
        if (club.wageBudget < 0) errors.add("Wage budget cannot be negative")
        if (club.balance < -2_000_000_000L) warnings.add("Extreme negative club balance detected")
        listOf(
            "Training Facilities" to club.trainingFacilities,
            "Youth Facilities" to club.youthFacilities,
            "Youth Recruitment" to club.youthRecruitment,
            "Junior Coaching" to club.juniorCoaching
        ).forEach { (label, v) ->
            if (v !in FM_FACILITY_MIN..FM_FACILITY_MAX) {
                if (strict) errors.add("$label must be $FM_FACILITY_MIN..$FM_FACILITY_MAX")
                else warnings.add("$label ($v) outside 1..20 range")
            }
        }
        return ValidationResult(errors.isEmpty(), errors, warnings)
    }

    fun validateDocumentForExport(
        document: FmvDocument,
        patches: List<PatchOperation>,
        strict: Boolean = true
    ): ValidationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        if (document.rawFileBytes.isEmpty()) {
            errors.add("Save buffer is empty")
        }
        if (document.metadata.validationStatus == SaveValidationStatus.CORRUPTED) {
            errors.add("Cannot export corrupted save container")
        }

        // Verify all players and clubs pass validation
        document.players.forEach { p ->
            val res = validatePlayer(p, strict)
            errors.addAll(res.errors.map { "${p.fullName}: $it" })
            warnings.addAll(res.warnings.map { "${p.fullName}: $it" })
        }
        document.clubs.forEach { c ->
            val res = validateClub(c, strict)
            errors.addAll(res.errors.map { "${c.name}: $it" })
            warnings.addAll(res.warnings.map { "${c.name}: $it" })
        }

        // Verify patch bindings fit inside target chunks
        patches.forEach { patch ->
            val binding = patch.binding
            if (binding != null) {
                val chunk = document.chunks.getOrNull(binding.chunkIndex)
                if (chunk == null) {
                    errors.add("Patch '${patch.fieldLabel}' targets missing chunk #${binding.chunkIndex}")
                } else if (binding.offset < 0 || binding.offset + binding.byteLength > chunk.decompressedBytes.size) {
                    errors.add("Patch '${patch.fieldLabel}' offset ${binding.offset} out of chunk bounds (${chunk.decompressedBytes.size})")
                }
            }
        }

        return ValidationResult(
            isValid = errors.isEmpty(),
            errors = errors.take(25),
            warnings = warnings.take(25)
        )
    }
}
