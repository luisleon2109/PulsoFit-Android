package com.pulsofit.app.data

object Seed {
    /** Sube cuando se amplía el catálogo; los usuarios existentes reciben los ejercicios y rutinas nuevos. */
    const val VERSION_CATALOGO = 2

    const val PECHO = "Pecho"
    const val ESPALDA = "Espalda"
    const val PIERNAS = "Piernas y glúteos"
    const val HOMBROS = "Hombros"
    const val BRAZOS = "Brazos"
    const val CORE = "Core"
    const val CARDIO = "Cardio / HIIT"
    const val MOVILIDAD = "Movilidad"
    val CATEGORIAS = listOf(PECHO, ESPALDA, PIERNAS, HOMBROS, BRAZOS, CORE, CARDIO, MOVILIDAD)
    val EQUIPOS = listOf("Sin equipo", "Mancuernas", "Barra", "Banco")
    val NIVELES = listOf("Principiante", "Intermedio", "Avanzado")

    private const val P = "Principiante"
    private const val I = "Intermedio"
    private const val A = "Avanzado"
    private const val SE = "Sin equipo"
    private const val MA = "Mancuernas"

    /** pasos separados por '|' */
    private fun e(
        id: String, nombre: String, cat: String, equipo: String, nivel: String,
        tipo: String, obj: Int, series: Int, descanso: Int, musculos: String, pasos: String, clave: String = id
    ) = Ejercicio(
        id = id, claveAnimacion = clave, nombre = nombre, grupoMuscular = cat, tipo = tipo,
        objetivoDefecto = obj, descansoSegundos = descanso, instrucciones = pasos.split("|").joinToString("\n"),
        equipo = equipo, nivel = nivel, musculos = musculos, seriesSugeridas = series
    )

