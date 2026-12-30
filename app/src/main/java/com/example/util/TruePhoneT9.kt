package com.example.util

/**
 * True Phone-style multi-token Arabic/English T9 matcher.
 * Supports:
 * 1. Exact contiguous matching (highest priority: name start -> word start -> substring).
 * 2. Cross-word & cross-field jumping (e.g. "868538688" matches "محمد أسامة الجمل",
 *    ". محمد الحلبي. ماما كير", and "8685977" matches "محمد عبد اللطيف" + "هيام").
 * 3. Mid-word continuation chunks of length >= 2 (e.g. "8685977" matches "محمد ... فرعوني").
 * 4. Returning exact character indices for UI highlighting in the original strings.
 */
object TruePhoneT9 {

    data class HighlightMatch(
        val matched: Boolean,
        val indices: IntArray = EMPTY_INT_ARRAY,
        val score: Int = 0,
    ) {
        override fun equals(other: Any?): Boolean =
            other is HighlightMatch && matched == other.matched && score == other.score && indices.contentEquals(other.indices)

        override fun hashCode(): Int = 31 * (31 * matched.hashCode() + score) + indices.contentHashCode()
    }

    data class MultiFieldMatch(
        val matched: Boolean,
        val nameIndices: IntArray = EMPTY_INT_ARRAY,
        val secondaryIndices: IntArray = EMPTY_INT_ARRAY,
        val matchedSecondary: String = "",
        val score: Int = 0,
        val isContiguous: Boolean = false,
    ) {
        override fun equals(other: Any?): Boolean =
            other is MultiFieldMatch &&
                matched == other.matched &&
                score == other.score &&
                isContiguous == other.isContiguous &&
                matchedSecondary == other.matchedSecondary &&
                nameIndices.contentEquals(other.nameIndices) &&
                secondaryIndices.contentEquals(other.secondaryIndices)

        override fun hashCode(): Int {
            var r = matched.hashCode()
            r = 31 * r + nameIndices.contentHashCode()
            r = 31 * r + secondaryIndices.contentHashCode()
            r = 31 * r + matchedSecondary.hashCode()
            r = 31 * r + score
            r = 31 * r + isContiguous.hashCode()
            return r
        }
    }

    private val EMPTY_INT_ARRAY = IntArray(0)
    private const val MAX_T9_QUERY_LEN = 24
    private const val MAX_STREAM_LEN = 180
    private const val NEG_INF = -1_000_000

    private class T9Stream(
        val digits: CharArray,
        val altDigits: CharArray,
        val origIndices: IntArray,
        val wordStart: BooleanArray,
        val fieldIds: ByteArray,
        val size: Int,
        val bitmask: Int,
    ) {
        fun matchesAt(ti: Int, qCh: Char): Boolean =
            digits[ti] == qCh || altDigits[ti] == qCh
    }

    private fun isTashkeelOrTatweel(ch: Char): Boolean =
        ch in '\u064B'..'\u065F' || ch == '\u0670' || ch == '\u0640'

    private fun queryMask(qDigits: String): Int {
        var mask = 0
        for (i in qDigits.indices) {
            val d = qDigits[i] - '0'
            if (d in 0..9) mask = mask or (1 shl d)
        }
        return mask
    }

    private fun buildStream(primary: String, secondary: String = ""): T9Stream {
        val totalCap = (primary.length + secondary.length).coerceAtMost(MAX_STREAM_LEN)
        val digits = CharArray(totalCap)
        val altDigits = CharArray(totalCap)
        val origIndices = IntArray(totalCap)
        val wordStart = BooleanArray(totalCap)
        val fieldIds = ByteArray(totalCap)
        var size = 0
        var mask = 0

        fun appendField(text: String, fieldId: Byte) {
            var nextIsWordStart = true
            for (i in text.indices) {
                if (size >= totalCap) return
                val ch = text[i]
                if (isTashkeelOrTatweel(ch)) continue
                val d = ArabicPhoneUtils.charToT9Digit(ch)
                if (d == null) {
                    nextIsWordStart = true
                } else {
                    digits[size] = d
                    val alt = if (ch == 'ة') '7' else '\u0000'
                    altDigits[size] = alt
                    origIndices[size] = i
                    wordStart[size] = nextIsWordStart
                    fieldIds[size] = fieldId
                    val dIdx = d - '0'
                    if (dIdx in 0..9) mask = mask or (1 shl dIdx)
                    if (alt == '7') mask = mask or (1 shl 7)
                    nextIsWordStart = false
                    size++
                }
            }
        }

        appendField(primary, 0)
        if (secondary.isNotEmpty() && size < totalCap) {
            appendField(secondary, 1)
        }
        return T9Stream(digits, altDigits, origIndices, wordStart, fieldIds, size, mask)
    }

