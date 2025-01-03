package com.pcm.tp.projet.data.table

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Saver pour la sauvegarde d'un type d'activité nullable
 */
val NullableActivityTypeSaver: Saver<ActivityType?, Any> = listSaver(
    save = { activityType ->
        if (activityType == null) emptyList() else listOf(activityType.id, activityType.name)
    },
    restore = { list ->
        if (list.isEmpty()) null else ActivityType(
            id = list[0] as Int,
            name = list[1] as String
        )
    }
)


/**
 * Représente une entité de type d'activité (ex : "repas", "promenade", "toiletteur", ...)
 * @property id Identifiant de l'activité
 * @property name Nom de l'activité
 */
@Entity
data class ActivityType(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)