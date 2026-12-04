package com.example.aduana


import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.aduana.ui.theme.AduanaTheme
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import android.media.MediaPlayer
import android.util.Size
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            AduanaTheme {
                QRValidator()
            }
        }
    }
}

@Composable
fun QRValidator() {


    val context = LocalContext.current


    var etiqueta1 by remember { mutableStateOf("") }
    var etiqueta2 by remember { mutableStateOf("") }

    var resultado by remember {
        mutableStateOf("ESPERANDO ETIQUETAS")
    }

    var detalle by remember {
        mutableStateOf("Escanea las dos etiquetas para comenzar.")
    }

    var mostrarCamara by remember { mutableStateOf(false) }
    var etiquetaSeleccionada by remember { mutableIntStateOf(1) }
    var cicloCompletado by remember { mutableIntStateOf(0) }
    var permisoCamara by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    // FUNCIÓN PARA REPRODUCIR SONIDOS


    // PERMISO DE CÁMARA
    val permisoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->

        permisoCamara = concedido

        if (concedido) {
            mostrarCamara = true
        } else {
            resultado = "ERROR"
            detalle = "Es necesario permitir el acceso a la cámara."

            reproducirSonido(context, R.raw.error)
        }
    }

    fun limpiarEtiquetas() {
        etiqueta1 = ""
        etiqueta2 = ""
        resultado = "ESPERANDO ETIQUETAS"
        detalle = "Escanea las dos etiquetas para comenzar."
    }



    fun identificarTipoEtiqueta(codigo: String): String {

        val campos = codigo.split(",").map { it.trim() }

        return when (campos.size) {
            4 -> "CORTA"
            6 -> "LARGA"
            else -> "INVALIDA"
        }
    }

    // COMPARAR ETIQUETAS
    fun compararEtiquetas() {

        val datos1 = etiqueta1.split(",").map { it.trim() }
        val datos2 = etiqueta2.split(",").map { it.trim() }

        // 1. COMPROBAR QUE AMBAS ETIQUETAS EXISTAN
        if (etiqueta1.isBlank() || etiqueta2.isBlank()) {
            resultado = "ERROR"
            detalle = "Necesitas escanear las dos etiquetas."
            reproducirSonido(context, R.raw.error)
            return
        }

        // 2. EVITAR ESCANEAR LA MISMA ETIQUETA
        if (etiqueta1.trim() == etiqueta2.trim()) {
            resultado = "ERROR"
            detalle = "No puedes escanear dos veces la misma etiqueta."
            reproducirSonido(context, R.raw.error)
            return
        }

        // 3. IDENTIFICAR LOS TIPOS
        val tipo1 = identificarTipoEtiqueta(etiqueta1)
        val tipo2 = identificarTipoEtiqueta(etiqueta2)

        if (tipo1 == "INVALIDA" || tipo2 == "INVALIDA") {
            resultado = "ERROR"
            detalle = "Estructura de etiqueta no válida."
            reproducirSonido(context, R.raw.error)
            return
        }

        // 4. COMPROBAR QUE SEAN UNA CORTA Y UNA LARGA
        if (tipo1 == tipo2) {
            resultado = "ERROR"
            detalle = "Debes escanear una etiqueta corta y una larga."
            reproducirSonido(context, R.raw.error)
            return
        }

        // 5. COMPROBAR CAMPOS VACÍOS
        val codigo1 = datos1[2]
        val codigo2 = datos2[2]

        val cantidad1 = datos1[3]
        val cantidad2 = datos2[3]

        if (
            codigo1.isBlank() ||
            codigo2.isBlank() ||
            cantidad1.isBlank() ||
            cantidad2.isBlank()
        ) {
            resultado = "ERROR"
            detalle = "Hay campos vacíos en la información."
            reproducirSonido(context, R.raw.error)
            return
        }

        // 6. COMPARACIÓN FINAL
        if (codigo1 == codigo2 && cantidad1 == cantidad2) {
            resultado = "CORRECTO"
            detalle = "Las dos etiquetas son compatibles."
            reproducirSonido(context, R.raw.correcto)
        } else {
            resultado = "ERROR"
            detalle = "Las etiquetas no coinciden. Proceso rechazado."
            reproducirSonido(context, R.raw.error)
        }
    }

    val colorResultado = when (resultado) {
        "CORRECTO" -> Color(0xFF168A45)
        "ERROR" -> Color(0xFFD32F2F)
        else -> Color.Gray
    }
    LaunchedEffect(cicloCompletado) {
        if (cicloCompletado > 0) {
            delay(2000)
            limpiarEtiquetas()
        }
    }

    // PANTALLA DE ESCANEO
    if (mostrarCamara) {

        QRScanner(
            onQrCodeDetected = { codigo ->

                if (etiquetaSeleccionada == 1) {
                    etiqueta1 = codigo
                } else {
                    etiqueta2 = codigo
                }

                mostrarCamara = false

                if (etiqueta1.isNotBlank() && etiqueta2.isNotBlank()) {

                    compararEtiquetas()

                    cicloCompletado++

                } else {

                    resultado = "ESPERANDO ETIQUETAS"

                    detalle = if (etiqueta1.isBlank()) {
                        "Falta escanear la primera etiqueta."
                    } else {
                        "Falta escanear la segunda etiqueta."
                    }
                }
            },
            onClose = {
                mostrarCamara = false
            }
        )

    } else {

        Scaffold(
            modifier = Modifier.fillMaxSize()
        ) { padding ->

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "ROBOTINA MOVIL",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Sistema de comparación de etiquetas",
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(25.dp))

                // ETIQUETA 1
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "ETIQUETA 1",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            if (etiqueta1.isBlank())
                                "Sin lectura"
                            else
                                "Código recibido correctamente",
                            color = if (etiqueta1.isBlank())
                                Color.Gray
                            else
                                Color(0xFF168A45)
                        )

                        Button(
                            onClick = {

                                etiquetaSeleccionada = 1

                                if (permisoCamara) {
                                    mostrarCamara = true
                                } else {
                                    permisoLauncher.launch(
                                        Manifest.permission.CAMERA
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ESCANEAR ETIQUETA 1")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(15.dp))

                // ETIQUETA 2
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            "ETIQUETA 2",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            if (etiqueta2.isBlank())
                                "Sin lectura"
                            else
                                "Código recibido correctamente",
                            color = if (etiqueta2.isBlank())
                                Color.Gray
                            else
                                Color(0xFF168A45)
                        )

                        Button(
                            onClick = {

                                etiquetaSeleccionada = 2

                                if (permisoCamara) {
                                    mostrarCamara = true
                                } else {
                                    permisoLauncher.launch(
                                        Manifest.permission.CAMERA
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("ESCANEAR ETIQUETA 2")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // RESULTADO
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = colorResultado.copy(alpha = 0.10f)

                    )

                ) {

                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {

                        Text(
                            resultado,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            color = colorResultado
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            detalle,
                            color = colorResultado
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    "CAMPOS DE COMPARACIÓN",
                    fontWeight = FontWeight.Bold
                )

                Text(
                    "Posición 3: Código de producto\nPosición 4: Cantidad",
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(15.dp))

                // LIMPIAR
                OutlinedButton(
                    onClick = {
                        etiqueta1 = ""
                        etiqueta2 = ""

                        resultado = "ESPERANDO ETIQUETAS"
                        detalle = "Escanea las dos etiquetas para comenzar."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("LIMPIAR Y COMENZAR NUEVO")
                }

                Spacer(modifier = Modifier.height(15.dp))

                PieDePagina()
            }
        }
    }
}

@Composable
fun PieDePagina() {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {

        Image(
            painter = painterResource(
                id = R.drawable.logo_empresa
            ),
            contentDescription = "Luis Enrique Santiago Pérez",
            modifier = Modifier.size(48.dp),
            contentScale = ContentScale.Fit
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            horizontalAlignment = Alignment.Start
        ) {

            Text(
                text = "Desarrollado por:",
                fontSize = 9.sp,
                color = Color.Gray
            )

            Text(
                text = "Groupe Plastivaloire-Puebla",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Luis Enrique Santiago Pérez",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// --------------------------------------------------
// ESCÁNER QR Y DATA MATRIX
// --------------------------------------------------

fun reproducirSonido(
    context: android.content.Context,
    recurso: Int
) {
    val reproductor = MediaPlayer.create(context, recurso)

    reproductor?.setOnCompletionListener {
        it.release()
    }

    reproductor?.start()
}

@Composable
fun QRScanner(
    onQrCodeDetected: (String) -> Unit,
    onClose: () -> Unit
) {

    val context = LocalContext.current
    val activity = context as? LifecycleOwner

    val options = remember {
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX
            )
            .build()
    }

    val scanner = remember {
        BarcodeScanning.getClient(options)
    }

    val executor = remember {
        Executors.newSingleThreadExecutor()
    }

    val detectado = remember {
        AtomicBoolean(false)
    }

    var estado by remember {
        mutableStateOf("Iniciando cámara...")
    }

    DisposableEffect(Unit) {

        onDispose {
            executor.shutdown()
            scanner.close()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Text(
            "ESCANEAR CÓDIGO QR / DATA MATRIX",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text("Coloca el código frente a la cámara.")

        Spacer(modifier = Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFE8F1FA)
            )
        ) {

            Text(
                text = estado,
                modifier = Modifier.padding(12.dp),
                color = Color.DarkGray
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),

            factory = { ctx ->

                val previewView = PreviewView(ctx)

                val cameraProviderFuture =
                    ProcessCameraProvider.getInstance(ctx)

                cameraProviderFuture.addListener({

                    try {

                        val cameraProvider =
                            cameraProviderFuture.get()

                        val preview = Preview.Builder()
                            .build()
                            .also {
                                it.surfaceProvider =
                                    previewView.surfaceProvider
                            }

                        val resolutionSelector = ResolutionSelector.Builder()
                            .setResolutionStrategy(
                                ResolutionStrategy(
                                    Size(1280, 720),
                                    ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                )
                            )
                            .build()

                        val imageAnalysis =
                            ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(
                                    ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                                )
                                .build()

                        imageAnalysis.setAnalyzer(executor) { imageProxy ->

                            val mediaImage = imageProxy.image

                            if (mediaImage == null || detectado.get()) {

                                imageProxy.close()

                            } else {

                                val image = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )

                                scanner.process(image)

                                    .addOnSuccessListener { barcodes ->

                                        if (barcodes.isEmpty()) {

                                            ContextCompat.getMainExecutor(ctx).execute {
                                                estado = "BUSCANDO QR O DATA MATRIX..."
                                            }

                                        } else {

                                            val codigoDetectado =
                                                barcodes.firstOrNull {
                                                    it.format == Barcode.FORMAT_QR_CODE ||
                                                            it.format == Barcode.FORMAT_DATA_MATRIX
                                                }

                                            if (codigoDetectado != null) {

                                                val valor =
                                                    codigoDetectado.rawValue
                                                        ?: codigoDetectado.displayValue

                                                if (
                                                    valor != null &&
                                                    detectado.compareAndSet(false, true)
                                                ) {

                                                    val tipo = when (
                                                        codigoDetectado.format
                                                    ) {

                                                        Barcode.FORMAT_QR_CODE ->
                                                            "QR CODE"

                                                        Barcode.FORMAT_DATA_MATRIX ->
                                                            "DATA MATRIX"

                                                        else -> "OTRO"
                                                    }

                                                    ContextCompat.getMainExecutor(ctx).execute {

                                                        estado = "DETECTADO: $tipo"

                                                        onQrCodeDetected(valor)
                                                    }
                                                }

                                            } else {

                                                ContextCompat.getMainExecutor(ctx).execute {
                                                    estado =
                                                        "Código detectado, pero no es QR ni DATA MATRIX."
                                                }
                                            }
                                        }
                                    }

                                    .addOnFailureListener { error ->

                                        ContextCompat.getMainExecutor(ctx)
                                            .execute {

                                                estado =
                                                    "Error de lectura: ${error.localizedMessage}"
                                            }
                                    }

                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            }
                        }

                        if (activity != null) {

                            cameraProvider.unbindAll()

                            cameraProvider.bindToLifecycle(
                                activity,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )

                            ContextCompat.getMainExecutor(ctx).execute {
                                estado =
                                    "CÁMARA ACTIVA - BUSCANDO QR O DATA MATRIX..."
                            }

                        } else {

                            estado = "No se encontró la actividad de cámara."
                        }

                    } catch (e: Exception) {

                        estado = "Error al iniciar cámara: ${e.message}"
                    }

                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("CANCELAR")
        }
    }
}