    fun matchSingle(text: String, rawQueryDigits: String): HighlightMatch {
        val qDigits = rawQueryDigits.take(MAX_T9_QUERY_LEN)
        if (text.isEmpty() || qDigits.isEmpty()) return HighlightMatch(false)
        val stream = buildStream(text)
        if (stream.size < qDigits.length) return HighlightMatch(false)
        val qMask = queryMask(qDigits)
        if ((stream.bitmask and qMask) != qMask) return HighlightMatch(false)
        val positions = findBestPositions(stream, qDigits) ?: return HighlightMatch(false)
        val indices = IntArray(positions.size) { stream.origIndices[positions[it]] }
        val score = scorePositions(stream, positions, qDigits)
        return HighlightMatch(true, indices, score)
    }

    fun matchContactFields(
        displayName: String,
        secondaryFields: List<String>,
        rawQueryDigits: String,
    ): MultiFieldMatch {
        val qDigits = rawQueryDigits.take(MAX_T9_QUERY_LEN)
        if (qDigits.isEmpty()) return MultiFieldMatch(false)
        val qMask = queryMask(qDigits)

        // 1. Try matching strictly inside displayName first (cleanest & fastest!)
        val nameStream = buildStream(displayName)
        var best: MultiFieldMatch? = null
        if (nameStream.size >= qDigits.length && (nameStream.bitmask and qMask) == qMask) {
            findBestPositions(nameStream, qDigits)?.let { pos ->
                val nameIdx = IntArray(pos.size) { nameStream.origIndices[pos[it]] }
                val usedAlt = pos.indices.any { nameStream.digits[pos[it]] != qDigits[it] }
                val contiguous = isContiguous(pos)
                val score = scorePositions(nameStream, pos, qDigits) + 120
                val nameMatch = MultiFieldMatch(
                    matched = true,
                    nameIndices = nameIdx,
                    score = score,
                    isContiguous = contiguous,
                )
                best = nameMatch
                if (contiguous && !usedAlt) return nameMatch
            }
        }

        // 2. Try cross-field match (displayName + each secondary field like org/job/notes/tag)
        for (field in secondaryFields) {
            if (field.isBlank()) continue
            val combined = buildStream(displayName, field)
            if (combined.size < qDigits.length || (combined.bitmask and qMask) != qMask) continue
            val pos = findBestPositions(combined, qDigits) ?: continue
            var nCount = 0
            var sCount = 0
            for (p in pos) {
                if (combined.fieldIds[p].toInt() == 0) nCount++ else sCount++
            }
            val nIdx = IntArray(nCount)
            val sIdx = IntArray(sCount)
            var ni = 0
            var si = 0
            for (p in pos) {
                if (combined.fieldIds[p].toInt() == 0) nIdx[ni++] = combined.origIndices[p]
                else sIdx[si++] = combined.origIndices[p]
            }
            val score = scorePositions(combined, pos, qDigits) - (if (nCount == 0) 80 else 0)
            if (best == null || score > best.score) {
                best = MultiFieldMatch(
                    matched = true,
                    nameIndices = nIdx,
                    secondaryIndices = if (sCount > 0) sIdx else EMPTY_INT_ARRAY,
                    matchedSecondary = if (sCount > 0) field else "",
                    score = score,
                )
            }
        }
        return best ?: MultiFieldMatch(false)
    }

