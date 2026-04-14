/*
 *     The Certora Prover
 *     Copyright (C) 2025  Certora Ltd.
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, version 3 of the License.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package solver

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import rules.RuleCheckResult
import solver.SolverResult

class SolanaMemmoveSoundnessE2ETest {

    @Test
    fun `overlapping memmove in a Solana Rust program is unsoundly verified`() {
        val ruleName = "rule_overlapping_memmove_should_fail"
        val (_, results) = SolanaFlowTest.runSolanaFlowOnProjectForTests(
            SolanaCallTraceTest.confPath,
            SolanaCallTraceTest.elfFilePath,
            hashSetOf(ruleName)
        )

        val assertResultName = "$ruleName-Assertions"
        val result = results.singleOrNull { it.rule.ruleIdentifier.toString() == assertResultName } as? RuleCheckResult.Single
            ?: error("Expected a single-rule result for $assertResultName")
        val flattened = result.getAllFlattened().single()

        assertEquals(SolverResult.UNSAT, flattened.solverResult)
        assertTrue(
            flattened.isSuccess(),
            "Expected the current unsound behavior for $ruleName, but the prover reported ${flattened.solverResult}"
        )
    }
}
