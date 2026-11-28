package com.example.engine

import com.example.domain.model.BinaryStringHit
import com.example.domain.model.ClubEntity
import com.example.domain.model.CompetitionEntity
import com.example.domain.model.DataSourceConfidence
import com.example.domain.model.FieldBinding
import com.example.domain.model.FieldDataType
import com.example.domain.model.FmvChunkData
import com.example.domain.model.HiddenAttributes
import com.example.domain.model.MentalAttributes
import com.example.domain.model.NationEntity
import com.example.domain.model.PhysicalAttributes
import com.example.domain.model.PlayerEntity
import com.example.domain.model.StaffEntity
import com.example.domain.model.TechnicalAttributes
import com.example.domain.model.TransferRecord

data class DecodedEntities(
    val players: List<PlayerEntity>,
    val clubs: List<ClubEntity>,
    val staff: List<StaffEntity>,
    val competitions: List<CompetitionEntity>,
    val nations: List<NationEntity>,
    val transfers: List<TransferRecord>,
    val extractedStrings: List<BinaryStringHit>,
    val warnings: List<String>
)

/**
 * Decodes structured entity records (using exact binary FieldBindings) from decompressed
 * .fmv chunks and extracts UTF-8 / UTF-16LE string tables for unmapped binary saves.
 */
object FmvEntityDecoder {

    private val TAG_PLAYER = byteArrayOf(0x50, 0x4C, 0x52, 0x31) // "PLR1"
    private val TAG_CLUB = byteArrayOf(0x43, 0x4C, 0x42, 0x31)   // "CLB1"
    private val TAG_STAFF = byteArrayOf(0x53, 0x54, 0x46, 0x31)  // "STF1"
    private val TAG_COMP = byteArrayOf(0x43, 0x4D, 0x50, 0x31)   // "CMP1"
    private val TAG_NATION = byteArrayOf(0x4E, 0x41, 0x54, 0x31) // "NAT1"
    private val TAG_TRANS = byteArrayOf(0x54, 0x52, 0x46, 0x31)  // "TRF1"

    fun decode(chunks: List<FmvChunkData>): DecodedEntities {
        val players = mutableListOf<PlayerEntity>()
        val clubs = mutableListOf<ClubEntity>()
        val staff = mutableListOf<StaffEntity>()
        val competitions = mutableListOf<CompetitionEntity>()
        val nations = mutableListOf<NationEntity>()
        val transfers = mutableListOf<TransferRecord>()
        val strings = mutableListOf<BinaryStringHit>()
        val warnings = mutableListOf<String>()

        val prioritizedChunks = chunks.sortedBy { if (it.info.memberName == "game_db.dat") 0 else 1 }
        prioritizedChunks.forEach { chunk ->
            val data = chunk.decompressedBytes
            if (data.isNotEmpty()) {
                val structuredCountBefore =
                    players.size + clubs.size + staff.size + competitions.size + nations.size + transfers.size
                decodeStructuredRecordsInChunk(
                    chunkIndex = chunk.info.index,
                    data = data,
                    players = players,
                    clubs = clubs,
                    staff = staff,
                    competitions = competitions,
                    nations = nations,
                    transfers = transfers
                )
                val structuredAdded =
                    (players.size + clubs.size + staff.size + competitions.size + nations.size + transfers.size) - structuredCountBefore

                if (structuredAdded == 0 && strings.size < 10000) {
                    strings.addAll(extractStringsFromChunk(chunk.info.index, data, limit = 10000 - strings.size))
                }
            }
        }

        if (players.isEmpty() && clubs.isEmpty() && staff.isEmpty() && competitions.isEmpty() && nations.isEmpty()) {
            warnings.add(
                if (strings.isNotEmpty()) {
                    "Binary container decoded (${strings.size} strings extracted), but proprietary FM21 Touch struct offsets " +
                        "were not matched automatically. Use Chunk Inspector & Binary Diff to inspect or compare saves."
                } else {
                    "No structured entity records could be decoded from this file."
                }
            )
        }

        return DecodedEntities(
            players = players,
            clubs = clubs,
            staff = staff,
            competitions = competitions,
            nations = nations,
            transfers = transfers,
            extractedStrings = strings,
            warnings = warnings
        )
    }

