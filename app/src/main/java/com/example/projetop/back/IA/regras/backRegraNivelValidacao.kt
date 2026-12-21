package com.example.projetop.back.IA.regras

import kotlin.math.max
import kotlin.math.min

internal class ServicoValidacaoNivel {

    /*
    * é uma função que uma lista de blocos de nível, cada bloco olhará para cima e verá quais bloco estão acima dele, então selecionará o mais próximo
    * após isso será tirado a altura média dos blocos candidatos para verificar se de fato está acima dele e será tirado também a largura para verificar a sobreposição dos blocos, ou seja, se de fato um esta acima do outro
    * após essas verificações verá qual é mais próximo do bloco atual tal que y dele seja o mais próximo possivel e ao mesmo tempo maior que o y atual
    * é consierado erro quando o nível acima ter um nível maior do que o nível do bloco atual, caso isso ocorra então temos que adicionar na lista de erros que será retornada no final
    * */
    fun validarHierarquiaVertical(blocosNiveis: List<BlocoNivel>): List<ErroNivel> {
        val erros = mutableListOf<ErroNivel>()

        for (inferior in blocosNiveis) {
            val centroInferiorY = (inferior.y1 + inferior.y2) / 2f

            val candidatosAcima = blocosNiveis.filter { superior ->
                if (superior === inferior) return@filter false
                val centroSuperiorY = (superior.y1 + superior.y2) / 2f
                val estaAcima = centroSuperiorY < centroInferiorY && superior.y2 <= centroInferiorY
                val sobreposicaoX = min(superior.x2, inferior.x2) - max(superior.x1, inferior.x1)
                val larguraMinima = min(superior.largura, inferior.largura)
                estaAcima && sobreposicaoX >= larguraMinima * 0.25f
            }

            val diretamenteAcima = candidatosAcima.filter { superior ->
                val centroSuperiorY = (superior.y1 + superior.y2) / 2f
                candidatosAcima.none { intermediario ->
                    if (intermediario === superior) return@none false
                    val centroInterY = (intermediario.y1 + intermediario.y2) / 2f
                    val sobreposicaoX = min(superior.x2, intermediario.x2) - max(superior.x1, intermediario.x1)
                    val larguraMinima = min(superior.largura, intermediario.largura)
                    centroInterY in centroSuperiorY..centroInferiorY &&
                            sobreposicaoX >= larguraMinima * 0.25f
                }
            }

            val niveisPermitidos = NivelRegra.entries.filter { it.ordem <= inferior.nivel.ordem }

            for (superior in diretamenteAcima) {
                if (superior.nivel.ordem > inferior.nivel.ordem) {
                    erros.add(
                        ErroNivel(
                            blocoInferior = inferior,
                            blocoSuperior = superior,
                            niveisPermitidosAcima = niveisPermitidos
                        )
                    )
                }
            }
        }

        return erros
    }
}

/*
* aqui iremos chamar a criação de nível, validar a criação dos níveis e indicar os erros feiros, para ser considerado do mesmo nível a sobreposição de altura deve ser menor que 0.35 (fator de tolerância)
* para a montagem de nível temos que enviar as caixas detectadas e os blocos detectados para a criação dos níveis, para analise do nível criado a gente o envia para validação
* o retorno é os blocos de nívies criados, a listagem do níveis, os erros que foram encontrados com base nos nívies ou se foi por basorvição
* */
class ServicoRegraNivel(
    fatorTolerancia: Float = 0.35f
) {
    private val servicoMontagem = ServicoMontagemNiveis(fatorTolerancia)
    private val servicoValidacao = ServicoValidacaoNivel()

    fun processarNiveis(
        todasCaixas: List<CaixaDetectada>,
        blocosProdutos: List<BlocoProduto>,
        opcaoEscolhida: String
    ): ResultadoNiveis {
        val montagem = servicoMontagem.montarNiveis(todasCaixas, blocosProdutos, opcaoEscolhida)
        val errosNiveis = servicoValidacao.validarHierarquiaVertical(montagem.blocosNiveis)
        val niveisCriados = montagem.blocosNiveis.map { it.nivel }.distinct()

        return ResultadoNiveis(
            blocosNiveis = montagem.blocosNiveis,
            niveisCriados = niveisCriados,
            errosNiveis = errosNiveis,
            errosAdvAbsorvidos = montagem.errosAdvAbsorvidos
        )
    }
}