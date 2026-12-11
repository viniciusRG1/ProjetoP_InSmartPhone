package com.example.projetop.back.IA.regras

import kotlin.math.max
import kotlin.math.min

internal class ServicoValidacaoNivel {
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

class ServicoRegraNivel(
    fatorTolerancia: Float = 0.35f
) {
    private val servicoMontagem = ServicoMontagemNiveis(fatorTolerancia)
    private val servicoValidacao = ServicoValidacaoNivel()
    /*
    fun absorverNiveis(todosNiveis: List<BlocoNivel>){

        val erros = mutableListOf<ErroNivel>()

        for (central in todosNiveis) {
            val centroX = (central.x1 + central.x2) / 2f

            val candidatosAoLado = todosNiveis.filter { lateral ->
                if (lateral === central) return@filter false
                val centroXOutroNivel = (lateral.x1 + lateral.x2) / 2f
                val estaAcima = centroXOutroNivel < centroX && lateral.y2 <= centroX
                val sobreposicaoX = min(lateral.y2, central.y2) - max(lateral.y1, central.y1)
                val larguraMinima = min(lateral.largura, lateral.largura)
                estaAcima && sobreposicaoX >= larguraMinima * 0.25f
            }

            val diretamenteAoLado = candidatosAoLado.filter { superior ->
                val centroLateralX = (superior.x1 + superior.x2) / 2f
                candidatosAoLado.none { intermediario ->
                    if (intermediario === superior) return@none false
                    val centroInterX = (intermediario.x1 + intermediario.x2) / 2f
                    val sobreposicaoY = min(superior.y2, intermediario.y2) - max(superior.y1, intermediario.y1)
                    val larguraMinima = min(superior.largura, intermediario.largura)
                    centroInterX in centroLateralX..centroX &&
                            sobreposicaoY >= larguraMinima * 0.25f
                }
            }

            for (lateral in diretamenteAoLado) {
                if (lateral.nivel.ordem > central.nivel.ordem) {
                    erros.add(
                        ErroNivel(
                            blocoInferior = central,
                            blocoSuperior = lateral,
                            niveisPermitidosAcima = niveisPermitidos
                        )
                    )
                }
            }
        }
    }*/

    fun processarNiveis(
        todasCaixas: List<CaixaDetectada>,
        blocosProdutos: List<BlocoProduto>
    ): ResultadoNiveis {
        val montagem = servicoMontagem.montarNiveis(todasCaixas, blocosProdutos)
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