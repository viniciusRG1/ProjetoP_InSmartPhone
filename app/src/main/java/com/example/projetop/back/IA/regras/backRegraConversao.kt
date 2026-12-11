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

private fun aproximadamente(valor: Float, alvo: Float, margem: Float): Boolean {
    return abs(valor - alvo) <= margem
}

private fun converterPara15L(tag: String): String = when (tag) {
    "ColaZapGarrafa2L" -> "ColaZapGarrafa1.5L"
    "GuaranaZeroMineiroGarrafa2L" -> "GuaranaZeroMineiroGarrafa1.5L"
    else -> "GuaranaMineiroGarrafa1.5L"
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
            aproximadamente(razao, 2.71f, 0.07f) -> produto.tag
            aproximadamente(razao, 2.57f, 0.07f) -> converterPara15L(produto.tag)
            aproximadamente(razao, 1.62f, 0.07f) -> "GuaranaMineiroGarrafa600ml"
            else -> produto.tag
        }
        "2L" -> when {
            razao < 0.99f && aproximadamente(razao, 0.93f, 0.07f) -> converterPara15L(produto.tag)
            aproximadamente(razao, 0.6f, 0.07f) -> "GuaranaMineiroGarrafa600ml"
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
    val indicesLata = deteccoes.indices.filter { obterGrupo(deteccoes[it].tag) == "Lata" }
    val indices2L = deteccoes.indices.filter { obterGrupo(deteccoes[it].tag) == "2L" }

    if (indicesLata.isEmpty() && indices2L.isEmpty()) return deteccoes

    val distanciaMaxima = larguraImagem * 0.45f
    val resultado = deteccoes.toMutableList()
    val filaConvertidos15L = ArrayDeque<Int>()
    val referencias2LUsadas = mutableSetOf<Int>()

    for (i in deteccoes.indices) {
        val produto = deteccoes[i]
        if (obterGrupo(produto.tag) == "Lata" ||
            "Fardo" in produto.tag ||
            "1.5L" in produto.tag ||
            "1,5L" in produto.tag
        ) {
            continue
        }

        val idxLataMaisProxima = indicesLata
            .filter { it != i }
            .minByOrNull { distanciaComDistorcao(produto, deteccoes[it]) }

        if (idxLataMaisProxima != null && distanciaComDistorcao(produto, deteccoes[idxLataMaisProxima]) <= distanciaMaxima) {
            val novaTag = proporcao(produto, deteccoes[idxLataMaisProxima], alturaImagem)
            if (novaTag != produto.tag) {
                resultado[i] = produto.copy(tag = novaTag)
                if ("1.5L" in novaTag) filaConvertidos15L.add(i)
                continue
            }
        }

        val vizinhos2L = indices2L.filter {
            it != i && distanciaComDistorcao(produto, deteccoes[it]) <= distanciaMaxima
        }

        val idxEsquerda2L = vizinhos2L
            .filter { deteccoes[it].xCentro < produto.xCentro }
            .minByOrNull { distanciaComDistorcao(produto, deteccoes[it]) }

        val idxDireita2L = vizinhos2L
            .filter { deteccoes[it].xCentro > produto.xCentro }
            .minByOrNull { distanciaComDistorcao(produto, deteccoes[it]) }

        for (idxRef2L in listOfNotNull(idxEsquerda2L, idxDireita2L)) {
            val novaTag = proporcao(produto, deteccoes[idxRef2L], alturaImagem)
            if (novaTag != produto.tag) {
                resultado[i] = produto.copy(tag = novaTag)
                if ("1.5L" in novaTag) {
                    filaConvertidos15L.add(i)
                    referencias2LUsadas.add(idxRef2L)
                }
                break
            }
        }
    }

    while (filaConvertidos15L.isNotEmpty()) {
        val idxAtual = filaConvertidos15L.removeFirst()
        val atual = resultado[idxAtual]
        if (atual.alturaPx <= 0f) continue

        val vizinhosProximos = resultado.indices.filter {
            it != idxAtual && distanciaComDistorcao(atual, resultado[it]) <= distanciaMaxima
        }

        val idxVizinhoEsquerda = vizinhosProximos
            .filter { resultado[it].xCentro < atual.xCentro }
            .minByOrNull { distanciaComDistorcao(atual, resultado[it]) }

        val idxVizinhoDireita = vizinhosProximos
            .filter { resultado[it].xCentro > atual.xCentro }
            .minByOrNull { distanciaComDistorcao(atual, resultado[it]) }

        for (idxVizinho in listOfNotNull(idxVizinhoEsquerda, idxVizinhoDireita)) {
            if (idxVizinho in referencias2LUsadas) continue

            val vizinho = resultado[idxVizinho]
            if ("1.5L" in vizinho.tag || "1,5L" in vizinho.tag) continue

            if (obterGrupo(vizinho.tag) == "2L") {
                val alturaVizinhoAjustada = alturaCompensadaPerspectiva(vizinho, atual, alturaImagem)
                val razaoAltura = alturaVizinhoAjustada / atual.alturaPx

                if (aproximadamente(razaoAltura, 1.0f, 0.2f)) {
                    resultado[idxVizinho] = vizinho.copy(tag = converterPara15L(vizinho.tag))
                    filaConvertidos15L.add(idxVizinho)
                }
            }
        }
    }

    return resultado
}