
package com.example.rustvm

import org.json.JSONObject

data class VmState(
    val done: Boolean,
    val ip: Int,
    val stack: List<Double>,
    val output: List<String>,
    val trace: List<String>,
    val error: String?
)

object VmBridge {

    init {
        System.loadLibrary("rustvm")
    }

    external fun nativeExecute(
        bytecode: ByteArray,
        maxSteps: Int
    ): String

    fun execute(
        bytecode: ByteArray,
        maxSteps: Int = -1
    ): VmState {

        val json = JSONObject(
            nativeExecute(bytecode, maxSteps)
        )

        return VmState(
            done = json.optBoolean("done"),
            ip = json.optInt("ip"),

            stack = json.optJSONArray("stack")
                .toDoubleList(),

            output = json.optJSONArray("output")
                .toStringList(),

            trace = json.optJSONArray("trace")
                .toStringList(),

            error = if (json.isNull("error")) {
                null
            } else {
                json.optString("error")
            }
        )
    }

    private fun org.json.JSONArray?.toDoubleList(): List<Double> {
        if (this == null) return emptyList()

        return (0 until length()).map {
            getDouble(it)
        }
    }

    private fun org.json.JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()

        return (0 until length()).map {
            getString(it)
        }
    }
}
