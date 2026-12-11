package com.example.projetop.back.IA.regras

data class ErroNivelLateral(
    val NivelIntrusa: BlocoNivel,
    val tagEsperada: String,
    val tagEncontrada: String
)

data class ResultadoNivel(
    val blocos: List<BlocoNivel>,
    val erros: List<ErroNivelLateral>
)

private class NivelMutavel(
    val tag: String,
    val niveis: MutableList<BlocoNivel>
)

private class NivelCandidata(
    val tag: String,
    val niveis: List<BlocoNivel>,
    val blocoOrigem: NivelCandidata?
)

class ServicoAbsorcaoNivel(
    private val fatorTolerancia: Float = 0.25f
) {
    fun absorverIntrusos(
        niveistotais: List<BlocoNivel>,
        niveisIniciais: List<BlocoNivel>
    ): ResultadoNivel {
        val niveisAtivos = niveisIniciais
            .sortedByDescending { it.nivel.size }
            .map { NivelMutavel(it.tag, it.niveis.toMutableList()) }
            .toMutableList()

        val niveisEmBloco = niveisAtivos.flatMap { it.niveis }.toSet()

        val unidadesCandidatas = mutableListOf<NivelCandidata>()
        for (niveis in niveisAtivos) {
            unidadesCandidatas.add(
                NivelCandidata(
                    tag = niveis.tag,
                    niveis = niveis.niveis.toList(),
                    blocoOrigem = niveis
                )
            )
        }
        for (nivel in niveistotais) {
            if (nivel !in niveisEmBloco) {
                unidadesCandidatas.add(
                    NivelCandidata(
                        tag = nivel.nomeNivel,
                        niveis = listOf(nivel),
                        blocoOrigem = null
                    )
                )
            }
        }

        val NiveisDissolvidos = mutableSetOf<NivelMutavel>()
        val nivelAbsolvido = mutableSetOf<BlocoNivel>()
        val erros = mutableListOf<ErroBloco>()

        var houveAbsorcao = true
        while (houveAbsorcao) {
            houveAbsorcao = false

            val niveisLaterais = niveisAtivos
                .filter { it !in NiveisDissolvidos}
                .groupBy { it.tag }

            for (unidade in unidadesCandidatas) {
                if (unidade.niveis.any { it in nivelAbsolvido }) continue

                val nivelOrigem = unidade.blocoOrigem
                if (nivelOrigem != null && nivelOrigem in NiveisDissolvidos) continue

                for ((nivelAlvo, blocosDaTag) in niveisLaterais) {
                    if (nivelAlvo == unidade.tag) continue

                    val NiveisTocando = mutableSetOf<NivelMutavel>()
                    val direcoesPorVizinho = mutableMapOf<CaixaDetectada, DirecaoVizinho>()

                    for (bloco in blocosDaTag) {
                        if (bloco == nivelOrigem || bloco in NiveisDissolvidos) continue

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
                            (direcoes.size >= 3 || direcoes in combinacoesCercamentoPermitidas)
                    val cercadoPorBloco = direcoesPorVizinho.size >= 2 &&
                            (direcoes.size >= 3 || direcoes in combinacoesCercamentoPermitidas)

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
}