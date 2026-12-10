package fr.notepro.app.data

import java.time.DayOfWeek
import java.time.LocalDate

/** Modèle d'élève fictif. level : 0 = moyen, 1 = bon élève, 2 = élève en difficulté. */
data class StudentTemplate(val key: String, val name: String, val className: String, val female: Boolean, val level: Int, val label: String) {
    val first get() = name.substringBefore(' ')
    val group get() = className.filter { it.isDigit() } + className.trim().takeLast(1)
    companion object {
        val DEFAULT = StudentTemplate("default", "Camille LEFÈVRE", "3ème B", true, 0, "Démonstration")
        val MODELS = listOf(
            StudentTemplate("good_m", "Lucas MOREL", "4ème A", false, 1, "Bon élève, emploi du temps léger"),
            StudentTemplate("hard_m", "Enzo GIRARD", "3ème D", false, 2, "En difficulté : beaucoup de devoirs, punitions"),
            StudentTemplate("good_f", "Léa FONTAINE", "5ème C", true, 1, "Bonne élève, emploi du temps léger"),
            StudentTemplate("hard_f", "Inès ROUSSEL", "4ème B", true, 2, "En difficulté : beaucoup de devoirs, punitions"),
        )
        fun of(key: String?) = MODELS.firstOrNull { it.key == key } ?: DEFAULT
    }
}

/** Données d'exemple entièrement fictives, chargées au premier lancement. */
object SeedData {

    /** Profil d'un compte vide. */
    fun emptyProfile(): Profile {
        val today = LocalDate.now()
        return Profile(
            studentName = "NOUVEL Élève", schoolName = "Mon établissement",
            schoolYear = "${if (today.monthValue >= 8) today.year else today.year - 1}-${if (today.monthValue >= 8) today.year + 1 else today.year}",
            currentPeriod = when (today.monthValue) { in 9..12 -> 1; in 1..3 -> 2; else -> 3 },
            weekARef = mondayOf(today).toEpochDay(),
        )
    }