    val ejercicios: List<Ejercicio> = listOf(
        // ---------------- PECHO ----------------
        e("flexiones", "Flexiones clásicas", PECHO, SE, P, "reps", 10, 3, 45, "Pecho, tríceps, hombros",
            "Manos algo más abiertas que los hombros y cuerpo recto.|Baja el pecho flexionando los codos hasta casi tocar el suelo.|Empuja para subir sin hundir la cadera."),
        e("flexiones_inclinadas", "Flexiones inclinadas", PECHO, "Banco", P, "reps", 12, 3, 45, "Pecho inferior, tríceps",
            "Apoya las manos en un banco o silla firme.|Mantén el cuerpo en línea recta de cabeza a talones.|Baja el pecho al borde y empuja hacia arriba."),
        e("flexiones_declinadas", "Flexiones declinadas", PECHO, "Banco", A, "reps", 10, 3, 60, "Pecho superior, hombros",
            "Apoya los pies sobre un banco y las manos en el suelo.|Baja el pecho controlando el movimiento.|Empuja con fuerza sin arquear la espalda baja."),
        e("flexiones_diamante", "Flexiones diamante", PECHO, SE, A, "reps", 8, 3, 60, "Tríceps, pecho interno",
            "Junta las manos formando un diamante con índices y pulgares.|Codos pegados al cuerpo al bajar.|Sube extendiendo por completo los brazos."),
        e("flexiones_rodillas", "Flexiones con rodillas", PECHO, SE, P, "reps", 10, 3, 45, "Pecho, tríceps",
            "Apoya manos y rodillas, cuerpo recto de rodillas a cabeza.|Baja el pecho flexionando los codos.|Empuja para volver arriba."),
        e("aperturas", "Aperturas con mancuernas", PECHO, MA, I, "reps", 12, 3, 45, "Pecho, hombros anteriores",
            "Acostado, sube las mancuernas sobre el pecho con codos ligeramente flexionados.|Abre los brazos en arco hasta sentir estiramiento.|Junta de nuevo las mancuernas apretando el pecho."),
        e("press_plano", "Press plano con mancuernas", PECHO, "Mancuernas, Banco", I, "reps", 10, 3, 60, "Pecho, tríceps, hombros",
            "Acostado en banco, mancuernas a la altura del pecho.|Empuja hacia arriba hasta extender los brazos.|Baja de forma controlada hasta rozar el pecho."),
        e("press_suelo", "Press de suelo con mancuernas", PECHO, MA, P, "reps", 12, 3, 45, "Pecho, tríceps",
            "Acostado en el suelo con las rodillas flexionadas.|Empuja las mancuernas hacia arriba extendiendo los codos.|Baja hasta que los codos toquen el suelo.", clave = "press_plano"),
        e("press_inclinado", "Press inclinado con mancuernas", PECHO, "Mancuernas, Banco", I, "reps", 10, 3, 60, "Pecho superior, hombros",
            "Banco inclinado a unos 30–45°, mancuernas junto a los hombros.|Empuja hacia arriba y ligeramente al frente.|Baja con control sin rebotar."),

        // ---------------- ESPALDA ----------------
        e("remo_mancuerna", "Remo con mancuerna", ESPALDA, MA, I, "reps", 10, 3, 45, "Dorsal, romboides, bíceps",
            "Inclina el torso con la espalda recta y brazos colgando.|Lleva la mancuerna hacia la cadera juntando la escápula.|Baja despacio hasta estirar el brazo."),
        e("remo_barra", "Remo inclinado con barra", ESPALDA, "Barra", A, "reps", 8, 4, 75, "Dorsal, trapecio, bíceps",
            "Con la barra en las manos, inclina el torso y mantén la espalda neutra.|Tira de la barra hacia el abdomen.|Baja controlando el peso.", clave = "remo_mancuerna"),
        e("dominadas", "Dominadas", ESPALDA, "Barra", A, "reps", 6, 4, 90, "Dorsal ancho, bíceps, core",
            "Cuélgate de la barra con agarre algo más ancho que los hombros.|Tira hasta pasar la barbilla de la barra.|Baja despacio hasta extender los brazos."),
        e("dominadas_supinas", "Dominadas supinas", ESPALDA, "Barra", A, "reps", 6, 4, 90, "Dorsal, bíceps",
            "Agarre con las palmas hacia ti, a la anchura de los hombros.|Sube llevando el pecho hacia la barra.|Baja con control.", clave = "dominadas"),
        e("superman", "Superman", ESPALDA, SE, P, "reps", 12, 3, 30, "Lumbares, glúteos, espalda alta",
            "Boca abajo, brazos estirados al frente.|Eleva a la vez brazos y piernas del suelo.|Mantén un segundo arriba y baja despacio."),
        e("extension_lumbar", "Extensión lumbar", ESPALDA, SE, P, "reps", 12, 3, 30, "Lumbares, erectores espinales",
            "Boca abajo con las manos junto a la cabeza.|Eleva el pecho del suelo sin forzar el cuello.|Baja de forma controlada."),
        e("pullover", "Pull-over con mancuerna", ESPALDA, MA, I, "reps", 12, 3, 45, "Dorsal, pecho, serrato",
            "Acostado, sostén una mancuerna con ambas manos sobre el pecho.|Lleva la mancuerna detrás de la cabeza con brazos casi rectos.|Regresa al pecho apretando el dorsal."),
        e("buenos_dias", "Buenos días", ESPALDA, SE, I, "reps", 12, 3, 45, "Lumbares, isquiotibiales, glúteos",
            "De pie, manos detrás de la cabeza y rodillas ligeramente flexionadas.|Lleva la cadera atrás e inclina el torso con la espalda recta.|Vuelve arriba empujando la cadera al frente."),

        // ---------------- PIERNAS Y GLÚTEOS ----------------
        e("sentadillas", "Sentadillas", PIERNAS, SE, P, "reps", 15, 3, 45, "Cuádriceps, glúteos",
            "Pies al ancho de los hombros, pecho erguido.|Lleva la cadera atrás y abajo hasta que los muslos queden paralelos.|Sube empujando con los talones."),
        e("sentadilla_goblet", "Sentadilla goblet", PIERNAS, MA, I, "reps", 12, 4, 60, "Cuádriceps, glúteos, core",
            "Sujeta una mancuerna contra el pecho con ambas manos.|Baja manteniendo el torso erguido y rodillas abiertas.|Sube con fuerza apretando glúteos."),
        e("sentadilla_sumo", "Sentadilla sumo", PIERNAS, SE, P, "reps", 15, 3, 45, "Aductores, glúteos, cuádriceps",
            "Pies más abiertos que los hombros con puntas hacia afuera.|Baja con la espalda recta y rodillas siguiendo los pies.|Sube apretando glúteos y aductores."),
        e("sentadilla_salto", "Sentadilla con salto", CARDIO, SE, I, "reps", 12, 3, 60, "Cuádriceps, glúteos, gemelos",
            "Baja a una sentadilla con el pecho erguido.|Salta explosivamente extendiendo brazos y piernas.|Aterriza suave y encadena la siguiente repetición."),
        e("sentadilla_bulgara", "Sentadilla búlgara", PIERNAS, "Banco", I, "reps", 10, 3, 60, "Cuádriceps, glúteos",
            "Apoya el empeine de un pie en un banco detrás de ti.|Baja con el torso recto hasta que el muslo delantero quede paralelo.|Empuja con el talón delantero para subir."),
        e("zancadas", "Zancadas", PIERNAS, SE, P, "reps", 12, 3, 45, "Cuádriceps, glúteos, isquios",
            "Da un paso largo al frente.|Baja hasta formar unos 90° con ambas rodillas.|Empuja para volver y alterna de pierna."),
        e("zancada_reversa", "Zancada hacia atrás", PIERNAS, SE, P, "reps", 12, 3, 45, "Glúteos, cuádriceps",
            "Da un paso largo hacia atrás apoyando la punta del pie.|Baja la rodilla trasera casi hasta el suelo.|Vuelve al inicio y alterna.", clave = "zancadas"),
        e("zancada_lateral", "Zancada lateral", PIERNAS, SE, I, "reps", 10, 3, 45, "Aductores, glúteos, cuádriceps",
            "Da un paso amplio hacia un lado.|Flexiona esa rodilla llevando la cadera atrás, la otra pierna recta.|Empuja para volver al centro y cambia de lado."),
        e("peso_muerto_rumano", "Peso muerto rumano", PIERNAS, MA, I, "reps", 12, 3, 60, "Isquiotibiales, glúteos, lumbares",
            "De pie con mancuernas frente a los muslos.|Lleva la cadera atrás con la espalda recta deslizando las mancuernas por las piernas.|Sube apretando glúteos."),
        e("elevacion_talones", "Elevación de talones", PIERNAS, SE, P, "reps", 20, 3, 30, "Gemelos, sóleo",
            "De pie, pies al ancho de la cadera.|Sube sobre las puntas lo más alto posible.|Baja despacio hasta tocar el suelo con los talones."),
        e("wall_sit", "Sentadilla isométrica en pared", PIERNAS, SE, I, "tiempo", 30, 3, 45, "Cuádriceps, glúteos",
            "Apoya la espalda en la pared y baja hasta formar 90° con las rodillas.|Mantén los muslos paralelos al suelo.|Aguanta la posición respirando de forma constante."),
        e("puente_gluteo", "Puente de glúteos", PIERNAS, SE, P, "reps", 15, 3, 30, "Glúteos, isquiotibiales",
            "Boca arriba con rodillas flexionadas y pies apoyados.|Eleva la cadera apretando glúteos hasta alinear hombros y rodillas.|Mantén un segundo y baja con control."),
        e("puente_una_pierna", "Puente a una pierna", PIERNAS, SE, I, "reps", 10, 3, 45, "Glúteos, isquiotibiales, core",
            "Boca arriba, estira una pierna manteniendo el otro pie apoyado.|Eleva la cadera sin que se incline hacia un lado.|Baja despacio y repite; luego cambia de pierna."),
        e("hip_thrust", "Hip thrust", PIERNAS, "Banco", I, "reps", 12, 4, 60, "Glúteos, isquiotibiales",
            "Apoya la espalda alta en un banco con los pies en el suelo.|Empuja la cadera hacia arriba hasta alinear torso y muslos.|Aprieta glúteos arriba y baja con control."),
        e("patada_gluteo", "Patada de glúteo", PIERNAS, SE, P, "reps", 15, 3, 30, "Glúteos, isquiotibiales",
            "A cuatro apoyos con manos bajo hombros y rodillas bajo la cadera.|Lleva una pierna hacia atrás y arriba con la rodilla flexionada.|Baja sin apoyar y repite; luego cambia."),

        // ---------------- HOMBROS ----------------
        e("press_militar", "Press militar con mancuernas", HOMBROS, MA, I, "reps", 10, 3, 60, "Deltoides, tríceps, trapecio",
            "De pie, mancuernas a la altura de los hombros.|Empuja hacia arriba hasta extender los brazos.|Baja con control hasta los hombros."),
        e("press_arnold", "Press Arnold", HOMBROS, MA, A, "reps", 10, 3, 60, "Deltoides, tríceps",
            "Mancuernas frente al pecho con las palmas hacia ti.|Al subir, gira las muñecas hasta que las palmas miren al frente.|Baja invirtiendo el giro.", clave = "press_militar"),
        e("elevaciones_laterales", "Elevaciones laterales", HOMBROS, MA, P, "reps", 12, 3, 45, "Deltoides medio",
            "De pie con una mancuerna en cada mano a los lados.|Eleva los brazos hasta la altura de los hombros con codos ligeramente flexionados.|Baja lento sin balancear."),
        e("elevaciones_frontales", "Elevaciones frontales", HOMBROS, MA, P, "reps", 12, 3, 45, "Deltoides anterior",
            "De pie, mancuernas frente a los muslos.|Eleva los brazos al frente hasta la altura de los hombros.|Baja de forma controlada."),
        e("pajaros", "Pájaros (deltoide posterior)", HOMBROS, MA, I, "reps", 12, 3, 45, "Deltoides posterior, romboides",
            "Inclina el torso con la espalda recta y mancuernas colgando.|Abre los brazos hacia los lados juntando las escápulas.|Baja despacio."),
        e("flexiones_pike", "Flexiones pike", HOMBROS, SE, A, "reps", 8, 3, 60, "Hombros, tríceps, trapecio",
            "Forma una V invertida con cadera alta y manos en el suelo.|Flexiona los codos llevando la cabeza hacia el suelo.|Empuja para volver a la V."),

        // ---------------- BRAZOS ----------------
        e("curl_alterno", "Curl alterno con mancuernas", BRAZOS, MA, P, "reps", 12, 3, 45, "Bíceps, antebrazo",
            "De pie con una mancuerna en cada mano, codos pegados al cuerpo.|Sube una mancuerna hacia el hombro girando la palma.|Baja despacio y alterna."),
        e("curl_martillo", "Curl martillo", BRAZOS, MA, P, "reps", 12, 3, 45, "Braquial, braquiorradial, bíceps",
            "Mancuernas con las palmas mirando hacia el cuerpo.|Sube sin girar la muñeca manteniendo el codo fijo.|Baja con control.", clave = "curl_doble"),
        e("curl_barra", "Curl con barra", BRAZOS, "Barra", I, "reps", 10, 3, 60, "Bíceps",
            "Sujeta la barra con agarre supino a la anchura de los hombros.|Sube la barra sin mover los codos.|Baja lentamente.", clave = "curl_doble"),
        e("curl_concentrado", "Curl concentrado", BRAZOS, MA, I, "reps", 12, 3, 45, "Bíceps (pico)",
            "Sentado, apoya el codo en la cara interna del muslo.|Sube la mancuerna contrayendo el bíceps.|Baja hasta estirar casi del todo.", clave = "curl_doble"),
        e("fondos_triceps", "Fondos de tríceps en silla", BRAZOS, "Banco", I, "reps", 10, 3, 45, "Tríceps, pecho, hombros",
            "Manos en el borde de una silla y piernas estiradas al frente.|Flexiona los codos hacia atrás hasta 90° bajando la cadera.|Empuja para subir manteniendo la espalda cerca de la silla."),
        e("extension_triceps", "Extensión de tríceps sobre la cabeza", BRAZOS, MA, P, "reps", 12, 3, 45, "Tríceps",
            "Sujeta una mancuerna con ambas manos sobre la cabeza.|Flexiona los codos llevándola detrás de la nuca.|Extiende los brazos sin mover los codos."),
        e("patada_triceps", "Patada de tríceps", BRAZOS, MA, P, "reps", 12, 3, 45, "Tríceps",
            "Inclina el torso con la espalda recta y el codo pegado al costado.|Extiende el antebrazo hacia atrás hasta estirar el brazo.|Vuelve a 90° con control."),

        // ---------------- CORE ----------------
        e("plancha", "Plancha frontal", CORE, SE, P, "tiempo", 30, 3, 30, "Recto abdominal, transverso, hombros",
            "Apoya antebrazos y puntas de los pies.|Cuerpo en línea recta, abdomen y glúteos contraídos.|Respira constante sin hundir la cadera."),
        e("plancha_lateral", "Plancha lateral", CORE, SE, I, "tiempo", 25, 3, 30, "Oblicuos, glúteo medio",
            "De lado, apoya un antebrazo bajo el hombro.|Eleva la cadera hasta alinear cuerpo de cabeza a pies.|Mantén y cambia de lado."),
        e("abdominales", "Crunch abdominal", CORE, SE, P, "reps", 15, 3, 30, "Recto abdominal",
            "Boca arriba con rodillas flexionadas y manos detrás de la cabeza.|Eleva los hombros contrayendo el abdomen.|Baja de forma controlada sin tirar del cuello."),
        e("situps", "Sit-ups completos", CORE, SE, I, "reps", 15, 3, 45, "Recto abdominal, flexores de cadera",
            "Boca arriba con pies apoyados y brazos cruzados al pecho.|Incorpórate hasta sentarte con el torso erguido.|Baja despacio hasta tocar el suelo."),
        e("bicicleta", "Bicicleta abdominal", CORE, SE, I, "reps", 20, 3, 30, "Oblicuos, recto abdominal",
            "Boca arriba, manos detrás de la cabeza y hombros elevados.|Lleva el codo hacia la rodilla contraria mientras estiras la otra pierna.|Alterna con ritmo constante."),
        e("elevaciones_piernas", "Elevaciones de piernas", CORE, SE, I, "reps", 12, 3, 45, "Abdomen inferior, flexores de cadera",
            "Boca arriba con las manos bajo la cadera y piernas estiradas.|Eleva las piernas hasta formar 90° con el torso.|Baja sin tocar el suelo y repite."),
        e("tijeras", "Tijeras (flutter kicks)", CORE, SE, I, "tiempo", 30, 3, 30, "Abdomen inferior",
            "Boca arriba con las piernas estiradas ligeramente elevadas.|Alterna pequeñas patadas arriba y abajo.|Mantén la zona lumbar pegada al suelo."),
        e("russian_twist", "Russian twist", CORE, SE, I, "reps", 20, 3, 30, "Oblicuos, recto abdominal",
            "Sentado con el torso inclinado atrás y pies elevados.|Junta las manos y gira el torso hacia un lado.|Gira hacia el otro lado de forma controlada."),
        e("dead_bug", "Bicho muerto (dead bug)", CORE, SE, P, "reps", 10, 3, 30, "Transverso, recto abdominal",
            "Boca arriba con brazos arriba y rodillas a 90°.|Baja un brazo y la pierna contraria sin arquear la espalda.|Vuelve y alterna."),
        e("bird_dog", "Perro-pájaro (bird dog)", CORE, SE, P, "reps", 10, 3, 30, "Core, glúteos, lumbares",
            "A cuatro apoyos con la espalda neutra.|Extiende a la vez un brazo y la pierna contraria.|Vuelve y alterna sin rotar la cadera."),

        // ---------------- CARDIO / HIIT ----------------
        e("jumping_jacks", "Jumping jacks", CARDIO, SE, P, "tiempo", 30, 3, 30, "Cuerpo completo",
            "De pie con pies juntos y brazos a los lados.|Salta abriendo piernas y subiendo los brazos sobre la cabeza.|Vuelve con otro salto a ritmo constante."),
        e("burpees", "Burpees", CARDIO, SE, A, "reps", 8, 3, 60, "Cuerpo completo",
            "Agáchate, apoya las manos y lanza los pies atrás a plancha.|Regresa los pies a las manos.|Salta hacia arriba con los brazos extendidos."),
        e("escaladores", "Escaladores", CARDIO, SE, I, "tiempo", 30, 3, 30, "Core, hombros, piernas",
            "En plancha alta con manos bajo los hombros.|Lleva una rodilla al pecho y cambia de pierna rápidamente.|Mantén la cadera baja."),
        e("rodillas_altas", "Rodillas altas (skipping)", CARDIO, SE, P, "tiempo", 30, 3, 30, "Cuádriceps, core, cardio",
            "Corre en el sitio elevando las rodillas a la altura de la cadera.|Balancea los brazos de forma opuesta.|Aterriza suave sobre la punta del pie."),
        e("talones_gluteo", "Talones al glúteo", CARDIO, SE, P, "tiempo", 30, 3, 30, "Isquiotibiales, cardio",
            "Trota en el sitio llevando los talones hacia los glúteos.|Mantén el torso erguido y brazos activos.|Respira de forma rítmica."),
        e("boxeo", "Boxeo de sombra", CARDIO, SE, P, "tiempo", 45, 3, 30, "Hombros, core, cardio",
            "Postura de guardia con puños arriba y rodillas suaves.|Lanza directos alternando brazos con giro de cadera.|Mantén la guardia y el ritmo."),
        e("salto_cuerda", "Salto de cuerda (sin cuerda)", CARDIO, SE, P, "tiempo", 40, 3, 30, "Gemelos, hombros, cardio",
            "Salta con los pies juntos sobre las puntas.|Mueve las muñecas como si giraras la cuerda.|Mantén saltos pequeños y rápidos."),
        e("salto_tijera", "Saltos de tijera (split jumps)", CARDIO, SE, I, "reps", 16, 3, 45, "Cuádriceps, glúteos, cardio",
            "Comienza en zancada con el torso erguido.|Salta y cambia de pierna en el aire.|Aterriza suave en zancada y repite."),

        // ---------------- MOVILIDAD ----------------
        e("circulos_brazos", "Círculos de brazos", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Hombros, trapecio",
            "De pie con los brazos extendidos a los lados.|Haz círculos amplios hacia adelante.|A mitad del tiempo cambia de dirección."),
        e("circulos_cadera", "Círculos de cadera", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Cadera, zona lumbar",
            "Pies al ancho de los hombros y manos en la cintura.|Dibuja círculos amplios con la cadera.|Cambia de sentido a la mitad."),
        e("gato_camello", "Gato-camello", MOVILIDAD, SE, P, "tiempo", 40, 2, 15, "Columna, core",
            "A cuatro apoyos con manos bajo hombros.|Redondea la espalda llevando el mentón al pecho.|Luego arquea la espalda mirando al frente."),
        e("cobra", "Postura de la cobra", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Abdomen, lumbares, pecho",
            "Boca abajo con las manos junto al pecho.|Empuja suavemente elevando el pecho, caderas en el suelo.|Mantén los hombros relajados y respira."),
        e("estiramiento_cuadriceps", "Estiramiento de cuádriceps", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Cuádriceps, flexores de cadera",
            "De pie, flexiona una rodilla llevando el talón al glúteo.|Sujeta el pie con la mano y mantén las rodillas juntas.|Cambia de pierna a la mitad del tiempo."),
        e("forward_fold", "Flexión hacia delante", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Isquiotibiales, espalda baja",
            "De pie con las piernas casi rectas.|Inclina el torso hacia delante dejando caer brazos y cabeza.|Respira y relaja más en cada exhalación."),
        e("estiramiento_pecho", "Estiramiento de pecho", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Pecho, hombros anteriores",
            "De pie, entrelaza las manos detrás de la espalda.|Eleva los brazos abriendo el pecho.|Mantén los hombros alejados de las orejas."),
        e("rodillas_pecho", "Rodillas al pecho", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Zona lumbar, glúteos",
            "Boca arriba, abraza las rodillas y llévalas hacia el pecho.|Mantén la zona lumbar relajada.|Respira profundo y suelta lentamente."),
        e("sentadilla_profunda", "Sentadilla profunda de movilidad", MOVILIDAD, SE, P, "tiempo", 30, 2, 15, "Cadera, tobillos, aductores",
            "Pies algo abiertos, baja a una sentadilla profunda.|Junta las manos al frente y empuja las rodillas hacia fuera.|Mantén el pecho abierto y respira.")
    )