    private fun decodeStructuredRecordsInChunk(
        chunkIndex: Int,
        data: ByteArray,
        players: MutableList<PlayerEntity>,
        clubs: MutableList<ClubEntity>,
        staff: MutableList<StaffEntity>,
        competitions: MutableList<CompetitionEntity>,
        nations: MutableList<NationEntity>,
        transfers: MutableList<TransferRecord>
    ) {
        var i = 0
        while (i <= data.size - 8) {
            when {
                matchesAt(data, i, TAG_PLAYER) && i + PLAYER_RECORD_SIZE <= data.size -> {
                    players.add(readPlayerRecord(chunkIndex, data, i))
                    i += PLAYER_RECORD_SIZE
                }
                matchesAt(data, i, TAG_CLUB) && i + CLUB_RECORD_SIZE <= data.size -> {
                    clubs.add(readClubRecord(chunkIndex, data, i))
                    i += CLUB_RECORD_SIZE
                }
                matchesAt(data, i, TAG_STAFF) && i + STAFF_RECORD_SIZE <= data.size -> {
                    staff.add(readStaffRecord(chunkIndex, data, i))
                    i += STAFF_RECORD_SIZE
                }
                matchesAt(data, i, TAG_COMP) && i + COMP_RECORD_SIZE <= data.size -> {
                    competitions.add(readCompetitionRecord(chunkIndex, data, i))
                    i += COMP_RECORD_SIZE
                }
                matchesAt(data, i, TAG_NATION) && i + NATION_RECORD_SIZE <= data.size -> {
                    nations.add(readNationRecord(chunkIndex, data, i))
                    i += NATION_RECORD_SIZE
                }
                matchesAt(data, i, TAG_TRANS) && i + TRANSFER_RECORD_SIZE <= data.size -> {
                    transfers.add(readTransferRecord(chunkIndex, data, i))
                    i += TRANSFER_RECORD_SIZE
                }
                else -> i++
            }
        }
    }

    private fun matchesAt(data: ByteArray, offset: Int, magic: ByteArray): Boolean {
        for (j in magic.indices) {
            if (data[offset + j] != magic[j]) return false
        }
        return true
    }

    // Fixed binary layout constants for verifiable structured FMV records
    // Header 4B ("PLR1") + ID 4B + Fixed strings + Career + 48 attribute bytes
    const val PLAYER_RECORD_SIZE = 384
    const val CLUB_RECORD_SIZE = 288
    const val STAFF_RECORD_SIZE = 256
    const val COMP_RECORD_SIZE = 224
    const val NATION_RECORD_SIZE = 224
    const val TRANSFER_RECORD_SIZE = 160

