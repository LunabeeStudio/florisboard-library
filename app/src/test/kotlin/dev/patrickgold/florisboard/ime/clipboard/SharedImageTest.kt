/*
 * Copyright (C) 2026 The FlorisBoard Contributors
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

package dev.patrickgold.florisboard.ime.clipboard

import java.io.FileNotFoundException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SharedImageTest {
    private val uri = "content://com.example.provider/cache/deleted.png"

    @Test
    fun returnsFailureWhenSharedImageFileIsGone() {
        val clips = mutableListOf<String>()

        val result = copySharedImage(
            uri = uri,
            setPrimaryClip = { clips += it },
            decode = { throw FileNotFoundException("open failed: ENOENT (No such file or directory)") },
        )

        assertIs<FileNotFoundException>(result.exceptionOrNull())
        assertTrue(clips.isEmpty(), "An unreadable image must not replace the clipboard content")
    }

    @Test
    fun returnsFailureWhenSharedImageAccessIsDenied() {
        val clips = mutableListOf<String>()

        val result = copySharedImage(
            uri = uri,
            setPrimaryClip = { clips += it },
            decode = { throw SecurityException("Permission Denial: opening provider") },
        )

        assertIs<SecurityException>(result.exceptionOrNull())
        assertTrue(clips.isEmpty(), "An unreadable image must not replace the clipboard content")
    }

    @Test
    fun copiesUriToClipboardOnceImageIsDecoded() {
        val clips = mutableListOf<String>()

        val result = copySharedImage(
            uri = uri,
            setPrimaryClip = { clips += it },
            decode = { "bitmap of $it" },
        )

        assertEquals("bitmap of $uri", result.getOrNull())
        assertEquals(listOf(uri), clips)
    }
}
