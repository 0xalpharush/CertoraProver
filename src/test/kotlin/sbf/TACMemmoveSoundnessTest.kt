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

package sbf

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import sbf.cfg.BinOp
import sbf.cfg.CondOp
import sbf.disassembler.GlobalVariables
import sbf.testing.SbfTestDSL

class TACMemmoveSoundnessTest {

    /**
     * `cfg.simplify(globals)` silently rewrites `sol_memmove_` into `sol_memcpy_`
     * when `solanaDefactoSemantics` is enabled (which is the default).
     *
     * For overlapping copies this changes semantics. In particular:
     *
     * - initial bytes: [1, 2, 3, 4]
     * - memmove(dst = src + 1, src, len = 3)
     *
     * Real memmove semantics yield [1, 1, 2, 3], so the last byte is 3.
     * The rewritten memcpy-style forward copy yields [1, 1, 1, 1], so the last byte is 1.
     *
     * The prover currently proves the false assertion `*(base + 3) == 1`.
     */
    @Test
    fun `overlapping memmove should not be rewritten into forward memcpy`() {
        val globals = GlobalVariables(DefaultElfFileView)
        val cfg = SbfTestDSL.makeCFG("entrypoint") {
            bb(0) {
                r6 = r10
                BinOp.SUB(r6, 400)

                r6[0, 1] = 1
                r6[1, 1] = 2
                r6[2, 1] = 3
                r6[3, 1] = 4

                r1 = r6
                BinOp.ADD(r1, 1)
                r2 = r6
                r3 = 3
                "sol_memmove_"()

                r4 = r6[3, 1]
                assert(CondOp.EQ(r4, 1))
                exit()
            }
        }

        cfg.simplify(globals)
        cfg.verify(true)
        println("$cfg")

        val tacProg = toTAC(cfg, globals = globals)
        println(dumpTAC(tacProg))
        Assertions.assertEquals(false, verify(tacProg))
    }
}
