package com.example.projetop.back.IA.regras

import android.util.Log
import com.example.projetop.back.IA.*
import com.example.projetop.back.IA.regras.NivelRegra.*

data class ErroOrganizacao(
    val nivel: NivelRegra,
    val tagEncontrarda: String
)

/*
* lista das regras de Nivel da Organização do tipo gôndola que estão no backRegraNivelProduto.kt
* */
private fun obterConjuntoDoNivelGondola(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1 -> n1ConjuntoRegraGondola.toList()
    N2 -> n2ConjuntoRegraGondola.toList()
    N3 -> n3ConjuntoRegraGondola.toList()
    N4 -> n4ConjuntoRegraGondola.toList()
    else -> {
        throw IllegalArgumentException("Nivel não suportado: $nivel")
    }
}

private fun obterConjuntoDoNivelGeladeira(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    N1 -> n1ConjuntoRegraGeladeira.toList()
    N2 -> n2ConjuntoRegraGeladeira.toList()
    N3 -> n3ConjuntoRegraGeladeira.toList()
    N4 -> n4ConjuntoRegraGeladeira.toList()
    N5 -> n5ConjuntoRegraGeladeira.toList()
}

/*
* recebe uma lista de bloco de Nivel, entra em cada bloco de nivel procura a caixa mais a esquerda e passa um a um verificando a ordem em relação ao respectivo nível
* caso o produto não tenha a tag esperada, olha a próxima tag e testa novamente, neste caso em específico caso dê match matem a nova tag de teste e pula para o próximo produto
* caso o produto não tenha a tag esperada e a olhada na próxima tag também não dê match então passa para a próxima tag (provalvemnte isso não é a coisa mais esperta mas tá funcionando)
* pós acabar as tag ou os produtos será guardado todos os produtos restantes como erro em uma lista de erro de organização e será ela q será retornado
* */
class regraDeOrganizacaoNivel {
    fun executar(blocoNiveis: List<BlocoNivel>, opcaoRegra: String): MutableList<ErroOrganizacao> {
        val erros = mutableListOf<ErroOrganizacao>()
        for (blocoNivel in blocoNiveis) {
            val ordemEsquerdaParaDireita = ordenarEsquerdaParaDireita(blocoNivel)
            val conjuntoDoNivel = when{
                opcaoRegra == "Conjunto Gôndola" -> obterConjuntoDoNivelGondola(blocoNivel.nivel).flatten()
                opcaoRegra == "Conjunto Geladeira" -> obterConjuntoDoNivelGeladeira(blocoNivel.nivel).flatten()
                else -> {
                    obterConjuntoDoNivelGondola(blocoNivel.nivel).flatten()
                }
            }

            var idAtual = 0
            var itemEsperado = 0

            while (idAtual < ordemEsquerdaParaDireita.size && itemEsperado < conjuntoDoNivel.size) {
                val tagAtual = ordemEsquerdaParaDireita[idAtual].tag
                val tagEsperada = conjuntoDoNivel[itemEsperado]

                if (tagAtual == tagEsperada) {
                    Log.d("ORG_NIVEL", "Acertou: $tagAtual")
                    idAtual++
                } else if (itemEsperado + 1 < conjuntoDoNivel.size && tagAtual == conjuntoDoNivel[itemEsperado + 1]) {
                    Log.d("ORG_NIVEL", "Avancou sequencia: $tagAtual")
                    idAtual++
                    itemEsperado++
                } else {
                    Log.d("ORG_NIVEL", "Tag diferente: $tagAtual != $tagEsperada")
                    itemEsperado++
                }
            }

            while (idAtual < ordemEsquerdaParaDireita.size) {
                val item = ordemEsquerdaParaDireita[idAtual]
                erros.add(ErroOrganizacao(blocoNivel.nivel, item.tag))
                idAtual++
            }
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