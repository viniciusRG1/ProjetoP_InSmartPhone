package com.example.projetop.back.IA.regras

data class ErroBloco(
    val caixaIntrusa: CaixaDetectada,
    val tagEsperada: String,
    val tagEncontrada: String
)

data class ResultadoBlocos(
    val blocos: List<BlocoProduto>,
    val erros: List<ErroBloco>
)

private class BlocoMutavel(
    val tag: String,
    val caixas: MutableList<CaixaDetectada>
)

private class UnidadeCandidata(
    val tag: String,
    val caixas: List<CaixaDetectada>,
    val blocoOrigem: BlocoMutavel?
)


/*
* essa função tem como entrada todas as caixas encontradas e os blocos construidos e tem como ação verificar se a caixa analisada atende os requisitos para ser absolvido pelas caixas que esta em volta, caso atenda os requisitos ela será absolvido pela caixa e apontada como erro
* */
class ServicoAbsorcaoBlocos(
    private val fatorTolerancia: Float = 0.25f
) {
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
                            if(ehProdutoAdv(caixaIntrusa.tag)){
                                erros.add(
                                    ErroBloco(
                                        caixaIntrusa = caixaIntrusa,
                                        tagEsperada = tagAlvo,
                                        tagEncontrada = unidade.tag
                                    )
                                )
                            }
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