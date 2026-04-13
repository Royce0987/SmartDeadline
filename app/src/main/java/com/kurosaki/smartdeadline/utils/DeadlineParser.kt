package com.kurosaki.smartdeadline.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DeadlineParser {

    /**
     * Extracts a probable Task Title and Due Date from a raw transcript/OCR string.
     * Returns a Pair of (TaskTitle, DueDateString).
     */
    fun parse(rawText: String): Pair<String, String> {
        val lowerText = rawText.lowercase().trim()
        
        var title = rawText
        var dateStr = ""
        
        // Match explicit typical date formats first (e.g. 10/12/2026 or 10-12)
        val dateRegex = Regex("""\b(\d{1,2}[/-]\d{1,2}(?:[/-]\d{2,4})?)\b""")
        val dateMatch = dateRegex.find(lowerText)
        
        if (dateMatch != null) {
            dateStr = dateMatch.value
            title = rawText.replace(dateMatch.value, "", ignoreCase = true)
            title = title.replace("due on", "", ignoreCase = true)
                .replace("due by", "", ignoreCase = true)
                .replace("due", "", ignoreCase = true).trim()
        } else {
            // Check for keyword "tomorrow"
            if (lowerText.contains("tomorrow")) {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                dateStr = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(calendar.time)
                title = rawText.replace("tomorrow", "", ignoreCase = true)
                    .replace("due", "", ignoreCase = true).trim()
            } else if (lowerText.contains("today")) {
                val calendar = Calendar.getInstance()
                dateStr = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(calendar.time)
                title = rawText.replace("today", "", ignoreCase = true)
                    .replace("due", "", ignoreCase = true).trim()
            } else if (lowerText.contains("next week")) {
                val calendar = Calendar.getInstance()
                calendar.add(Calendar.DAY_OF_YEAR, 7)
                dateStr = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(calendar.time)
                title = rawText.replace("next week", "", ignoreCase = true)
                    .replace("due", "", ignoreCase = true).trim()
            } else if (lowerText.contains("due")) {
                // E.g. "Math assignment due Friday"
                val split = rawText.split(Regex("(?i)\\bdue\\b"))
                if (split.size > 1) {
                    title = split[0].trim()
                    dateStr = split[1].trim()
                    // Remove "on" or "by" from start of datestr
                    dateStr = dateStr.replace(Regex("^(?i)(on|by)\\s+"), "").trim()
                }
            }
        }
        
        // Clean up title and remove trailing punctuation that might have been left
        title = title.replace(Regex("\\s+"), " ").trim()
        if (title.isBlank()) {
            title = "Task from Scan/Voice"
        }
        
        return Pair(title, dateStr)
    }
}
