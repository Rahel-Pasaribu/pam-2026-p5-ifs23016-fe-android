package org.delcom.pam_p5_ifs23016.network.todos.data

import com.google.gson.annotations.SerializedName

data class RequestTodo (
    val title: String,
    val description: String,
    @SerializedName("is_done")
    val isDone: Boolean = false,
    val urgency: String = "low"
)