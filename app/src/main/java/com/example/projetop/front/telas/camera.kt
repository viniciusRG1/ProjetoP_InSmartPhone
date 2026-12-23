package com.example.projetop.front.telas

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Size
import android.view.MotionEvent
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.projetop.R
import com.example.projetop.back.IA.Deteccao
import com.example.projetop.back.IA.motorDeDeteccao
import com.example.projetop.back.IA.regras.BlocoNivel
import com.example.projetop.back.IA.regras.BlocoProduto
import com.example.projetop.back.IA.regras.ErroAbsorcaoNivelAdv
import com.example.projetop.back.IA.regras.ErroBloco
import com.example.projetop.back.IA.regras.ErroNivel
import com.example.projetop.back.IA.regras.NivelRegra
import com.example.projetop.back.IA.tagsTiposDeRegra
import com.example.projetop.front.telas.aplicacaoRegras.DesenhoBlocos
import com.example.projetop.front.telas.aplicacaoRegras.selecaoRegraPopUp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.projetop.back.IA.regras.ErroNivelProporcao

private var opcaoEscolhida by mutableStateOf(tagsTiposDeRegra.firstOrNull() ?: "")
private var mostrarPopUp by mutableStateOf(false)
@Composable
fun camera(onVoltar: () -> Unit) {

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val detector = remember { motorDeDeteccao(context) }
    val desenhoBlocos = remember { DesenhoBlocos() }

    val resolutionSelector = remember {
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(
                    Size(1280, 980),
                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                )
            )
            .build()
    }
    val imageCapture = remember {
        ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setResolutionSelector(resolutionSelector)
            .build()
    }

    var fotoMarcada by remember { mutableStateOf<Bitmap?>(null) }
    var processando by remember { mutableStateOf(false) }
    var deteccoesAtuais by remember { mutableStateOf<List<Deteccao>>(emptyList()) }
    var blocosAtuais by remember { mutableStateOf<List<BlocoProduto>>(emptyList()) }
    var errosAtuais by remember { mutableStateOf<List<ErroBloco>>(emptyList()) }
    var blocosNiveisAtuais by remember { mutableStateOf<List<BlocoNivel>>(emptyList()) }
    var niveisCriadosAtuais by remember { mutableStateOf<List<NivelRegra>>(emptyList()) }
    var errosNiveisAtuais by remember { mutableStateOf<List<ErroNivel>>(emptyList()) }
    var errosAdvAtuais by remember { mutableStateOf<List<ErroAbsorcaoNivelAdv>>(emptyList()) }
    var errosOrganizacaoDeNivel by remember { mutableStateOf<List<ErroNivelProporcao>>(emptyList()) }
    val configuracao = LocalConfiguration.current

    LaunchedEffect(configuracao.orientation) {
        val rotacaoTela = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.rotation ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
        }
        imageCapture.targetRotation = rotacaoTela
    }

    DisposableEffect(Unit) {
        onDispose { detector.fechar() }
    }

    var temPermissao by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { concedida -> temPermissao = concedida }
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            processando = true
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { uriParaBitmap(context, it) }
                if (bmp != null) {
                    fotoMarcada = bmp
                    val (resultado, analise) = withContext(Dispatchers.Default) {
                        val res = detector.detectarComBlocos(bmp, opcaoEscolhida)
                        val imgCaixas = desenharCaixas(bmp, res.deteccoes)
                        val imgFinal = desenhoBlocos.desenhar(imgCaixas, res.blocos, res.blocosNiveis)
                        Pair(imgFinal, res)
                    }
                    deteccoesAtuais = analise.deteccoes
                    blocosAtuais = analise.blocos
                    errosAtuais = analise.errosBlocos
                    blocosNiveisAtuais = analise.blocosNiveis
                    niveisCriadosAtuais = analise.niveisCriados
                    errosNiveisAtuais = analise.errosNiveis
                    errosAdvAtuais = analise.errosAdvAbsorvidos
                    errosOrganizacaoDeNivel = analise.errosOrganizacaoNivel
                    fotoMarcada = resultado
                }
                processando = false
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!temPermissao) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val dispararFoto: () -> Unit = {
        processando = true
        imageCapture.takePicture(
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmapRotacionado = image.toBitmapRotacionado()
                    image.close()
                    fotoMarcada = bitmapRotacionado

                    scope.launch {
                        val (resultado, analise) = withContext(Dispatchers.Default) {
                            val res = detector.detectarComBlocos(bitmapRotacionado, opcaoEscolhida)
                            val imgCaixas = desenharCaixas(bitmapRotacionado, res.deteccoes)
                            val imgFinal = desenhoBlocos.desenhar(imgCaixas, res.blocos, res.blocosNiveis)
                            Pair(imgFinal, res)
                        }
                        deteccoesAtuais = analise.deteccoes
                        blocosAtuais = analise.blocos
                        errosAtuais = analise.errosBlocos
                        blocosNiveisAtuais = analise.blocosNiveis
                        niveisCriadosAtuais = analise.niveisCriados
                        errosNiveisAtuais = analise.errosNiveis
                        errosOrganizacaoDeNivel = analise.errosOrganizacaoNivel
                        errosAdvAtuais = analise.errosAdvAbsorvidos
                        fotoMarcada = resultado
                        processando = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    exception.printStackTrace()
                    processando = false
                }
            }
        )
    }

    Scaffold(containerColor = Color.Black) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val telaDeitada = maxWidth > maxHeight
            val tamanhoBarra = if (telaDeitada) {
                (maxWidth * 0.12f).coerceIn(64.dp, 88.dp)
            } else {
                (maxHeight * 0.12f).coerceIn(64.dp, 92.dp)
            }
            val maxAlturaCard = if (telaDeitada) maxHeight * 0.45f else maxHeight * 0.25f
            val maxLarguraCard = if (telaDeitada) maxWidth * 0.42f else maxWidth

            @Composable
            fun BoxScope.conteudoVisor() {
                if (fotoMarcada != null) {
                    Image(
                        bitmap = fotoMarcada!!.asImageBitmap(),
                        contentDescription = "Foto processada",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    if (!processando) {
                        Card(
                            modifier = Modifier
                                .align(if (telaDeitada) Alignment.BottomStart else Alignment.BottomCenter)
                                .widthIn(max = maxLarguraCard)
                                .then(if (telaDeitada) Modifier else Modifier.fillMaxWidth())
                                .heightIn(max = maxAlturaCard)
                                .padding(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White.copy(alpha = 0.9f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(12.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = "Identificados:",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                                if (deteccoesAtuais.isEmpty()) {
                                    Text(text = "Nenhum produto encontrado.", color = Color.DarkGray)
                                } else {
                                    val contagem = deteccoesAtuais.groupingBy { it.label }.eachCount()
                                    contagem.forEach { (produto, qtd) ->
                                        Text(text = "• ${qtd}x $produto", color = Color.Black)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Níveis criados:",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                                if (niveisCriadosAtuais.isEmpty()) {
                                    Text(text = "Nenhum nível formado.", color = Color.DarkGray)
                                } else {
                                    val listaNiveis = niveisCriadosAtuais.joinToString(", ") { it.descricao }
                                    Text(text = "• $listaNiveis", color = Color.Black)
                                }

                                val existeProblema = errosAtuais.isNotEmpty() ||
                                        errosNiveisAtuais.isNotEmpty() ||
                                        errosAdvAtuais.isNotEmpty() ||
                                        errosOrganizacaoDeNivel.isNotEmpty()

                                val erroDeProdutos = errosOrganizacaoDeNivel.isNotEmpty() &&
                                        errosOrganizacaoDeNivel[0].proportion < 0.15f

                                if (existeProblema) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "Problemas:",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Red
                                    )
                                    Log.d("pós Text", errosOrganizacaoDeNivel[0].proportion.toString())
                                    errosAtuais.forEach { erro ->
                                        Text(
                                            text = "• ${erro.tagEncontrada} (esperado: ${erro.tagEsperada})",
                                            color = Color.Red
                                        )
                                    }
                                    Log.d("pós erros atuais", errosOrganizacaoDeNivel[0].proportion.toString())
                                    errosOrganizacaoDeNivel[0].nivel.forEach { erro ->
                                        Text(
                                            text = "• ${erro.tagEncontrarda} (esse produto está fora de ordem ou não pertence a esse nível ${erro.nivel})",
                                            color = Color.Red
                                        )
                                    }
                                    Log.d("pós erros Organizacao de Niveis", errosOrganizacaoDeNivel[0].proportion.toString())
                                    errosAdvAtuais.forEach { erroAdv ->
                                        Text(
                                            text = "• ${erroAdv.tagEncontrada} absorvido no ${erroAdv.nivelEsperado.descricao}",
                                            color = Color.Red
                                        )
                                    }
                                    Log.d("pós erros adv atuais", errosOrganizacaoDeNivel[0].proportion.toString())
                                    if (!erroDeProdutos) {
                                        Text(text="• proporção muito abaixo dos 20% de ZAP ${errosOrganizacaoDeNivel[0].proportion.toString()}",
                                        color = Color.Red
                                        )
                                    }
                                    Log.d("pós erros erros de produtos", errosOrganizacaoDeNivel[0].proportion.toString())
                                    errosNiveisAtuais.forEach { erroNivel ->
                                        val permitidos = erroNivel.niveisPermitidosAcima.joinToString("/") { it.descricao }
                                        Text(
                                            text = "• ${erroNivel.blocoSuperior.nomeNivel} acima de ${erroNivel.blocoInferior.nomeNivel} (permitido: $permitidos)",
                                            color = Color.Red
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (temPermissao) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FIT_CENTER
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder()
                                    .setResolutionSelector(resolutionSelector)
                                    .build()
                                    .also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                                try {
                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        cameraSelector,
                                        preview,
                                        imageCapture
                                    )
                                    previewView.setOnTouchListener { view, event ->
                                        if (event.action == MotionEvent.ACTION_UP) {
                                            val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                                            val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                                .build()
                                            camera.cameraControl.startFocusAndMetering(action)
                                            view.performClick()
                                        }
                                        true
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }, ContextCompat.getMainExecutor(ctx))

                            previewView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (processando) {
                    CircularProgressIndicator(color = Color(0xFF87CEFF))
                }
            }

            if (telaDeitada) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        conteudoVisor()
                    }

                    if (!processando) {
                        Column(
                            modifier = Modifier
                                .width(tamanhoBarra)
                                .fillMaxHeight()
                                .background(Color(0xFF87CEFF))
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.SpaceAround,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            botoesControle(
                                fotoExiste = fotoMarcada != null,
                                temPermissao = temPermissao,
                                processando = processando,
                                onGaleria = { galleryLauncher.launch("image/*") },
                                onCapturar = dispararFoto,
                                onNovaFoto = {
                                    fotoMarcada = null
                                    deteccoesAtuais = emptyList()
                                    blocosAtuais = emptyList()
                                    errosAtuais = emptyList()
                                    blocosNiveisAtuais = emptyList()
                                    niveisCriadosAtuais = emptyList()
                                    errosNiveisAtuais = emptyList()
                                    errosOrganizacaoDeNivel = emptyList()
                                    errosAdvAtuais = emptyList()
                                },
                                onVoltar = onVoltar
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        conteudoVisor()
                    }

                    if (!processando) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(tamanhoBarra)
                                .background(Color(0xFF87CEFF))
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            botoesControle(
                                fotoExiste = fotoMarcada != null,
                                temPermissao = temPermissao,
                                processando = processando,
                                onGaleria = { galleryLauncher.launch("image/*") },
                                onCapturar = dispararFoto,
                                onNovaFoto = {
                                    fotoMarcada = null
                                    deteccoesAtuais = emptyList()
                                    blocosAtuais = emptyList()
                                    errosAtuais = emptyList()
                                    blocosNiveisAtuais = emptyList()
                                    niveisCriadosAtuais = emptyList()
                                    errosNiveisAtuais = emptyList()
                                    errosOrganizacaoDeNivel = emptyList()
                                    errosAdvAtuais = emptyList()
                                },
                                onVoltar = onVoltar
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun botoesControle(
    fotoExiste: Boolean,
    temPermissao: Boolean,
    processando: Boolean,
    onGaleria: () -> Unit,
    onCapturar: () -> Unit,
    onNovaFoto: () -> Unit,
    onVoltar: () -> Unit
) {

    if (!fotoExiste) {
        TextButton(onClick = onGaleria) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.gallery_icon),
                    contentDescription = "Galeria",
                    tint = Color.Black
                )
                Text(
                    text = "Seleciar a Foto",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        TextButton(onClick = onCapturar) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.camera_icon),
                    contentDescription = "Tirar outra foto",
                    tint = Color.Black
                )
                Text(
                    text = "Tirar Foto",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        TextButton(onClick = {mostrarPopUp = true}){
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.config_icon),
                    contentDescription = "Voltar",
                    tint = Color.Black
                )
                Text(text = opcaoEscolhida, color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        if(mostrarPopUp) selecaoRegraPopUp(tagsTiposDeRegra.toList(), onSelecionar = {opcaoEscolhida = it}, onFechar = {mostrarPopUp = false})

    } else {
        TextButton(onClick = onNovaFoto) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.camera_icon),
                    contentDescription = "Tirar outra foto",
                    tint = Color.Black
                )
                Text(
                    text = "Outra foto",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        TextButton(onClick = onVoltar) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    painter = painterResource(id = R.drawable.back_icon),
                    contentDescription = "Tela inicial",
                    tint = Color.Black
                )
                Text(
                    text = "Tela inicial",
                    color = Color.Black,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun uriParaBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

private fun ImageProxy.toBitmapRotacionado(): Bitmap {
    val bitmap = toBitmap()
    val graus = imageInfo.rotationDegrees.toFloat()
    if (graus == 0f) return bitmap

    val matrix = Matrix().apply { postRotate(graus) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun desenharCaixas(original: Bitmap, deteccoes: List<Deteccao>): Bitmap {
    val copia = original.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(copia)

    val paintCaixa = Paint().apply {
        style = Paint.Style.STROKE
        strokeWidth = (copia.width * 0.006f).coerceAtLeast(4f)
    }

    for (det in deteccoes) {
        paintCaixa.color = corDaClasse(det.label)

        val left = det.box.left * copia.width
        val top = det.box.top * copia.height
        val right = det.box.right * copia.width
        val bottom = det.box.bottom * copia.height

        canvas.drawRect(left, top, right, bottom, paintCaixa)

    }

    return copia
}

private fun corDaClasse(classe: String): Int {
    val hue = ((classe.hashCode() * 137) and 0x7FFFFFFF) % 360
    return android.graphics.Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.9f, 0.95f))
}