package com.studiodroid.ide.build

import androidx.compose.runtime.Immutable
import com.studiodroid.ide.data.local.entity.DiagnosticEntity
import java.io.File
import java.util.zip.ZipInputStream

enum class LogSeverity {
    NORMAL,
    INFO,
    WARNING,
    ERROR,
}

@Immutable
data class ParsedLogLine(
    val text: String,
    val severity: LogSeverity,
)

data class ParsedBuildLogs(
    val lines: List<ParsedLogLine>,
    val diagnostics: List<DiagnosticEntity>,
)

object BuildLogParser {

    // Matches kotlinc: e: file:///.../app/src/main/java/.../MainActivity.kt:12:5 Unresolved reference
    private val kotlincRegex = Regex(
        """(?:^|\s)([ew]):\s+(?:file://)?[^\s]*?(app/[^\s:]+|src/[^\s:]+):(\d+):(\d+)\s+(.+)""",
    )

    // Matches javac / aapt2: .../app/src/main/java/.../MainActivity.java:14: error: ';' expected
    private val javacAaptRegex = Regex(
        """(?:^|\s)[^\s]*?(app/[^\s:]+|src/[^\s:]+):(\d+)(?::(\d+))?:\s*(error|warning):\s*(.+)""",
        RegexOption.IGNORE_CASE,
    )

    fun parseLogsZip(projectId: Long, zipFile: File): ParsedBuildLogs {
        val lines = mutableListOf<ParsedLogLine>()
        val diagnostics = mutableListOf<DiagnosticEntity>()
        val seenKeys = mutableSetOf<String>()

        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.endsWith(".txt")) {
                    val content = zis.bufferedReader().readText()
                    content.lineSequence().forEach { rawLine ->
                        val cleaned = stripTimestamp(rawLine)
                        val severity = classifyLine(cleaned)
                        if (lines.size < 1_500) {
                            lines += ParsedLogLine(cleaned, severity)
                        }

                        kotlincRegex.find(cleaned)?.let { m ->
                            val sev = if (m.groupValues[1] == "e") "ERROR" else "WARNING"
                            val path = m.groupValues[2]
                            val lineNum = m.groupValues[3].toIntOrNull() ?: 1
                            val colNum = m.groupValues[4].toIntOrNull() ?: 1
                            val msg = m.groupValues[5].trim()
                            val key = "$path:$lineNum:$colNum:$msg"
                            if (seenKeys.add(key)) {
                                diagnostics += DiagnosticEntity(
                                    projectId = projectId,
                                    relativePath = path,
                                    line = lineNum,
                                    column = colNum,
                                    severity = sev,
                                    source = "BUILD_LOG",
                                    message = msg,
                                )
                            }
                        } ?: javacAaptRegex.find(cleaned)?.let { m ->
                            val path = m.groupValues[1]
                            val lineNum = m.groupValues[2].toIntOrNull() ?: 1
                            val colNum = m.groupValues[3].toIntOrNull() ?: 1
                            val sev = if (m.groupValues[4].equals("error", ignoreCase = true)) "ERROR" else "WARNING"
                            val msg = m.groupValues[5].trim()
                            val key = "$path:$lineNum:$colNum:$msg"
                            if (seenKeys.add(key)) {
                                diagnostics += DiagnosticEntity(
                                    projectId = projectId,
                                    relativePath = path,
                                    line = lineNum,
                                    column = colNum,
                                    severity = sev,
                                    source = "BUILD_LOG",
                                    message = msg,
                                )
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        return ParsedBuildLogs(lines = lines, diagnostics = diagnostics)
    }

    private fun stripTimestamp(line: String): String {
        // GitHub Actions log lines start with ISO-8601 timestamp + space
        return if (line.length > 29 && line[4] == '-' && line[10] == 'T' && line[28] == ' ') {
            line.substring(29)
        } else {
            line
        }
    }

    private fun classifyLine(line: String): LogSeverity = when {
        line.contains("error:", ignoreCase = true) ||
            line.startsWith("e: ") ||
            line.contains("FAILURE:", ignoreCase = true) -> LogSeverity.ERROR
        line.contains("warning:", ignoreCase = true) ||
            line.startsWith("w: ") -> LogSeverity.WARNING
        line.startsWith("> Task ") || line.startsWith("BUILD SUCCESSFUL") -> LogSeverity.INFO
        else -> LogSeverity.NORMAL
    }
}
