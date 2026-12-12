package app.dutchpharaoh.sofascore.patches.standings

import app.dutchpharaoh.sofascore.patches.shared.Constants.COMPATIBILITY_SOFASCORE
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val VIEW_GONE = 8

@Suppress("unused")
val showTeamLogosInFullStandingsPatch = bytecodePatch(
    name = "Show team logos in full standings",
    description = "Shows the team logo in front of the team name in the full and form standings views, " +
        "as in the compact view. Sofascore normally only shows it in the compact view.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOFASCORE)

    execute {
        showLogoInRows()
        widenHeaderTeamColumn()
    }
}

private fun MethodReference.isCall(definingClass: String, name: String, vararg parameters: String) =
    this.definingClass == definingClass && this.name == name &&
        parameterTypes.map { it.toString() } == parameters.toList()

/**
 * Row binder: right after each `logo.setVisibility(GONE)` (full and form view) set it back to VISIBLE.
 * The GONE value register is used again later in the full view, so it is restored to 8.
 */
private fun showLogoInRows() {
    val method = StandingsRowFingerprint.method
    val instructions = method.implementation!!.instructions.toList()

    // The logo ImageView is the one the team image is loaded into: a static (ImageView, int) call.
    val loads = instructions.filter { insn ->
        val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference
        insn.opcode == Opcode.INVOKE_STATIC && ref != null && ref.returnType == "V" &&
            ref.parameterTypes.map { it.toString() } == listOf("Landroid/widget/ImageView;", "I")
    }
    if (loads.size != 1) throw PatchException("Expected one logo image load in $method, found ${loads.size}")
    val logo = (loads.single() as FiveRegisterInstruction).registerC

    val hides = instructions.withIndex().filter { (index, insn) ->
        val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference ?: return@filter false
        if (insn.opcode != Opcode.INVOKE_VIRTUAL || !ref.isCall("Landroid/view/View;", "setVisibility", "I")) {
            return@filter false
        }
        val call = insn as FiveRegisterInstruction
        val previous = instructions.getOrNull(index - 1)
        call.registerC == logo &&
            (previous?.opcode == Opcode.CONST_4 || previous?.opcode == Opcode.CONST_16) &&
            (previous as WideLiteralInstruction).wideLiteral == VIEW_GONE.toLong() &&
            (previous as OneRegisterInstruction).registerA == call.registerD
    }
    if (hides.size != 2) throw PatchException("Expected two logo GONE calls in $method, found ${hides.size}")

    // Insert from the back, so the earlier index stays valid.
    hides.reversed().forEach { (index, insn) ->
        val value = (insn as FiveRegisterInstruction).registerD
        method.addInstructions(
            index + 1,
            """
                const/4 v$value, 0x0
                invoke-virtual {v$logo, v$value}, Landroid/view/View;->setVisibility(I)V
                const/16 v$value, 0x$VIEW_GONE
            """,
        )
    }
}

/**
 * Header binder: the team-name column is `logoSpace + 108 (+ extra)` dp wide, where `logoSpace` is 32
 * only in the compact view. Replace `logoSpace + 108` with the constant 140, so the header columns
 * line up with the rows that now show the logo in every view.
 */
private fun widenHeaderTeamColumn() {
    val method = StandingsHeaderFingerprint.method
    val adds = method.implementation!!.instructions.withIndex().filter { (_, insn) ->
        insn.opcode == Opcode.ADD_INT_LIT8 &&
            (insn as NarrowLiteralInstruction).narrowLiteral == TEAM_COLUMN_WIDTH_DP
    }
    if (adds.size != 1) {
        throw PatchException("Expected one +$TEAM_COLUMN_WIDTH_DP in $method, found ${adds.size}")
    }

    val (index, insn) = adds.single()
    val register = (insn as TwoRegisterInstruction).registerA
    method.replaceInstruction(index, "const/16 v$register, ${LOGO_WIDTH_DP + TEAM_COLUMN_WIDTH_DP}")
}
