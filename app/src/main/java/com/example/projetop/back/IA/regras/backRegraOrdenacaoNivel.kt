package com.example.projetop.back.IA.regras

import android.annotation.SuppressLint
import android.util.Log
import android.util.Log.d
import com.example.projetop.back.IA.*
import com.example.projetop.back.IA.regras.NivelRegra.*

data class ErroOrganizacao(
    val nivel: NivelRegra,
    val tagEncontrarda: String
)

data class ErroNivelProporcao(
    val nivel: MutableList<ErroOrganizacao> = mutableListOf(),
    val proportion: Float,
)

/*
* lista das regras de Nivel da Organização do tipo gôndola que estão no backRegraNivelProduto.kt
* */
private fun obterConjuntoDoNivelGondola(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1GO -> n1ConjuntoRegraGondola.toList()
    N2GO -> n2ConjuntoRegraGondola.toList()
    N3GO -> n3ConjuntoRegraGondola.toList()
    N4GO -> n4ConjuntoRegraGondola.toList()
    else -> {
        throw IllegalArgumentException("Nivel não suportado: $nivel")
    }
}

private fun obterConjuntoDoNivelGeladeira(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1GE -> n1ConjuntoRegraGeladeira.toList()
    N2GE -> n2ConjuntoRegraGeladeira.toList()
    N3GE -> n3ConjuntoRegraGeladeira.toList()
    N4GE -> n4ConjuntoRegraGeladeira.toList()
    N5GE -> n5ConjuntoRegraGeladeira.toList()
    else -> {
        throw IllegalArgumentException("Nivel não suportado: $nivel")
    }
}

private fun obterConjuntoDoNivelPontaGondola(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1PGO -> n1ConjuntoRegraPontaGondola.toList()
    N2PG0 -> n2ConjuntoRegraPontaGondola.toList()
    N3PGO -> n3ConjuntoRegraPontaGondola.toList()
    N4PGO -> n4ConjuntoRegraPontaGondola.toList()
    else -> {
        throw IllegalArgumentException("Nivel não suportado: $nivel")
    }
}

private fun obterConjuntoDoNivelIlha(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1I -> n1ConjuntoRegraIlha.toList()
    N2I -> n2ConjuntoRegraIlha.toList()
    N3I -> n3ConjuntoRegraIlha.toList()
    else -> {
        throw IllegalArgumentException("Nivel não suportado: $nivel")
    }
}

/*
* recebe uma lista de bloco de Nivel, entra em cada bloco de nivel procura a caixa mais a esquerda e passa um a um verificando a ordem em relação ao respectivo nível
* caso o produto não tenha a tag esperada, olha a próxima tag e testa novamente, neste caso em específico caso dê match matem a nova tag de teste e pula para o próximo produto
* caso o produto não tenha a tag esperada e a olhada na próxima tag também não dê match então passa para a próxima tag (provalvemnte isso não é a coisa mais esperta mas tá funcionando)
* pós acabar as tag ou os produtos será guardado todos os produtos restantes como erro em uma lista de erro de organização e será ela q será retornado
* */
class regraDeOrganizacaoNivel {
    @SuppressLint("SuspiciousIndentation")
    fun executar(blocoNiveis: List<BlocoNivel>, opcaoRegra: String): MutableList<ErroNivelProporcao> {
        val erros = mutableListOf<ErroNivelProporcao>()
        var nrZap = 0f
        var nrMineiro = 0f
        val errosOrganizacao = mutableListOf<ErroOrganizacao>()
        for (blocoNivel in blocoNiveis) {
            val ordemEsquerdaParaDireita = ordenarEsquerdaParaDireita(blocoNivel)
            Log.d("teste do tiaguin", opcaoRegra)
            var conjuntoDoNivel = when{
                opcaoRegra == "Conjunto Geladeira" -> obterConjuntoDoNivelGeladeira(blocoNivel.nivel).flatten()
                opcaoRegra == "Conjunto Gôndola" -> obterConjuntoDoNivelGondola(blocoNivel.nivel).flatten()
                opcaoRegra == "Conjunto de Ponta de Gôndola" -> obterConjuntoDoNivelPontaGondola(blocoNivel.nivel).flatten()
                opcaoRegra == "Conjunto de Ilha" -> obterConjuntoDoNivelIlha(blocoNivel.nivel).flatten()
                else -> {
                    obterConjuntoDoNivelGeladeira(blocoNivel.nivel).flatten()
                }
            }
            var idAtual = 0
            var itemEsperado = 0
            d("ORG_NIVEL", "nivel: ${blocoNivel.nivel}")
            for(item in conjuntoDoNivel){
                d("teste para ver se ta puxando corretamente", "conjunto: $item")
            }
            while (idAtual < ordemEsquerdaParaDireita.size && itemEsperado < conjuntoDoNivel.size) {
                nrZap =
                    somaMais1Zap(nrZap, ordemEsquerdaParaDireita[idAtual]
                    )
                nrMineiro = nrMineiro + 1
                val tagAtual = ordemEsquerdaParaDireita[idAtual].tag
                val tagEsperada = conjuntoDoNivel[itemEsperado]

                if (tagAtual == tagEsperada) {
                    d("ORG_NIVEL", "Acertou: $tagAtual")
                    idAtual++
                } else if (itemEsperado + 1 < conjuntoDoNivel.size && tagAtual == conjuntoDoNivel[itemEsperado + 1]) {
                    d("ORG_NIVEL", "Avancou sequencia: $tagAtual")
                    idAtual++
                    itemEsperado++
                } else {
                    d("ORG_NIVEL", "Tag diferente: $tagAtual != $tagEsperada")
                    itemEsperado++
                }
            }

            while (idAtual < ordemEsquerdaParaDireita.size) {
                val item = ordemEsquerdaParaDireita[idAtual]
                errosOrganizacao.add(ErroOrganizacao(blocoNivel.nivel, item.tag))
                idAtual++
            }

        }
        var prop = proporcaoMineiro(nrMineiro, nrZap)
        Log.d("teste prop", "nrZap: $nrZap | nrMineiro: $nrMineiro | prop: $prop" )
            if(prop > 0.2f){
                erros.add(
                    ErroNivelProporcao(
                        errosOrganizacao,
                        prop
                    )
                )
            }
        return erros
    }

    /*
    * função que recebe um bloco de nível e organiza a lista de caixa detectada desse nível do mais a esquerda para a direita com base no eixo x
    * retorna uma lista de caixa detectada ordenada com base no eixo x
    * */
    private fun ordenarEsquerdaParaDireita(blocoNivel: BlocoNivel): List<CaixaDetectada> {
        val blocos = blocoNivel.blocosCompostos.map {
            CaixaDetectada(it.tag, it.x1, it.y1, it.x2, it.y2)
        }
        val solos = blocoNivel.caixasMineiroIsoladas.map {
            CaixaDetectada(it.tag, it.x1, it.y1, it.x2, it.y2)
        }
        return (blocos + solos).sortedBy { it.x1 }
    }
}
