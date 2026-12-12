package app.dutchpharaoh.sofascore.patches.standings

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode

/**
 * Width (in dp) Sofascore gives the team-name column of the header row before the score columns.
 * In the compact view it adds 32dp for the logo first, in the full and form views it does not.
 */
internal const val TEAM_COLUMN_WIDTH_DP = 108

/** Space (in dp) the team logo takes in front of the team name. */
internal const val LOGO_WIDTH_DP = 32

/**
 * Binds one team row of a standings table (`standings_cell` layout).
 *
 * 26.11.23: `ha9.F(pkm, anm, List, Map)`. After loading the team logo with `eic.q(ImageView, teamId)`
 * it switches on the view mode (compact, full, form): compact shows the logo, full and form do
 * `logo.setVisibility(GONE)`. Up to 26.11.09 this depended on the table being at least 580dp wide.
 */
internal object StandingsRowFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L", "Ljava/util/List;", "Ljava/util/Map;"),
    filters = listOf(
        // Form column value for "overtime loss" (ice hockey).
        string("OTL"),
    ),
)

/**
 * Binds the header row of a standings table (same `standings_cell` layout).
 *
 * 26.11.23: `ha9.E(pkm, qmm, List)`. It sets the width of the team-name column to
 * `dp(logoSpace + 108 + extra)`, where `logoSpace` is 32 in the compact view and 0 in the full and
 * form views, so the header columns line up with the rows.
 */
internal object StandingsHeaderFingerprint : Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("L", "L", "Ljava/util/List;"),
    filters = listOf(
        // Rank column title of the header row.
        string("#"),
    ),
)

/**
 * Builds the column lists of a standings table.
 *
 * 26.11.23: `nnm.invokeSuspend`. The full view starts from all standings columns and filters out
 * the ones that do not belong to the sport. One of those filters is
 * `if (!sportsWithDiffInFullView.contains(sport) && column == SCORE_DIFF) skip`, where that set
 * is handball, rugby, water polo, basketball and baseball. Football therefore loses its goal
 * difference ("Diff") column in the full view, while the compact view keeps it.
 *
 * Up to 26.11.09 the method also held the string "afc|nfc|american|national"; since 26.11.23 that
 * regex lives in a static initializer, so the method is found by its division names instead.
 */
internal object StandingsColumnsFingerprint : Fingerprint(
    name = "invokeSuspend",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    strings = listOf(" - ", "AFC East", "NFC West"),
    filters = listOf(
        fieldAccess(opcode = Opcode.SGET_OBJECT, type = "Ljava/util/LinkedHashSet;"),
        methodCall(definingClass = "Ljava/util/Set;", name = "contains", location = MatchAfterImmediately()),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        opcode(Opcode.IF_NEZ, MatchAfterImmediately()),
        // SCORE_DIFF column.
        opcode(Opcode.SGET_OBJECT, MatchAfterImmediately()),
        // column == SCORE_DIFF -> skip it.
        opcode(Opcode.IF_EQ, MatchAfterImmediately()),
    ),
)
