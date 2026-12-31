package com.subham.pattadoc

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private val classifier by lazy {
        Classifier(assets.open("model.onnx").readBytes(), assets.open("labels.txt").bufferedReader().readLines().filter { it.isNotBlank() })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF2E7D32), secondary = Color(0xFF8D6E63))) {
                // Debug builds only: open a given photo straight away (used by the on-device screenshot test)
                val demo = if (BuildConfig.DEBUG) intent.getStringExtra("demo_path")?.let { Uri.fromFile(File(it)) } else null
                Surface(Modifier.fillMaxSize()) { Screen(::analyse, demo) }
            }
        }
    }

    /** Decode at a modest size (enough for a 224 px model), then classify off the main thread. */
    private suspend fun analyse(uri: Uri): Pair<Bitmap, Diagnosis> = withContext(Dispatchers.Default) {
        val bmp = if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { dec, info, _ ->
                val s = info.size
                val k = maxOf(1, minOf(s.width, s.height) / 512)
                dec.setTargetSize(s.width / k, s.height / k)
                dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val o = BitmapFactory.Options().apply { inSampleSize = 4 }
            contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, o)!! }
        }.copy(Bitmap.Config.ARGB_8888, false)
        val px = IntArray(bmp.width * bmp.height)
        bmp.getPixels(px, 0, bmp.width, 0, 0, bmp.width, bmp.height)
        bmp to classifier.classify(px, bmp.width, bmp.height)
    }
}

@Composable
fun Screen(analyse: suspend (Uri) -> Pair<Bitmap, Diagnosis>, initial: Uri? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<Pair<Bitmap, Diagnosis>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    fun run(uri: Uri) {
        busy = true; error = false
        scope.launch {
            result = runCatching { analyse(uri) }.getOrNull()
            error = result == null
            busy = false
        }
    }

    LaunchedEffect(initial) { initial?.let(::run) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) photoUri?.let(::run) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(::run) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.app_name), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.tagline), color = Color.Gray)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                val f = File(ctx.cacheDir, "photos").apply { mkdirs() }.let { File(it, "leaf.jpg") }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
                photoUri = uri
                camera.launch(uri)
            }, enabled = !busy) { Text(stringResource(R.string.take_photo)) }
            OutlinedButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !busy) {
                Text(stringResource(R.string.choose_photo))
            }
        }
        Text(stringResource(R.string.photo_tip), fontSize = 13.sp, color = Color.Gray)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (error) Text(stringResource(R.string.error), color = Color(0xFFC62828))
        result?.let { (bmp, d) -> ResultCard(bmp, d) }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.disclaimer), fontSize = 12.sp, color = Color.Gray)
    }
}

@Composable
fun ResultCard(bmp: Bitmap, d: Diagnosis) {
    val hindi = stringResource(R.string.lang) == "hi"
    val info = Diseases.info(d.best.label)
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
            if (!d.sure) {
                Text(stringResource(R.string.not_sure), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color(0xFFEF6C00))
                Text(stringResource(R.string.not_sure_body))
            } else {
                val crop = if (hindi) info.cropHi else info.crop
                val name = if (hindi) info.nameHi else info.name
                Text("$crop · $name", fontWeight = FontWeight.Bold, fontSize = 22.sp,
                    color = if (info.healthy) Color(0xFF2E7D32) else Color(0xFFC62828))
                Text(stringResource(R.string.confidence, (d.best.prob * 100).toInt()))
                Text(stringResource(adviceRes(info.advice)))
                if (!info.healthy) Text(stringResource(R.string.kisan), fontWeight = FontWeight.SemiBold)
            }
            Divider()
            Text(stringResource(R.string.other_guesses), fontSize = 13.sp, color = Color.Gray)
            d.top.drop(if (d.sure) 1 else 0).forEach { g ->
                val i = Diseases.info(g.label)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (hindi) "${i.cropHi} · ${i.nameHi}" else "${i.crop} · ${i.name}", Modifier.weight(1f))
                    Text("${(g.prob * 100).toInt()}%", color = Color.Gray)
                }
            }
        }
    }
}

fun adviceRes(a: Advice) = when (a) {
    Advice.HEALTHY -> R.string.advice_healthy
    Advice.FUNGAL -> R.string.advice_fungal
    Advice.BACTERIAL -> R.string.advice_bacterial
    Advice.VIRAL -> R.string.advice_viral
    Advice.MITES -> R.string.advice_mites
}
