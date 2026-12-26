package io.github.andrexagris.faztudo.logica

import java.text.Normalizer

/** Tipos de chave Pix, com o nome que aparece na tela. */
enum class TipoChavePix(val nome: String) { Cpf("CPF"), Cnpj("CNPJ"), Telefone("Celular"), Email("E-mail"), Aleatoria("Aleatória") }

/** Uma cobrança Pix. Só a [chave] (já no formato oficial), o [nome] e a [cidade] são obrigatórios. */
data class CobrancaPix(
    val chave: String,
    val nome: String,
    val cidade: String,
    /** Centavos; 0 = sem valor (quem paga digita). */
    val valor: Long = 0,
    val descricao: String = "",
    /** Identificador que volta no extrato: só letras e números, até 25. Vazio = "***". */
    val identificador: String = "",
)

/**
 * Pix Copia e Cola (QR Code estático), montado no próprio aparelho, sem falar com banco nenhum.
 * Segue o Manual de Padrões para Iniciação do Pix (seção 2.6) e o Manual do BR Code do Banco Central.
 */
object Pix {
    private const val GUI = "br.gov.bcb.pix"
    /** Tamanho máximo do campo 26, que leva o GUI, a chave e a descrição. */
    private const val MAX_CONTA = 99
    const val MAX_CHAVE = 77
    const val MAX_NOME = 25
    const val MAX_CIDADE = 15
    /** O campo de valor tem até 13 caracteres: 9999999999.99. */
    const val MAX_VALOR = 999_999_999_999L

    private val uuid = Regex("[0-9a-fA-F]{8}-([0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}")
    private val cpfComPontos = Regex("\\d{3}\\.\\d{3}\\.\\d{3}-\\d{2}")
    private val email = Regex("[a-z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-z0-9-]+(\\.[a-z0-9-]+)+")

    /** Os tipos que o texto digitado pode ser. Um CPF válido que também parece celular devolve os dois, CPF antes. */
    fun tiposPossiveis(texto: String): List<TipoChavePix> = TipoChavePix.entries.filter { normalizar(texto, it) != null }

    /** A chave no formato oficial do [tipo] (só números, +55 no celular, e-mail em minúsculas), ou null se não servir. */
    fun normalizar(texto: String, tipo: TipoChavePix): String? {
        val t = texto.trim()
        val soNumero = t.isNotEmpty() && t.all { it.isDigit() || it in " .-/()+" }
        val d = t.filter { it in '0'..'9' }
        return when (tipo) {
            TipoChavePix.Cpf -> d.takeIf { soNumero && '+' !in t && '(' !in t && it.length == 11 && Documento.cpfValido(it) }
            TipoChavePix.Cnpj -> t.filter { it !in " ./-" }.uppercase().takeIf { it.length == 14 && it.all { c -> c in '0'..'9' || c in 'A'..'Z' } && Documento.cnpjAlfanumericoValido(it) }
            TipoChavePix.Telefone -> {
                if (cpfComPontos.matches(t)) return null
                val n = if (d.length == 13 && d.startsWith("55")) d.drop(2) else d
                val celular = n.length == 11 && n[0] != '0' && n[1] != '0' && n[2] == '9'
                if (soNumero && celular && ('+' !in t || d.length == 13)) "+55$n" else null
            }
            TipoChavePix.Email -> t.lowercase().takeIf { it.length <= MAX_CHAVE && email.matches(it) }
            TipoChavePix.Aleatoria -> t.lowercase().takeIf { uuid.matches(it) }
        }
    }

    /** Sem acento e só com caracteres simples: todo aplicativo de banco lê igual, e o tamanho em letras é o mesmo em bytes. */
    fun simples(t: String): String = Normalizer.normalize(t, Normalizer.Form.NFD)
        .filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        .replace('º', 'o').replace('ª', 'a')
        .map { if (it in ' '..'~') it else ' ' }.joinToString("").replace(Regex(" +"), " ").trim()

    private fun cortar(t: String, max: Int) = simples(t).take(max).trim()

    /** Cidade sem a UF: "Joinville/SC" ou "Joinville - SC" vira "Joinville". */
    fun cidade(cidadeUf: String): String = cidadeUf.trim().replace(Regex("\\s*[/,-]\\s*[A-Za-z]{2}\\s*$"), "").trim()

    /** Quantos caracteres da descrição cabem com esta chave. */
    fun espacoDescricao(chave: String): Int = (MAX_CONTA - (4 + GUI.length) - (4 + chave.length) - 4).coerceAtLeast(0)

    /** null se der para montar; senão, o que falta. */
    fun erro(c: CobrancaPix): String? = when {
        c.chave.isBlank() -> "Digite a chave Pix"
        c.chave.length > MAX_CHAVE || c.chave.any { it !in '!'..'~' } -> "Chave Pix inválida"
        cortar(c.nome, MAX_NOME).isEmpty() -> "Digite o nome de quem recebe"
        cortar(c.cidade, MAX_CIDADE).isEmpty() -> "Digite a cidade de quem recebe"
        c.valor !in 0..MAX_VALOR -> "Valor fora do limite do Pix"
        else -> null
    }

    private fun campo(id: String, valor: String) = id + valor.length.toString().padStart(2, '0') + valor

    fun montar(c: CobrancaPix): String {
        erro(c)?.let { throw IllegalArgumentException(it) }
        val descricao = cortar(c.descricao, espacoDescricao(c.chave))
        val conta = campo("00", GUI) + campo("01", c.chave) + if (descricao.isNotEmpty()) campo("02", descricao) else ""
        val identificador = simples(c.identificador).filter { it.isLetterOrDigit() }.take(25).ifEmpty { "***" }
        val corpo = buildString {
            append(campo("00", "01"))
            append(campo("26", conta))
            append(campo("52", "0000"))
            append(campo("53", "986"))
            if (c.valor > 0) append(campo("54", "${c.valor / 100}.${(c.valor % 100).toString().padStart(2, '0')}"))
            append(campo("58", "BR"))
            append(campo("59", cortar(c.nome, MAX_NOME)))
            append(campo("60", cortar(c.cidade, MAX_CIDADE)))
            append(campo("62", campo("05", identificador)))
            append("6304")
        }
        return corpo + crc16(corpo)
    }

    /** CRC-16/CCITT-FALSE (polinômio 0x1021, início 0xFFFF) em 4 dígitos hexadecimais, como pede o Manual do BR Code. */
    fun crc16(texto: String): String {
        var crc = 0xFFFF
        for (b in texto.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((b.toInt() and 0xFF) shl 8)
            repeat(8) { crc = if (crc and 0x8000 != 0) (crc shl 1) xor 0x1021 else crc shl 1 }
            crc = crc and 0xFFFF
        }
        return crc.toString(16).uppercase().padStart(4, '0')
    }
}
