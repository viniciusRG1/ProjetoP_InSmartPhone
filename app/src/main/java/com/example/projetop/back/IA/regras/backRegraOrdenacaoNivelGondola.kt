package com.example.projetop.back.IA.regras

import com.example.projetop.back.IA.regras.BlocoNivel


data class ErroOrganizacao(
    val nivel: NivelRegra,
    val itemForaDeOrdem: Any,
    val tagEncontrarda: String
)

internal fun obterConjuntoDoNivel(nivel: NivelRegra): List<Collection<String>> = when(nivel){
    NivelRegra.N1 -> n1ConjuntoRegra.toList()
    NivelRegra.N2 -> n2ConjuntoRegra.toList()
    NivelRegra.N3 -> n3ConjuntoRegra.toList()
    NivelRegra.N4 -> n4ConjuntoRegra.toList()
}

class regraDeOrganizacao {
    fun executar(blocoNiveis: List<BlocoNivel>){
        for(blocoNivel in blocoNiveis){
            val ordemEsquerdaParaDireita = ordenarEsquerdaParaDireita(blocoNivel)
            val conjuntoDoNivel = obterConjuntoDoNivel(blocoNivel.nivel)
            val aux = null
                ordemEsquerdaParaDireita.zipWithNext{
                        atual, prox ->



        }
    }
}

private fun ordenarEsquerdaParaDireita(blocoNivel: BlocoNivel):List<CaixaDetectada>{
    val blocos = blocoNivel.blocosCompostos.map{
        CaixaDetectada(it.tag,it.x1,it.y1,it.x2,it.y2)
    }
    val solos = blocoNivel.caixasMineiroIsoladas.map{
        CaixaDetectada(it.tag, it.x1, it.y1, it.x2, it.y2)
    }
    return(blocos + solos).sortedBy { it.x1 }
}
}




