package com.example.myapplication

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

// 检查任务数据类
// Android 官方模拟器中的 10.0.2.2 指向教师电脑的回环地址
private const val BASE_URL = "http://10.0.2.2:8765"

// OkHttp 客户端配置
private val client = OkHttpClient.Builder()
    .connectTimeout(5, TimeUnit.SECONDS)
    .readTimeout(15, TimeUnit.SECONDS)
    .build()




// 加载巡检任务
suspend fun loadInspectionTasks(
    room: String,
    scenario: DemoScenario,
    requestKey: String
): List<InspectionTask> = withContext(Dispatchers.IO) {

    // 构建请求 URL
    val url = "$BASE_URL/api/tasks".toHttpUrl().newBuilder()
        .addQueryParameter("room", room)
        .addQueryParameter("scenario", scenario.value)
        .addQueryParameter("key", requestKey)
        .build()

    // 发送 HTTP 请求并获取响应正文
    val body = awaitBody(Request.Builder().url(url).build())

    // 将响应正文解析为 JSONObject
    val root = JSONObject(body)

    // 检查服务器返回的实验室是否与请求一致
    check(root.getString("room") == room) {
        "响应实验室与请求不一致"
    }

    // 获取 tasks JSON 数组
    val array = root.getJSONArray("tasks")

    // TODO 1：遍历 JSON 数组，将四个字段映射为 InspectionTask
    val tasks = List(array.length()) { index ->

        // 获取数组中当前索引对应的 JSON 对象
        val item = array.getJSONObject(index)

        // 读取 JSON 字段并构建 InspectionTask 对象
        InspectionTask(
            id = item.getString("id"),
            deviceName = item.getString("deviceName"),
            location = item.getString("location"),
            status = item.getString("status")
        )
    }

    // 返回任务列表
    tasks
}

// 教师提供的桥接代码：取消协程时，同时取消 OkHttp Call
private suspend fun awaitBody(request: Request): String =
    suspendCancellableCoroutine { continuation ->

        // 创建 HTTP 请求
        val call = client.newCall(request)

        // 协程取消时，同时取消 HTTP 请求
        continuation.invokeOnCancellation {
            call.cancel()
            Log.i("InspectionLab", "HTTP_CANCEL ${request.url}")
        }

        // 异步执行 HTTP 请求
        call.enqueue(object : Callback {

            // 请求失败时的处理
            override fun onFailure(call: Call, e: IOException) {
                if (continuation.isActive) {
                    continuation.resumeWithException(e)
                }
            }

            // 请求成功时的处理
            override fun onResponse(call: Call, response: Response) {
                try {
                    // 使用完响应后自动关闭
                    val body = response.use {
                        if (!it.isSuccessful) {
                            throw IOException("HTTP ${it.code}")
                        }

                        it.body?.string()
                            ?: throw IOException("响应正文为空")
                    }

                    // 返回响应正文
                    if (continuation.isActive) {
                        continuation.resume(body)
                    }

                } catch (e: Exception) {

                    // 发生异常时，将异常传递给协程
                    if (continuation.isActive) {
                        continuation.resumeWithException(e)
                    }
                }
            }
        })
    }