package com.sidelineiq.app.data.local

import androidx.room.TypeConverter
import com.sidelineiq.app.core.model.CapActionType
import com.sidelineiq.app.core.model.CoverageShell
import com.sidelineiq.app.core.model.FieldZone
import com.sidelineiq.app.core.model.FlipRiskLevel
import com.sidelineiq.app.core.model.GameTitle
import com.sidelineiq.app.core.model.HashMark
import com.sidelineiq.app.core.model.MaddenDevTrait
import com.sidelineiq.app.core.model.NilRiskLevel
import com.sidelineiq.app.core.model.OcrScreenTarget
import com.sidelineiq.app.core.model.PlayCategory
import com.sidelineiq.app.core.model.PlayOutcomeTag
import com.sidelineiq.app.core.model.RecruitActionRecommendation
import com.sidelineiq.app.core.model.RecruitStage
import com.sidelineiq.app.core.model.SchoolGrade

class SidelineConverters {
    @TypeConverter fun fromGameTitle(v: GameTitle): String = v.name
    @TypeConverter fun toGameTitle(v: String): GameTitle = GameTitle.valueOf(v)

    @TypeConverter fun fromHashMark(v: HashMark): String = v.name
    @TypeConverter fun toHashMark(v: String): HashMark = HashMark.valueOf(v)

    @TypeConverter fun fromFieldZone(v: FieldZone): String = v.name
    @TypeConverter fun toFieldZone(v: String): FieldZone = FieldZone.valueOf(v)

    @TypeConverter fun fromPlayCategory(v: PlayCategory): String = v.name
    @TypeConverter fun toPlayCategory(v: String): PlayCategory = PlayCategory.valueOf(v)

    @TypeConverter fun fromCoverageShell(v: CoverageShell): String = v.name
    @TypeConverter fun toCoverageShell(v: String): CoverageShell = CoverageShell.valueOf(v)

    @TypeConverter fun fromPlayOutcomeTag(v: PlayOutcomeTag): String = v.name
    @TypeConverter fun toPlayOutcomeTag(v: String): PlayOutcomeTag = PlayOutcomeTag.valueOf(v)

    @TypeConverter fun fromRecruitStage(v: RecruitStage): String = v.name
    @TypeConverter fun toRecruitStage(v: String): RecruitStage = RecruitStage.valueOf(v)

    @TypeConverter fun fromSchoolGrade(v: SchoolGrade): String = v.name
    @TypeConverter fun toSchoolGrade(v: String): SchoolGrade = SchoolGrade.valueOf(v)

    @TypeConverter fun fromNilRiskLevel(v: NilRiskLevel): String = v.name
    @TypeConverter fun toNilRiskLevel(v: String): NilRiskLevel = NilRiskLevel.valueOf(v)

    @TypeConverter fun fromFlipRiskLevel(v: FlipRiskLevel): String = v.name
    @TypeConverter fun toFlipRiskLevel(v: String): FlipRiskLevel = FlipRiskLevel.valueOf(v)

    @TypeConverter fun fromRecruitAction(v: RecruitActionRecommendation): String = v.name
    @TypeConverter fun toRecruitAction(v: String): RecruitActionRecommendation = RecruitActionRecommendation.valueOf(v)

    @TypeConverter fun fromMaddenDevTrait(v: MaddenDevTrait): String = v.name
    @TypeConverter fun toMaddenDevTrait(v: String): MaddenDevTrait = MaddenDevTrait.valueOf(v)

    @TypeConverter fun fromCapActionType(v: CapActionType): String = v.name
    @TypeConverter fun toCapActionType(v: String): CapActionType = CapActionType.valueOf(v)

    @TypeConverter fun fromOcrScreenTarget(v: OcrScreenTarget): String = v.name
    @TypeConverter fun toOcrScreenTarget(v: String): OcrScreenTarget = OcrScreenTarget.valueOf(v)
}