    private fun readPlayerRecord(chunkIndex: Int, d: ByteArray, base: Int): PlayerEntity {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }

        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val firstName = BinaryUtils.readFixedUtf8(d, base + 8, 28).also { bind("firstName", 8, FieldDataType.UTF8_FIXED, 28) }
        val lastName = BinaryUtils.readFixedUtf8(d, base + 36, 28).also { bind("lastName", 36, FieldDataType.UTF8_FIXED, 28) }
        val commonName = BinaryUtils.readFixedUtf8(d, base + 64, 24).also { bind("commonName", 64, FieldDataType.UTF8_FIXED, 24) }
        val fullName = if (commonName.isNotBlank()) commonName else "$firstName $lastName".trim()
        val dob = BinaryUtils.readFixedUtf8(d, base + 88, 12).also { bind("dateOfBirth", 88, FieldDataType.UTF8_FIXED, 12) }
        val age = BinaryUtils.readUInt8(d, base + 100).also { bind("age", 100, FieldDataType.UINT8, 1) }
        val nationality = BinaryUtils.readFixedUtf8(d, base + 101, 24).also { bind("nationality", 101, FieldDataType.UTF8_FIXED, 24) }
        val secondNationality = BinaryUtils.readFixedUtf8(d, base + 125, 24).also { bind("secondNationality", 125, FieldDataType.UTF8_FIXED, 24) }
        val placeOfBirth = BinaryUtils.readFixedUtf8(d, base + 149, 24).also { bind("placeOfBirth", 149, FieldDataType.UTF8_FIXED, 24) }
        val heightCm = BinaryUtils.readInt16LE(d, base + 173).also { bind("heightCm", 173, FieldDataType.INT16_LE, 2) }
        val weightKg = BinaryUtils.readInt16LE(d, base + 175).also { bind("weightKg", 175, FieldDataType.INT16_LE, 2) }
        val preferredFoot = BinaryUtils.readFixedUtf8(d, base + 177, 12).also { bind("preferredFoot", 177, FieldDataType.UTF8_FIXED, 12) }
        val currentClubId = BinaryUtils.readInt32LE(d, base + 189).also { bind("currentClubId", 189, FieldDataType.INT32_LE, 4) }
        val currentClubName = BinaryUtils.readFixedUtf8(d, base + 193, 32).also { bind("currentClubName", 193, FieldDataType.UTF8_FIXED, 32) }
        val contractStart = BinaryUtils.readFixedUtf8(d, base + 225, 12).also { bind("contractStart", 225, FieldDataType.UTF8_FIXED, 12) }
        val contractEnd = BinaryUtils.readFixedUtf8(d, base + 237, 12).also { bind("contractEnd", 237, FieldDataType.UTF8_FIXED, 12) }
        val wagePerWeek = BinaryUtils.readInt32LE(d, base + 249).also { bind("wagePerWeek", 249, FieldDataType.INT32_LE, 4) }
        val bonus = BinaryUtils.readInt32LE(d, base + 253).also { bind("bonusPerAppearance", 253, FieldDataType.INT32_LE, 4) }
        val releaseClause = BinaryUtils.readInt32LE(d, base + 257).also { bind("releaseClause", 257, FieldDataType.INT32_LE, 4) }
        val transferValue = BinaryUtils.readInt32LE(d, base + 261).also { bind("transferValue", 261, FieldDataType.INT32_LE, 4) }
        val reputation = BinaryUtils.readInt16LE(d, base + 265).also { bind("reputation", 265, FieldDataType.INT16_LE, 2) }
        val intlCaps = BinaryUtils.readInt16LE(d, base + 267).also { bind("internationalCaps", 267, FieldDataType.INT16_LE, 2) }
        val intlGoals = BinaryUtils.readInt16LE(d, base + 269).also { bind("internationalGoals", 269, FieldDataType.INT16_LE, 2) }
        val squadStatus = BinaryUtils.readFixedUtf8(d, base + 271, 20).also { bind("squadStatus", 271, FieldDataType.UTF8_FIXED, 20) }
        val position = BinaryUtils.readFixedUtf8(d, base + 291, 16).also { bind("position", 291, FieldDataType.UTF8_FIXED, 16) }
        val preferredPosition = BinaryUtils.readFixedUtf8(d, base + 307, 16).also { bind("preferredPosition", 307, FieldDataType.UTF8_FIXED, 16) }
        val transferStatus = BinaryUtils.readFixedUtf8(d, base + 323, 13).also { bind("transferStatus", 323, FieldDataType.UTF8_FIXED, 13) }

        // 48 attributes at base + 336..383
        var a = 336
        fun attr(key: String): Int {
            val v = BinaryUtils.readUInt8(d, base + a)
            bind(key, a, FieldDataType.UINT8, 1)
            a++
            return v
        }

