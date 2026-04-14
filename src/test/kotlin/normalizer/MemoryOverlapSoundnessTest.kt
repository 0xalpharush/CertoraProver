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

package normalizer

import com.certora.collect.treapSetOf
import config.Config
import config.ConfigScope
import datastructures.LinkedArrayHashMap
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import sbf.verify
import solver.SolverConfig
import tac.Tag
import tac.StartBlock
import testing.ttl.TACMockLanguage
import vc.data.CoreTACProgram
import vc.data.TACKeyword
import vc.data.TACSymbol
import vc.data.TACSymbolTable
import vc.data.UfAxioms
import java.math.BigInteger

class MemoryOverlapSoundnessTest {
    private fun makeProgram() = TACMockLanguage.make {
        L1024 = 0
        L1023 = `*`
        mem[L1024] = BigInteger("1111111111111111111111111111111111111111111111111111111111111111", 16)
        L(1022, Tag.Bool) `=` "L1023 == 0x1"
        assume(L(1022, Tag.Bool))
        mem[L1023] = 0
        L1021 = mem[L1024]
        L(1020, Tag.Bool) `=` "L1021 == 0x1111111111111111111111111111111111111111111111111111111111111111"
        assert(L(1020, Tag.Bool), "symbolic overlapping write should falsify this")
        exit()
    }.let { graph ->
        CoreTACProgram(
            code = mapOf(StartBlock to graph.code.values.single()),
            name = "symbolic-overlap-repro",
            blockgraph = LinkedArrayHashMap(mapOf(StartBlock to treapSetOf())),
            procedures = emptySet(),
            symbolTable = TACSymbolTable.withVars(
                setOf(
                    TACKeyword.MEMORY.toVar(),
                    TACSymbol.Var("L1024", Tag.Bit256),
                    TACSymbol.Var("L1023", Tag.Bit256),
                    TACSymbol.Var("L1022", Tag.Bool),
                    TACSymbol.Var("L1021", Tag.Bit256),
                    TACSymbol.Var("L1020", Tag.Bool)
                )
            ),
            ufAxioms = UfAxioms.empty(),
            entryBlock = StartBlock
        )
    }

    @Test
    fun `symbolic overlapping mstore should invalidate constant mload`() {
        val program = makeProgram()
        val fixed = MemoryOverlapFixer.ensureConsistentReads(program).copy(entryBlock = program.entryBlockId)
        val verified = ConfigScope(Config.SolverProgramChoice, arrayOf(SolverConfig.z3.default)).use {
            verify(fixed)
        }
        Assertions.assertFalse(
            verified,
            "expected the overlapping write repro to be refuted, but the verifier returned success (UNSAT)"
        )
    }
}
