package com.example.lifexp.data.model

/** XP reward per task priority. */
enum class Priority(val label: String, val xp: Int) {
    LOW("Low", 10),
    MEDIUM("Medium", 25),
    HIGH("High", 50)
}

enum class TaskCategory(val label: String) {
    PERSONAL("Personal"),
    WORK("Work"),
    LEARNING("Learning"),
    FITNESS("Fitness"),
    HEALTH("Health"),
    OTHER("Other")
}

enum class Recurrence(val label: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    MISSED
}
