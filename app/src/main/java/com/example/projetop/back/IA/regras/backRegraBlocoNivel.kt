package com.example.projetop.back.IA.regras

/*
* classe que guarda as informações dos blocos de um nível e os erros
* */

internal data class ResultadoMontagemNiveis(
    val blocosNiveis: List<BlocoNivel>,
    val errosAdvAbsorvidos: List<ErroAbsorcaoNivelAdv>
)

/*
* classe que carrega a tag e lista de caixas que carregam ela
* */

private class UnidadeAdv(
    val tag: String,
    val caixas: List<CaixaDetectada>
)

private class ElementoHorizontalNivel(
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val larguraCaixaRef: Float,
    val blocoMineiro: BlocoProduto?,
    val caixaMineiroIsolada: CaixaDetectada?,
    val caixasAdv: List<CaixaDetectada>
)
/*
* monta os bloco de nívlel tem como entrada, as caixas encontradas e os blocos construidos, verifica cada caixa inclusive aquelas q estão dentro de blocos para saber se a tag delas estão de acordo com qual nível
* caso estejam na listagem de produto daquele nível e por consequencia garantido que é um produto mineiro, quando é criado um bloco de nível ele é adicionado na lista de nivel guardado suas informação e sua tag
* retornando a lista de blocos de nível e os erros encontrados
* */
internal class ServicoMontagemNiveis(
    private val fatorTolerancia: Float = 0.25f
) {
    fun montarNiveis(
        todasCaixas: List<CaixaDetectada>,
        blocosProdutos: List<BlocoProduto>,
        opcaoEscolhida: String
    ): ResultadoMontagemNiveis {
        if (todasCaixas.isEmpty()) {
            return ResultadoMontagemNiveis(emptyList(), emptyList())
        }


        val caixasEmBlocos = blocosProdutos.flatMap { it.caixas }.toSet()
        val unidadesAdv = coletarUnidadesAdv(todasCaixas, blocosProdutos, caixasEmBlocos)
        val unidadesConsumidas = mutableSetOf<UnidadeAdv>()
        val blocosNiveis = mutableListOf<BlocoNivel>()
        val errosAdvAbsorvidos = mutableListOf<ErroAbsorcaoNivelAdv>()

        val niveisDaRegra = if (opcaoEscolhida.contains("geladeira", ignoreCase = true)) {
            listOf(
                NivelRegra.N1GE,
                NivelRegra.N2GE,
                NivelRegra.N3GE,
                NivelRegra.N4GE,
                NivelRegra.N5GE
            )
        }else if(opcaoEscolhida.contains("Conjunto Gôndola", ignoreCase = true)) {
            listOf(
                NivelRegra.N1GO,
                NivelRegra.N2GO,
                NivelRegra.N3GO,
                NivelRegra.N4GO
            )
        }else if(opcaoEscolhida.contains("Conjunto de Ponta de Gôndola", ignoreCase = true)){
            listOf(
                NivelRegra.N1PGO,
                NivelRegra.N2PG0,
                NivelRegra.N3PGO,
                NivelRegra.N4PGO
            )
        }else{
            listOf(
                NivelRegra.N1I,
                NivelRegra.N2I,
                NivelRegra.N3I
            )
        }

        for (nivel in niveisDaRegra) {
            val blocosMineiroNivel = blocosProdutos.filter {
                obterNivelTag(it.tag, opcaoEscolhida) == nivel && ehProdutoMineiro(it.tag)
            }
            val caixasMineiroIsoladasNivel = todasCaixas.filter {
                it !in caixasEmBlocos && obterNivelTag(it.tag, opcaoEscolhida) == nivel && ehProdutoMineiro(it.tag)
            }

            if (blocosMineiroNivel.isEmpty() && caixasMineiroIsoladasNivel.isEmpty()) continue

            val caixasMineiroNivel = blocosMineiroNivel.flatMap { it.caixas } + caixasMineiroIsoladasNivel

            val advAbsorvidas = absorverAdvNoNivel(
                nivel = nivel,
                caixasMineiroNivel = caixasMineiroNivel,
                unidadesAdv = unidadesAdv,
                unidadesConsumidas = unidadesConsumidas,
                errosAcumulados = errosAdvAbsorvidos
            )

            val elementos = criarElementosHorizontais(
                blocosMineiro = blocosMineiroNivel,
                caixasMineiroIsoladas = caixasMineiroIsoladasNivel,
                advAbsorvidas = advAbsorvidas
            )
            blocosNiveis.addAll(agruparBlocosHorizontais(nivel, elementos))
        }

        return ResultadoMontagemNiveis(blocosNiveis, errosAdvAbsorvidos)
    }

    /*
- função que tem como entrada todas as caixas, blocos de produto e as caixas avulsas
- é adicionado na lista de adv todos aqueles que tem como true a função de ehProdutoAdv
- */
    private fun coletarUnidadesAdv(
        todasCaixas: List<CaixaDetectada>,
        blocosProdutos: List<BlocoProduto>,
        caixasEmBlocos: Set<CaixaDetectada>
    ): List<UnidadeAdv> {
        val unidades = mutableListOf<UnidadeAdv>()

        for (bloco in blocosProdutos) {
            if (ehProdutoAdv(bloco.tag)) {
                unidades.add(UnidadeAdv(bloco.tag, bloco.caixas))
            }
        }
        for (caixa in todasCaixas) {
            if (caixa !in caixasEmBlocos && ehProdutoAdv(caixa.tag)) {
                unidades.add(UnidadeAdv(caixa.tag, listOf(caixa)))
            }
        }
        return unidades
    }
    /*
    * função que recebe o nivel de regra, as caixas de mineiro, as unidades adv, as unidades consumidas e a lista de erros
    * a função verifica se o produto adv é cercado 3 produto mineiro ou se são 2 produtos porém com lados participantes das duplas de direções permitidas
    * */
    private fun absorverAdvNoNivel(
        nivel: NivelRegra,
        caixasMineiroNivel: List<CaixaDetectada>,
        unidadesAdv: List<UnidadeAdv>,
        unidadesConsumidas: MutableSet<UnidadeAdv>,
        errosAcumulados: MutableList<ErroAbsorcaoNivelAdv>
    ): List<UnidadeAdv> {
        val absorvidas = mutableListOf<UnidadeAdv>()

        for (unidadeAdv in unidadesAdv) {
            if (unidadeAdv in unidadesConsumidas) continue

            val direcoesPorVizinho = mutableMapOf<CaixaDetectada, DirecaoVizinho>()

            for (caixaMineiro in caixasMineiroNivel) {
                val caixasTocando = unidadeAdv.caixas.filter { caixaAdv ->
                    saoVizinhosDiretos(caixaAdv, caixaMineiro, fatorTolerancia)
                }
                if (caixasTocando.isNotEmpty()) {
                    val maisProxima = caixasTocando.minBy { caixaAdv ->
                        distanciaCentros(caixaAdv, caixaMineiro)
                    }
                    direcoesPorVizinho[caixaMineiro] = obterDirecaoRelativa(maisProxima, caixaMineiro)
                }
            }

            if (direcoesPorVizinho.isEmpty()) continue

            val direcoes = direcoesPorVizinho.values.toSet()
            val cercadoPorMineiro = direcoesPorVizinho.size >= 2 &&
                    (direcoes.size >= 3 || direcoes in combinacoesCercamentoPermitidas)

            if (cercadoPorMineiro) {
                absorvidas.add(unidadeAdv)
                unidadesConsumidas.add(unidadeAdv)
                for (caixaAdv in unidadeAdv.caixas) {
                    errosAcumulados.add(
                        ErroAbsorcaoNivelAdv(
                            caixaIntrusa = caixaAdv,
                            nivelEsperado = nivel,
                            tagEncontrada = unidadeAdv.tag
                        )
                    )
                }
            }
        }

        return absorvidas
    }

    /*
* a função recebe uma lista de blocos de mineiros, as caixas isoladas, e as unidades adv absorvidas
* adicione todos os elementos horizontais na lista de elementos em uma lista
* */

    private fun criarElementosHorizontais(
        blocosMineiro: List<BlocoProduto>,
        caixasMineiroIsoladas: List<CaixaDetectada>,
        advAbsorvidas: List<UnidadeAdv>
    ): List<ElementoHorizontalNivel> {
        val elementos = mutableListOf<ElementoHorizontalNivel>()

        for (bloco in blocosMineiro) {
            val larguraMedia = if (bloco.caixas.isNotEmpty()) {
                bloco.caixas.map { it.x2 - it.x1 }.average().toFloat()
            } else {
                bloco.largura
            }
            elementos.add(
                ElementoHorizontalNivel(
                    x1 = bloco.x1,
                    y1 = bloco.y1,
                    x2 = bloco.x2,
                    y2 = bloco.y2,
                    larguraCaixaRef = larguraMedia,
                    blocoMineiro = bloco,
                    caixaMineiroIsolada = null,
                    caixasAdv = emptyList()
                )
            )
        }

        for (caixa in caixasMineiroIsoladas) {
            elementos.add(
                ElementoHorizontalNivel(
                    x1 = caixa.x1,
                    y1 = caixa.y1,
                    x2 = caixa.x2,
                    y2 = caixa.y2,
                    larguraCaixaRef = caixa.x2 - caixa.x1,
                    blocoMineiro = null,
                    caixaMineiroIsolada = caixa,
                    caixasAdv = emptyList()
                )
            )
        }

        for (unidadeAdv in advAbsorvidas) {
            val larguraMedia = unidadeAdv.caixas.map { it.x2 - it.x1 }.average().toFloat()
            elementos.add(
                ElementoHorizontalNivel(
                    x1 = unidadeAdv.caixas.minOf { it.x1 },
                    y1 = unidadeAdv.caixas.minOf { it.y1 },
                    x2 = unidadeAdv.caixas.maxOf { it.x2 },
                    y2 = unidadeAdv.caixas.maxOf { it.y2 },
                    larguraCaixaRef = larguraMedia,
                    blocoMineiro = null,
                    caixaMineiroIsolada = null,
                    caixasAdv = unidadeAdv.caixas
                )
            )
        }

        return elementos
    }

    /*
* recebe o nivel e a lista dos elementos agrupados são adicionados por nível se baseando em ser vizinho ou não
* faz a chamada da criação do bloco e por fim retorna o resultado da criação do bloco
* */

    private fun agruparBlocosHorizontais(
        nivel: NivelRegra,
        elementos: List<ElementoHorizontalNivel>
    ): List<BlocoNivel> {
        val visitados = BooleanArray(elementos.size)
        val resultado = mutableListOf<BlocoNivel>()

        for (i in elementos.indices) {
            if (visitados[i]) continue

            val fila = ArrayDeque<Int>()
            val grupo = mutableListOf<ElementoHorizontalNivel>()
            fila.add(i)
            visitados[i] = true

            while (fila.isNotEmpty()) {
                val atual = elementos[fila.removeFirst()]
                grupo.add(atual)

                for (vizIdx in elementos.indices) {
                    if (visitados[vizIdx]) continue
                    val vizinho = elementos[vizIdx]
                    val saoVizinhos = saoRetangulosVizinhosLaterais(
                        x1A = atual.x1,
                        y1A = atual.y1,
                        x2A = atual.x2,
                        y2A = atual.y2,
                        larguraRefA = atual.larguraCaixaRef,
                        x1B = vizinho.x1,
                        y1B = vizinho.y1,
                        x2B = vizinho.x2,
                        y2B = vizinho.y2,
                        larguraRefB = vizinho.larguraCaixaRef,
                        fatorTolerancia = fatorTolerancia,
                        proporcaoSobreposicaoMin = 0.3f,
                        proporcaoCentroMax = 0.6f
                    )
                    if (saoVizinhos) {
                        visitados[vizIdx] = true
                        fila.add(vizIdx)
                    }
                }
            }

            construirBlocoNivel(nivel, grupo)?.let { resultado.add(it) }
        }

        return resultado
    }

    /*
* recebe o nivel e a lista dos elementos faz a separação dos blocosMineiro e os isolados
* o retorno é o bloco com o nível do bloco, as coordenadas, largura e altura e as caixas que fazem parte
 */
    private fun construirBlocoNivel(
        nivel: NivelRegra,
        grupo: List<ElementoHorizontalNivel>
    ): BlocoNivel? {
        val blocosMineiro = grupo.mapNotNull { it.blocoMineiro }
        val caixasIsoladasMineiro = grupo.mapNotNull { it.caixaMineiroIsolada }
        val caixasMineiro = (blocosMineiro.flatMap { it.caixas } + caixasIsoladasMineiro)
            .filter { ehProdutoMineiro(it.tag) }

        if (caixasMineiro.isEmpty()) return null

        val limiteEsquerdo = caixasMineiro.minOf { it.x1 }
        val limiteDireito = caixasMineiro.maxOf { it.x2 }

        val caixasAdvEntreExtremos = grupo
            .flatMap { it.caixasAdv }
            .filter { caixa ->
                val centroX = (caixa.x1 + caixa.x2) / 2f
                centroX in limiteEsquerdo..limiteDireito
            }

        if (caixasMineiro.size + caixasAdvEntreExtremos.size < 2) return null

        val minY = minOf(
            caixasMineiro.minOf { it.y1 },
            caixasAdvEntreExtremos.minOfOrNull { it.y1 } ?: Float.MAX_VALUE
        )
        val maxY = maxOf(
            caixasMineiro.maxOf { it.y2 },
            caixasAdvEntreExtremos.maxOfOrNull { it.y2 } ?: Float.MIN_VALUE
        )

        return BlocoNivel(
            nivel = nivel,
            nomeNivel = nivel.descricao,
            x1 = limiteEsquerdo,
            y1 = minY,
            x2 = limiteDireito,
            y2 = maxY,
            largura = limiteDireito - limiteEsquerdo,
            altura = maxY - minY,
            blocosCompostos = blocosMineiro,
            caixasMineiroIsoladas = caixasIsoladasMineiro,
            caixasAbsorvidasAdv = caixasAdvEntreExtremos
        )
    }
}