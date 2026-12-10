package fr.notepro.app.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.notepro.app.AppViewModel
import fr.notepro.app.R
import fr.notepro.app.ui.admin.*
import fr.notepro.app.ui.screens.*
import fr.notepro.app.ui.theme.*
import kotlinx.coroutines.launch

class AppNav(val controller: NavHostController, val openDrawer: () -> Unit) {
    /** Navigation vers une rubrique principale (depuis le menu). */
    fun goTop(route: String) {
        controller.navigate(route) {
            popUpTo("home") { inclusive = route == "home" }
            launchSingleTop = true
        }
    }
    fun push(route: String) = controller.navigate(route) { launchSingleTop = true }
    fun back() { if (!controller.popBackStack()) goTop("home") }
}

val LocalAppNav = staticCompositionLocalOf<AppNav> { error("AppNav non fourni") }
val LocalVm = staticCompositionLocalOf<AppViewModel> { error("ViewModel non fourni") }

private data class MenuEntry(val label: String, val icon: ImageVector, val route: String, val children: List<Pair<String, String>> = emptyList())

private val MENU = listOf(
    MenuEntry("Page d'accueil", Icons.Default.Home, "home"),
    MenuEntry("Emploi du temps", Icons.Default.CalendarMonth, "timetable"),
    MenuEntry("Cahier de textes", Icons.AutoMirrored.Filled.MenuBook, "textbook/0", listOf("Contenu des cours" to "textbook/0", "Travail à faire" to "textbook/1")),
    MenuEntry("Travail à faire", Icons.AutoMirrored.Filled.Assignment, "homework"),
    MenuEntry("Notes", Icons.Default.Grade, "grades/0", listOf("Détail des notes" to "grades/0", "Par date" to "grades/1", "Moyennes" to "grades/2", "Graphiques" to "grades/3", "Évaluations à venir" to "evaluations")),
    MenuEntry("Bulletins", Icons.Default.Description, "bulletins"),
    MenuEntry("Matières", Icons.Default.Category, "subjects"),
    MenuEntry("Absences", Icons.Default.EventBusy, "absences"),
    MenuEntry("Vie scolaire", Icons.Default.Groups, "schoollife/0", listOf("Récapitulatif" to "schoollife/0", "Punitions" to "schoollife/1", "Observations" to "schoollife/2", "Encouragements" to "schoollife/3", "Dispenses" to "schoollife/4")),
    MenuEntry("Agenda", Icons.Default.Event, "agenda"),
    MenuEntry("Messagerie", Icons.Default.Forum, "messages"),
    MenuEntry("Menu de la cantine", Icons.Default.Restaurant, "canteen"),
    MenuEntry("Casier numérique", Icons.Default.FolderOpen, "documents"),
    MenuEntry("Rencontres parents-profs", Icons.Default.Handshake, "meetings"),
    MenuEntry("Informations", Icons.Default.Campaign, "infos"),
    MenuEntry("Personnalisation", Icons.Default.Tune, "admin", listOf(
        "Vue d'ensemble" to "admin", "Profil de l'élève" to "admin/profile", "Matières" to "admin/subjects",
        "Professeurs" to "admin/teachers", "Emploi du temps" to "admin/courses", "Devoirs et évaluations" to "admin/homework",
        "Notes" to "admin/grades", "Contenu des cours" to "admin/lessons", "Absences et vie scolaire" to "admin/events",
        
        "Informations" to "admin/infos", "Agenda" to "admin/agenda", "Bulletins" to "bulletins", "Menu de la cantine" to "canteen", "Messagerie" to "messages",
    )),
    MenuEntry("Paramètres", Icons.Default.Settings, "settings"),
)

