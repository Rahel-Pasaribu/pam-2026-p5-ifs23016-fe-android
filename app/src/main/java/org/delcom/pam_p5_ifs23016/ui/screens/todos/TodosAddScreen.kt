package org.delcom.pam_p5_ifs23016.ui.screens.todos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import org.delcom.pam_p5_ifs23016.helper.AlertHelper
import org.delcom.pam_p5_ifs23016.helper.AlertState
import org.delcom.pam_p5_ifs23016.helper.AlertType
import org.delcom.pam_p5_ifs23016.helper.ConstHelper
import org.delcom.pam_p5_ifs23016.helper.RouteHelper
import org.delcom.pam_p5_ifs23016.helper.SuspendHelper
import org.delcom.pam_p5_ifs23016.helper.SuspendHelper.SnackBarType
import org.delcom.pam_p5_ifs23016.network.todos.data.ResponseTodoData
import org.delcom.pam_p5_ifs23016.ui.components.BottomNavComponent
import org.delcom.pam_p5_ifs23016.ui.components.LoadingUI
import org.delcom.pam_p5_ifs23016.ui.components.TopAppBarComponent
import org.delcom.pam_p5_ifs23016.ui.viewmodels.AuthUIState
import org.delcom.pam_p5_ifs23016.ui.viewmodels.AuthViewModel
import org.delcom.pam_p5_ifs23016.ui.viewmodels.TodoActionUIState
import org.delcom.pam_p5_ifs23016.ui.viewmodels.TodoViewModel

@Composable
fun TodosAddScreen(
    navController: NavHostController,
    snackbarHost: SnackbarHostState,
    authViewModel: AuthViewModel,
    todoViewModel: TodoViewModel
) {
    val uiStateAuth by authViewModel.uiState.collectAsState()
    val uiStateTodo by todoViewModel.uiState.collectAsState()

    var isLoading by remember { mutableStateOf(false) }
    var tmpTodo by remember { mutableStateOf<ResponseTodoData?>(null) }
    val authToken = remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if(uiStateAuth.auth !is AuthUIState.Success){
            RouteHelper.to(navController, ConstHelper.RouteNames.Home.path, true)
            return@LaunchedEffect
        }
        authToken.value = (uiStateAuth.auth as AuthUIState.Success).data.authToken
        uiStateTodo.todoAdd = TodoActionUIState.Loading
    }

    fun onSave(title: String, description: String, urgency: String) {
        if(authToken.value == null) return
        isLoading = true
        tmpTodo = ResponseTodoData(title = title, description = description, urgency = urgency.lowercase())
        todoViewModel.postTodo(authToken = authToken.value!!, title = title, description = description, urgency = urgency.lowercase())
    }

    LaunchedEffect(uiStateTodo.todoAdd) {
        when (val state = uiStateTodo.todoAdd) {
            is TodoActionUIState.Success -> {
                SuspendHelper.showSnackBar(snackbarHost, SnackBarType.SUCCESS, state.message)
                RouteHelper.to(navController, ConstHelper.RouteNames.Todos.path, true)
                isLoading = false
            }
            is TodoActionUIState.Error -> {
                SuspendHelper.showSnackBar(snackbarHost, SnackBarType.ERROR, state.message)
                isLoading = false
            }
            else -> {}
        }
    }

    if (isLoading) {
        LoadingUI()
        return
    }

    val gradientBrush = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.background
        )
    )

    Scaffold(
        bottomBar = { BottomNavComponent(navController = navController) }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().background(gradientBrush).padding(paddingValues)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TopAppBarComponent(
                    navController = navController,
                    title = "NEW MISSION",
                    showBackButton = true,
                )
                Box(modifier = Modifier.weight(1f)) {
                    TodosAddUI(tmpTodo = tmpTodo, onSave = ::onSave)
                }
            }
        }
    }
}

@Composable
fun TodosAddUI(tmpTodo: ResponseTodoData?, onSave: (String, String, String) -> Unit) {
    val alertState = remember { mutableStateOf(AlertState()) }
    var dataTitle by remember { mutableStateOf(tmpTodo?.title ?: "") }
    var dataDescription by remember { mutableStateOf(tmpTodo?.description ?: "") }
    var dataUrgency by remember { mutableStateOf(tmpTodo?.urgency ?: "Low") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Text(
            text = "MISSION PARAMETERS",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            letterSpacing = 2.sp
        )

        FuturisticTextField(
            value = dataTitle,
            onValueChange = { dataTitle = it },
            label = "MISSION TITLE"
        )

        Column {
            Text(
                text = "PRIORITY LEVEL",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Low", "Medium", "High").forEach { level ->
                    val color = when(level.lowercase()) {
                        "high" -> Color(0xFFFF5252)
                        "medium" -> Color(0xFFFFD600)
                        else -> Color(0xFF00E676)
                    }
                    val isSelected = dataUrgency.equals(level, ignoreCase = true)
                    
                    Surface(
                        onClick = { 
                            dataUrgency = level 
                        },
                        color = if (isSelected) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (isSelected) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = level,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        FuturisticTextField(
            value = dataDescription,
            onValueChange = { dataDescription = it },
            label = "MISSION BRIEFING",
            minLines = 5
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                if(dataTitle.isEmpty()) { AlertHelper.show(alertState, AlertType.ERROR, "TITLE REQUIRED"); return@Button }
                if(dataDescription.isEmpty()) { AlertHelper.show(alertState, AlertType.ERROR, "DESCRIPTION REQUIRED"); return@Button }
                onSave(dataTitle, dataDescription, dataUrgency)
            },
            modifier = Modifier.fillMaxWidth().height(56.dp).border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Save, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text("INITIALIZE MISSION", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        }
    }

    if (alertState.value.isVisible) {
        AlertDialog(
            onDismissRequest = { AlertHelper.dismiss(alertState) },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(alertState.value.type.title, color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(alertState.value.message, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                TextButton(onClick = { AlertHelper.dismiss(alertState) }) {
                    Text("UNDERSTOOD", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
}

@Composable
fun FuturisticTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    minLines: Int = 1
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
            ),
            shape = RoundedCornerShape(12.dp),
            minLines = minLines
        )
    }
}