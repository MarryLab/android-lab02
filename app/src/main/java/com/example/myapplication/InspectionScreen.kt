package com.example.myapplication

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

// 教师参考标识；学生须修改三个常量，验收码由教师当堂公布。
private const val INSPECTOR_NAME = "赵要辉"
private const val STUDENT_SUFFIX = "2050"
private const val CHECK_CODE = "辉哥防伪~~"

@Composable
fun InspectionHome(onEnter: () -> Unit) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("校园巡检", style = MaterialTheme.typography.headlineMedium)
            Text("实验四 · Compose与网络进阶")
            Text("从网络JSON到任务列表，观察加载、空数据、错误与取消。")
            Button(onClick = onEnter, modifier = Modifier.testTag("enter")) { Text("进入任务页") }
        }
    }
}


@Composable
fun InspectionScreen(controller: InspectionController, onBack: () -> Unit) {
    val state = controller.state
    val loading = state.phase == LoadPhase.LOADING

    // 控制是否只显示待巡检任务
    var pendingOnly by remember {
        mutableStateOf(false)
    }

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            // 顶部标题和返回按钮
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "巡检任务",
                    style = MaterialTheme.typography.headlineSmall
                )

                TextButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back")
                ) {
                    Text("返回首页")
                }
            }

            Text(
                "巡检员：$INSPECTOR_NAME · 学号尾号：$STUDENT_SUFFIX",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("identity")
            )

            Text(
                "课堂验收码：$CHECK_CODE",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.testTag("checkCode")
            )

            // 教室选择
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("A203", "A204").forEach { room ->
                    FilterChip(
                        selected = controller.room == room,
                        enabled = !loading,
                        onClick = {
                            controller.selectRoom(room)
                        },
                        label = {
                            Text(room)
                        },
                        modifier = Modifier.testTag("room_$room")
                    )
                }
            }

            // 教学测试场景
            Text(
                "教学测试场景",
                style = MaterialTheme.typography.labelMedium
            )

            DemoScenario.entries.chunked(3).forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEach { scenario ->
                        FilterChip(
                            selected = controller.scenario == scenario,
                            enabled = !loading,
                            onClick = {
                                controller.selectScenario(scenario)
                            },
                            label = {
                                Text(scenario.label)
                            },
                            modifier = Modifier.testTag(
                                "scenario_${scenario.value}"
                            )
                        )
                    }
                }
            }

            // 加载和取消按钮
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !loading,
                    onClick = {
                        controller.load()
                    },
                    modifier = Modifier.testTag("load")
                ) {
                    Text("加载 ${controller.room}")
                }

                if (loading) {
                    OutlinedButton(
                        onClick = {
                            controller.cancel()
                        },
                        modifier = Modifier.testTag("cancel")
                    ) {
                        Text("取消请求")
                    }
                }
            }

            HorizontalDivider()

            // 根据不同状态显示界面
            when (state.phase) {

                LoadPhase.INITIAL -> {
                    Text(
                        state.message.ifEmpty {
                            "请选择实验室并加载任务"
                        },
                        modifier = Modifier.testTag("initial")
                    )
                }

                LoadPhase.LOADING -> {
                    LinearProgressIndicator(
                        Modifier
                            .fillMaxWidth()
                            .testTag("loading")
                    )

                    Text("正在加载 ${controller.room}，请稍候…")
                }

                LoadPhase.EMPTY -> {
                    Text(
                        "${controller.room} 暂无巡检任务",
                        modifier = Modifier.testTag("empty")
                    )
                }

                LoadPhase.ERROR -> {
                    Text(
                        "加载失败：${state.message}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("error")
                    )

                    OutlinedButton(
                        onClick = {
                            controller.load(retry = true)
                        },
                        modifier = Modifier.testTag("retry")
                    ) {
                        Text("重试")
                    }
                }

                LoadPhase.SUCCESS -> {

                    // TODO 3：统计已完成任务数量
                    val done = state.tasks.count {
                        it.status == "已完成"
                    }

                    // 统计待巡检数量
                    val pending = state.tasks.size - done

                    Text(
                        "${controller.room} · 共${state.tasks.size}项 · " +
                                "待巡检${pending}项 · 已完成${done}项",
                        modifier = Modifier.testTag("summary"),
                        style = MaterialTheme.typography.titleSmall
                    )

                    // TODO 6：全部 / 仅看待巡检
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !pendingOnly,
                            onClick = {
                                pendingOnly = false
                            },
                            label = {
                                Text("全部")
                            }
                        )

                        FilterChip(
                            selected = pendingOnly,
                            onClick = {
                                pendingOnly = true
                            },
                            label = {
                                Text("仅看待巡检")
                            }
                        )
                    }

                    // 根据筛选条件得到可见任务列表
                    val visibleTasks = if (pendingOnly) {
                        state.tasks.filter {
                            it.status == "待巡检"
                        }
                    } else {
                        state.tasks
                    }

                    // 显示当前列表数量
                    Text(
                        "当前显示 ${visibleTasks.size} 项",
                        style = MaterialTheme.typography.bodySmall
                    )

                    // TODO 4：使用 LazyColumn 展示任务
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("taskList"),
                        userScrollEnabled = true,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        items(
                            items = visibleTasks,
                            key = { task -> task.id }
                        ) { task ->
                            InspectionTaskCard(task)
                        }
                    }
                }
            }
        }
    }
}



@Composable
fun InspectionTaskCard(task: InspectionTask) {
    Card(
        Modifier
            .fillMaxWidth()
            .testTag("task_${task.id}")
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {

            // 第一行：设备名称和任务状态
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {

                // 设备名称占据剩余空间
                Text(
                    text = task.deviceName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )

                // 任务状态保留自己的显示空间
                Text(
                    text = task.status,
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // 第二行：任务编号
            Text(
                text = "任务编号：${task.id}",
                style = MaterialTheme.typography.bodySmall
            )

            // 第三行：设备位置
            Text(
                text = "位置：${task.location}",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

