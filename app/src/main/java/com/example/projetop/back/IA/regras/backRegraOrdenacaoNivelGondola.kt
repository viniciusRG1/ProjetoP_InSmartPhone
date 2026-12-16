package com.example.projetop.back.IA.regras

import android.util.Log

data class ErroOrganizacao(
    val nivel: NivelRegra,
    val tagEncontrarda: String
)

private fun obterConjuntoDoNivel(nivel: NivelRegra): List<Collection<String>> = when (nivel) {
    NivelRegra.N1 -> n1ConjuntoRegra.toList()
    NivelRegra.N2 -> n2ConjuntoRegra.toList()
    NivelRegra.N3 -> n3ConjuntoRegra.toList()
    NivelRegra.N4 -> n4ConjuntoRegra.toList()
}

class regraDeOrganizacaoNivel {
    fun executar(blocoNiveis: List<BlocoNivel>): MutableList<ErroOrganizacao> {
        val erros = mutableListOf<ErroOrganizacao>()
        for (blocoNivel in blocoNiveis) {
            val ordemEsquerdaParaDireita = ordenarEsquerdaParaDireita(blocoNivel)
            val conjuntoDoNivel = obterConjuntoDoNivel(blocoNivel.nivel).flatten()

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