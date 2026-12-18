package com.example.food.core

enum class DropOffGroup {
    MALE_DORM, FEMALE_DORM, GATE, OTHER
}

data class DropOffPoint(
    val key: String,
    val displayName: String,
    val group: DropOffGroup,
    val groupLabel: String
)

object DropOffPoints {
    val list = listOf(
        DropOffPoint("male_block_1", "Male dorm, Block 1 gate", DropOffGroup.MALE_DORM, "Male dorm"),
        DropOffPoint("male_block_2", "Male dorm, Block 2 gate", DropOffGroup.MALE_DORM, "Male dorm"),
        DropOffPoint("female_block_1", "Female dorm, Block 1 gate", DropOffGroup.FEMALE_DORM, "Female dorm (Delivered by a female student)"),
        DropOffPoint("female_block_2", "Female dorm, Block 2 gate", DropOffGroup.FEMALE_DORM, "Female dorm (Delivered by a female student)"),
        DropOffPoint("main_gate", "Main gate", DropOffGroup.GATE, "Gates"),
        DropOffPoint("library", "Library", DropOffGroup.OTHER, "Other places"),
        DropOffPoint("cafeteria", "Cafeteria", DropOffGroup.OTHER, "Other places")
    )

    val allowedKeys = list.map { it.key }.toSet()

    fun displayNameForKey(key: String): String =
        list.firstOrNull { it.key == key }?.displayName ?: key

    fun isValid(key: String, group: String): Boolean {
        val match = list.find { it.key == key }
        return match != null && match.group.name == group
    }
}