@Composable
fun NoteproRoot(vm: AppViewModel) {
    val controller = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val nav = remember(controller) { AppNav(controller) { scope.launch { drawerState.open() } } }
    val snackbar = remember { SnackbarHostState() }
    val message by vm.messages.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // Après un changement de compte, on arrive directement dans l'appli
    val skip = remember { fr.notepro.app.data.Accounts.takeSkipLogin(ctx) }
    var loggedIn by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(skip != null) }
    LaunchedEffect(Unit) { if (!skip.isNullOrEmpty()) vm.openRoute.value = skip }
    var openLoginForced by remember { androidx.compose.runtime.mutableStateOf(false) }
    val openRoute by vm.openRoute.collectAsStateWithLifecycle()
    LaunchedEffect(openRoute) {
        openRoute?.let { if (it == "login") { loggedIn = false; openLoginForced = true } else nav.goTop(it); vm.openRoute.value = null }
    }
    val notifPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= 33) notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.consumeMessage() }
    }
    val backEntry by controller.currentBackStackEntryAsState()
    val currentRoute = backEntry?.let { routeOf(it) } ?: "home"

    CompositionLocalProvider(LocalAppNav provides nav, LocalVm provides vm) {
        // Le tiroir s'ouvre depuis la droite (comme le bouton ☰) : on inverse le sens de mise en page.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = drawerState.isOpen,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        DrawerContent(vm, currentRoute) { route ->
                            scope.launch { drawerState.close() }
                            nav.goTop(route)
                        }
                    }
                },
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(Modifier.fillMaxSize()) {
                        AppNavHost(controller)
                        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
                        if (!loggedIn && (profile.loginScreen || openLoginForced)) fr.notepro.app.ui.screens.LoginScreen(profile) { route ->
                            loggedIn = true
                            route?.let { nav.goTop(it) }
                        }
                    }
                }
            }
        }
    }
}

private fun routeOf(e: NavBackStackEntry): String {
    var r = e.destination.route ?: return "home"
    e.arguments?.let { args -> for (k in args.keySet()) r = r.replace("{$k}", args.get(k)?.toString() ?: "") }
    return r
}