    suspend fun insert(db: AppDatabase, tpl: StudentTemplate = StudentTemplate.DEFAULT) {
        val today = LocalDate.now()
        val monday = mondayOf(today)
        val good = tpl.level == 1; val hard = tpl.level == 2
        val e = if (tpl.female) "e" else ""
        val profile = Profile(
            studentName = tpl.name,
            className = tpl.className,
            schoolName = "Collège Notepro",
            schoolYear = "${if (today.monthValue >= 8) today.year else today.year - 1}-${if (today.monthValue >= 8) today.year + 1 else today.year}",
            currentPeriod = when (today.monthValue) { in 9..12 -> 1; in 1..3 -> 2; else -> 3 },
            weekARef = monday.toEpochDay(),
            memo = when { hard -> "Faire signer le carnet ! Retenue mercredi 13h30."; good -> "Préparer l'exposé d'anglais."; else -> "Penser à rapporter l'autorisation de sortie signée." },
        )
        db.settings().insertAll(profile.toMap().map { Setting(it.key, it.value) } + Setting("template", tpl.key))

        val t = listOf(
            "Mme BERNARD C.", "M. MARTIN J.", "M. PETIT L.", "Mme ROBERT S.", "Mme GARCIA M.",
            "M. RICHARD A.", "Mme DURAND E.", "M. LEROY T.", "Mme MOREAU N.",
        ).map { db.teachers().upsert(Teacher(name = it)) }

        data class S(val name: String, val color: Long, val teacher: Int)
        val s = listOf(
            S("FRANÇAIS", 0xFF3F7FD6, 0), S("MATHÉMATIQUES", 0xFFE5533D, 1), S("HISTOIRE-GÉOGRAPHIE", 0xFFF29B30, 2),
            S("ANGLAIS LV1", 0xFF8E5AC8, 3), S("ESPAGNOL LV2", 0xFFE04F9B, 4), S("SCIENCES VIE & TERRE", 0xFF4CAF50, 5),
            S("PHYSIQUE-CHIMIE", 0xFF00A3B4, 6), S("ED.PHYSIQUE & SPORT.", 0xFF8D6E63, 7), S("ARTS PLASTIQUES", 0xFFC0B020, 8),
        ).map { db.subjects().upsert(Subject(name = it.name, color = it.color.toInt(), teacherId = t[it.teacher])) }
        val (fr, ma, hg, en, es, svt, pc, eps, art) = s
        fun teacherOf(subj: Long) = t[s.indexOf(subj)]

        fun c(subj: Long, day: Int, sh: Int, sm: Int, eh: Int, em: Int, room: String, mode: Int = WeekMode.ALL, status: Int = 0, tag: String = "") =
            Course(subjectId = subj, teacherId = teacherOf(subj), room = room, dayOfWeek = day,
                startMin = sh * 60 + sm, endMin = eh * 60 + em, weekMode = mode, status = status,
                groupName = if (subj == eps) "${tpl.group.take(1)}EPS1" else tpl.group, tag = tag)
        val baseCourses = listOf(
            c(fr, 1, 8, 0, 9, 0, "B12"), c(ma, 1, 9, 0, 10, 0, "A03"), c(hg, 1, 10, 15, 11, 15, "B08"),
            c(en, 1, 11, 15, 12, 15, "C21"), c(svt, 1, 14, 0, 15, 0, "LABO 2"), c(eps, 1, 15, 0, 17, 0, "GYMNASE"),
            c(ma, 2, 8, 0, 9, 0, "A03"), c(es, 2, 9, 0, 10, 0, "C14"), c(fr, 2, 10, 15, 12, 15, "B12"),
            c(pc, 2, 14, 0, 15, 0, "LABO 1", WeekMode.A), c(svt, 2, 14, 0, 15, 0, "LABO 2", WeekMode.B), c(hg, 2, 15, 0, 16, 0, "B08"),
            c(en, 3, 8, 0, 9, 0, "C21"), c(ma, 3, 9, 0, 10, 0, "A03"), c(art, 3, 10, 15, 11, 15, "ATELIER", status = 1),
            c(fr, 3, 11, 15, 12, 15, "B12"),
            c(pc, 4, 8, 0, 9, 0, "LABO 1"), c(hg, 4, 9, 0, 10, 0, "B08"), c(es, 4, 10, 15, 11, 15, "C14"),
            c(ma, 4, 11, 15, 12, 15, "A03"), c(fr, 4, 14, 0, 15, 0, "B12"), c(eps, 4, 15, 0, 17, 0, "STADE"),
            c(en, 5, 8, 0, 9, 0, "C21"), c(svt, 5, 9, 0, 10, 0, "LABO 2"), c(ma, 5, 10, 15, 11, 15, "A03"),
            c(hg, 5, 11, 15, 12, 15, "B08"), c(es, 5, 14, 0, 15, 0, "C14"), c(fr, 5, 15, 0, 16, 0, "B12", tag = "Conseil de classe"),
        )
        db.courses().insertAll(when {
            // Bon élève : vendredi après-midi libéré, pas d'heure de fin tardive
            good -> baseCourses.filterNot { (it.dayOfWeek == 5 && it.startMin >= 14 * 60) || it.endMin > 16 * 60 }
            // Élève en difficulté : journées longues, mercredi après-midi, cours en plus
            hard -> baseCourses + listOf(
                c(ma, 1, 17, 0, 18, 0, "A03", tag = "Soutien"), c(fr, 2, 16, 0, 18, 0, "B12", tag = "Aide aux devoirs"),
                c(hg, 3, 13, 30, 15, 30, "B08", tag = "Rattrapage"), c(pc, 3, 15, 30, 16, 30, "LABO 1"),
                c(en, 4, 17, 0, 18, 0, "C21"), c(svt, 5, 16, 0, 18, 0, "LABO 2", status = 1),
            )
            else -> baseCourses
        })

        fun d(offset: Long) = today.plusDays(offset).toEpochDay()
        fun next(dow: DayOfWeek): Long {
            var x = today.plusDays(1)
            while (x.dayOfWeek != dow) x = x.plusDays(1)
            return x.toEpochDay()
        }
        db.homework().insertAll(listOf(
            Homework(subjectId = ma, description = "Exercices 12, 14 et 17 page 86 (équations du second degré).", givenDate = d(-2), dueDate = d(1), difficulty = 2, durationMin = 30),
            Homework(subjectId = fr, description = "Lire le chapitre 3 de « Le Petit Prince » et répondre aux questions du polycopié.", givenDate = d(-3), dueDate = d(1), difficulty = 1, durationMin = 45),
            Homework(subjectId = en, description = "Apprendre le vocabulaire de l'unité 4 (the environment).", givenDate = d(-1), dueDate = d(2), difficulty = 1, durationMin = 20),
            Homework(subjectId = hg, description = "Compléter la carte des grands ensembles géographiques de la France.", givenDate = d(-1), dueDate = d(3), difficulty = 2, durationMin = 40),
            Homework(subjectId = svt, description = "Rédiger le compte rendu du TP sur la digestion.", givenDate = d(-4), dueDate = d(5), difficulty = 3, durationMin = 60),
            Homework(subjectId = es, description = "Conjuguer les verbes irréguliers au prétérit (fiche 7).", givenDate = d(-5), dueDate = d(-1), difficulty = 2, durationMin = 25, done = true),
            Homework(subjectId = ma, kind = HomeworkKind.EVALUATION, title = "Contrôle : fonctions affines", description = "Réviser le chapitre 5 : fonctions affines, lecture graphique.", givenDate = d(-6), dueDate = next(DayOfWeek.THURSDAY), difficulty = 3),
            Homework(subjectId = hg, kind = HomeworkKind.EVALUATION, title = "Évaluation : la Première Guerre mondiale", description = "Savoir les dates clés et définitions du chapitre.", givenDate = d(-3), dueDate = d(8), difficulty = 2),
            Homework(subjectId = en, kind = HomeworkKind.EVALUATION, title = "Oral : présentation de 3 minutes", description = "Présenter un pays anglophone.", givenDate = d(-2), dueDate = d(12), difficulty = 2),
        ).map { if (good && it.kind == HomeworkKind.HOMEWORK && it.dueDate <= d(2)) it.copy(done = true) else it })
        if (hard) db.homework().insertAll(listOf(
            Homework(subjectId = ma, description = "Refaire le contrôle raté en entier sur copie double.", givenDate = d(-6), dueDate = d(-2), difficulty = 3, durationMin = 60),
            Homework(subjectId = fr, description = "Recopier 3 fois la leçon sur les propositions subordonnées.", givenDate = d(-5), dueDate = d(-1), difficulty = 1, durationMin = 40),
            Homework(subjectId = pc, description = "Exercices 1 à 9 page 112 + fiche méthode.", givenDate = d(-2), dueDate = d(1), difficulty = 3, durationMin = 75),
            Homework(subjectId = hg, description = "Apprendre les 20 dates du chapitre et la carte.", givenDate = d(-2), dueDate = d(1), difficulty = 2, durationMin = 45),
            Homework(subjectId = es, description = "Rédiger un texte de 15 lignes au passé.", givenDate = d(-1), dueDate = d(2), difficulty = 3, durationMin = 50),
            Homework(subjectId = svt, description = "Finir le schéma de l'appareil digestif et le colorier.", givenDate = d(-1), dueDate = d(2), difficulty = 2, durationMin = 30),
            Homework(subjectId = ma, description = "Fiche d'exercices supplémentaires (punition).", givenDate = d(-1), dueDate = d(3), difficulty = 3, durationMin = 60),
            Homework(subjectId = en, description = "Irregular verbs : liste complète à savoir par cœur.", givenDate = d(0), dueDate = d(3), difficulty = 3, durationMin = 45),
            Homework(subjectId = fr, kind = HomeworkKind.EVALUATION, title = "Contrôle de rattrapage", description = "Toute la grammaire depuis la rentrée.", givenDate = d(-1), dueDate = d(4), difficulty = 3),
            Homework(subjectId = pc, kind = HomeworkKind.EVALUATION, title = "Interrogation surprise annoncée", description = "Les atomes et les molécules.", givenDate = d(0), dueDate = d(2), difficulty = 3),
        ))

        val p = profile.currentPeriod
        db.grades().insertAll(listOf(
            Grade(subjectId = ma, title = "Devoir surveillé n°2", date = d(-2), value = 15.5, coefficient = 2.0, classAverage = 11.8, period = p, comment = "Bon travail, attention aux justifications."),
            Grade(subjectId = fr, title = "Rédaction : portrait", date = d(-4), value = 13.0, classAverage = 12.1, period = p),
            Grade(subjectId = en, title = "Interrogation vocabulaire", date = d(-5), value = 8.0, scale = 10.0, coefficient = 0.5, classAverage = 6.9, period = p),
            Grade(subjectId = hg, title = "Contrôle : les Lumières", date = d(-7), value = 16.0, classAverage = 12.4, period = p),
            Grade(subjectId = svt, title = "TP noté : microscope", date = d(-8), value = 17.0, classAverage = 14.2, period = p),
            Grade(subjectId = pc, title = "Contrôle : les atomes", date = d(-9), value = 11.5, classAverage = 10.3, period = p),
            Grade(subjectId = es, title = "Compréhension orale", date = d(-11), value = 14.0, classAverage = 12.7, period = p),
            Grade(subjectId = ma, title = "Interrogation calcul littéral", date = d(-12), value = 12.0, classAverage = 11.0, period = p),
            Grade(subjectId = fr, title = "Dictée", date = d(-13), value = 0.0, special = 1, period = p),
            Grade(subjectId = eps, title = "Demi-fond", date = d(-14), value = 15.0, classAverage = 13.5, period = p),
            Grade(subjectId = art, title = "Projet : perspective", date = d(-16), value = 18.0, classAverage = 14.0, period = p),
        ))

        if (good || hard) db.grades().insertAll(db.grades().list().map { g ->
            if (g.special != GradeSpecial.NORMAL) g else {
                val v = if (good) minOf(g.scale, g.value + (g.scale - g.value) * 0.6) else maxOf(g.scale * 0.05, g.value * 0.45)
                g.copy(value = Math.round(v * 2) / 2.0, comment = when {
                    hard && g.comment.isBlank() -> listOf("Travail insuffisant.", "Leçon non apprise.", "Copie bâclée.", "").random()
                    hard -> "Résultat très insuffisant, il faut se mettre au travail."
                    good && g.comment.isBlank() -> listOf("Très bien !", "Excellent travail.", "").random()
                    else -> "Excellent travail, bravo."
                })
            }
        })
        if (hard) db.grades().insertAll(listOf(
            Grade(subjectId = pc, title = "Devoir maison n°3", date = d(-3), value = 0.0, classAverage = 12.5, period = p, comment = "Devoir non rendu."),
            Grade(subjectId = es, title = "Interrogation écrite", date = d(-6), value = 3.0, classAverage = 11.2, period = p, comment = "Leçon non apprise."),
            Grade(subjectId = hg, title = "Questions de cours", date = d(-1), value = 2.5, scale = 10.0, classAverage = 6.4, period = p),
        ))

        db.lessons().insertAll(listOf(
            Lesson(subjectId = ma, date = d(-1), title = "Chapitre 5 : fonctions affines", content = "Définition, coefficient directeur, ordonnée à l'origine. Exemples au tableau."),
            Lesson(subjectId = fr, date = d(-1), title = "Le récit initiatique", content = "Étude de l'incipit et des personnages principaux."),
            Lesson(subjectId = hg, date = d(-2), title = "La Première Guerre mondiale", content = "Une guerre totale : chronologie et carte du front."),
            Lesson(subjectId = svt, date = d(-3), title = "La digestion", content = "TP : action de la salive sur l'amidon."),
        ))

        db.events().insertAll(when {
            good -> listOf(
                SchoolEvent(type = EventType.ENCOURAGEMENT, date = d(-3), author = "Mme BERNARD C.", reason = "Participation", comment = "Très bonne participation à l'oral."),
                SchoolEvent(type = EventType.ENCOURAGEMENT, date = d(-9), author = "M. MARTIN J.", reason = "Travail sérieux", comment = "Félicitations pour le devoir surveillé."),
                SchoolEvent(type = EventType.ENCOURAGEMENT, date = d(-15), author = "Mme ROBERT S.", reason = "Investissement", comment = "Exposé remarquable."),
            )
            hard -> listOf(
                SchoolEvent(type = EventType.ABSENCE, date = d(-10), startMin = 8 * 60, endMin = 12 * 60 + 15, reason = "Non communiqué", justified = false),
                SchoolEvent(type = EventType.ABSENCE, date = d(-4), startMin = 14 * 60, endMin = 17 * 60, reason = "Non communiqué", justified = false),
                SchoolEvent(type = EventType.LATE, date = d(-1), startMin = 8 * 60, durationMin = 15, reason = "Panne de réveil", justified = false),
                SchoolEvent(type = EventType.LATE, date = d(-3), startMin = 8 * 60, durationMin = 25, reason = "Non communiqué", justified = false),
                SchoolEvent(type = EventType.LATE, date = d(-6), startMin = 14 * 60, durationMin = 10, reason = "Transport", justified = false),
                SchoolEvent(type = EventType.LATE, date = d(-8), startMin = 8 * 60, durationMin = 20, reason = "Non communiqué", justified = false),
                SchoolEvent(type = EventType.PUNISHMENT, date = d(-2), author = "M. MARTIN J.", reason = "Retenue (2 h)", comment = "Insolence envers le professeur. Retenue mercredi 13h30-15h30."),
                SchoolEvent(type = EventType.PUNISHMENT, date = d(-5), author = "Mme DURAND E.", reason = "Travail supplémentaire", comment = "Devoir non fait pour la 3e fois."),
                SchoolEvent(type = EventType.PUNISHMENT, date = d(-11), author = "M. PETIT L.", reason = "Exclusion de cours", comment = "Perturbe le cours de façon répétée."),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-1), author = "Mme BERNARD C.", reason = "Bavardages", comment = "Bavardages incessants malgré plusieurs rappels."),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-4), author = "M. MARTIN J.", reason = "Oubli de matériel", comment = "Pas de cahier ni de calculatrice."),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-7), author = "Mme GARCIA M.", reason = "Travail non fait", comment = "Exercices non faits."),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-9), author = "M. LEROY T.", reason = "Comportement", comment = "Refus de participer au cours."),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-12), author = "Vie scolaire", reason = "Carnet non signé", comment = "Faire signer le carnet par les parents."),
            )
            else -> listOf(
                SchoolEvent(type = EventType.ABSENCE, date = d(-10), startMin = 8 * 60, endMin = 12 * 60 + 15, reason = "Rendez-vous médical", justified = true),
                SchoolEvent(type = EventType.LATE, date = d(-6), startMin = 8 * 60, durationMin = 10, reason = "Transport", justified = false),
                SchoolEvent(type = EventType.OBSERVATION, date = d(-8), author = "M. MARTIN J.", reason = "Oubli de matériel", comment = "Calculatrice oubliée."),
                SchoolEvent(type = EventType.ENCOURAGEMENT, date = d(-3), author = "Mme BERNARD C.", reason = "Participation", comment = "Très bonne participation à l'oral."),
            )
        })

        val y = if (today.monthValue >= 8) today.year else today.year - 1
        db.agenda().insertAll(listOf(
            AgendaEvent(title = "Vacances de la Toussaint", startDate = LocalDate.of(y, 10, 18).toEpochDay(), endDate = LocalDate.of(y, 11, 2).toEpochDay(), noClass = true),
            AgendaEvent(title = "Vacances de Noël", startDate = LocalDate.of(y, 12, 20).toEpochDay(), endDate = LocalDate.of(y + 1, 1, 4).toEpochDay(), noClass = true),
            AgendaEvent(title = "Vacances d'hiver", startDate = LocalDate.of(y + 1, 2, 14).toEpochDay(), endDate = LocalDate.of(y + 1, 3, 1).toEpochDay(), noClass = true),
            AgendaEvent(title = "Vacances de printemps", startDate = LocalDate.of(y + 1, 4, 11).toEpochDay(), endDate = LocalDate.of(y + 1, 4, 26).toEpochDay(), noClass = true),
            AgendaEvent(title = "Brevet blanc", startDate = d(20), endDate = d(21), description = "Épreuves écrites en salle polyvalente."),
        ))

        db.infos().insertAll(listOf(
            Info(title = "Réunion parents-professeurs", author = "Direction", date = d(-1), important = true,
                content = "La réunion parents-professeurs des classes de 3ème aura lieu jeudi prochain de 17h à 20h. Merci de prendre rendez-vous auprès du professeur principal."),
            Info(title = "Sortie au musée", author = "Mme ROBERT S.", date = d(-3),
                content = "Une sortie pédagogique au musée d'histoire est prévue le mois prochain. Une autorisation parentale sera à rendre."),
            Info(title = "Bienvenue sur Notepro", author = "Notepro", date = d(-20), read = true,
                content = "Toutes les données affichées sont fictives et modifiables depuis le menu ☰ › Personnalisation."),
        ))
        if (hard) db.infos().upsert(Info(title = "Convocation des responsables légaux", author = "Vie scolaire", date = d(0), important = true,
            content = "Suite aux punitions et absences non justifiées de ${tpl.first}, vos responsables légaux sont convoqués par le CPE lundi à 17h."))
        insertExtras(db, withAppraisals = true, tpl = tpl)
    }

    /** Cantine, messagerie et bulletins d'exemple (ajoutés aussi une fois aux installations existantes). */
    suspend fun insertExtras(db: AppDatabase, withAppraisals: Boolean, tpl: StudentTemplate = StudentTemplate.DEFAULT) {
        val monday = mondayOf(LocalDate.now().let { if (it.dayOfWeek.value >= 6) it.plusDays(2) else it })
        val menus = listOf(
            listOf("Carottes râpées", "Poulet rôti", "Frites", "Yaourt nature", "Pomme"),
            listOf("Salade de pâtes", "Poisson pané\nCitron", "Haricots verts", "Emmental", "Compote"),
            listOf("Potage de légumes", "Lasagnes", "Salade verte", "", "Mousse au chocolat"),
            listOf("Taboulé", "Sauté de bœuf", "Riz", "Fromage blanc", "Banane"),
            listOf("Betteraves", "Omelette", "Purée", "Camembert", "Tarte aux pommes"),
        )
        db.canteen().insertAll(menus.mapIndexed { i, m -> CanteenMenu(date = monday.plusDays(i.toLong()).toEpochDay(), starter = m[0], main = m[1], side = m[2], dairy = m[3], dessert = m[4]) })

        val now = System.currentTimeMillis()
        val h = 3_600_000L
        val c1 = db.conversations().upsert(Conversation(subject = "Absence du 12", participant = "Vie scolaire", read = false))
        db.chat().insertAll(listOf(
            ChatMessage(conversationId = c1, fromMe = false, text = "Bonjour, merci de justifier l'absence de ce matin.", sentAt = now - 26 * h),
            ChatMessage(conversationId = c1, fromMe = true, text = "Bonjour, j'avais un rendez-vous médical, je rapporte le justificatif demain.", sentAt = now - 25 * h),
            ChatMessage(conversationId = c1, fromMe = false, text = "Très bien, merci.", sentAt = now - 2 * h),
        ))
        val teacher = db.teachers().list().firstOrNull()?.name ?: "Professeur principal"
        val c2 = db.conversations().upsert(Conversation(subject = "Exposé", participant = teacher))
        db.chat().insertAll(listOf(
            ChatMessage(conversationId = c2, fromMe = true, text = "Bonjour, est-ce qu'on peut faire l'exposé à trois ?", sentAt = now - 72 * h),
            ChatMessage(conversationId = c2, fromMe = false, text = "Oui, pas de problème. Pensez à vous répartir le travail.", sentAt = now - 70 * h),
        ))

        if (tpl.level == 2) {
            val c3 = db.conversations().upsert(Conversation(subject = "Comportement en classe", participant = teacher, read = false))
            db.chat().insertAll(listOf(
                ChatMessage(conversationId = c3, fromMe = false, text = "Bonjour, le comportement de ${tpl.first} en classe n'est pas acceptable. Je souhaite rencontrer ses parents.", sentAt = now - 5 * h),
            ))
        }
        val e = if (tpl.female) "e" else ""
        if (withAppraisals && tpl.level != 0) {
            val good = tpl.level == 1
            val texts = if (good) listOf("Excellent trimestre, bravo.", "Très bon travail, élève sérieux$e et motivé$e.", "Résultats remarquables, continuez ainsi !",
                "Participation active et pertinente.", "Travail régulier et approfondi.")
                else listOf("Travail insuffisant. Il faut se mettre au travail.", "Bavardages et manque de sérieux.", "Leçons non apprises, devoirs non faits.",
                "Comportement inadmissible en classe.", "Résultats très faibles. Attention !", "Aucun investissement ce trimestre.")
            db.appraisals().insertAll(db.subjects().list().mapIndexed { i, s -> Appraisal(period = 1, subjectId = s.id, text = texts[i % texts.size]) } + listOf(
                Appraisal(period = 1, subjectId = AppraisalKind.GENERAL, text = if (good)
                    "Excellent trimestre. ${tpl.first} est un$e élève brillant$e et investi$e. Félicitations." else
                    "Trimestre très inquiétant. ${tpl.first} doit impérativement changer d'attitude et se mettre au travail."),
                Appraisal(period = 1, subjectId = AppraisalKind.COUNCIL, text = if (good) "Félicitations" else "Avertissement comportement"),
            ))
        } else if (withAppraisals) {
            val texts = listOf(
                "Bon trimestre. Élève sérieuse et impliquée.", "Des résultats corrects, mais il faut participer davantage à l'oral.",
                "Très bon travail, continuez ainsi !", "Ensemble satisfaisant. Attention aux bavardages.",
                "Des efforts à poursuivre, notamment dans l'apprentissage des leçons.", "Excellent trimestre, bravo.",
            )
            db.appraisals().insertAll(db.subjects().list().mapIndexed { i, s -> Appraisal(period = 1, subjectId = s.id, text = texts[i % texts.size]) } + listOf(
                Appraisal(period = 1, subjectId = AppraisalKind.GENERAL, text = "Bon trimestre dans l'ensemble. Camille est une élève sérieuse qui doit gagner en confiance à l'oral."),
                Appraisal(period = 1, subjectId = AppraisalKind.COUNCIL, text = "Encouragements"),
            ))
        }
    }

    /** Exemples 1.8 : casier, rencontres ; et pour une démo neuve, dispense + notes min/max. */
    suspend fun insertV5(db: AppDatabase, full: Boolean) {
        val today = LocalDate.now()
        if (db.documents().list().isEmpty()) db.documents().insertAll(listOf(
            SchoolDocument(title = "Calendrier des conseils de classe", category = "Circulaire", author = "Direction", date = today.minusDays(3).toEpochDay()),
            SchoolDocument(title = "Autorisation de sortie — musée", category = "Autorisation", author = "Vie scolaire", date = today.minusDays(6).toEpochDay()),
            SchoolDocument(title = "Règlement intérieur", category = "Règlement", author = "Direction", date = today.minusDays(60).toEpochDay(), read = true),
            SchoolDocument(title = "Ressources pour réviser le brevet", category = "Cours", author = "CDI", date = today.minusDays(10).toEpochDay(),
                uri = "https://www.education.gouv.fr", isLink = true, read = true),
        ))
        if (db.meetings().list().isEmpty()) {
            val teachers = db.teachers().list().map { it.name }
            db.meetings().insertAll(listOf(
                Meeting(participant = teachers.getOrElse(0) { "Professeur principal" }, title = "Rencontre parents-professeurs",
                    date = today.plusDays(9).toEpochDay(), startMin = 17 * 60 + 20, durationMin = 10, place = "Salle 104", status = 1),
                Meeting(participant = teachers.getOrElse(1) { "CPE" }, title = "Rencontre parents-professeurs",
                    date = today.plusDays(9).toEpochDay(), startMin = 17 * 60 + 40, durationMin = 10, place = "Salle 210"),
            ))
        }
        if (!full) return
        db.events().upsert(SchoolEvent(type = EventType.DISPENSE, date = today.minusDays(2).toEpochDay(), startMin = 0, endMin = 0,
            durationMin = 0, reason = "EPS", justified = true, author = "Infirmerie", comment = "Entorse de la cheville", endDate = today.plusDays(12).toEpochDay()))
        val rnd = java.util.Random(42)
        db.grades().insertAll(db.grades().list().map { g ->
            if (g.special != GradeSpecial.NORMAL || g.classMin != null) g else {
                val avg = g.classAverage ?: g.value
                val lo = (minOf(g.value, avg) - 2 - rnd.nextInt(5)).coerceAtLeast(0.0)
                val hi = (maxOf(g.value, avg) + 1 + rnd.nextInt(4)).coerceAtMost(g.scale)
                g.copy(classMin = Math.round(lo * 2) / 2.0, classMax = Math.round(hi * 2) / 2.0)
            }
        })
    }
}

private operator fun <T> List<T>.component6() = this[5]
private operator fun <T> List<T>.component7() = this[6]
private operator fun <T> List<T>.component8() = this[7]
private operator fun <T> List<T>.component9() = this[8]
