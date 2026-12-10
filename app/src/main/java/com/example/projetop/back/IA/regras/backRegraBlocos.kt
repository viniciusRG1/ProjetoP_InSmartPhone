package com.example.projetop.back.IA.regras

import com.example.projetop.back.IA.tags1ponto5L
import com.example.projetop.back.IA.tags2L
import com.example.projetop.back.IA.tags600ml
import com.example.projetop.back.IA.tagsAgua500mlETonica
import com.example.projetop.back.IA.tagsBaby
import com.example.projetop.back.IA.tagsLata
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val N1ConjuntoRegra = setOf(
    tagsAgua500mlETonica,
    tagsLata,
)

private val N2ConjuntoRegra = setOf(
    tagsBaby,
    tags600ml,
)

private val N3ConjuntoRegra = setOf(
    tags2L,
)

private val N4ConjuntoRegra = setOf(
    tags1ponto5L,
)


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
    val larguraA = caixaA.x2 - caixaA.x1
    val alturaA = caixaA.y2 - caixaA.y1
    val larguraB = caixaB.x2 - caixaB.x1
    val alturaB = caixaB.y2 - caixaB.y1

    val limiteX = ((larguraA + larguraB) / 2f) * fatorTolerancia
    val distanciaX = max(0f, max(caixaA.x1, caixaB.x1) - min(caixaA.x2, caixaB.x2))

    val centroYA = (caixaA.y1 + caixaA.y2) / 2f
    val centroYB = (caixaB.y1 + caixaB.y2) / 2f
    val diferencaCentroY = abs(centroYA - centroYB)
    val alturaMedia = (alturaA + alturaB) / 2f

    val sobreposicaoY = min(caixaA.y2, caixaB.y2) - max(caixaA.y1, caixaB.y1)
    val alturaMenor = min(alturaA, alturaB)

    val mesmoNivelVertical = sobreposicaoY >= alturaMenor * 0.4f && diferencaCentroY <= alturaMedia * 0.5f

    return distanciaX <= limiteX && mesmoNivelVertical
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