@Composable
private fun DrawerContent(vm: AppViewModel, currentRoute: String, onNavigate: (String) -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val infos by vm.infos.collectAsStateWithLifecycle()
    val unread = infos.count { !it.read }
    ModalDrawerSheet(windowInsets = WindowInsets(0), drawerContainerColor = Background, drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp), modifier = Modifier.width(300.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(androidx.compose.foundation.shape.RoundedCornerShape(bottomStart = 18.dp))
                .background(Green).statusBarsPadding().padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                fr.notepro.app.ui.components.Avatar(56.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.studentName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(listOf(profile.className, profile.schoolName).filter { it.isNotBlank() }.joinToString(" • "), color = Color.White.copy(alpha = .9f), fontSize = 13.sp)
                    Text("Espace élève", color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
                }
                Image(painterResource(R.drawable.logo_app), "Notepro", Modifier.size(34.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp)))
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
            MENU.forEach { entry ->
                val activeTop = currentRoute == entry.route || entry.children.any { it.second == currentRoute } ||
                    (entry.route == "admin" && currentRoute.startsWith("admin"))
                var expanded by remember { mutableStateOf(activeTop && entry.children.isNotEmpty()) }
                val rotation by androidx.compose.animation.core.animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (activeTop && entry.children.isEmpty()) GreenLight else Color.Transparent)
                        .clickable { if (entry.children.isEmpty()) onNavigate(entry.route) else expanded = !expanded }
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(entry.icon, null, tint = if (activeTop) Green else TextSoft, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(18.dp))
                    Text(entry.label, fontSize = 15.sp, fontWeight = if (activeTop) FontWeight.Bold else FontWeight.Normal,
                        color = if (activeTop) GreenDark else TextMain, modifier = Modifier.weight(1f))
                    if (entry.route == "infos" && unread > 0) {
                        Box(Modifier.clip(CircleShape).background(Danger).padding(horizontal = 7.dp, vertical = 1.dp)) {
                            Text("$unread", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (entry.children.isNotEmpty()) Icon(Icons.Default.ExpandMore, null, tint = TextSoft, modifier = Modifier.rotate(rotation))
                }
                AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                    Column(Modifier.fillMaxWidth().background(SurfaceAlt)) {
                        entry.children.forEach { (label, route) ->
                            val active = currentRoute == route
                            Text(
                                label, fontSize = 14.sp, color = if (active) GreenDark else TextMain,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.fillMaxWidth().clickable { onNavigate(route) }
                                    .background(if (active) GreenLight else Color.Transparent)
                                    .padding(start = 58.dp, top = 11.dp, bottom = 11.dp, end = 16.dp),
                            )
                        }
                    }
                }
                if (entry.route == "infos") HorizontalDivider(Modifier.padding(vertical = 4.dp), color = CardBorder)
            }
            Spacer(Modifier.height(12.dp))
            Text("Notepro 1.9 — données fictives, 100 % hors ligne", color = TextSoft, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun AppNavHost(controller: NavHostController) {
    val idArg = listOf(navArgument("id") { type = NavType.LongType })
    val tabArg = listOf(navArgument("tab") { type = NavType.IntType })
    NavHost(
        navController = controller, startDestination = "home",
        enterTransition = { fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 } },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { it / 12 } },
    ) {
        composable("home") { HomeScreen() }
        composable("timetable") { TimetableScreen() }
        composable("textbook/{tab}", tabArg) { TextbookScreen(it.arguments?.getInt("tab") ?: 0) }
        composable("homework") { HomeworkScreen() }
        composable("evaluations") { EvaluationsScreen() }
        composable("grades/{tab}", tabArg) { GradesScreen(it.arguments?.getInt("tab") ?: 0) }
        composable("subjects") { SubjectsScreen() }
        composable("subject/{id}", idArg) { SubjectDetailScreen(it.arguments?.getLong("id") ?: 0) }
        composable("absences") { AbsencesScreen() }
        composable("schoollife/{tab}", tabArg) { SchoolLifeScreen(it.arguments?.getInt("tab") ?: 0) }
        composable("infos") { InfosScreen() }
        composable("info/{id}", idArg) { InfoDetailScreen(it.arguments?.getLong("id") ?: 0) }
        composable("settings") { SettingsScreen() }
        composable("agenda") { AgendaScreen() }
        composable("canteen") { CanteenScreen() }
        composable("admin/canteen/{id}", idArg) { CanteenFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("messages") { MessagesScreen() }
        composable("messages/new") { NewConversationScreen() }
        composable("conversation/{id}", idArg) { ConversationScreen(it.arguments?.getLong("id") ?: 0) }
        composable("bulletins") { BulletinScreen() }
        composable("documents") { DocumentsScreen() }
        composable("admin/document/{id}", idArg) { DocumentFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("meetings") { MeetingsScreen() }
        composable("admin/meeting/{id}", idArg) { MeetingFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("admin/agenda") { AdminAgendaScreen() }
        composable("admin/agenda/{id}", idArg) { AgendaFormScreen(it.arguments?.getLong("id") ?: 0) }

        composable("admin") { AdminHubScreen() }
        composable("admin/profile") { AdminProfileScreen() }
        composable("admin/subjects") { AdminSubjectsScreen() }
        composable("admin/subject/{id}", idArg) { SubjectFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("admin/teachers") { AdminTeachersScreen() }
        composable("admin/teacher/{id}", idArg) { TeacherFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("admin/courses") { AdminCoursesScreen() }
        composable("admin/course/{id}?day={day}", listOf(
            navArgument("id") { type = NavType.LongType },
            navArgument("day") { type = NavType.IntType; defaultValue = 1 },
        )) { CourseFormScreen(it.arguments?.getLong("id") ?: 0, it.arguments?.getInt("day") ?: 1) }
        composable("admin/homework") { AdminHomeworkScreen() }
        composable("admin/homework/{id}?kind={kind}", listOf(
            navArgument("id") { type = NavType.LongType },
            navArgument("kind") { type = NavType.IntType; defaultValue = 0 },
        )) { HomeworkFormScreen(it.arguments?.getLong("id") ?: 0, it.arguments?.getInt("kind") ?: 0) }
        composable("admin/grades") { AdminGradesScreen() }
        composable("admin/grade/{id}", idArg) { GradeFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("admin/lessons") { AdminLessonsScreen() }
        composable("admin/lesson/{id}", idArg) { LessonFormScreen(it.arguments?.getLong("id") ?: 0) }
        composable("admin/events") { AdminEventsScreen() }
        composable("admin/event/{id}?type={type}", listOf(
            navArgument("id") { type = NavType.LongType },
            navArgument("type") { type = NavType.IntType; defaultValue = 0 },
        )) { EventFormScreen(it.arguments?.getLong("id") ?: 0, it.arguments?.getInt("type") ?: 0) }
        composable("admin/infos") { AdminInfosScreen() }
        composable("admin/info/{id}", idArg) { InfoFormScreen(it.arguments?.getLong("id") ?: 0) }
    }
}
