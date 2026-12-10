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

private data class MenuEntry(val label: String, val route: String, val children: List<Pair<String, String>> = emptyList())

private val MENU = listOf(
    MenuEntry("Page d'accueil", "home"),
    MenuEntry("Emploi du temps", "timetable"),
    MenuEntry("Cahier de textes", "textbook/0", listOf("Contenu des cours" to "textbook/0", "Travail à faire" to "homework", "Évaluations à venir" to "evaluations")),
    MenuEntry("Vie scolaire", "carnet", listOf(
        "Equipe pédagogique" to "admin/teachers", "Carnet" to "carnet", "Absences et retards" to "absences",
        "Punitions" to "schoollife/1", "Observations" to "schoollife/2", "Encouragements" to "schoollife/3", "Dispenses" to "schoollife/4",
        "Menu de la cantine" to "canteen",
    )),
    MenuEntry("Notes", "grades/0", listOf("Détail des notes" to "grades/0", "Par date" to "grades/1", "Moyennes" to "grades/2", "Graphiques" to "grades/3", "Bulletins" to "bulletins", "Matières" to "subjects")),
    MenuEntry("Communication", "messages", listOf(
        "Discussions" to "messages", "Informations et sondages" to "infos", "Agenda" to "agenda",
        "Casier numérique" to "documents", "Rencontres parents-profs" to "meetings",
    )),
    MenuEntry("Mes données", "admin", listOf(
        "Mon profil" to "admin/profile", "Personnalisation" to "admin", "Matières" to "admin/subjects", "Professeurs" to "admin/teachers",
        "Emploi du temps" to "admin/courses", "Devoirs et évaluations" to "admin/homework", "Notes" to "admin/grades",
        "Contenu des cours" to "admin/lessons", "Absences et vie scolaire" to "admin/events", "Informations" to "admin/infos",
        "Agenda" to "admin/agenda", "Paramètres" to "settings",
    )),
    MenuEntry("Changer de compte", "login"),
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
                        DrawerContent(vm, currentRoute, onClose = { scope.launch { drawerState.close() } }) { route ->
                            scope.launch { drawerState.close() }
                            if (route == "login") vm.openRoute.value = "login" else nav.goTop(route)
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
private fun DrawerContent(vm: AppViewModel, currentRoute: String, onClose: () -> Unit, onNavigate: (String) -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val infos by vm.infos.collectAsStateWithLifecycle()
    val unread = infos.count { !it.read }
    val panel = if (IsDark) Color(0xFF4B4B4B) else Color(0xFFF7F7F7)
    val onPanel = if (IsDark) Color.White else Color(0xFF2B2B2B)
    val strip = if (IsDark) Color(0xFFDCDCDC) else Color(0xFFE6E6E6)
    val stripIcon = Color(0xFF3C3C3C)
    val last = remember { java.time.Instant.ofEpochMilli(vm.previousLogin).atZone(java.time.ZoneId.systemDefault()) }
    ModalDrawerSheet(windowInsets = WindowInsets(0), drawerContainerColor = panel, drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(0.dp), modifier = Modifier.width(330.dp)) {
        Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight().background(panel)) {
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        fr.notepro.app.ui.components.Avatar(42.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(profile.studentName + if (profile.className.isNotBlank()) " (${profile.className})" else "",
                            color = onPanel, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (profile.schoolName.isNotBlank()) Text(profile.schoolName.uppercase(), color = onPanel, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("Précédente connexion le :", color = onPanel, fontSize = 13.sp)
                    Text(last.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM 'à' HH'h'mm", java.util.Locale.FRENCH)),
                        color = onPanel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                HorizontalDivider(color = onPanel.copy(alpha = .35f))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                    MENU.forEach { entry ->
                        val activeTop = currentRoute == entry.route || entry.children.any { it.second == currentRoute }
                        var expanded by remember { mutableStateOf(activeTop && entry.children.isNotEmpty()) }
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable { if (entry.children.isEmpty()) onNavigate(entry.route) else expanded = !expanded }
                                .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(entry.label, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                                color = if (activeTop && entry.children.isEmpty()) GreenDark else onPanel, modifier = Modifier.weight(1f))
                            if (entry.route == "messages" && unread > 0) {
                                Box(Modifier.clip(CircleShape).background(Danger).padding(horizontal = 7.dp, vertical = 1.dp)) {
                                    Text("$unread", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            if (entry.children.isNotEmpty())
                                Icon(if (expanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, null, tint = onPanel, modifier = Modifier.size(28.dp))
                        }
                        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                            Column(Modifier.fillMaxWidth()) {
                                entry.children.forEach { (label, route) ->
                                    val active = currentRoute == route
                                    Text(
                                        label + if (route == "infos" && unread > 0) "  ($unread)" else "", fontSize = 15.sp,
                                        color = if (active) GreenDark else onPanel.copy(alpha = .92f),
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.fillMaxWidth().clickable { onNavigate(route) }
                                            .padding(start = 32.dp, top = 9.dp, bottom = 9.dp, end = 16.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Notepro 1.10 — données fictives, 100 % hors ligne", color = onPanel.copy(alpha = .6f), fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
            // Bande d'icônes à droite
            Column(Modifier.width(62.dp).fillMaxHeight().background(strip).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onClose, modifier = Modifier.padding(top = 18.dp)) { fr.notepro.app.ui.components.MenuGlyph(stripIcon) }
                HorizontalDivider(Modifier.padding(vertical = 10.dp).width(34.dp), thickness = 2.dp, color = Color(0xFFAAAAAA))
                IconButton(onClick = { onNavigate("home") }) { Icon(Icons.Default.Home, "Page d'accueil", tint = stripIcon, modifier = Modifier.size(30.dp)) }
                HorizontalDivider(Modifier.padding(vertical = 10.dp).width(34.dp), thickness = 2.dp, color = Color(0xFFAAAAAA))
                IconButton(onClick = { onNavigate("admin/profile") }) { Icon(Icons.Default.Badge, "Mon profil", tint = stripIcon, modifier = Modifier.size(32.dp)) }
                Spacer(Modifier.weight(1f))
                HorizontalDivider(Modifier.padding(vertical = 10.dp).width(34.dp), thickness = 2.dp, color = Color(0xFFAAAAAA))
                IconButton(onClick = { onNavigate("login") }, modifier = Modifier.padding(bottom = 16.dp)) {
                    Icon(Icons.Default.PowerSettingsNew, "Se déconnecter", tint = stripIcon, modifier = Modifier.size(34.dp))
                }
            }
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
        composable("carnet") { CarnetScreen() }
        composable("carnet/{type}", listOf(navArgument("type") { type = NavType.IntType })) { CarnetDetailScreen(it.arguments?.getInt("type") ?: 0) }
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
