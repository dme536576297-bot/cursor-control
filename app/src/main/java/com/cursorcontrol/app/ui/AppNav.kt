package com.cursorcontrol.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cursorcontrol.app.CursorControlApp
import com.cursorcontrol.app.ui.agents.AgentDetailScreen
import com.cursorcontrol.app.ui.agents.AgentDetailViewModel
import com.cursorcontrol.app.ui.agents.AgentListScreen
import com.cursorcontrol.app.ui.agents.AgentListViewModel
import com.cursorcontrol.app.ui.agents.CreateAgentScreen
import com.cursorcontrol.app.ui.agents.CreateAgentViewModel
import com.cursorcontrol.app.ui.auth.AuthScreen
import com.cursorcontrol.app.ui.auth.AuthViewModel

private object Routes {
    const val AUTH = "auth"
    const val AGENTS = "agents"
    const val CREATE = "create"
    const val DETAIL = "agent/{agentId}"

    fun detail(agentId: String) = "agent/$agentId"
}

@Composable
fun CursorControlRoot(app: CursorControlApp) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(app.apiKeyStore, app.apiClient),
    )
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(authState.isAuthenticated) {
        val current = navController.currentDestination?.route
        if (authState.isAuthenticated && current == Routes.AUTH) {
            navController.navigate(Routes.AGENTS) {
                popUpTo(Routes.AUTH) { inclusive = true }
            }
        } else if (!authState.isAuthenticated && current != Routes.AUTH) {
            navController.navigate(Routes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (authState.isAuthenticated) Routes.AGENTS else Routes.AUTH,
    ) {
        composable(Routes.AUTH) {
            AuthScreen(
                state = authState,
                onApiKeyChange = authViewModel::onApiKeyChange,
                onSignIn = authViewModel::signIn,
            )
        }

        composable(Routes.AGENTS) {
            val listViewModel: AgentListViewModel = viewModel(
                factory = AgentListViewModel.factory(app.apiClient),
            )
            val listState by listViewModel.uiState.collectAsStateWithLifecycle()
            AgentListScreen(
                state = listState,
                accountLabel = authState.signedInEmail,
                onRefresh = { listViewModel.refresh() },
                onOpenAgent = { id -> navController.navigate(Routes.detail(id)) },
                onCreate = { navController.navigate(Routes.CREATE) },
                onSignOut = {
                    authViewModel.signOut()
                },
            )
        }

        composable(Routes.CREATE) {
            val createViewModel: CreateAgentViewModel = viewModel(
                factory = CreateAgentViewModel.factory(app.apiClient),
            )
            val createState by createViewModel.uiState.collectAsStateWithLifecycle()
            CreateAgentScreen(
                state = createState,
                onUpdate = createViewModel::update,
                onSubmit = createViewModel::submit,
                onBack = { navController.popBackStack() },
                onCreated = { agentId ->
                    navController.navigate(Routes.detail(agentId)) {
                        popUpTo(Routes.AGENTS)
                    }
                },
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("agentId") { type = NavType.StringType }),
        ) { entry ->
            val agentId = entry.arguments?.getString("agentId").orEmpty()
            val detailViewModel: AgentDetailViewModel = viewModel(
                factory = AgentDetailViewModel.factory(agentId, app.apiClient),
            )
            val detailState by detailViewModel.uiState.collectAsStateWithLifecycle()
            AgentDetailScreen(
                state = detailState,
                onBack = { navController.popBackStack() },
                onDraftChange = detailViewModel::onDraftChange,
                onSend = detailViewModel::sendFollowUp,
                onCancel = detailViewModel::cancelActiveRun,
                onArchive = detailViewModel::archive,
                onReload = detailViewModel::reload,
            )
        }
    }
}
