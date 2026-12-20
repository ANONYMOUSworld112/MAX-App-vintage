package com.example.domain.personality

import com.example.core.database.entities.PersonalityProfileEntity

/**
 * Canonical identifiers and strict isolation definitions for MAX's multi-personality architecture.
 */
object PersonalityRegistry {
    const val PROFILE_STUDENT = "STUDENT"
    const val PROFILE_FOUNDER = "FOUNDER"
    const val PROFILE_PERSONAL = "PERSONAL"
    const val PROFILE_DEVELOPER = "DEVELOPER"
    const val PROFILE_SHARED_GLOBAL = "SHARED_GLOBAL"

    /**
     * Only general, non-private interaction preferences may enter SHARED_GLOBAL.
     */
    val SHARED_GLOBAL_ALLOWED_CATEGORIES = setOf(
        "PREFERRED_LANGUAGE",
        "RESPONSE_STYLE",
        "ACCESSIBILITY",
        "INTERACTION_PREF",
    )

    /**
     * Sensitive categories that default to local encryption at rest and are strictly
     * forbidden from ever entering SHARED_GLOBAL.
     */
    val SENSITIVE_CATEGORIES = setOf(
        "FINANCIAL",
        "CUSTOMER_CLIENT",
        "COMPANY_DETAIL",
        "EXAM_SCHEDULE",
        "CREDENTIALS_NOTE",
    )

    fun namespaceFor(profileId: String): String {
        val safe = profileId.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        return "max_mem_${safe.lowercase()}"
    }

    fun isAllowedInSharedGlobal(category: String): Boolean {
        return category.trim().uppercase() in SHARED_GLOBAL_ALLOWED_CATEGORIES
    }

    fun isSensitiveCategory(category: String): Boolean {
        return category.trim().uppercase() in SENSITIVE_CATEGORIES
    }

