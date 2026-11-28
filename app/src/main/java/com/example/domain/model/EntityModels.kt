package com.example.domain.model

data class TechnicalAttributes(
    val corners: Int = 10,
    val crossing: Int = 10,
    val dribbling: Int = 10,
    val finishing: Int = 10,
    val firstTouch: Int = 10,
    val freeKickTaking: Int = 10,
    val heading: Int = 10,
    val longShots: Int = 10,
    val longThrows: Int = 10,
    val marking: Int = 10,
    val passing: Int = 10,
    val penaltyTaking: Int = 10,
    val tackling: Int = 10,
    val technique: Int = 10
) {
    fun asMap(): List<Pair<String, Int>> = listOf(
        "corners" to corners,
        "crossing" to crossing,
        "dribbling" to dribbling,
        "finishing" to finishing,
        "firstTouch" to firstTouch,
        "freeKickTaking" to freeKickTaking,
        "heading" to heading,
        "longShots" to longShots,
        "longThrows" to longThrows,
        "marking" to marking,
        "passing" to passing,
        "penaltyTaking" to penaltyTaking,
        "tackling" to tackling,
        "technique" to technique
    )
}

data class MentalAttributes(
    val aggression: Int = 10,
    val anticipation: Int = 10,
    val bravery: Int = 10,
    val composure: Int = 10,
    val concentration: Int = 10,
    val decisions: Int = 10,
    val determination: Int = 10,
    val flair: Int = 10,
    val leadership: Int = 10,
    val offTheBall: Int = 10,
    val positioning: Int = 10,
    val teamwork: Int = 10,
    val vision: Int = 10,
    val workRate: Int = 10
) {
    fun asMap(): List<Pair<String, Int>> = listOf(
        "aggression" to aggression,
        "anticipation" to anticipation,
        "bravery" to bravery,
        "composure" to composure,
        "concentration" to concentration,
        "decisions" to decisions,
        "determination" to determination,
        "flair" to flair,
        "leadership" to leadership,
        "offTheBall" to offTheBall,
        "positioning" to positioning,
        "teamwork" to teamwork,
        "vision" to vision,
        "workRate" to workRate
    )
}

data class PhysicalAttributes(
    val acceleration: Int = 10,
    val agility: Int = 10,
    val balance: Int = 10,
    val jumpingReach: Int = 10,
    val naturalFitness: Int = 10,
    val pace: Int = 10,
    val stamina: Int = 10,
    val strength: Int = 10
) {
    fun asMap(): List<Pair<String, Int>> = listOf(
        "acceleration" to acceleration,
        "agility" to agility,
        "balance" to balance,
        "jumpingReach" to jumpingReach,
        "naturalFitness" to naturalFitness,
        "pace" to pace,
        "stamina" to stamina,
        "strength" to strength
    )
}

data class HiddenAttributes(
    val adaptability: Int = 10,
    val ambition: Int = 10,
    val consistency: Int = 10,
    val dirtiness: Int = 10,
    val importantMatches: Int = 10,
    val injuryProneness: Int = 10,
    val loyalty: Int = 10,
    val pressure: Int = 10,
    val professionalism: Int = 10,
    val sportsmanship: Int = 10,
    val temperament: Int = 10,
    val versatility: Int = 10
) {
    fun asMap(): List<Pair<String, Int>> = listOf(
        "adaptability" to adaptability,
        "ambition" to ambition,
        "consistency" to consistency,
        "dirtiness" to dirtiness,
        "importantMatches" to importantMatches,
        "injuryProneness" to injuryProneness,
        "loyalty" to loyalty,
        "pressure" to pressure,
        "professionalism" to professionalism,
        "sportsmanship" to sportsmanship,
        "temperament" to temperament,
        "versatility" to versatility
    )
}

data class PlayerEntity(
    val id: Int,
    val fullName: String,
    val firstName: String,
    val lastName: String,
    val commonName: String,
    val dateOfBirth: String,
    val age: Int,
    val nationality: String,
    val secondNationality: String,
    val placeOfBirth: String,
    val heightCm: Int,
    val weightKg: Int,
    val preferredFoot: String,
    val currentClubId: Int,
    val currentClubName: String,
    val contractStart: String,
    val contractEnd: String,
    val wagePerWeek: Int,
    val bonusPerAppearance: Int,
    val releaseClause: Int,
    val transferValue: Int,
    val reputation: Int,
    val internationalCaps: Int,
    val internationalGoals: Int,
    val squadStatus: String,
    val position: String,
    val preferredPosition: String,
    val transferStatus: String,
    val technical: TechnicalAttributes,
    val mental: MentalAttributes,
    val physical: PhysicalAttributes,
    val hidden: HiddenAttributes,
    val historySummary: String = "",
    val fieldBindings: Map<String, FieldBinding> = emptyMap(),
    val sourceConfidence: DataSourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
)

