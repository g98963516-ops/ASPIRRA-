package com.example.data.model

enum class Subject(val label: String, val shortCode: String) {
    PHYSICS("Physics", "PHY"),
    CHEMISTRY("Chemistry", "CHE"),
    MATHEMATICS("Mathematics", "MAT"),
    GENERAL("General", "GEN"),
}

enum class TaskKind(val label: String) {
    PLANNER("Study Plan"),
    HOMEWORK("Homework"),
    BACKLOG("Backlog"),
}

enum class TaskPriority(val label: String, val rank: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1),
}

enum class SyllabusStatus(val label: String) {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
}

enum class ErrorCategory(val label: String) {
    CONCEPTUAL("Conceptual Gap"),
    CALCULATION("Calculation Error"),
    SILLY("Silly Mistake"),
    REPEATED("Repeated Error"),
}

enum class ExamType(val label: String) {
    JEE_MAIN("JEE Main"),
    JEE_ADVANCED("JEE Advanced"),
    BOTH("Both (Main & Adv)"),
}

enum class StudentClass(val label: String) {
    CLASS_9("Class 9"),
    CLASS_10("Class 10"),
    CLASS_11("Class 11"),
    CLASS_12("Class 12"),
    DROPPER("Dropper"),
    OTHER("Other"),
}

enum class StudyMode(val label: String) {
    OFFLINE("Offline Coaching"),
    ONLINE("Online Coaching"),
    HYBRID("Hybrid"),
    SELF_STUDY("Self-Study"),
}

enum class InstituteOption(val label: String) {
    ALLEN("ALLEN"),
    AAKASH("Aakash"),
    PW("Physics Wallah"),
    UNACADEMY("Unacademy"),
    LOCAL("Local Institute"),
    OTHER("Other"),
    PRIVATE("Prefer not to say"),
}

enum class MoodType(val label: String, val score: Int) {
    STEADY("Steady", 5),
    FOCUSED("Focused", 4),
    NEUTRAL("Neutral", 3),
    TIRED("Tired", 2),
    OVERWHELMED("Overwhelmed", 1),
}

enum class SyncState(val label: String) {
    SYNCED("Synced"),
    OFFLINE_LOCAL("Local Workspace"),
    PENDING("Sync Pending"),
    SYNCING("Syncing…"),
    ERROR("Sync Issue"),
}

enum class GoalScope(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    LONG_TERM("Long-Term"),
}

enum class ResourceType(val label: String) {
    NOTE("Note"),
    FORMULA("Formula Sheet"),
    LINK("Resource Link"),
    REVISION_NOTE("Short Note"),
}
