package tw.edu.pu.csim.luuu0777.s1140341

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.vision.digitalink.DigitalInkRecognition
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModel
import com.google.mlkit.vision.digitalink.DigitalInkRecognitionModelIdentifier
import com.google.mlkit.vision.digitalink.DigitalInkRecognizerOptions
import com.google.mlkit.vision.digitalink.Ink
import tw.edu.pu.csim.luuu0777.s1140341.ui.theme.S1140341Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            S1140341Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ExamScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun ExamScreen(modifier: Modifier = Modifier) {
    // 1. 動物圖片清單
    val animalImages = listOf(
        R.drawable.fish to "幸福魚 (fish)",
        R.drawable.sheep to "喜樂羊 (sheep)",
        R.drawable.dove to "平安鴿 (dove)"
    )
    var promptText by remember { mutableStateOf("上下捲動，點選動物") }
    var statusText by remember { mutableStateOf("請在畫布塗鴉，再按「辨識」") }

    // 畫布筆畫
    val paths = remember { mutableStateListOf<Path>() }
    var currentPath by remember { mutableStateOf(Path()) }
    var redrawTrigger by remember { mutableIntStateOf(0) }

    // 目前題目的英文答案
    var targetAnimal by remember { mutableStateOf("") }

    // ML Kit Digital Ink 筆畫容器
    var inkBuilder by remember { mutableStateOf(Ink.builder()) }
    var strokeBuilder by remember { mutableStateOf<Ink.Stroke.Builder?>(null) }

    // 初始化 zxx-Zsym-x-autodraw 辨識模型與辨識器
    val model = remember {
        val modelIdentifier =
            DigitalInkRecognitionModelIdentifier.fromLanguageTag("zxx-Zsym-x-autodraw")
        DigitalInkRecognitionModel.builder(modelIdentifier!!).build()
    }
    val recognizer = remember {
        DigitalInkRecognition.getClient(
            DigitalInkRecognizerOptions.builder(model).build()
        )
    }
    val remoteModelManager = remember { RemoteModelManager.getInstance() }

    // App 啟動時自動下載模型
    LaunchedEffect(Unit) {
        remoteModelManager.download(model, DownloadConditions.Builder().build())
            .addOnSuccessListener {
                // 模型下載完成
            }
            .addOnFailureListener {
                statusText = "模型下載失敗，請檢查網路"
            }
    }

    // 最外層使用 Row：分成「左欄」與「右欄」
    Row(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(12.dp)
    ) {
        // ================== 左側欄位 ==================
        Column(
            modifier = Modifier
                .weight(0.3f)
                .fillMaxHeight()
                .padding(end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "動物塗鴉 (黃詩媄)",
                fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = promptText,
                fontSize = 16.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 可上下捲動的動物圖片列表
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(animalImages) { (imageRes, animalName) ->
                    Image(
                        painter = painterResource(id = imageRes),
                        contentDescription = animalName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(150.dp)
                            .clickable {
                                promptText = "請畫出 $animalName"
                                targetAnimal = when {
                                    animalName.contains("fish") -> "fish"
                                    animalName.contains("sheep") -> "sheep"
                                    animalName.contains("dove") -> "dove"
                                    else -> ""
                                }
                            }
                    )
                }
            }
        }

        // ================== 右側欄位 ==================
        Column(
            modifier = Modifier
                .weight(0.7f)
                .fillMaxHeight()
        ) {
            // 上排：辨識按鈕、清除按鈕、提示文字
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = {
                    if (paths.isEmpty()) {
                        statusText = "請先塗鴉"
                    } else {
                        statusText = "辨識中..."
                        val ink = inkBuilder.build()
                        recognizer.recognize(ink)
                            .addOnSuccessListener { result ->
                                val recognizedText =
                                    result.candidates.firstOrNull()?.text ?: "無法辨識"
                                statusText =
                                    if (recognizedText.equals(targetAnimal, ignoreCase = true)) {
                                        "辨識結果: $recognizedText，答對了！"
                                    } else {
                                        "辨識結果: $recognizedText，與題目不符！"
                                    }
                            }
                            .addOnFailureListener {
                                statusText = "辨識失敗，請確認模型已下載"
                            }
                    }
                }) {
                    Text(text = "辨識", fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Button(onClick = {
                    paths.clear()
                    currentPath = Path()
                    inkBuilder = Ink.builder() // 清空 ML Kit 筆畫
                    redrawTrigger++
                    statusText = "請在畫布塗鴉，再按「辨識」"
                }) {
                    Text(text = "清除", fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = statusText,
                    fontSize = 16.sp
                )
            }

            // 下排：藍色邊框塗鴉畫布 (Canvas)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .border(BorderStroke(2.dp, Color.Blue))
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                statusText = "" // 開始塗鴉時隱藏提示文字
                                currentPath = Path().apply { moveTo(offset.x, offset.y) }
                                strokeBuilder = Ink.Stroke.builder().apply {
                                    addPoint(
                                        Ink.Point.create(
                                            offset.x,
                                            offset.y,
                                            System.currentTimeMillis()
                                        )
                                    )
                                }
                                redrawTrigger++
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                currentPath.lineTo(change.position.x, change.position.y)
                                strokeBuilder?.addPoint(
                                    Ink.Point.create(
                                        change.position.x,
                                        change.position.y,
                                        System.currentTimeMillis()
                                    )
                                )
                                redrawTrigger++
                            },
                            onDragEnd = {
                                paths.add(currentPath)
                                strokeBuilder?.let { inkBuilder.addStroke(it.build()) }
                                strokeBuilder = null
                                currentPath = Path()
                                redrawTrigger++
                            }
                        )
                    }
            ) {
                // 讀取計數器，確保每次拖曳都會重新繪製
                val trigger = redrawTrigger

                // 畫出已完成的所有筆畫
                paths.forEach { path ->
                    drawPath(
                        path = path,
                        color = Color.Black,
                        style = Stroke(
                            width = 8f,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 畫出正在畫的這一筆
                drawPath(
                    path = currentPath,
                    color = Color.Black,
                    style = Stroke(
                        width = 8f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}