data class ClubEntity(
    val id: Int,
    val name: String,
    val nationId: Int,
    val nationName: String,
    val city: String,
    val reputation: Int,
    val balance: Long,
    val transferBudget: Long,
    val wageBudget: Long,
    val stadiumName: String,
    val stadiumCapacity: Int,
    val trainingFacilities: Int,
    val youthFacilities: Int,
    val youthRecruitment: Int,
    val juniorCoaching: Int,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val clubInfo: String,
    val fieldBindings: Map<String, FieldBinding> = emptyMap(),
    val sourceConfidence: DataSourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
)

data class StaffEntity(
    val id: Int,
    val fullName: String,
    val nationality: String,
    val dateOfBirth: String,
    val currentClubId: Int,
    val currentClubName: String,
    val jobRole: String,
    val coachingAttacking: Int,
    val coachingDefending: Int,
    val coachingFitness: Int,
    val coachingGoalkeeping: Int,
    val coachingMental: Int,
    val coachingTactical: Int,
    val coachingTechnical: Int,
    val coachingYoungsters: Int,
    val mentalDetermination: Int,
    val mentalDiscipline: Int,
    val mentalMotivating: Int,
    val knowledgeJudgingAbility: Int,
    val knowledgeJudgingPotential: Int,
    val knowledgeTactical: Int,
    val reputation: Int,
    val wagePerWeek: Int,
    val contractStart: String,
    val contractEnd: String,
    val fieldBindings: Map<String, FieldBinding> = emptyMap(),
    val sourceConfidence: DataSourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
)

data class CompetitionEntity(
    val id: Int,
    val name: String,
    val reputation: Int,
    val nationId: Int,
    val nationName: String,
    val rules: String,
    val structure: String,
    val prizeMoney: Long,
    val competitionInfo: String,
    val fieldBindings: Map<String, FieldBinding> = emptyMap(),
    val sourceConfidence: DataSourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
)

data class NationEntity(
    val id: Int,
    val name: String,
    val nationality: String,
    val reputation: Int,
    val fifaRanking: Int,
    val continentalInfo: String,
    val nationRules: String,
    val nationInfo: String,
    val fieldBindings: Map<String, FieldBinding> = emptyMap(),
    val sourceConfidence: DataSourceConfidence = DataSourceConfidence.STRUCTURED_RECORD
)

data class TransferRecord(
    val id: Int,
    val playerId: Int,
    val playerName: String,
    val fromClubId: Int,
    val fromClubName: String,
    val toClubId: Int,
    val toClubName: String,
    val transferValue: Int,
    val transferStatus: String,
    val transferDate: String,
    val fieldBindings: Map<String, FieldBinding> = emptyMap()
)

data class FmvChunkData(
    val info: ChunkInfo,
    val compressedBytes: ByteArray,
    val decompressedBytes: ByteArray
)

data class FmvDocument(
    val metadata: SaveMetadata,
    val rawFileBytes: ByteArray,
    val headerBytes: ByteArray,
    val chunks: List<FmvChunkData>,
    val trailingBytes: ByteArray,
    val players: List<PlayerEntity>,
    val clubs: List<ClubEntity>,
    val staff: List<StaffEntity>,
    val competitions: List<CompetitionEntity>,
    val nations: List<NationEntity>,
    val transfers: List<TransferRecord>,
    val extractedStrings: List<BinaryStringHit>,
    val originalSnapshotPlayers: Map<Int, PlayerEntity> = emptyMap(),
    val originalSnapshotClubs: Map<Int, ClubEntity> = emptyMap(),
    val originalSnapshotStaff: Map<Int, StaffEntity> = emptyMap(),
    val originalSnapshotCompetitions: Map<Int, CompetitionEntity> = emptyMap(),
    val originalSnapshotNations: Map<Int, NationEntity> = emptyMap()
)
