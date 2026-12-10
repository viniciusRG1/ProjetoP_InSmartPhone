package com.example.projetop.back.IA.regras

import kotlin.math.abs
import kotlin.math.max

data class ErroBloco(
    val caixaIntrusa: CaixaDetectada,
    val tagEsperada: String,
    val tagEncontrada: String
)

data class ResultadoBlocos(
    val blocos: List<BlocoProduto>,
    val erros: List<ErroBloco>
)

private enum class DirecaoVizinho {
    ACIMA,
    ABAIXO,
    ESQUERDA,
    DIREITA
}

private class BlocoMutavel(
    val tag: String,
    val caixas: MutableList<CaixaDetectada>
)

private class UnidadeCandidata(
    val tag: String,
    val caixas: List<CaixaDetectada>,
    val blocoOrigem: BlocoMutavel?
)

class ServicoAbsorcaoBlocos(
    private val fatorTolerancia: Float = 0.25f
) {
    private val combinacoesPermitidas = setOf(
        setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.DIREITA),
        setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.ESQUERDA),
        setOf(DirecaoVizinho.ABAIXO, DirecaoVizinho.DIREITA),
        setOf(DirecaoVizinho.ABAIXO, DirecaoVizinho.ESQUERDA),
        setOf(DirecaoVizinho.DIREITA, DirecaoVizinho.ESQUERDA),
        setOf(DirecaoVizinho.ACIMA, DirecaoVizinho.ABAIXO)
    )

    fun absorverIntrusos(
        todasCaixas: List<CaixaDetectada>,
        blocosIniciais: List<BlocoProduto>
    ): ResultadoBlocos {
        val blocosAtivos = blocosIniciais
            .sortedByDescending { it.caixas.size }
            .map { BlocoMutavel(it.tag, it.caixas.toMutableList()) }
            .toMutableList()

        val caixasEmBlocos = blocosAtivos.flatMap { it.caixas }.toSet()

        val unidadesCandidatas = mutableListOf<UnidadeCandidata>()
        for (bloco in blocosAtivos) {
            unidadesCandidatas.add(
                UnidadeCandidata(
                    tag = bloco.tag,
                    caixas = bloco.caixas.toList(),
                    blocoOrigem = bloco
                )
            )
        }
        for (caixa in todasCaixas) {
            if (caixa !in caixasEmBlocos) {
                unidadesCandidatas.add(
                    UnidadeCandidata(
                        tag = caixa.tag,
                        caixas = listOf(caixa),
                        blocoOrigem = null
                    )
                )
            }
        }

        val blocosDissolvidos = mutableSetOf<BlocoMutavel>()
        val caixasAbsorvidas = mutableSetOf<CaixaDetectada>()
        val erros = mutableListOf<ErroBloco>()

        var houveAbsorcao = true
        while (houveAbsorcao) {
            houveAbsorcao = false

            val blocosPorTag = blocosAtivos
                .filter { it !in blocosDissolvidos && it.caixas.size >= 2 }
                .groupBy { it.tag }

            for (unidade in unidadesCandidatas) {
                if (unidade.caixas.any { it in caixasAbsorvidas }) continue

                val blocoOrigem = unidade.blocoOrigem
                if (blocoOrigem != null && blocoOrigem in blocosDissolvidos) continue

                for ((tagAlvo, blocosDaTag) in blocosPorTag) {
                    if (tagAlvo == unidade.tag) continue

                    val blocosTocando = mutableSetOf<BlocoMutavel>()
                    val direcoesPorVizinho = mutableMapOf<CaixaDetectada, DirecaoVizinho>()

                    for (bloco in blocosDaTag) {
                        if (bloco == blocoOrigem || bloco in blocosDissolvidos) continue

                        for (caixaY in bloco.caixas) {
                            if (caixaY.tag != tagAlvo) continue

                            val caixasTocando = unidade.caixas.filter { caixaX ->
                                saoVizinhosDiretos(caixaX, caixaY, fatorTolerancia)
                            }

                            if (caixasTocando.isNotEmpty()) {
                                blocosTocando.add(bloco)
                                val maisProxima = caixasTocando.minBy { caixaX ->
                                    distanciaCentros(caixaX, caixaY)
                                }
                                direcoesPorVizinho[caixaY] = obterDirecaoRelativa(maisProxima, caixaY)
                            }
                        }
                    }

                    if (blocosTocando.isEmpty()) continue

                    val totalCaixasAlvo = blocosTocando.sumOf { it.caixas.size }
                    if (blocoOrigem != null && blocoOrigem.caixas.size >= totalCaixasAlvo) continue

                    val direcoes = direcoesPorVizinho.values.toSet()
                    val ponteEntreBlocos = blocosTocando.size >= 2 &&
                            (direcoes.size >= 3 || direcoes in combinacoesPermitidas)
                    val cercadoPorBloco = direcoesPorVizinho.size >= 2 &&
                            (direcoes.size >= 3 || direcoes in combinacoesPermitidas)

                    if (ponteEntreBlocos || cercadoPorBloco) {
                        val blocosLaterais = blocosTocando.filter { bloco ->
                            bloco.caixas.any { caixaY ->
                                caixaY.tag == tagAlvo && unidade.caixas.any { caixaX ->
                                    saoVizinhosLaterais(caixaX, caixaY, fatorTolerancia)
                                }
                            }
                        }

                        if (blocoOrigem != null) {
                            blocosDissolvidos.add(blocoOrigem)
                            blocoOrigem.caixas.clear()
                        }

                        if (blocosLaterais.isNotEmpty()) {
                            val blocoPrincipal = blocosLaterais.maxBy { it.caixas.size }

                            for (blocoSecundario in blocosLaterais) {
                                if (blocoSecundario != blocoPrincipal) {
                                    blocoPrincipal.caixas.addAll(blocoSecundario.caixas)
                                    blocosDissolvidos.add(blocoSecundario)
                                    blocoSecundario.caixas.clear()
                                }
                            }

                            blocoPrincipal.caixas.addAll(unidade.caixas)
                        } else if (unidade.caixas.size >= 2) {
                            blocosAtivos.add(
                                BlocoMutavel(
                                    tag = tagAlvo,
                                    caixas = unidade.caixas.toMutableList()
                                )
                            )
                        }

                        caixasAbsorvidas.addAll(unidade.caixas)

                        for (caixaIntrusa in unidade.caixas) {
                            erros.add(
                                ErroBloco(
                                    caixaIntrusa = caixaIntrusa,
                                    tagEsperada = tagAlvo,
                                    tagEncontrada = unidade.tag
                                )
                            )
                        }

                        houveAbsorcao = true
                        break
                    }
                }

                if (houveAbsorcao) break
            }
        }

        val blocosFinais = blocosAtivos
            .filter { it !in blocosDissolvidos && it.caixas.size >= 2 }
            .map { bloco ->
                val caixasUnicas = bloco.caixas.distinct()
                val minX = caixasUnicas.minOf { it.x1 }
                val minY = caixasUnicas.minOf { it.y1 }
                val maxX = caixasUnicas.maxOf { it.x2 }
                val maxY = caixasUnicas.maxOf { it.y2 }

                BlocoProduto(
                    tag = bloco.tag,
                    x1 = minX,
                    y1 = minY,
                    x2 = maxX,
                    y2 = maxY,
                    largura = maxX - minX,
                    altura = maxY - minY,
                    caixas = caixasUnicas
                )
            }

        return ResultadoBlocos(
            blocos = blocosFinais,
            erros = erros
        )
    }

    private fun distanciaCentros(a: CaixaDetectada, b: CaixaDetectada): Float {
        val dx = ((a.x1 + a.x2) - (b.x1 + b.x2)) / 2f
        val dy = ((a.y1 + a.y2) - (b.y1 + b.y2)) / 2f
        return dx * dx + dy * dy
    }

    private fun obterDirecaoRelativa(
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
}