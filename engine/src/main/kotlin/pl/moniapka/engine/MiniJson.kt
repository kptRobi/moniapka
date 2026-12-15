package pl.moniapka.engine

/**
 * Mały parser JSON dla odpowiedzi modelu językowego (silnik nie ma zależności od bibliotek).
 * Zwraca Map, List, String, Double, Boolean albo null; przy błędzie rzuca [IllegalArgumentException].
 */
object MiniJson {
    fun parse(text: String): Any? {
        val p = Parser(text)
        val v = p.value()
        p.skip()
        require(p.done()) { "Nadmiarowe znaki po JSON" }
        return v
    }

    private class Parser(val s: String) {
        var i = 0
        fun done() = i >= s.length
        fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun peek(): Char { skip(); require(i < s.length) { "Nieoczekiwany koniec" }; return s[i] }

        fun value(): Any? = when (val c = peek()) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't', 'f', 'n' -> lit()
            else -> if (c == '-' || c.isDigit()) num() else throw IllegalArgumentException("Zły znak: $c")
        }

        fun obj(): Map<String, Any?> {
            i++
            val m = LinkedHashMap<String, Any?>()
            if (peek() == '}') { i++; return m }
            while (true) {
                require(peek() == '"') { "Oczekiwano klucza" }
                val k = str()
                require(peek() == ':') { "Oczekiwano :" }; i++
                m[k] = value()
                when (peek()) { ',' -> i++; '}' -> { i++; return m }; else -> throw IllegalArgumentException("Oczekiwano , lub }") }
            }
        }

        fun arr(): List<Any?> {
            i++
            val l = ArrayList<Any?>()
            if (peek() == ']') { i++; return l }
            while (true) {
                l += value()
                when (peek()) { ',' -> i++; ']' -> { i++; return l }; else -> throw IllegalArgumentException("Oczekiwano , lub ]") }
            }
        }

        fun str(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                require(i < s.length) { "Niezamknięty napis" }
                when (val c = s[i++]) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(i < s.length) { "Niezamknięty napis" }
                        when (val e = s[i++]) {
                            'n' -> sb.append('\n'); 't' -> sb.append('\t'); 'r' -> sb.append('\r')
                            'b' -> sb.append('\b'); 'f' -> sb.append('\u000c')
                            '"', '\\', '/' -> sb.append(e)
                            'u' -> {
                                require(i + 4 <= s.length) { "Zły \\u" }
                                sb.append(s.substring(i, i + 4).toInt(16).toChar()); i += 4
                            }
                            else -> throw IllegalArgumentException("Zła sekwencja \\$e")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        fun lit(): Any? = when {
            s.startsWith("true", i) -> { i += 4; true }
            s.startsWith("false", i) -> { i += 5; false }
            s.startsWith("null", i) -> { i += 4; null }
            else -> throw IllegalArgumentException("Zły literał")
        }

        fun num(): Double {
            val st = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            return s.substring(st, i).toDoubleOrNull() ?: throw IllegalArgumentException("Zła liczba")
        }
    }
}
