package com.example.tareaspendientes

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.room.Delete
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
 
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val baseDatos = BDTareas.getDatabase(this)
        val dao = baseDatos.taskDao()
        setContent {
            MaterialTheme {
                TodoScreen(dao)
            }
        }
    }
}


@Entity(tableName = "tasks")
data class Tarea(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val titulo: String,
    val descripcion: String,
    val fecha: String
)

@Dao
interface TaskDao {
    @Insert
    suspend fun insertar(tarea: Tarea): Long

    @Delete
    suspend fun eliminar(tarea: Tarea)

    @Query("SELECT * FROM tasks ORDER BY id DESC")
    fun obtenerTareas(): Flow<List<Tarea>>

    @Query("SELECT * FROM tasks")
    suspend fun obtenerTodas(): List<Tarea>
}



@Database(
    entities = [Tarea::class],
    version = 1,
    exportSchema = false
)
abstract class BDTareas : RoomDatabase() {

    abstract fun taskDao(): TaskDao

    companion object {

        @Volatile
        private var INSTANCE: BDTareas? = null
        fun getDatabase(context: Context): BDTareas {
            return INSTANCE ?: synchronized(this) {
               val instance = Room.databaseBuilder(
				context.applicationContext,
				BDTareas::class.java,
				"task_database"
			)
		.fallbackToDestructiveMigration()
		.build()
                INSTANCE = instance
                instance
            }
        }
    }
}

@Composable
fun TodoScreen(dao: TaskDao) {
    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val tareas by dao.obtenerTareas().collectAsState(initial = emptyList())
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFF9C4),
                        Color(0xFFFFFDE7)
                    )
                )
            )
    ) {

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp)
        ) {

            Text(
                text = "📝 Mis Notas",
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(
                modifier = Modifier.height(16.dp)
            )

            OutlinedTextField(
				value = titulo,
				onValueChange = { titulo = it },
				singleLine = true,
				label = { Text("Título") },
				modifier = Modifier.fillMaxWidth()
			)

            Spacer(
                modifier = Modifier.height(8.dp)
            )
            OutlinedTextField(
				value = descripcion,
				onValueChange = { descripcion = it },
				singleLine = true,
				label = { Text("Descripción") },
				modifier = Modifier.fillMaxWidth()
			)
            Spacer(
                modifier = Modifier.height(12.dp)
            )

           Button(
				onClick = {

					if (
						titulo.isNotBlank() &&
						descripcion.isNotBlank()
					) {

						val tituloGuardado = titulo
						val descripcionGuardada = descripcion

						val fechaActual =
							SimpleDateFormat(
								"dd/MM/yyyy",
								Locale.getDefault()
							).format(Date())

						titulo = ""
						descripcion = ""

						scope.launch {

							dao.insertar(
								Tarea(
									titulo = tituloGuardado,
									descripcion = descripcionGuardada,
									fecha = fechaActual
								)
							)
						}
					}
				},
				modifier = Modifier.fillMaxWidth()
			) {
				Text("Guardar Nota")
			}

            Spacer(
                modifier = Modifier.height(16.dp)
            )

           LazyColumn {
					items(tareas) { tarea ->

						Card(
							colors = CardDefaults.cardColors(
								containerColor = Color(0xFFFFF59D)
							),
							modifier = Modifier
								.fillMaxWidth()
								.padding(vertical = 6.dp)
						) {

							Column(
								modifier = Modifier.padding(16.dp)
							) {

								Text(
									text = tarea.titulo,
									style = MaterialTheme.typography.titleMedium
								)

								Spacer(
									modifier = Modifier.height(4.dp)
								)

								Text(
									text = tarea.descripcion,
									style = MaterialTheme.typography.bodyMedium
								)

								Text(
									text = "Fecha: ${tarea.fecha}"
								)

								IconButton(
									onClick = {
										scope.launch {
											dao.eliminar(tarea)
										}
									}
								) {
									Icon(
										imageVector = Icons.Default.Delete,
										contentDescription = "Eliminar"
									)
								}
							}
						}
					}
				}
            }
        }
    }