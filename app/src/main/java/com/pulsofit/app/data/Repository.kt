package com.pulsofit.app.data

import com.pulsofit.app.util.Fechas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class RutinaConItems(
    val rutina: RutinaPlan,
    val items: List<RutinaEjercicio>
)

class Repository(private val db: AppDatabase, val prefs: Prefs) {

    // ---------- Siembra inicial ----------
    suspend fun sembrarSiNecesario() {
        if (!prefs.yaSembrado() && db.ejercicioDao().contar() == 0) {
            Seed.cargar(db)
        } else if (prefs.catalogoVersion() < Seed.VERSION_CATALOGO) {
            // Actualización del catálogo: añade/actualiza ejercicios y agrega las rutinas nuevas que falten.
            db.ejercicioDao().insertarTodos(Seed.ejercicios)
            val existentes = db.rutinaDao().rutinas().map { it.nombre }.toSet()
            Seed.rutinas.filter { it.nombre !in existentes }.forEach { Seed.insertarRutina(db, it) }
        }
        prefs.setCatalogoVersion(Seed.VERSION_CATALOGO)
        prefs.marcarSembrado()
    }

    // ---------- Ejercicios ----------
    val ejercicios: Flow<List<Ejercicio>> = db.ejercicioDao().observarTodos()
    suspend fun ejercicio(id: String): Ejercicio? = db.ejercicioDao().porId(id)
    suspend fun crearEjercicio(e: Ejercicio) = db.ejercicioDao().insertar(e)

    suspend fun agregarEjercicioARutina(rutinaId: Long, e: Ejercicio) {
        val n = db.rutinaDao().itemsDeRutina(rutinaId).size
        db.rutinaDao().insertarItems(
            listOf(RutinaEjercicio(rutinaId, e.id, n, e.seriesSugeridas, e.objetivoDefecto))
        )
    }

    // ---------- Rutinas ----------
    val rutinas: Flow<List<RutinaConItems>> =
        combine(db.rutinaDao().observarRutinas(), db.rutinaDao().observarTodosLosItems()) { rs, items ->
            val porRutina = items.groupBy { it.rutinaId }
            rs.map { RutinaConItems(it, porRutina[it.id].orEmpty().sortedBy { i -> i.orden }) }
        }

    suspend fun rutina(id: Long): RutinaConItems? {
        val r = db.rutinaDao().rutina(id) ?: return null
        return RutinaConItems(r, db.rutinaDao().itemsDeRutina(id))
    }

    suspend fun guardarRutina(rutina: RutinaPlan, items: List<RutinaEjercicio>): Long {
        val id = if (rutina.id == 0L) {
            db.rutinaDao().insertarRutina(rutina)
        } else {
            db.rutinaDao().actualizarRutina(rutina)
            rutina.id
        }
        db.rutinaDao().borrarItemsDeRutina(id)
        db.rutinaDao().insertarItems(
            items.mapIndexed { i, it -> it.copy(rutinaId = id, orden = i) }
        )
        return id
    }

    suspend fun eliminarRutina(id: Long) = db.rutinaDao().borrarRutina(id)

    // ---------- Sesiones ----------
    val sesiones: Flow<List<SesionCompletada>> = db.sesionDao().observarTodas()
    suspend fun guardarSesion(s: SesionCompletada) = db.sesionDao().insertar(s)

    // ---------- Agua ----------
    fun aguaDelDia(dia: String): Flow<Int> = db.aguaDao().observarTotalDelDia(dia)
    val registrosAgua: Flow<List<RegistroAgua>> = db.aguaDao().observarTodos()
    suspend fun agregarAgua(ml: Int) =
        db.aguaDao().insertar(RegistroAgua(fechaDia = Fechas.diaString(), mililitros = ml))

    // ---------- Peso ----------
    val pesos: Flow<List<RegistroPeso>> = db.pesoDao().observarTodos()
    suspend fun agregarPeso(kg: Float) {
        db.pesoDao().insertar(RegistroPeso(fechaMillis = System.currentTimeMillis(), pesoKg = kg))
    }
    suspend fun borrarPeso(r: RegistroPeso) = db.pesoDao().borrar(r)

    // ---------- Respaldo / reinicio ----------
    suspend fun exportarJson(): String = withContext(Dispatchers.IO) {
        val a = prefs.actual()
        val root = JSONObject()
        root.put("app", "PulsoFit")
        root.put("version", 1)
        root.put("exportadoMillis", System.currentTimeMillis())
        root.put("perfil", JSONObject().apply {
            put("alturaCm", a.alturaCm); put("pesoKg", a.pesoKg.toDouble()); put("metaAguaMl", a.metaAguaMl)
        })
        root.put("ejercicios", JSONArray().apply {
            db.ejercicioDao().todos().forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("claveAnimacion", it.claveAnimacion); put("nombre", it.nombre)
                    put("grupoMuscular", it.grupoMuscular); put("tipo", it.tipo)
                    put("objetivoDefecto", it.objetivoDefecto); put("descansoSegundos", it.descansoSegundos)
                    put("instrucciones", it.instrucciones)
                    put("equipo", it.equipo); put("nivel", it.nivel)
                    put("musculos", it.musculos); put("seriesSugeridas", it.seriesSugeridas)
                })
            }
        })
        val items = db.rutinaDao().todosLosItems().groupBy { it.rutinaId }
        root.put("rutinas", JSONArray().apply {
            db.rutinaDao().rutinas().forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id); put("nombre", r.nombre); put("descripcion", r.descripcion)
                    put("nivel", r.nivel); put("diasSemana", r.diasSemana)
                    put("ejercicios", JSONArray().apply {
                        items[r.id].orEmpty().forEach { i ->
                            put(JSONObject().apply {
                                put("ejercicioId", i.ejercicioId); put("orden", i.orden)
                                put("series", i.series); put("objetivo", i.objetivo)
                            })
                        }
                    })
                })
            }
        })
        root.put("sesiones", JSONArray().apply {
            db.sesionDao().todas().forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("rutinaId", it.rutinaId); put("fechaMillis", it.fechaMillis)
                    put("duracionSegundos", it.duracionSegundos); put("caloriasEstimadas", it.caloriasEstimadas)
                })
            }
        })
        root.put("agua", JSONArray().apply {
            db.aguaDao().todos().forEach {
                put(JSONObject().apply { put("fechaDia", it.fechaDia); put("mililitros", it.mililitros) })
            }
        })
        root.put("peso", JSONArray().apply {
            db.pesoDao().todos().forEach {
                put(JSONObject().apply { put("fechaMillis", it.fechaMillis); put("pesoKg", it.pesoKg.toDouble()) })
            }
        })
        root.toString(2)
    }

    suspend fun reiniciarDatos() {
        withContext(Dispatchers.IO) { db.clearAllTables() }
        prefs.reiniciar()
        Seed.cargar(db)
        prefs.setCatalogoVersion(Seed.VERSION_CATALOGO)
    }
}
