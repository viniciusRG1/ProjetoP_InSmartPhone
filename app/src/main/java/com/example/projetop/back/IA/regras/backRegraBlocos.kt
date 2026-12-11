package com.example.projetop.back.IA.regras

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class CaixaDetectada(
    val tag: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float
)

data class BlocoProduto(
    val tag: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val largura: Float,
    val altura: Float,
    val caixas: List<CaixaDetectada>
)

internal enum class DirecaoVizinho {
    ACIMA,
    ABAIXO,
    ESQUERDA,
    DIREITA
}

internal val combinacoesCercamentoPermitidas = setOf(
    setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.DIREITA),
    setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.ESQUERDA),
    setOf(DirecaoVizinho.ABAIXO, DirecaoVizinho.DIREITA),
    setOf(DirecaoVizinho.ABAIXO, DirecaoVizinho.ESQUERDA),
    setOf(DirecaoVizinho.DIREITA, DirecaoVizinho.ESQUERDA),
    setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.ABAIXO)
)

internal fun saoVizinhosDiretos(
    caixaA: CaixaDetectada,
    caixaB: CaixaDetectada,
    fatorTolerancia: Float = 0.25f
): Boolean {
    val larguraA = caixaA.x2 - caixaA.x1
    val alturaA = caixaA.y2 - caixaA.y1
    val larguraB = caixaB.x2 - caixaB.x1
    val alturaB = caixaB.y2 - caixaB.y1

    val limiteX = ((larguraA + larguraB) / 2f) * fatorTolerancia
    val limiteY = ((alturaA + alturaB) / 2f) * fatorTolerancia

    val distanciaX = max(0f, max(caixaA.x1, caixaB.x1) - min(caixaA.x2, caixaB.x2))
    val distanciaY = max(0f, max(caixaA.y1, caixaB.y1) - min(caixaA.y2, caixaB.y2))

    return distanciaX <= limiteX && distanciaY <= limiteY
}

internal fun saoVizinhosLaterais(
    caixaA: CaixaDetectada,
    caixaB: CaixaDetectada,
    fatorTolerancia: Float = 0.25f
): Boolean {
    return saoRetangulosVizinhosLaterais(
        x1A = caixaA.x1,
        y1A = caixaA.y1,
        x2A = caixaA.x2,
        y2A = caixaA.y2,
        larguraRefA = caixaA.x2 - caixaA.x1,
        x1B = caixaB.x1,
        y1B = caixaB.y1,
        x2B = caixaB.x2,
        y2B = caixaB.y2,
        larguraRefB = caixaB.x2 - caixaB.x1,
        fatorTolerancia = fatorTolerancia
    )
}

internal fun saoRetangulosVizinhosLaterais(
    x1A: Float,
    y1A: Float,
    x2A: Float,
    y2A: Float,
    larguraRefA: Float,
    x1B: Float,
    y1B: Float,
    x2B: Float,
    y2B: Float,
    larguraRefB: Float,
    fatorTolerancia: Float = 0.25f,
    proporcaoSobreposicaoMin: Float = 0.4f,
    proporcaoCentroMax: Float = 0.5f
): Boolean {
    val limiteX = ((larguraRefA + larguraRefB) / 2f) * fatorTolerancia
    val distanciaX = max(0f, max(x1A, x1B) - min(x2A, x2B))

    val alturaA = y2A - y1A
    val alturaB = y2B - y1B
    val centroYA = (y1A + y2A) / 2f
    val centroYB = (y1B + y2B) / 2f
    val diferencaCentroY = abs(centroYA - centroYB)
    val diferencaBaseY = abs(y2A - y2B)
    val alturaMedia = (alturaA + alturaB) / 2f

    val sobreposicaoY = min(y2A, y2B) - max(y1A, y1B)
    val alturaMenor = min(alturaA, alturaB)

    val alinhadoVerticalmente = diferencaCentroY <= alturaMedia * proporcaoCentroMax ||
            diferencaBaseY <= alturaMenor * 0.35f
    val mesmoNivelVertical = sobreposicaoY >= alturaMenor * proporcaoSobreposicaoMin &&
            alinhadoVerticalmente

    return distanciaX <= limiteX && mesmoNivelVertical
}

internal fun distanciaCentros(a: CaixaDetectada, b: CaixaDetectada): Float {
    val dx = ((a.x1 + a.x2) - (b.x1 + b.x2)) / 2f
    val dy = ((a.y1 + a.y2) - (b.y1 + b.y2)) / 2f
    return dx * dx + dy * dy
}

internal fun obterDirecaoRelativa(
    origem: CaixaDetectada,
    vizinho: CaixaDetectada
): DirecaoVizinho {
    val centroOrigemX = (origem.x1 + origem.x2) / 2f
    val centroOrigemY = (origem.y1 + origem.y2) / 2f
    val centroVizinhoX = (vizinho.x1 + vizinho.x2) / 2f
    val centroVizinhoY = (vizinho.y1 + vizinho.y2) / 2f

    val larguraRef = max(1f, (origem.x2 - origem.x1 + vizinho.x2 - vizinho.x1) / 2f)
    val alturaRef = max(1f, (origem.y2 - origem.y1 + vizinho.y2 - vizinho.y1) / 2f)

    val deltaX = (centroVizinhoX - centroOrigemX) / larguraRef
    val deltaY = (centroVizinhoY - centroOrigemY) / alturaRef

    return if (abs(deltaX) >= abs(deltaY)) {
        if (deltaX >= 0f) DirecaoVizinho.DIREITA else DirecaoVizinho.ESQUERDA
    } else {
        if (deltaY < 0f) DirecaoVizinho.ACIMA else DirecaoVizinho.ABAIXO
    }
}

class ServicoMontagemBlocos(
    private val fatorTolerancia: Float = 0.25f
) {
    fun montarBlocos(caixasDetectadas: List<CaixaDetectada>): List<BlocoProduto> {
        val usadas = BooleanArray(caixasDetectadas.size)
        val blocos = mutableListOf<BlocoProduto>()

        for (indiceInicial in caixasDetectadas.indices) {
            if (usadas[indiceInicial]) continue

            val fila = ArrayDeque<Int>()
            val grupo = mutableListOf<CaixaDetectada>()
            val tagAlvo = caixasDetectadas[indiceInicial].tag

            fila.add(indiceInicial)
            usadas[indiceInicial] = true

            while (fila.isNotEmpty()) {
                val indiceAtual = fila.removeFirst()
                val caixaAtual = caixasDetectadas[indiceAtual]
                grupo.add(caixaAtual)

                for (indiceVizinho in caixasDetectadas.indices) {
                    if (usadas[indiceVizinho]) continue
                    val candidato = caixasDetectadas[indiceVizinho]

                    if (candidato.tag == tagAlvo && saoVizinhosLaterais(caixaAtual, candidato, fatorTolerancia)) {
                        usadas[indiceVizinho] = true
                        fila.add(indiceVizinho)
                    }
                }
            }

            if (grupo.size >= 2) {
                val minX = grupo.minOf { it.x1 }
                val minY = grupo.minOf { it.y1 }
                val maxX = grupo.maxOf { it.x2 }
                val maxY = grupo.maxOf { it.y2 }

                blocos.add(
                    BlocoProduto(
                        tag = tagAlvo,
                        x1 = minX,
                        y1 = minY,
                        x2 = maxX,
                        y2 = maxY,
                        largura = maxX - minX,
                        altura = maxY - minY,
                        caixas = grupo
                    )
                )
            }
        }

        return blocos
    }
}