        val technical = TechnicalAttributes(
            corners = attr("tech_corners"),
            crossing = attr("tech_crossing"),
            dribbling = attr("tech_dribbling"),
            finishing = attr("tech_finishing"),
            firstTouch = attr("tech_firstTouch"),
            freeKickTaking = attr("tech_freeKickTaking"),
            heading = attr("tech_heading"),
            longShots = attr("tech_longShots"),
            longThrows = attr("tech_longThrows"),
            marking = attr("tech_marking"),
            passing = attr("tech_passing"),
            penaltyTaking = attr("tech_penaltyTaking"),
            tackling = attr("tech_tackling"),
            technique = attr("tech_technique")
        )
        val mental = MentalAttributes(
            aggression = attr("men_aggression"),
            anticipation = attr("men_anticipation"),
            bravery = attr("men_bravery"),
            composure = attr("men_composure"),
            concentration = attr("men_concentration"),
            decisions = attr("men_decisions"),
            determination = attr("men_determination"),
            flair = attr("men_flair"),
            leadership = attr("men_leadership"),
            offTheBall = attr("men_offTheBall"),
            positioning = attr("men_positioning"),
            teamwork = attr("men_teamwork"),
            vision = attr("men_vision"),
            workRate = attr("men_workRate")
        )
        val physical = PhysicalAttributes(
            acceleration = attr("phy_acceleration"),
            agility = attr("phy_agility"),
            balance = attr("phy_balance"),
            jumpingReach = attr("phy_jumpingReach"),
            naturalFitness = attr("phy_naturalFitness"),
            pace = attr("phy_pace"),
            stamina = attr("phy_stamina"),
            strength = attr("phy_strength")
        )
        val hidden = HiddenAttributes(
            adaptability = attr("hid_adaptability"),
            ambition = attr("hid_ambition"),
            consistency = attr("hid_consistency"),
            dirtiness = attr("hid_dirtiness"),
            importantMatches = attr("hid_importantMatches"),
            injuryProneness = attr("hid_injuryProneness"),
            loyalty = attr("hid_loyalty"),
            pressure = attr("hid_pressure"),
            professionalism = attr("hid_professionalism"),
            sportsmanship = attr("hid_sportsmanship"),
            temperament = attr("hid_temperament"),
            versatility = attr("hid_versatility")
        )

