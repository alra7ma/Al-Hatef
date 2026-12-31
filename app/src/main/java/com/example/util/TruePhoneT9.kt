package com.example.util

/**
 * Strict word-start Arabic/English T9 matcher across all contact fields.
 * Rules:
 * 1. Every segment MUST start at the beginning of a word (no mid-word starts).
 * 2. Every segment BEFORE the last MUST match the entire word letter-for-letter.
 * 3. Only the final segment may match a word prefix (still being typed).
 * 4. Definite article "ال" is optional: words starting with "ال" (length > 2)
 *    can match either with "ال" or starting immediately after "ال".
 * 5. Words may come from ANY contact field in ANY order (including jumping
 *    from field A to field B and back to field A), each word used at most once.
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
    private const val MAX_WORDS = 160
    private const val MAX_DFS_NODES = 8000
    private const val MAX_SOLUTIONS = 32
    private val OFFSETS_NORMAL = intArrayOf(0)
    private val OFFSETS_WITH_AL = intArrayOf(0, 2)

    private class ScratchBuffers {
        val digits = CharArray(96)
        val alts = CharArray(96)
        val orig = IntArray(96)
        val qChars = BooleanArray(10)
    }

    private val scratchThreadLocal = ThreadLocal<ScratchBuffers>()

    private val candComparator = compareBy<Candidate>(
        { if (it.token.fieldIndex == 0) 0 else 1 },
        { it.altHits },
        { it.offset },
        { if (it.offset + it.matchLen == it.token.length) 0 else 1 },
        { it.token.fieldIndex },
        { it.token.orderInField },
    )

    private class WordToken(
        val id: Int,
        val fieldIndex: Int,
        val orderInField: Int,
        val digits: CharArray,
        val altDigits: CharArray,
        val origIndices: IntArray,
        val startsWithAl: Boolean,
    ) {
        val length: Int get() = digits.size

        fun matches(offset: Int, segStart: Int, segLen: Int, qDigits: String): Int {
            // Returns altHits count (>= 0) if matched, or -1 if mismatch.
            var altHits = 0
            for (k in 0 until segLen) {
                val q = qDigits[segStart + k]
                val idx = offset + k
                if (digits[idx] == q) continue
                if (altDigits[idx] == q) {
                    altHits++
                } else {
                    return -1
                }
            }
            return altHits
        }
    }

    private class Candidate(
        val token: WordToken,
        val offset: Int,
        val matchLen: Int,
        val altHits: Int,
    )

    private class Solution(
        val picks: List<Candidate>,
        val score: Int,
        val isContiguous: Boolean,
    )

    private fun isTashkeelOrTatweel(ch: Char): Boolean =
        ch in '\u064B'..'\u065F' ||
            ch == '\u0670' ||
            ch == '\u0640' ||
            ch == '\u061C' ||
            ch in '\u200B'..'\u200F' ||
            ch in '\u202A'..'\u202E' ||
            ch in '\u2066'..'\u2069' ||
            ch == '\uFEFF'

    private fun mapCharToPrimaryDigit(ch: Char): Char = when (ch) {
        in '٠'..'٩' -> ('0' + (ch - '٠'))
        in '۰'..'۹' -> ('0' + (ch - '۰'))
        else -> ArabicPhoneUtils.charToT9Digit(ch) ?: '\u0000'
    }

    private fun queryMask(qDigits: String): Int {
        var mask = 0
        for (i in qDigits.indices) {
            val d = qDigits[i] - '0'
            if (d in 0..9) mask = mask or (1 shl d)
        }
        return mask
    }

    private fun tokenizeFields(
        displayName: String,
        secondaryFields: List<String>,
        qDigits: String,
        qMask: Int,
    ): Pair<List<WordToken>, Int> {
        val tokens = ArrayList<WordToken>(24)
        var allMask = 0
        val scratch = scratchThreadLocal.get() ?: ScratchBuffers().also { scratchThreadLocal.set(it) }
        val qChars = scratch.qChars
        qChars.fill(false)
        for (ch in qDigits) {
            val d = ch - '0'
            if (d in 0..9) qChars[d] = true
        }

        val dBuf = scratch.digits
        val aBuf = scratch.alts
        val iBuf = scratch.orig

        fun scanField(text: String, fieldIndex: Int) {
            if (text.isBlank() || tokens.size >= MAX_WORDS) return
            val len = text.length
            var i = 0
            var orderInField = 0
            var rawFirst: Char
            var rawSecond: Char

            while (i < len && tokens.size < MAX_WORDS) {
                // Skip separators
                while (i < len && (isTashkeelOrTatweel(text[i]) || mapCharToPrimaryDigit(text[i]) == '\u0000')) i++
                if (i >= len) break
                var wLen = 0
                rawFirst = '\u0000'
                rawSecond = '\u0000'
                while (i < len) {
                    val ch = text[i]
                    if (isTashkeelOrTatweel(ch)) {
                        i++
                        continue
                    }
                    val digit = mapCharToPrimaryDigit(ch)
                    if (digit == '\u0000') break
                    if (wLen == 0) rawFirst = ch
                    else if (wLen == 1) rawSecond = ch
                    if (wLen < dBuf.size) {
                        dBuf[wLen] = digit
                        aBuf[wLen] = if (ch == 'ة') '7' else '\u0000'
                        iBuf[wLen] = i
                        wLen++
                    }
                    i++
                }
                if (wLen == 0) continue

                val hasAl = wLen > 2 &&
                    (rawFirst == 'ا' || rawFirst == 'ٱ' || rawFirst == 'أ' || rawFirst == 'إ' || rawFirst == 'آ') &&
                    rawSecond == 'ل'
                // Keep word only if at least one of its valid start characters appears in the query
                val start0Ok = (dBuf[0] - '0').let { it in 0..9 && qChars[it] } || (aBuf[0] == '7' && qChars[7])
                val start2Ok = hasAl && ((dBuf[2] - '0').let { it in 0..9 && qChars[it] } || (aBuf[2] == '7' && qChars[7]))
                if (start0Ok || start2Ok) {
                    val digits = dBuf.copyOf(wLen)
                    val alts = aBuf.copyOf(wLen)
                    val orig = iBuf.copyOf(wLen)
                    for (k in 0 until wLen) {
                        val dIdx = digits[k] - '0'
                        if (dIdx in 0..9) allMask = allMask or (1 shl dIdx)
                        if (alts[k] == '7') allMask = allMask or (1 shl 7)
                    }
                    tokens.add(WordToken(tokens.size, fieldIndex, orderInField, digits, alts, orig, hasAl))
                }
                orderInField++
            }
        }

        scanField(displayName, 0)
        for (idx in secondaryFields.indices) {
            if (tokens.size >= MAX_WORDS) break
            scanField(secondaryFields[idx], idx + 1)
        }
        return tokens to allMask
    }

    fun matchSingle(text: String, rawQueryDigits: String): HighlightMatch {
        val qDigits = rawQueryDigits.take(MAX_T9_QUERY_LEN)
        if (text.isEmpty() || qDigits.isEmpty()) return HighlightMatch(false)
        val res = matchContactFields(text, emptyList(), qDigits)
        return if (res.matched) HighlightMatch(true, res.nameIndices, res.score) else HighlightMatch(false)
    }

    fun matchContactFields(
        displayName: String,
        secondaryFields: List<String>,
        rawQueryDigits: String,
    ): MultiFieldMatch {
        val qDigits = rawQueryDigits.take(MAX_T9_QUERY_LEN)
        if (qDigits.isEmpty()) return MultiFieldMatch(false)
        val qMask = queryMask(qDigits)
        val (tokens, allMask) = tokenizeFields(displayName, secondaryFields, qDigits, qMask)
        if (tokens.isEmpty() || (allMask and qMask) != qMask) return MultiFieldMatch(false)

        val qLen = qDigits.length
        val fullAt = Array(qLen) { ArrayList<Candidate>(2) }
        val prefixAt = Array(qLen) { ArrayList<Candidate>(2) }

        for (tok in tokens) {
            val offsets = if (tok.startsWithAl) OFFSETS_WITH_AL else OFFSETS_NORMAL
            for (offset in offsets) {
                val availLen = tok.length - offset
                if (availLen <= 0) continue
                for (pos in 0 until qLen) {
                    val remaining = qLen - pos
                    // Exact full-word match (only useful if strictly ending before qLen, or at qLen as exact prefix)
                    if (availLen < remaining) {
                        val altHits = tok.matches(offset, pos, availLen, qDigits)
                        if (altHits >= 0) {
                            fullAt[pos].add(Candidate(tok, offset, availLen, altHits))
                        }
                    } else {
                        // Prefix (or exact full word when availLen == remaining) reaching the end of the query
                        val altHits = tok.matches(offset, pos, remaining, qDigits)
                        if (altHits >= 0) {
                            prefixAt[pos].add(Candidate(tok, offset, remaining, altHits))
                        }
                    }
                }
            }
        }

        for (pos in 0 until qLen) {
            if (fullAt[pos].size > 1) fullAt[pos].sortWith(candComparator)
            if (prefixAt[pos].size > 1) prefixAt[pos].sortWith(candComparator)
        }

        val currentPicks = ArrayList<Candidate>(8)
        var best: Solution? = null
        var nodesVisited = 0
        var solutionsFound = 0

        fun evaluateAndRecord(picks: List<Candidate>) {
            solutionsFound++
            var allInName = true
            var nameCount = 0
            var altHits = 0
            var strippedCount = 0
            val firstField = picks[0].token.fieldIndex
            var sameField = true
            var adjacentInOrder = true
            var exactAllWords = true
            for (i in picks.indices) {
                val p = picks[i]
                if (p.token.fieldIndex == 0) nameCount++ else allInName = false
                if (p.token.fieldIndex != firstField) sameField = false
                if (i > 0 && p.token.orderInField != picks[i - 1].token.orderInField + 1) adjacentInOrder = false
                if (p.offset + p.matchLen != p.token.length) exactAllWords = false
                altHits += p.altHits
                if (p.offset > 0) strippedCount++
            }
            adjacentInOrder = sameField && adjacentInOrder
            val isContiguous = allInName && (picks.size == 1 || adjacentInOrder)
            val startsAtFirstNameWord = picks[0].token.fieldIndex == 0 && picks[0].token.orderInField == 0

            var score = 600
            if (startsAtFirstNameWord) score += 180
            else if (allInName) score += 110
            else if (nameCount > 0) score += 45
            if (isContiguous) score += 220
            else if (sameField && adjacentInOrder) score += 120
            if (exactAllWords) score += 35
            score -= (picks.size - 1) * 20
            score -= altHits * 140
            score -= strippedCount * 10
            score += qLen * 10

            val currentBest = best
            if (currentBest == null || score > currentBest.score) {
                best = Solution(picks.toList(), score, isContiguous)
            }
        }

        val used = BooleanArray(tokens.size)

        fun dfs(pos: Int) {
            if (nodesVisited >= MAX_DFS_NODES || solutionsFound >= MAX_SOLUTIONS) return
            nodesVisited++

            // Final segment: match a prefix (or exact word) reaching end of query
            val prevPick = currentPicks.lastOrNull()
            for (cand in prefixAt[pos]) {
                val id = cand.token.id
                if (used[id]) continue
                currentPicks.add(cand)
                evaluateAndRecord(currentPicks)
                currentPicks.removeAt(currentPicks.lastIndex)
                if (prevPick == null) break
                val isAdj = cand.token.fieldIndex == prevPick.token.fieldIndex &&
                    cand.token.orderInField == prevPick.token.orderInField + 1
                if (isAdj || solutionsFound >= MAX_SOLUTIONS) break
            }

            if (solutionsFound >= MAX_SOLUTIONS) return

            // Non-final segment: MUST complete a whole word before advancing
            for (cand in fullAt[pos]) {
                val id = cand.token.id
                if (used[id]) continue
                used[id] = true
                currentPicks.add(cand)
                dfs(pos + cand.matchLen)
                currentPicks.removeAt(currentPicks.lastIndex)
                used[id] = false
                if (nodesVisited >= MAX_DFS_NODES || solutionsFound >= MAX_SOLUTIONS) return
            }
        }

        dfs(0)
        val winner = best ?: return MultiFieldMatch(false)
        return buildMultiFieldResult(winner, secondaryFields)
    }

    private fun buildMultiFieldResult(sol: Solution, secondaryFields: List<String>): MultiFieldMatch {
        val nameIdxList = ArrayList<Int>(16)
        val secByField = LinkedHashMap<Int, ArrayList<Int>>()

        for (cand in sol.picks) {
            val tok = cand.token
            val target = if (tok.fieldIndex == 0) nameIdxList else secByField.getOrPut(tok.fieldIndex - 1) { ArrayList() }
            for (k in 0 until cand.matchLen) {
                target.add(tok.origIndices[cand.offset + k])
            }
        }

        nameIdxList.sort()
        val nameIndices = nameIdxList.toIntArray()

        if (secByField.isEmpty()) {
            return MultiFieldMatch(
                matched = true,
                nameIndices = nameIndices,
                score = sol.score,
                isContiguous = sol.isContiguous,
            )
        }

        val sep = " • "
        val sb = StringBuilder()
        val secIdxList = ArrayList<Int>(16)
        val orderedFieldKeys = secByField.keys.sorted()
        for ((idx, fieldKey) in orderedFieldKeys.withIndex()) {
            if (idx > 0) sb.append(sep)
            val baseOffset = sb.length
            sb.append(secondaryFields[fieldKey])
            val list = secByField[fieldKey] ?: continue
            list.sort()
            for (origIdx in list) secIdxList.add(baseOffset + origIdx)
        }

        return MultiFieldMatch(
            matched = true,
            nameIndices = nameIndices,
            secondaryIndices = secIdxList.toIntArray(),
            matchedSecondary = sb.toString(),
            score = sol.score,
            isContiguous = sol.isContiguous,
        )
    }
}
