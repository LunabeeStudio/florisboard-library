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

import java.io.IOException

internal inline fun <U, B : Any> copySharedImage(
    uri: U,
    setPrimaryClip: (U) -> Unit,
    decode: (U) -> B,
): Result<B> {
    val bitmap = try {
        decode(uri)
    } catch (e: IOException) {
        return Result.failure(e)
    } catch (e: SecurityException) {
        return Result.failure(e)
    }
    setPrimaryClip(uri)
    return Result.success(bitmap)
}
