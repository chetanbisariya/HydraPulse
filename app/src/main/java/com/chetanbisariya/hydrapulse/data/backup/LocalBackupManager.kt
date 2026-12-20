package com.chetanbisariya.hydrapulse.data.backup

import android.content.Context
import android.net.Uri
import com.chetanbisariya.hydrapulse.data.local.DailyGoalSnapshotEntity
import com.chetanbisariya.hydrapulse.data.local.WaterLogEntity
import com.chetanbisariya.hydrapulse.data.repository.HydrationRepository
import org.json.JSONArray
import org.json.JSONObject

/**
 * 100% local backup & export manager using Android Storage Access Framework (SAF).
 */
class LocalBackupManager(
    private val context: Context,
    private val repository: HydrationRepository
) {
    suspend fun exportToJson(uri: Uri): Result<Int> = runCatching {
        val logs = repository.getAllLogsForExport()
        val snapshots = repository.getAllSnapshotsForExport()

        val root = JSONObject().apply {
            put("app", "HydraPulse")
            put("schemaVersion", 1)
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("logs", JSONArray().apply {
                logs.forEach { log ->
                    put(JSONObject().apply {
                        put("timestampEpochMs", log.timestampEpochMs)
                        put("localDate", log.localDate)
                        put("beverageType", log.beverageType)
                        put("rawMl", log.rawMl)
                        put("effectiveMl", log.effectiveMl)
                        put("containerName", log.containerName)
                    })
                }
            })
            put("snapshots", JSONArray().apply {
                snapshots.forEach { snap ->
                    put(JSONObject().apply {
                        put("localDate", snap.localDate)
                        put("targetMl", snap.targetMl)
                        put("achievedMl", snap.achievedMl)
                        put("goalMet", snap.goalMet)
                    })
                }
            })
        }

        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(root.toString(2).toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")

        logs.size
    }

    suspend fun exportToCsv(uri: Uri): Result<Int> = runCatching {
        val logs = repository.getAllLogsForExport()
        val sb = StringBuilder()
        sb.appendLine("local_date,timestamp_epoch_ms,beverage_type,container_name,raw_ml,effective_ml")
        logs.forEach { log ->
            val safeContainer = log.containerName.replace("\"", "\"\"")
            sb.appendLine("${log.localDate},${log.timestampEpochMs},${log.beverageType},\"$safeContainer\",${log.rawMl},${log.effectiveMl}")
        }
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(sb.toString().toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")
        logs.size
    }

    suspend fun importFromJson(uri: Uri): Result<Int> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        } ?: error("Unable to open input stream")

        val root = JSONObject(text)
        val logsJson = root.optJSONArray("logs") ?: JSONArray()
        val snapsJson = root.optJSONArray("snapshots") ?: JSONArray()

        val logs = buildList {
            for (i in 0 until logsJson.length()) {
                val obj = logsJson.getJSONObject(i)
                add(
                    WaterLogEntity(
                        timestampEpochMs = obj.getLong("timestampEpochMs"),
                        localDate = obj.getString("localDate"),
                        beverageType = obj.optString("beverageType", "WATER"),
                        rawMl = obj.getInt("rawMl"),
                        effectiveMl = obj.getInt("effectiveMl"),
                        containerName = obj.optString("containerName", "Glass")
                    )
                )
            }
        }

        val snapshots = buildList {
            for (i in 0 until snapsJson.length()) {
                val obj = snapsJson.getJSONObject(i)
                add(
                    DailyGoalSnapshotEntity(
                        localDate = obj.getString("localDate"),
                        targetMl = obj.getInt("targetMl"),
                        achievedMl = obj.getInt("achievedMl"),
                        goalMet = obj.getBoolean("goalMet")
                    )
                )
            }
        }

        repository.importLogs(logs, snapshots)
        logs.size
    }
}
