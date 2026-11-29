
package com.example.rustvm

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DarkBackground = Color(0xFF101827)
private val PanelColor = Color(0xFF202C40)
private val AccentColor = Color(0xFF65E6B3)

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentColor,
                    background = DarkBackground,
                    surface = PanelColor
                )
            ) {
                VmPlayground()
            }
        }
    }
}

@Composable
fun VmPlayground() {

    val sampleProgram = listOf(
        0, 10,
        0, 20,
        1,
        0, 5,
        2,
        3,
        4
    )

    var bytecodeText by remember {
        mutableStateOf(sampleProgram.joinToString(", "))
    }

    var state by remember {
        mutableStateOf<VmState?>(null)
    }

    var stepCount by remember {
        mutableIntStateOf(0)
    }

    var inputError by remember {
        mutableStateOf<String?>(null)
    }

    fun parseBytecode(): ByteArray? {
        return try {
            val values = bytecodeText
                .split(",")
                .map { it.trim().toInt() }

            require(values.isNotEmpty()) {
                "Bytecode cannot be empty"
            }

            require(values.all { it in 0..255 }) {
                "Each byte must be between 0 and 255"
            }

            values.map { it.toByte() }.toByteArray()

        } catch (e: Exception) {
            inputError = e.message ?: "Invalid bytecode"
            null
        }
    }

    fun execute(maxSteps: Int) {

        inputError = null

        val bytes = parseBytecode() ?: return

        try {
            state = VmBridge.execute(bytes, maxSteps)

            stepCount = if (maxSteps == -1) {
                state?.trace?.size ?: 0
            } else {
                maxSteps
            }

        } catch (e: Exception) {
            inputError = e.message ?: "Execution failed"
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = DarkBackground
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // HEADER

            Column {
                Text(
                    "Rust VM Lab",
                    fontSize = 28.sp,
                    color = Color.White
                )

                Text(
                    "Stack-Based Virtual Machine",
                    color = Color.LightGray
                )
            }

            // BYTECODE EDITOR

            SectionCard("BYTECODE PROGRAM") {

                OutlinedTextField(
                    value = bytecodeText,
                    onValueChange = {
                        bytecodeText = it
                        state = null
                        stepCount = 0
                        inputError = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    label = {
                        Text("Enter bytecode")
                    },
                    placeholder = {
                        Text("0, 10, 0, 20, 1, 3, 4")
                    }
                )

                Text(
                    "0 = CONSTANT   1 = ADD   2 = SUBTRACT",
                    fontSize = 11.sp,
                    color = Color.LightGray
                )

                Text(
                    "3 = PRINT   4 = RETURN",
                    fontSize = 11.sp,
                    color = Color.LightGray
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Button(
                        onClick = {
                            execute(-1)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("RUN")
                    }

                    OutlinedButton(
                        onClick = {
                            execute(stepCount + 1)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("STEP")
                    }

                    OutlinedButton(
                        onClick = {
                            state = null
                            stepCount = 0
                            inputError = null
                        }
                    ) {
                        Text("RESET")
                    }
                }
            }

            // VM STATUS

            SectionCard("VM STATUS") {

                val current = state

                StatusRow(
                    "Instruction Pointer",
                    current?.ip?.toString() ?: "0"
                )

                StatusRow(
                    "Stack Size",
                    current?.stack?.size?.toString() ?: "0"
                )

                StatusRow(
                    "Execution",
                    when {
                        current == null -> "Ready"
                        current.error != null -> "Error"
                        current.done -> "Completed"
                        else -> "Running"
                    }
                )
            }

            // OPERAND STACK

            SectionCard("OPERAND STACK") {

                val stack = state?.stack ?: emptyList()

                if (stack.isEmpty()) {

                    Text(
                        "Stack is empty",
                        color = Color.LightGray
                    )

                } else {

                    stack.forEachIndexed { index, value ->

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(
                                    Color(0xFF174C40),
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(12.dp),

                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {

                            Text(
                                "[$index]",
                                color = Color.White
                            )

                            Text(
                                value.toString(),
                                color = AccentColor
                            )
                        }
                    }

                    Text(
                        "TOP OF STACK ↑",
                        color = AccentColor,
                        fontSize = 11.sp
                    )
                }
            }

            // OUTPUT

            SectionCard("EXECUTION OUTPUT") {

                val output = state?.output ?: emptyList()

                if (output.isEmpty()) {
                    Text(
                        "No output yet",
                        color = Color.LightGray
                    )
                }

                output.forEach {
                    Text(
                        "> $it",
                        color = AccentColor
                    )
                }
            }

            // EXECUTION TRACE

            SectionCard("EXECUTION TRACE") {

                val trace = state?.trace ?: emptyList()

                if (trace.isEmpty()) {

                    Text(
                        "No instructions executed",
                        color = Color.LightGray
                    )

                }

                trace.forEachIndexed { index, instruction ->

                    Text(
                        "$index  $instruction",
                        color = Color(0xFF8CC8FF),
                        fontSize = 13.sp
                    )
                }
            }

            // ERRORS

            val error = state?.error ?: inputError

            if (error != null) {

                SectionCard("VM ERROR") {

                    Text(
                        error,
                        color = Color(0xFFFF7777)
                    )
                }
            }

            Text(
                "Rust Engine · JNI · Jetpack Compose",
                modifier = Modifier.align(
                    Alignment.CenterHorizontally
                ),
                color = Color.Gray,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(
            containerColor = PanelColor
        ),

        shape = RoundedCornerShape(12.dp)
    ) {

        Column(
            modifier = Modifier.padding(14.dp),

            verticalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {

            Text(
                title,
                color = AccentColor,
                fontSize = 13.sp
            )

            content()
        }
    }
}

@Composable
fun StatusRow(
    label: String,
    value: String
) {

    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
            Arrangement.SpaceBetween,

        verticalAlignment =
            Alignment.CenterVertically
    ) {

        Text(
            label,
            color = Color.LightGray
        )

        Text(
            value,
            color = Color.White
        )
    }
}