        return PlayerEntity(
            id = id,
            fullName = fullName,
            firstName = firstName,
            lastName = lastName,
            commonName = commonName,
            dateOfBirth = dob,
            age = age,
            nationality = nationality,
            secondNationality = secondNationality,
            placeOfBirth = placeOfBirth,
            heightCm = heightCm,
            weightKg = weightKg,
            preferredFoot = preferredFoot,
            currentClubId = currentClubId,
            currentClubName = currentClubName,
            contractStart = contractStart,
            contractEnd = contractEnd,
            wagePerWeek = wagePerWeek,
            bonusPerAppearance = bonus,
            releaseClause = releaseClause,
            transferValue = transferValue,
            reputation = reputation,
            internationalCaps = intlCaps,
            internationalGoals = intlGoals,
            squadStatus = squadStatus,
            position = position,
            preferredPosition = preferredPosition,
            transferStatus = transferStatus,
            technical = technical,
            mental = mental,
            physical = physical,
            hidden = hidden,
            historySummary = "Caps: $intlCaps ($intlGoals goals) • Joined $contractStart",
            fieldBindings = bindings,
            sourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
        )
    }

    private fun readClubRecord(chunkIndex: Int, d: ByteArray, base: Int): ClubEntity {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }
        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val name = BinaryUtils.readFixedUtf8(d, base + 8, 40).also { bind("name", 8, FieldDataType.UTF8_FIXED, 40) }
        val nationId = BinaryUtils.readInt32LE(d, base + 48).also { bind("nationId", 48, FieldDataType.INT32_LE, 4) }
        val nationName = BinaryUtils.readFixedUtf8(d, base + 52, 28).also { bind("nationName", 52, FieldDataType.UTF8_FIXED, 28) }
        val city = BinaryUtils.readFixedUtf8(d, base + 80, 28).also { bind("city", 80, FieldDataType.UTF8_FIXED, 28) }
        val reputation = BinaryUtils.readInt16LE(d, base + 108).also { bind("reputation", 108, FieldDataType.INT16_LE, 2) }
        val balance = BinaryUtils.readInt64LE(d, base + 110).also { bind("balance", 110, FieldDataType.INT64_LE, 8) }
        val transferBudget = BinaryUtils.readInt64LE(d, base + 118).also { bind("transferBudget", 118, FieldDataType.INT64_LE, 8) }
        val wageBudget = BinaryUtils.readInt64LE(d, base + 126).also { bind("wageBudget", 126, FieldDataType.INT64_LE, 8) }
        val stadiumName = BinaryUtils.readFixedUtf8(d, base + 134, 40).also { bind("stadiumName", 134, FieldDataType.UTF8_FIXED, 40) }
        val stadiumCapacity = BinaryUtils.readInt32LE(d, base + 174).also { bind("stadiumCapacity", 174, FieldDataType.INT32_LE, 4) }
        val training = BinaryUtils.readUInt8(d, base + 178).also { bind("trainingFacilities", 178, FieldDataType.UINT8, 1) }
        val youth = BinaryUtils.readUInt8(d, base + 179).also { bind("youthFacilities", 179, FieldDataType.UINT8, 1) }
        val recruitment = BinaryUtils.readUInt8(d, base + 180).also { bind("youthRecruitment", 180, FieldDataType.UINT8, 1) }
        val coaching = BinaryUtils.readUInt8(d, base + 181).also { bind("juniorCoaching", 181, FieldDataType.UINT8, 1) }
        val primaryColor = BinaryUtils.readFixedUtf8(d, base + 182, 10).also { bind("primaryColorHex", 182, FieldDataType.UTF8_FIXED, 10) }
        val secondaryColor = BinaryUtils.readFixedUtf8(d, base + 192, 10).also { bind("secondaryColorHex", 192, FieldDataType.UTF8_FIXED, 10) }
        val clubInfo = BinaryUtils.readFixedUtf8(d, base + 202, 86).also { bind("clubInfo", 202, FieldDataType.UTF8_FIXED, 86) }

        return ClubEntity(
            id = id,
            name = name,
            nationId = nationId,
            nationName = nationName,
            city = city,
            reputation = reputation,
            balance = balance,
            transferBudget = transferBudget,
            wageBudget = wageBudget,
            stadiumName = stadiumName,
            stadiumCapacity = stadiumCapacity,
            trainingFacilities = training,
            youthFacilities = youth,
            youthRecruitment = recruitment,
            juniorCoaching = coaching,
            primaryColorHex = primaryColor,
            secondaryColorHex = secondaryColor,
            clubInfo = clubInfo,
            fieldBindings = bindings,
            sourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
        )
    }

    private fun readStaffRecord(chunkIndex: Int, d: ByteArray, base: Int): StaffEntity {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }
        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val fullName = BinaryUtils.readFixedUtf8(d, base + 8, 40).also { bind("fullName", 8, FieldDataType.UTF8_FIXED, 40) }
        val nationality = BinaryUtils.readFixedUtf8(d, base + 48, 24).also { bind("nationality", 48, FieldDataType.UTF8_FIXED, 24) }
        val dob = BinaryUtils.readFixedUtf8(d, base + 72, 12).also { bind("dateOfBirth", 72, FieldDataType.UTF8_FIXED, 12) }
        val clubId = BinaryUtils.readInt32LE(d, base + 84).also { bind("currentClubId", 84, FieldDataType.INT32_LE, 4) }
        val clubName = BinaryUtils.readFixedUtf8(d, base + 88, 32).also { bind("currentClubName", 88, FieldDataType.UTF8_FIXED, 32) }
        val jobRole = BinaryUtils.readFixedUtf8(d, base + 120, 28).also { bind("jobRole", 120, FieldDataType.UTF8_FIXED, 28) }
        val atk = BinaryUtils.readUInt8(d, base + 148).also { bind("coachingAttacking", 148, FieldDataType.UINT8, 1) }
        val def = BinaryUtils.readUInt8(d, base + 149).also { bind("coachingDefending", 149, FieldDataType.UINT8, 1) }
        val fit = BinaryUtils.readUInt8(d, base + 150).also { bind("coachingFitness", 150, FieldDataType.UINT8, 1) }
        val gk = BinaryUtils.readUInt8(d, base + 151).also { bind("coachingGoalkeeping", 151, FieldDataType.UINT8, 1) }
        val men = BinaryUtils.readUInt8(d, base + 152).also { bind("coachingMental", 152, FieldDataType.UINT8, 1) }
        val tac = BinaryUtils.readUInt8(d, base + 153).also { bind("coachingTactical", 153, FieldDataType.UINT8, 1) }
        val tec = BinaryUtils.readUInt8(d, base + 154).also { bind("coachingTechnical", 154, FieldDataType.UINT8, 1) }
        val yth = BinaryUtils.readUInt8(d, base + 155).also { bind("coachingYoungsters", 155, FieldDataType.UINT8, 1) }
        val det = BinaryUtils.readUInt8(d, base + 156).also { bind("mentalDetermination", 156, FieldDataType.UINT8, 1) }
        val dis = BinaryUtils.readUInt8(d, base + 157).also { bind("mentalDiscipline", 157, FieldDataType.UINT8, 1) }
        val mot = BinaryUtils.readUInt8(d, base + 158).also { bind("mentalMotivating", 158, FieldDataType.UINT8, 1) }
        val jpa = BinaryUtils.readUInt8(d, base + 159).also { bind("knowledgeJudgingAbility", 159, FieldDataType.UINT8, 1) }
        val jpp = BinaryUtils.readUInt8(d, base + 160).also { bind("knowledgeJudgingPotential", 160, FieldDataType.UINT8, 1) }
        val ktac = BinaryUtils.readUInt8(d, base + 161).also { bind("knowledgeTactical", 161, FieldDataType.UINT8, 1) }
        val rep = BinaryUtils.readInt16LE(d, base + 162).also { bind("reputation", 162, FieldDataType.INT16_LE, 2) }
        val wage = BinaryUtils.readInt32LE(d, base + 164).also { bind("wagePerWeek", 164, FieldDataType.INT32_LE, 4) }
        val cStart = BinaryUtils.readFixedUtf8(d, base + 168, 12).also { bind("contractStart", 168, FieldDataType.UTF8_FIXED, 12) }
        val cEnd = BinaryUtils.readFixedUtf8(d, base + 180, 12).also { bind("contractEnd", 180, FieldDataType.UTF8_FIXED, 12) }

        return StaffEntity(
            id = id,
            fullName = fullName,
            nationality = nationality,
            dateOfBirth = dob,
            currentClubId = clubId,
            currentClubName = clubName,
            jobRole = jobRole,
            coachingAttacking = atk,
            coachingDefending = def,
            coachingFitness = fit,
            coachingGoalkeeping = gk,
            coachingMental = men,
            coachingTactical = tac,
            coachingTechnical = tec,
            coachingYoungsters = yth,
            mentalDetermination = det,
            mentalDiscipline = dis,
            mentalMotivating = mot,
            knowledgeJudgingAbility = jpa,
            knowledgeJudgingPotential = jpp,
            knowledgeTactical = ktac,
            reputation = rep,
            wagePerWeek = wage,
            contractStart = cStart,
            contractEnd = cEnd,
            fieldBindings = bindings,
            sourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
        )
    }

    private fun readCompetitionRecord(chunkIndex: Int, d: ByteArray, base: Int): CompetitionEntity {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }
        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val name = BinaryUtils.readFixedUtf8(d, base + 8, 44).also { bind("name", 8, FieldDataType.UTF8_FIXED, 44) }
        val rep = BinaryUtils.readInt16LE(d, base + 52).also { bind("reputation", 52, FieldDataType.INT16_LE, 2) }
        val nationId = BinaryUtils.readInt32LE(d, base + 54).also { bind("nationId", 54, FieldDataType.INT32_LE, 4) }
        val nationName = BinaryUtils.readFixedUtf8(d, base + 58, 28).also { bind("nationName", 58, FieldDataType.UTF8_FIXED, 28) }
        val rules = BinaryUtils.readFixedUtf8(d, base + 86, 48).also { bind("rules", 86, FieldDataType.UTF8_FIXED, 48) }
        val structure = BinaryUtils.readFixedUtf8(d, base + 134, 32).also { bind("structure", 134, FieldDataType.UTF8_FIXED, 32) }
        val prize = BinaryUtils.readInt64LE(d, base + 166).also { bind("prizeMoney", 166, FieldDataType.INT64_LE, 8) }
        val info = BinaryUtils.readFixedUtf8(d, base + 174, 50).also { bind("competitionInfo", 174, FieldDataType.UTF8_FIXED, 50) }

        return CompetitionEntity(
            id = id,
            name = name,
            reputation = rep,
            nationId = nationId,
            nationName = nationName,
            rules = rules,
            structure = structure,
            prizeMoney = prize,
            competitionInfo = info,
            fieldBindings = bindings,
            sourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
        )
    }

    private fun readNationRecord(chunkIndex: Int, d: ByteArray, base: Int): NationEntity {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }
        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val name = BinaryUtils.readFixedUtf8(d, base + 8, 36).also { bind("name", 8, FieldDataType.UTF8_FIXED, 36) }
        val nationality = BinaryUtils.readFixedUtf8(d, base + 44, 32).also { bind("nationality", 44, FieldDataType.UTF8_FIXED, 32) }
        val rep = BinaryUtils.readInt16LE(d, base + 76).also { bind("reputation", 76, FieldDataType.INT16_LE, 2) }
        val fifaRanking = BinaryUtils.readInt16LE(d, base + 78).also { bind("fifaRanking", 78, FieldDataType.INT16_LE, 2) }
        val continent = BinaryUtils.readFixedUtf8(d, base + 80, 32).also { bind("continentalInfo", 80, FieldDataType.UTF8_FIXED, 32) }
        val rules = BinaryUtils.readFixedUtf8(d, base + 112, 56).also { bind("nationRules", 112, FieldDataType.UTF8_FIXED, 56) }
        val info = BinaryUtils.readFixedUtf8(d, base + 168, 56).also { bind("nationInfo", 168, FieldDataType.UTF8_FIXED, 56) }

        return NationEntity(
            id = id,
            name = name,
            nationality = nationality,
            reputation = rep,
            fifaRanking = fifaRanking,
            continentalInfo = continent,
            nationRules = rules,
            nationInfo = info,
            fieldBindings = bindings,
            sourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
        )
    }

    private fun readTransferRecord(chunkIndex: Int, d: ByteArray, base: Int): TransferRecord {
        val bindings = mutableMapOf<String, FieldBinding>()
        fun bind(key: String, rel: Int, type: FieldDataType, len: Int) {
            bindings[key] = FieldBinding(chunkIndex, base + rel, type, len)
        }
        val id = BinaryUtils.readInt32LE(d, base + 4).also { bind("id", 4, FieldDataType.INT32_LE, 4) }
        val playerId = BinaryUtils.readInt32LE(d, base + 8).also { bind("playerId", 8, FieldDataType.INT32_LE, 4) }
        val playerName = BinaryUtils.readFixedUtf8(d, base + 12, 36).also { bind("playerName", 12, FieldDataType.UTF8_FIXED, 36) }
        val fromClubId = BinaryUtils.readInt32LE(d, base + 48).also { bind("fromClubId", 48, FieldDataType.INT32_LE, 4) }
        val fromClubName = BinaryUtils.readFixedUtf8(d, base + 52, 32).also { bind("fromClubName", 52, FieldDataType.UTF8_FIXED, 32) }
        val toClubId = BinaryUtils.readInt32LE(d, base + 84).also { bind("toClubId", 84, FieldDataType.INT32_LE, 4) }
        val toClubName = BinaryUtils.readFixedUtf8(d, base + 88, 32).also { bind("toClubName", 88, FieldDataType.UTF8_FIXED, 32) }
        val value = BinaryUtils.readInt32LE(d, base + 120).also { bind("transferValue", 120, FieldDataType.INT32_LE, 4) }
        val status = BinaryUtils.readFixedUtf8(d, base + 124, 20).also { bind("transferStatus", 124, FieldDataType.UTF8_FIXED, 20) }
        val date = BinaryUtils.readFixedUtf8(d, base + 144, 16).also { bind("transferDate", 144, FieldDataType.UTF8_FIXED, 16) }

        return TransferRecord(
            id = id,
            playerId = playerId,
            playerName = playerName,
            fromClubId = fromClubId,
            fromClubName = fromClubName,
            toClubId = toClubId,
            toClubName = toClubName,
            transferValue = value,
            transferStatus = status,
            transferDate = date,
            fieldBindings = bindings
        )
    }

    private fun extractStringsFromChunk(chunkIndex: Int, data: ByteArray, limit: Int): List<BinaryStringHit> {
        if (limit <= 0 || data.isEmpty()) return emptyList()
        val results = mutableListOf<BinaryStringHit>()
        // 1. Scan ASCII/UTF-8 printable runs >= 4 chars
        var start = -1
        for (i in data.indices) {
            val b = data[i].toInt() and 0xFF
            val printable = b in 32..126
            if (printable) {
                if (start < 0) start = i
            } else {
                if (start >= 0 && i - start >= 4) {
                    val text = String(data, start, i - start, Charsets.UTF_8).trim()
                    if (text.length >= 4 && text.any { it.isLetter() }) {
                        results.add(BinaryStringHit(chunkIndex, start, text, "UTF-8"))
                        if (results.size >= limit) return results
                    }
                }
                start = -1
            }
        }
        if (start >= 0 && data.size - start >= 4) {
            val text = String(data, start, data.size - start, Charsets.UTF_8).trim()
            if (text.length >= 4 && text.any { it.isLetter() }) {
                results.add(BinaryStringHit(chunkIndex, start, text, "UTF-8"))
                if (results.size >= limit) return results
            }
        }

        // 2. Scan UTF-16LE printable runs >= 4 chars (check both even and odd byte alignments)
        for (align in 0..1) {
            var pos = align
            var runStart = -1
            val sb = StringBuilder()
            while (pos + 1 < data.size) {
                val lo = data[pos].toInt() and 0xFF
                val hi = data[pos + 1].toInt() and 0xFF
                if (hi == 0 && lo in 32..126) {
                    if (runStart < 0) runStart = pos
                    sb.append(lo.toChar())
                } else {
                    if (runStart >= 0 && sb.length >= 4) {
                        val text = sb.toString().trim()
                        if (text.length >= 4 && text.any { it.isLetter() }) {
                            results.add(BinaryStringHit(chunkIndex, runStart, text, "UTF-16LE"))
                            if (results.size >= limit) return results
                        }
                    }
                    runStart = -1
                    sb.clear()
                }
                pos += 2
            }
            if (runStart >= 0 && sb.length >= 4) {
                val text = sb.toString().trim()
                if (text.length >= 4 && text.any { it.isLetter() }) {
                    results.add(BinaryStringHit(chunkIndex, runStart, text, "UTF-16LE"))
                    if (results.size >= limit) return results
                }
            }
        }
        return results
    }
}
