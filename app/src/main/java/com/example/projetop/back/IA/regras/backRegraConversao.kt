package com.example.projetop.back.IA.regras
import kotlin.math.abs
import kotlin.math.hypot

private val CaixaDetectada.alturaPx: Float get() = abs(y2 - y1)
private val CaixaDetectada.xCentro: Float get() = (x1 + x2) / 2f
private val CaixaDetectada.yCentro: Float get() = (y1 + y2) / 2f

private val tagsLata = setOf(
    "TonicaAdvLataPadrao",
    "TonicaMineiroLataPadrao",
    "ColaAdvLataPadrao",
    "ColaZapFardoLataPadrao",
    "FrutaMineiroLataPadrao",
    "GuaranaMineiroLataPadrao",
    "GuaranaZeroMineiroLataPadrao",
    "ColaZapLataPadrao",
    "FrutaAdvLataPadrao",
    "GuaranaAdvLataPadrao",
)

private val tags2L = setOf(
    "ColaAdvGarrafa2L",
    "GuaranaMineiroGarrafa2L",
    "GuaranaZeroMineiroGarrafa2L",
    "ColaZapGarrafa2L",
    "FrutaMineiroGarrafa2L",
)

private fun obterGrupo(tag: String): String = when {
    tag in tagsLata -> "Lata"
    tag in tags2L -> "2L"
    else -> "Outro"
}

private fun aproximadamente(valor: Float, alvo: Float, margem: Float = 0.05f): Boolean {
    return abs(valor - alvo) <= margem
}

private fun distanciaComDistorcao(
    produto: CaixaDetectada,
    referencia: CaixaDetectada,
    pesoVertical: Float = 3.0f
): Float {
    val dx = produto.xCentro - referencia.xCentro
    val dy = (produto.yCentro - referencia.yCentro) * pesoVertical
    return hypot(dx, dy)
}

private fun alturaCompensadaPerspectiva(
    produto: CaixaDetectada,
    referencia: CaixaDetectada,
    alturaImagem: Float,
    fatorPerspectiva: Float = 0.12f
): Float {
    if (alturaImagem <= 0f) return produto.alturaPx
    val deslocamentoVertical = (produto.yCentro - referencia.yCentro) / alturaImagem
    return produto.alturaPx * (1f + deslocamentoVertical * fatorPerspectiva)
}

fun proporcao(
    produto: CaixaDetectada,
    produtoReferencia: CaixaDetectada,
    alturaImagem: Float
): String {
    if (produtoReferencia.alturaPx <= 0f) return produto.tag

    val alturaAjustada = alturaCompensadaPerspectiva(produto, produtoReferencia, alturaImagem)
    val razao = alturaAjustada / produtoReferencia.alturaPx

    return when (obterGrupo(produtoReferencia.tag)) {
        "Lata" -> when {
            aproximadamente(razao, 2.71f) -> produto.tag
            aproximadamente(razao, 2.45f) -> {
                if (produto.tag == "ColaZapGarrafa2L") {
                    "ColaZapGarrafa1.5L"
                }else if(produto.tag == "GuaranaZeroMineiroGarrafa2L"){
                    "GuaranaZeroMineiroGarrafa1.5L"
                }
                else {
                    "GuaranaMineiroGarrafa1.5L"
                }
            }
            aproximadamente(razao, 1.62f) -> "GuaranaMineiroGarrafa600ml"
            else -> produto.tag
        }

        else -> produto.tag
    }
}

fun corrigirTagsPosDeteccao(
    deteccoes: List<CaixaDetectada>,
    larguraImagem: Float,
    alturaImagem: Float
): List<CaixaDetectada> {
    val referencias = deteccoes.filter {
        val grupo = obterGrupo(it.tag)
        grupo == "Lata" || grupo == "2L"
    }

    if (referencias.isEmpty()) return deteccoes

    val distanciaMaxima = larguraImagem * 0.45f

    return deteccoes.map { produto ->
        if (obterGrupo(produto.tag) == "Lata" || "Fardo" in produto.tag) {
            return@map produto
        }

        val maisProxima = referencias
            .filter { it !== produto }
            .minByOrNull { distanciaComDistorcao(produto, it) }
            ?: return@map produto

        if (distanciaComDistorcao(produto, maisProxima) > distanciaMaxima) {
            return@map produto
        }

        val novaTag = proporcao(produto, maisProxima, alturaImagem)
        produto.copy(tag = novaTag)
    }
}