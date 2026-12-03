/*
 * Copyright (C) 2025 The FlorisBoard Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.patrickgold.florisboard.app

import java.io.File
import kotlin.reflect.full.starProjectedType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.serializerOrNull

class RoutesConsumerRulesTest {
    private val keepNameRule = Regex("""^-keep(?:names)?(,\S+)?\s+(?:public\s+)?enum\s+(\S+)""")

    @Test
    fun consumerRulesKeepNamesOfEnumRouteArguments() {
        val enumSerialNames = Routes::class.nestedClasses
            .flatMap { it.nestedClasses }
            .mapNotNull { serializerOrNull(it.starProjectedType)?.descriptor }
            .flatMap { it.enumSerialNames() }
            .toSortedSet()
        assertTrue(enumSerialNames.isNotEmpty(), "No enum route argument found in Routes")

        val keptPatterns = consumerRules().mapNotNull { line ->
            keepNameRule.find(line.trim())
                ?.takeUnless { it.groupValues[1].contains("allowobfuscation") }
                ?.groupValues?.get(2)
                ?.let(::classPatternToRegex)
        }
        val notKept = enumSerialNames.filter { name -> keptPatterns.none { it.matches(name) } }

        assertEquals(
            expected = emptyList(),
            actual = notKept,
            message = "Navigation resolves these enum route arguments with Class.forName(serialName), " +
                "so app/consumer-rules.pro must keep their names",
        )
    }

    private fun consumerRules(): List<String> {
        val file = File("consumer-rules.pro")
        return if (file.exists()) file.readLines() else emptyList()
    }

    private fun SerialDescriptor.enumSerialNames(): List<String> =
        (0 until elementsCount).flatMap { index ->
            val element = getElementDescriptor(index)
            if (element.kind == SerialKind.ENUM) {
                listOf(element.serialName.removeSuffix("?"))
            } else {
                element.enumSerialNames()
            }
        }

    private fun classPatternToRegex(pattern: String): Regex {
        val regex = StringBuilder()
        var index = 0
        while (index < pattern.length) {
            when {
                pattern.startsWith("**", index) -> regex.append(".*").also { index++ }
                pattern[index] == '*' -> regex.append("[^.]*")
                pattern[index] == '?' -> regex.append("[^.]")
                else -> regex.append(Regex.escape(pattern[index].toString()))
            }
            index++
        }
        return Regex(regex.toString())
    }
}