    /** (ejercicioId, series, objetivo) */
    data class Plantilla(
        val nombre: String,
        val descripcion: String,
        val nivel: String,
        val dias: String,
        val items: List<Triple<String, Int, Int>>
    )

    val rutinas: List<Plantilla> = listOf(
        Plantilla(
            "Full Body en Casa", "Rutina completa sin equipo para activar todo el cuerpo. Ideal para empezar.",
            P, "L,X,V",
            listOf(
                Triple("jumping_jacks", 2, 30), Triple("sentadillas", 3, 12), Triple("flexiones", 3, 8),
                Triple("zancadas", 2, 10), Triple("puente_gluteo", 3, 12), Triple("plancha", 3, 20)
            )
        ),
        Plantilla(
            "Core & Abdomen", "Trabajo intenso de abdomen, zona media y estabilidad del tronco.",
            I, "M,J,S",
            listOf(
                Triple("abdominales", 3, 20), Triple("plancha", 3, 40), Triple("escaladores", 3, 30),
                Triple("puente_gluteo", 3, 15), Triple("jumping_jacks", 2, 40)
            )
        ),
        Plantilla(
            "Fuerza Superior", "Pecho, brazos y core con ejercicios exigentes de peso corporal.",
            A, "L,J",
            listOf(
                Triple("flexiones", 4, 15), Triple("fondos_triceps", 4, 12), Triple("burpees", 3, 10),
                Triple("escaladores", 3, 40), Triple("plancha", 3, 60)
            )
        ),
        Plantilla(
            "Upper Body", "Pecho, espalda, hombros y brazos con mancuernas.",
            I, "L,J",
            listOf(
                Triple("press_plano", 3, 10), Triple("remo_mancuerna", 3, 10), Triple("press_militar", 3, 10),
                Triple("curl_alterno", 3, 12), Triple("extension_triceps", 3, 12), Triple("flexiones", 2, 12)
            )
        ),
        Plantilla(
            "Pierna y Glúteo", "Tren inferior completo para fuerza y glúteos.",
            I, "M,V",
            listOf(
                Triple("sentadilla_goblet", 4, 12), Triple("peso_muerto_rumano", 3, 12), Triple("sentadilla_bulgara", 3, 10),
                Triple("hip_thrust", 3, 12), Triple("patada_gluteo", 3, 15), Triple("elevacion_talones", 3, 20)
            )
        ),
        Plantilla(
            "Cardio Quema Grasa", "Circuito HIIT sin equipo para elevar pulsaciones.",
            I, "M,S",
            listOf(
                Triple("jumping_jacks", 3, 40), Triple("rodillas_altas", 3, 30), Triple("burpees", 3, 10),
                Triple("escaladores", 3, 30), Triple("sentadilla_salto", 3, 12), Triple("boxeo", 2, 45)
            )
        ),
        Plantilla(
            "Core 10 min", "Rutina corta de abdomen para cualquier momento del día.",
            P, "L,M,X,J,V",
            listOf(
                Triple("plancha", 2, 30), Triple("bicicleta", 2, 20), Triple("dead_bug", 2, 10),
                Triple("elevaciones_piernas", 2, 12), Triple("russian_twist", 2, 20)
            )
        ),
        Plantilla(
            "Movilidad y Estiramientos", "Calentamiento o vuelta a la calma para todo el cuerpo.",
            P, "D",
            listOf(
                Triple("circulos_brazos", 1, 30), Triple("circulos_cadera", 1, 30), Triple("gato_camello", 1, 40),
                Triple("cobra", 1, 30), Triple("estiramiento_cuadriceps", 1, 30), Triple("estiramiento_pecho", 1, 30),
                Triple("forward_fold", 1, 30), Triple("rodillas_pecho", 1, 30)
            )
        )
    )

    suspend fun cargar(db: AppDatabase) {
        db.ejercicioDao().insertarTodos(ejercicios)
        for (r in rutinas) insertarRutina(db, r)
    }

    suspend fun insertarRutina(db: AppDatabase, r: Plantilla) {
        val id = db.rutinaDao().insertarRutina(
            RutinaPlan(nombre = r.nombre, descripcion = r.descripcion, nivel = r.nivel, diasSemana = r.dias)
        )
        db.rutinaDao().insertarItems(
            r.items.mapIndexed { i, (ej, series, obj) ->
                RutinaEjercicio(rutinaId = id, ejercicioId = ej, orden = i, series = series, objetivo = obj)
            }
        )
    }
}
