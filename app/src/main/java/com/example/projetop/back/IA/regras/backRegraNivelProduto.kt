package com.example.projetop.back.IA.regras

import com.example.projetop.back.IA.n1ConjuntoRegraGeladeira
import com.example.projetop.back.IA.n1ConjuntoRegraGondola
import com.example.projetop.back.IA.n2ConjuntoRegraGeladeira
import com.example.projetop.back.IA.n2ConjuntoRegraGondola
import com.example.projetop.back.IA.n3ConjuntoRegraGeladeira
import com.example.projetop.back.IA.n3ConjuntoRegraGondola
import com.example.projetop.back.IA.n4ConjuntoRegraGeladeira
import com.example.projetop.back.IA.n4ConjuntoRegraGondola
import com.example.projetop.back.IA.n5ConjuntoRegraGeladeira
import com.example.projetop.back.IA.n1ConjuntoRegraIlha
import com.example.projetop.back.IA.n2ConjuntoRegraIlha
import com.example.projetop.back.IA.n1ConjuntoRegraPontaGondola
import com.example.projetop.back.IA.n2ConjuntoRegraPontaGondola
import com.example.projetop.back.IA.n3ConjuntoRegraPontaGondola
import com.example.projetop.back.IA.n3ConjuntoRegraIlha
import com.example.projetop.back.IA.n4ConjuntoRegraPontaGondola

/*
* é uma class que indica a ordem, essa ordem será usada para saber quem deve estar acima de quem nas análises de nível
* */
enum class NivelRegra(val ordem: Int, val descricao: String) {
    N1GO(1, "N1"),
    N2GO(2, "N2"),
    N3GO(3, "N3"),
    N4GO(4, "N4"),
    N5GO(5, "N5"),
    N1GE(1, "N1"),
    N2GE(2, "N2"),
    N3GE(3, "N3"),
    N4GE(4, "N4"),
    N5GE(5, "N5"),
    N1PGO(1, "N1"),
    N2PG0(2, "N2"),
    N3PGO(3, "N3"),
    N4PGO(4, "N4"),
    N1I(1, "N1"),
    N2I(2, "N2"),
    N3I(3, "N3"),
}


/*
* class de blocoNivel, trazendo todas as informações que é necessário para a criação de um bloco de nível, tem o nível de regra, o nome do nível, os vértices do bloco,
* a altura e largura, a lista de blocos de produtos que fazem parte do bloco, uma lista de caixas isoladas quando existe apenas um produto ou não formam um bloco de produto
* */

data class BlocoNivel(
    val nivel: NivelRegra,
    val nomeNivel: String,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val largura: Float,
    val altura: Float,
    val blocosCompostos: List<BlocoProduto>,
    val caixasMineiroIsoladas: List<CaixaDetectada>,
    val caixasAbsorvidasAdv: List<CaixaDetectada>
)

/*
* classe que trás os erros de nível separado qual é o bloco superior, qual é o inferior e quais são os níveis permitidos para o bloco superior
* */

data class ErroNivel(
    val blocoInferior: BlocoNivel,
    val blocoSuperior: BlocoNivel,
    val niveisPermitidosAcima: List<NivelRegra>
)


/*
* classe de erro de aborvição trás os erros de absorvição, produtos que estão no meio de blocos de outros produtos, essa trás a caixa intrus no geral
* */
data class ErroAbsorcaoNivelAdv(
    val caixaIntrusa: CaixaDetectada,
    val nivelEsperado: NivelRegra,
    val tagEncontrada: String
)
/*
* uma classe que junta os níveis criados, essa classe carrega o blocos em si, as regras usadas, os erros de níveis e se houve alguma absorvição
* */
data class ResultadoNiveis(
    val blocosNiveis: List<BlocoNivel>,
    val niveisCriados: List<NivelRegra>,
    val errosNiveis: List<ErroNivel>,
    val errosAdvAbsorvidos: List<ErroAbsorcaoNivelAdv>
)

/*
* uma função que faz busca de qual regra deve faz parte, para isso enviamos uma tag e se a tag faz parte daquele conjunto ele retorna a lista toda para uso
* caso não caisa em nenhum então será retornado null
* */

/*
- busca qual nível a tag pertence conforme a opcaoEscolhida (gôndola ou geladeira)
- retorna null se não cair em nenhum conjunto
- */
internal fun obterNivelTag(tag: String, opcaoEscolhida: String): NivelRegra? =
    if (opcaoEscolhida.contains("Conjunto Geladeira", ignoreCase = true)) {
        when {
            n1ConjuntoRegraGeladeira.any { tag in it } -> NivelRegra.N1GE
            n2ConjuntoRegraGeladeira.any { tag in it } -> NivelRegra.N2GE
            n3ConjuntoRegraGeladeira.any { tag in it } -> NivelRegra.N3GE
            n4ConjuntoRegraGeladeira.any { tag in it } -> NivelRegra.N4GE
            n5ConjuntoRegraGeladeira.any { tag in it } -> NivelRegra.N5GE
            else -> null
        }
    }else if(opcaoEscolhida.contains("Conjunto Gôndola", ignoreCase = true)) {
        when {
            n1ConjuntoRegraGondola.any { tag in it } -> NivelRegra.N1GO
            n2ConjuntoRegraGondola.any { tag in it } -> NivelRegra.N2GO
            n3ConjuntoRegraGondola.any { tag in it } -> NivelRegra.N3GO
            n4ConjuntoRegraGondola.any { tag in it } -> NivelRegra.N4GO
            else -> null
        }
    }else if(opcaoEscolhida.contains("Conjunto de Ponta de Gôndola", ignoreCase = true)){
        when {
            n1ConjuntoRegraPontaGondola.any { tag in it } -> NivelRegra.N1PGO
            n2ConjuntoRegraPontaGondola.any { tag in it } -> NivelRegra.N2PG0
            n3ConjuntoRegraPontaGondola.any { tag in it } -> NivelRegra.N3PGO
            n4ConjuntoRegraPontaGondola.any { tag in it } -> NivelRegra.N4PGO
            else -> null
        }
    }else{
        when {
            n1ConjuntoRegraIlha.any { tag in it } -> NivelRegra.N1I
            n2ConjuntoRegraIlha.any { tag in it } -> NivelRegra.N2I
            n3ConjuntoRegraIlha.any { tag in it } -> NivelRegra.N3I
            else -> null
        }
    }

/*é uma função que separa produtos minerios de produtos adversários, faz isso olhando a tag do produto, todos os produtos carregam uma tag, as tags que não são da refrigerantes do triangulo carregam Adv no seu nome
* então o teste é procurar a existencia de Adv na tag, retornando Treu ou False a depender da existeência
* */
internal fun ehProdutoAdv(tag: String): Boolean {
    return tag.contains("Adv", ignoreCase = true)
}
/*
* usa como base a função ehProdutoAdv, onde caso seja false então é um produto do refrigerantes do triângulo
* */
internal fun ehProdutoMineiro(tag: String): Boolean {
    return !ehProdutoAdv(tag)
}