package com.example.projetop.back.IA.regras

import kotlin.math.abs
import kotlin.math.hypot

private val CaixaDetectada.alturaPx: Float get() = abs(y2 - y1)
private val CaixaDetectada.xCentro: Float get() = (x1 + x2) / 2f
private val CaixaDetectada.yCentro: Float get() = (y1 + y2) / 2f

/*
* listamos 2 grupo com os produtos que os compõe, isso é feito pois são os produtos de confiança com baixa chance de falso positivo
* */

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

/*
* a obtenção do grupo tag, caso se encaixe em algum desses grupos
* */

private fun obterGrupo(tag: String): String = when {
    tag in tagsLata -> "Lata"
    tag in tags2L -> "2L"
    else -> "Outro"
}

/*
* faz o calculo de aproximação entre as alturas dos produtos para entender se está dentro da margem ou não dada
* */

private fun aproximadamente(valor: Float, alvo: Float, margem: Float): Boolean {
    return abs(valor - alvo) <= margem
}

/*
* aqui faz a conversão de tags caso seja confirmado a tradução para 1.5L
* */

private fun converterPara15L(tag: String): String = when (tag) {
    "ColaZapGarrafa2L" -> "ColaZapGarrafa1.5L"
    "GuaranaZeroMineiroGarrafa2L" -> "GuaranaZeroMineiroGarrafa1.5L"
    else -> "GuaranaMineiroGarrafa1.5L"
}


/*
* aqui faz o calcuo da distancia com distorção pois como a foto é em 2D e quando os produtos estão mais paras as pontas ela tem uma tendência de ter ditorção é feito esse calculo
* para ter a proporção real do produto em relação aos demais
* recebe o produto, a referencia e o peso vertical e retorna a distancia x e y
* */
private fun distanciaComDistorcao(
    produto: CaixaDetectada,
    referencia: CaixaDetectada,
    pesoVertical: Float = 3.0f
): Float {
    val dx = produto.xCentro - referencia.xCentro
    val dy = (produto.yCentro - referencia.yCentro) * pesoVertical
    return hypot(dx, dy)
}

/*
* faz o calculo da altura com base na perspectiva da foto recebe o produto, a referencia, a altura da imagem e o fator de perspectiva
* faz o calculo da diferença entre a altura do produto e a altura da referencia e divide pela altura da imagem, por fim retornamos a altura do produto com base na altura da imagem
* */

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

/*
* recebe o produto e a referencia e a altura da imagem
* faz o calucolo de fato da proporção entre o produto alvo e o produto referência, utiliza das funções de distorção e perspectiva para fazer o calculo
* tira a razão e tnta encaixar em um dos grupos com base no produto referência
* */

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

/*
* essa função (não implementada por motivos de falta de refinamento de proporção), recebe de a listade detecções, a altura e largura da imagem
* procura lata e garrafas 2L
* calcula a distância máxima para analise para q a distorção e perspectiva não atrapalhem na analise
* após isso faz uma faz a analise inicial sobre a lata pois ela é a mais confiavel, caso não tenha uma lata na imagem ou essa lata está em uma distância muito grande então vamos para a tag de 2l
* na tag de 2L e feito uma dupla conferência pois ela tem possibilidade maior de falso positivo, então fazemos uma conferência para a esquerda e para a direita de produtos 2L para tentar identificar se de fato é 2L ou 1,5L
* */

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