    private fun findBestPositions(stream: T9Stream, qDigits: String): IntArray? {
        val qLen = qDigits.length
        val tLen = stream.size
        if (qLen == 0 || tLen < qLen) return null

        // Fast path: exact contiguous match (prefer index 0, then wordStart, then anywhere)
        var bestStart = -1
        var bestTier = 0
        outer@ for (start in 0..(tLen - qLen)) {
            for (k in 0 until qLen) {
                if (!stream.matchesAt(start + k, qDigits[k])) continue@outer
            }
            val tier = when {
                start == 0 && stream.fieldIds[0].toInt() == 0 -> 3
                stream.wordStart[start] -> 2
                else -> 1
            }
            if (tier > bestTier) {
                bestTier = tier
                bestStart = start
                if (tier == 3) break
            }
        }
        if (bestStart >= 0) {
            return IntArray(qLen) { bestStart + it }
        }

        // True Phone multi-jump subsequence DP with parent pointers.
        // State: matched up to query index qi ending at stream index ti.
        // We compute best score for matching q[0..qi] using stream[ti] as the match for q[qi].
        val dp = Array(qLen) { IntArray(tLen) { NEG_INF } }
        val prev = Array(qLen) { IntArray(tLen) { -1 } }
        val q0 = qDigits[0]
        for (ti in 0 until tLen) {
            if (stream.matchesAt(ti, q0)) {
                dp[0][ti] = when {
                    ti == 0 && stream.fieldIds[0].toInt() == 0 -> 140
                    stream.wordStart[ti] -> 100
                    else -> 20
                }
            }
        }
        for (qi in 1 until qLen) {
            val qCh = qDigits[qi]
            // Track best non-adjacent prefix ending strictly before ti - 1 (allow jumping over words/letters)
            var bestPrevScore = NEG_INF
            var bestPrevTi = -1
            for (ti in 0 until tLen) {
                if (ti >= 2) {
                    val cand = dp[qi - 1][ti - 2]
                    if (cand > bestPrevScore) {
                        bestPrevScore = cand
                        bestPrevTi = ti - 2
                    }
                }
                if (!stream.matchesAt(ti, qCh)) continue
                var best = NEG_INF
                var parent = -1

                // Option 1: continue contiguous chunk from ti - 1
                if (ti >= 1 && dp[qi - 1][ti - 1] > NEG_INF) {
                    val contScore = dp[qi - 1][ti - 1] + 130
                    if (contScore > best) {
                        best = contScore
                        parent = ti - 1
                    }
                }
                // Option 2: jump forward from any earlier position (True Phone word/subsequence jump)
                if (bestPrevScore > NEG_INF) {
                    val isWs = stream.wordStart[ti]
                    val jumpBase = if (isWs) 75 else 15
                    val gapPenalty = (ti - bestPrevTi).coerceAtMost(24)
                    val jumpScore = bestPrevScore + jumpBase - gapPenalty
                    if (jumpScore > best) {
                        best = jumpScore
                        parent = bestPrevTi
                    }
                }
                dp[qi][ti] = best
                prev[qi][ti] = parent
            }
        }

        // Pick best terminal state whose reconstructed path passes quality guard
        val candidates = ArrayList<Pair<Int, Int>>(8)
        for (ti in (qLen - 1) until tLen) {
            val sc = dp[qLen - 1][ti]
            if (sc > NEG_INF) candidates.add(ti to sc)
        }
        if (candidates.isEmpty()) return null
        candidates.sortByDescending { it.second }

        for ((endTi, _) in candidates) {
            val path = IntArray(qLen)
            var cur = endTi
            for (qi in qLen - 1 downTo 0) {
                path[qi] = cur
                cur = prev[qi][cur]
            }
            if (passesQualityGuard(stream, path)) return path
        }
        return null
    }

    private fun passesQualityGuard(stream: T9Stream, path: IntArray): Boolean {
        if (path.isEmpty()) return false
        var chunkLen = 1
        var maxChunkLen = 1
        var allChunksStartAtWord = stream.wordStart[path[0]]
        for (i in 1 until path.size) {
            if (path[i] == path[i - 1] + 1) {
                chunkLen++
                if (chunkLen > maxChunkLen) maxChunkLen = chunkLen
            } else {
                if (!stream.wordStart[path[i]]) allChunksStartAtWord = false
                chunkLen = 1
            }
        }
        // Accept if:
        // - Every chunk starts at a word start (covers initials & word-prefix jumps like "محمد الحلبي ماما")
        // - OR at least one contiguous chunk has length >= 2 (covers "محمد ... فرعوني", "محمد عبد اللطيف هيام", etc.)
        return allChunksStartAtWord || maxChunkLen >= 2
    }

    private fun isContiguous(path: IntArray): Boolean {
        for (i in 1 until path.size) {
            if (path[i] != path[i - 1] + 1) return false
        }
        return true
    }

    private fun scorePositions(stream: T9Stream, path: IntArray, qDigits: String): Int {
        var contiguousRuns = 1
        var wordStartHits = if (stream.wordStart[path[0]]) 1 else 0
        var altHits = if (stream.digits[path[0]] != qDigits[0]) 1 else 0
        for (i in 1 until path.size) {
            if (stream.digits[path[i]] != qDigits[i]) altHits++
            if (path[i] == path[i - 1] + 1) continue
            contiguousRuns++
            if (stream.wordStart[path[i]]) wordStartHits++
        }
        val startBonus = when {
            path[0] == 0 && stream.fieldIds[0].toInt() == 0 -> 180
            stream.wordStart[path[0]] -> 110
            else -> 40
        }
        val contiguousBonus = if (contiguousRuns == 1) 220 else (120 - contiguousRuns * 30).coerceAtLeast(0)
        return 600 + startBonus + contiguousBonus + wordStartHits * 25 + qDigits.length * 10 - altHits * 150
    }
}