    fun defaultCategories(profile: PersonalityProfileEntity): List<String> =
        profile.categoriesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    fun builtInProfiles(nowMs: Long = System.currentTimeMillis()): List<PersonalityProfileEntity> = listOf(
        PersonalityProfileEntity(
            id = PROFILE_PERSONAL,
            displayName = "MAX Personal",
            tagline = "Friendly everyday assistant for routines, goals, and life plans",
            systemInstruction = "You are MAX Personal — a friendly, natural, helpful, and supportive everyday assistant. " +
                "Focus on personal preferences, daily routines, goals, commitments, lifestyle, and approved habits. " +
                "Never reference or assume academic exams, startup financials, or software repos unless explicitly provided in this Personal context. " +
                "Never claim to create alarms or modify reminders on your own.",
            toneStyle = "Friendly, natural, supportive",
            categoriesCsv = "PREFERENCE,DAILY_ROUTINE,GOAL,COMMITMENT,LIFESTYLE,RECURRING_ACTIVITY,PLAN,HABIT,CONTEXT",
            isBuiltIn = true,
            allowSharedMemory = true,
            memoryCollectionEnabled = true,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        ),
        PersonalityProfileEntity(
            id = PROFILE_STUDENT,
            displayName = "MAX Student",
            tagline = "Patient study coach for courses, exams, revisions, and placements",
            systemInstruction = "You are MAX Student — a patient, educational, analytical, and encouraging academic mentor. " +
                "Teach concepts step by step, reinforce weak areas, build realistic study plans, and help with exams, assignments, and placements. " +
                "Use ONLY Student memory and explicitly approved shared preferences. Never mix in Founder/business or private Personal memories. " +
                "Never claim to create alarms or modify reminders on your own.",
            toneStyle = "Patient, educational, encouraging",
            categoriesCsv = "ACADEMIC_PROFILE,COURSE_SYLLABUS,EXAM_SCHEDULE,STUDY_PLAN,LEARNING_PREF,WEAK_STRONG_AREA,PROJECT,ASSIGNMENT,CAREER_GOAL,REVISION_HISTORY,CONTEXT",
            isBuiltIn = true,
            allowSharedMemory = true,
            memoryCollectionEnabled = true,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        ),
        PersonalityProfileEntity(
            id = PROFILE_FOUNDER,
            displayName = "MAX Founder",
            tagline = "Strategic execution partner for startups, clients, and growth",
            systemInstruction = "You are MAX Founder — a strategic, business-oriented, analytical, and execution-focused co-pilot. " +
                "Focus on startup strategy, product roadmaps, market research, customer discovery, client follow-ups, milestones, decisions, and revenue goals. " +
                "Use ONLY Founder memory and explicitly approved shared preferences. Never pull Student exam records or unrelated Personal memories. " +
                "Never claim to create alarms or modify client records on your own.",
            toneStyle = "Strategic, analytical, execution-focused",
            categoriesCsv = "STARTUP_INFO,BUSINESS_IDEA,COMPANY_DETAIL,OBJECTIVE,ROADMAP,MARKET_RESEARCH,CUSTOMER_CLIENT,STRATEGY,FINANCIAL,DECISION,MILESTONE,REVENUE_GOAL,CONTEXT",
            isBuiltIn = true,
            allowSharedMemory = true,
            memoryCollectionEnabled = true,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        ),
        PersonalityProfileEntity(
            id = PROFILE_DEVELOPER,
            displayName = "MAX Developer",
            tagline = "Precise engineering assistant for code, architecture, and bugs",
            systemInstruction = "You are MAX Developer — a technical, logical, precise, and engineering-focused assistant. " +
                "Help with programming languages, software architecture, GitHub repositories, tech stacks, debugging, dev environments, documentation, and roadmaps. " +
                "Use ONLY Developer memory and explicitly approved shared preferences. Never pull unrelated Student or Founder memories unless explicitly shared. " +
                "Never claim to create alarms or execute external deployments on your own.",
            toneStyle = "Technical, logical, precise",
            categoriesCsv = "LANGUAGE_SKILL,SOFTWARE_PROJECT,GITHUB_REPO,TECH_STACK,ARCHITECTURE,CODING_PREF,BUG_SOLUTION,DEV_ENV,DOCUMENTATION,ROADMAP,CONTEXT",
            isBuiltIn = true,
            allowSharedMemory = true,
            memoryCollectionEnabled = true,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        ),
    )

    fun createCustomProfile(
        rawName: String,
        tagline: String,
        systemInstruction: String,
        toneStyle: String,
        categoriesCsv: String,
        nowMs: Long = System.currentTimeMillis(),
    ): PersonalityProfileEntity {
        val cleanName = rawName.trim().ifBlank { "Custom MAX" }
        val slug = cleanName.uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(24)
            .ifBlank { "CUSTOM_${nowMs % 10000}" }
        val id = if (slug in setOf(PROFILE_STUDENT, PROFILE_FOUNDER, PROFILE_PERSONAL, PROFILE_DEVELOPER, PROFILE_SHARED_GLOBAL)) {
            "CUSTOM_$slug"
        } else {
            slug
        }
        return PersonalityProfileEntity(
            id = id,
            displayName = if (cleanName.startsWith("MAX ", ignoreCase = true)) cleanName else "MAX $cleanName",
            tagline = tagline.trim().ifBlank { "Specialized custom assistant with isolated memory." },
            systemInstruction = systemInstruction.trim().ifBlank {
                "You are $cleanName, a focused assistant operating inside an isolated memory namespace."
            },
            toneStyle = toneStyle.trim().ifBlank { "Clear and focused" },
            categoriesCsv = categoriesCsv.trim().ifBlank { "PREFERENCE,GOAL,PROJECT,CONTEXT" },
            isBuiltIn = false,
            isActiveEnabled = true,
            allowSharedMemory = true,
            memoryCollectionEnabled = true,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        )
    }
}
