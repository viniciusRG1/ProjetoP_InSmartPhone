package com.example.projetop.back.IA.regras

import com.example.projetop.back.IA.tags1ponto5L
import com.example.projetop.back.IA.tags2L
import com.example.projetop.back.IA.tags600ml
import com.example.projetop.back.IA.tagsAgua500mlETonica
import com.example.projetop.back.IA.tagsBaby
import com.example.projetop.back.IA.tagsLata

enum class NivelRegra(val ordem: Int, val descricao: String) {
    N1(1, "N1"),
    N2(2, "N2"),
    N3(3, "N3"),
    N4(4, "N4")
}

data class BlocoNivel(
    val nivel: NivelRegra,
    val nomeNivel: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val largura: Float,
    val altura: Float,
    val blocosCompostos: List<BlocoProduto>,
    val caixasMineiroIsoladas: List<CaixaDetectada>,
    val caixasAbsorvidasAdv: List<CaixaDetectada>
)

data class ErroNivel(
    val blocoInferior: BlocoNivel,
    val blocoSuperior: BlocoNivel,
    val niveisPermitidosAcima: List<NivelRegra>
)

data class ErroAbsorcaoNivelAdv(
    val caixaIntrusa: CaixaDetectada,
    val nivelEsperado: NivelRegra,
    val tagEncontrada: String
)

data class ResultadoNiveis(
    val blocosNiveis: List<BlocoNivel>,
    val niveisCriados: List<NivelRegra>,
    val errosNiveis: List<ErroNivel>,
    val errosAdvAbsorvidos: List<ErroAbsorcaoNivelAdv>
)

private val n1ConjuntoRegra = setOf(
    tagsAgua500mlETonica,
    tagsLata
)

private val n2ConjuntoRegra = setOf(
    tagsBaby,
    tags600ml
)

private val n3ConjuntoRegra = setOf(
    tags2L
)

private val n4ConjuntoRegra = setOf(
    tags1ponto5L
)

internal fun obterNivelTag(tag: String): NivelRegra? = when {
    n1ConjuntoRegra.any { tag in it } -> NivelRegra.N1
    n2ConjuntoRegra.any { tag in it } -> NivelRegra.N2
    n3ConjuntoRegra.any { tag in it } -> NivelRegra.N3
    n4ConjuntoRegra.any { tag in it } -> NivelRegra.N4
    else -> null
}

internal fun ehProdutoAdv(tag: String): Boolean {
    return tag.contains("Adv", ignoreCase = true)
}

internal fun ehProdutoMineiro(tag: String): Boolean {
    return !ehProdutoAdv(tag)
}