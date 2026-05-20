package com.example.ddrinks

import android.app.DatePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.ddrinks.data.DrinkRepository
import com.example.ddrinks.model.Budget
import com.example.ddrinks.ui.theme.DdrinksTheme
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

// Brand Colors
val BrandRed = Color(0xFFD32F2F)
val BrandDark = Color(0xFF1A1A1A)
val BrandSurface = Color(0xFFF8FAFC)
val BrandGreen = Color(0xFF10B981)
val BrandAmber = Color(0xFFF59E0B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DdrinksTheme {
                MainApp()
            }
        }
    }
}

// --- PERSISTÊNCIA (JSON LOCAL STORAGE) ---
object Storage {
    private const val PREFS = "ddrinks_storage"
    private const val KEY = "budgets_json"

    fun save(context: Context, budgets: List<Budget>) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val array = JSONArray()
        budgets.forEach { b ->
            val obj = JSONObject().apply {
                put("id", b.id)
                put("name", b.clientName)
                put("phone", b.clientPhone)
                put("city", b.city)
                put("date", b.eventDate)
                put("guests", b.guests)
                put("desc", b.description)
                put("pkg", b.packageName)
                put("total", b.totalValue)
                put("status", b.status)
                
                val drinksObj = JSONObject()
                b.drinks.forEach { (k, v) -> drinksObj.put(k, v) }
                put("drinks", drinksObj)
                
                val otherObj = JSONObject()
                b.otherCosts.forEach { (k, v) -> otherObj.put(k, v) }
                put("other", otherObj)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun load(context: Context): List<Budget> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY, null) ?: return emptyList()
        val list = mutableListOf<Budget>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val drinksMap = mutableMapOf<String, Int>()
                val dJson = obj.getJSONObject("drinks")
                dJson.keys().forEach { drinksMap[it] = dJson.getInt(it) }
                
                val otherMap = mutableMapOf<String, Double>()
                val oJson = obj.getJSONObject("other")
                oJson.keys().forEach { otherMap[it] = oJson.getDouble(it) }

                list.add(Budget(
                    id = obj.getLong("id"),
                    clientName = obj.getString("name"),
                    clientPhone = obj.getString("phone"),
                    city = obj.getString("city"),
                    eventDate = obj.getString("date"),
                    guests = obj.getInt("guests"),
                    description = obj.getString("desc"),
                    packageName = obj.getString("pkg"),
                    totalValue = obj.getDouble("total"),
                    status = obj.getString("status"),
                    drinks = drinksMap,
                    otherCosts = otherMap
                ))
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp() {
    val context = LocalContext.current
    var isLoggedIn by remember { mutableStateOf(false) }
    var currentScreen by remember { mutableStateOf("home") }
    var editingBudget by remember { mutableStateOf<Budget?>(null) }
    val budgets = remember { mutableStateListOf<Budget>() }

    LaunchedEffect(Unit) {
        budgets.clear()
        budgets.addAll(Storage.load(context))
    }

    fun saveAndSync() {
        Storage.save(context, budgets)
    }

    if (!isLoggedIn) {
        LoginScreen(onLoginSuccess = { isLoggedIn = true })
    } else {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LocalBar, null, tint = BrandRed, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Text("DDRINKS", fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 2.sp)
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BrandRed),
                    actions = {
                        IconButton(onClick = { isLoggedIn = false }) {
                            Icon(Icons.AutoMirrored.Filled.Logout, "Sair", tint = Color.White)
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                    NavigationBarItem(
                        selected = currentScreen == "home",
                        onClick = { currentScreen = "home"; editingBudget = null },
                        icon = { Icon(Icons.Default.AddBusiness, null) },
                        label = { Text("Novo") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = BrandRed, selectedTextColor = BrandRed)
                    )
                    NavigationBarItem(
                        selected = currentScreen == "agenda",
                        onClick = { currentScreen = "agenda" },
                        icon = { Icon(Icons.AutoMirrored.Filled.ListAlt, null) },
                        label = { Text("Agenda") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = BrandRed, selectedTextColor = BrandRed)
                    )
                    NavigationBarItem(
                        selected = currentScreen == "calendar",
                        onClick = { currentScreen = "calendar" },
                        icon = { Icon(Icons.Default.CalendarMonth, null) },
                        label = { Text("Eventos") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = BrandRed, selectedTextColor = BrandRed)
                    )
                    NavigationBarItem(
                        selected = currentScreen == "dashboard",
                        onClick = { currentScreen = "dashboard" },
                        icon = { Icon(Icons.Default.Insights, null) },
                        label = { Text("Painel") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = BrandRed, selectedTextColor = BrandRed)
                    )
                }
            }
        ) { innerPadding ->
            Surface(modifier = Modifier.padding(innerPadding).fillMaxSize(), color = BrandSurface) {
                Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                    when (screen) {
                        "home" -> BudgetFormScreen(editingBudget) { newBudget ->
                            if (editingBudget != null) {
                                budgets.removeAll { it.id == editingBudget!!.id }
                            }
                            budgets.add(newBudget)
                            saveAndSync()
                            editingBudget = null
                            currentScreen = "agenda"
                            Toast.makeText(context, "Orçamento registrado!", Toast.LENGTH_SHORT).show()
                        }
                        "agenda" -> AgendaScreen(
                            budgets = budgets,
                            onEdit = { budget ->
                                editingBudget = budget
                                currentScreen = "home"
                            },
                            onUpdate = { saveAndSync() }
                        )
                        "dashboard" -> DashboardScreen(budgets)
                        "calendar" -> CalendarScreen(budgets)
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val context = LocalContext.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BrandRed, BrandDark))),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.padding(24.dp).fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.LocalBar, null, tint = BrandRed, modifier = Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text("ÁREA RESTRITA", fontWeight = FontWeight.Black, fontSize = 20.sp)
                Spacer(Modifier.height(32.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Usuário") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Senha") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = {
                        if (username == "admin" && password == "123456") {
                            onLoginSuccess()
                        } else {
                            Toast.makeText(context, "Credenciais inválidas", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandRed)
                ) {
                    Text("ENTRAR", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BudgetFormScreen(editingBudget: Budget?, onSave: (Budget) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(editingBudget?.clientName ?: "") }
    var phone by remember { mutableStateOf(editingBudget?.clientPhone ?: "") }
    var city by remember { mutableStateOf(editingBudget?.city ?: "") }
    var date by remember { mutableStateOf(editingBudget?.eventDate ?: "") }
    var guests by remember { mutableStateOf(editingBudget?.guests?.toString() ?: "") }
    var description by remember { mutableStateOf(editingBudget?.description ?: "") }
    var pkg by remember { mutableStateOf(editingBudget?.packageName ?: "bronze") }
    
    val drinkQtys = remember { mutableStateMapOf<String, Int>().apply { editingBudget?.drinks?.let { putAll(it) } } }
    val otherCosts = remember { mutableStateMapOf<String, Double>().apply { editingBudget?.otherCosts?.let { putAll(it) } } }

    val dateDialog = DatePickerDialog(
        context,
        { _, year, month, day ->
            date = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
        },
        Calendar.getInstance().get(Calendar.YEAR),
        Calendar.getInstance().get(Calendar.MONTH),
        Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 100.dp)
    ) {
        item {
            SectionTitle("DADOS DO CLIENTE", Icons.Default.Person)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(20.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nome do Cliente") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Telefone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(city, { city = it }, label = { Text("Cidade") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = date,
                        onValueChange = {},
                        label = { Text("Data do Evento") },
                        modifier = Modifier.fillMaxWidth().clickable { dateDialog.show() },
                        enabled = false,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = Color.Black,
                            disabledBorderColor = BrandRed,
                            disabledLabelColor = BrandRed
                        )
                    )
                    OutlinedTextField(guests, { guests = it }, label = { Text("Convidados") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(description, { description = it }, label = { Text("Observações") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        item {
            SectionTitle("PACOTE SUGERIDO", Icons.Default.AutoAwesome)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("BRONZE", "PRATA", "OURO").forEach { p ->
                    val isSel = pkg == p.lowercase()
                    Surface(
                        modifier = Modifier.weight(1f).height(45.dp).padding(horizontal = 4.dp).clip(RoundedCornerShape(12.dp)).clickable { pkg = p.lowercase() },
                        color = if (isSel) BrandRed else Color.White,
                        border = if (!isSel) BorderStroke(1.dp, Color.LightGray) else null
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(p, color = if (isSel) Color.White else Color.Gray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            SectionTitle("QUANTIDADE DE DRINKS", Icons.Default.Liquor)
        }

        items(DrinkRepository.drinks) { drink ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(drink.name, Modifier.weight(1f), fontSize = 14.sp)
                    OutlinedTextField(
                        value = drinkQtys[drink.id]?.toString() ?: "0",
                        onValueChange = { drinkQtys[drink.id] = it.toIntOrNull() ?: 0 },
                        modifier = Modifier.width(75.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(24.dp))
            SectionTitle("OUTROS GASTOS", Icons.AutoMirrored.Filled.ReceiptLong)
        }

        items(DrinkRepository.otherCostsKeys) { key ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(key.replace("_", " ").uppercase(), Modifier.weight(1f), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    OutlinedTextField(
                        value = otherCosts[key]?.toString() ?: "0.0",
                        onValueChange = { otherCosts[key] = it.toDoubleOrNull() ?: 0.0 },
                        modifier = Modifier.width(90.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = {
                    if (name.isBlank() || date.isBlank()) return@Button
                    var subtotal = 0.0
                    drinkQtys.forEach { (id, q) ->
                        val d = DrinkRepository.drinks.find { it.id == id } ?: return@forEach
                        val p = when(pkg) {
                            "bronze" -> d.priceBronze
                            "prata" -> d.pricePrata
                            else -> d.priceOuro
                        }
                        subtotal += q * p
                    }
                    otherCosts.values.forEach { subtotal += it }
                    val total = subtotal * 1.40
                    
                    onSave(Budget(
                        id = editingBudget?.id ?: System.currentTimeMillis(),
                        clientName = name, clientPhone = phone, city = city,
                        eventDate = date, guests = guests.toIntOrNull() ?: 0,
                        description = description, packageName = pkg,
                        drinks = drinkQtys.toMap(), otherCosts = otherCosts.toMap(),
                        totalValue = total
                    ))
                },
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandRed),
                shape = RoundedCornerShape(16.dp),
                elevation = ButtonDefaults.buttonElevation(8.dp)
            ) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text(if (editingBudget == null) "SALVAR ORÇAMENTO (+40%)" else "ATUALIZAR ORÇAMENTO", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Icon(icon, null, tint = BrandRed, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(title, fontWeight = FontWeight.Black, letterSpacing = 1.sp, fontSize = 12.sp)
    }
}

@Composable
fun AgendaScreen(budgets: SnapshotStateList<Budget>, onEdit: (Budget) -> Unit, onUpdate: () -> Unit) {
    val context = LocalContext.current
    LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text("Agenda de Eventos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(16.dp))
        }
        if (budgets.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.EventBusy, null, Modifier.size(64.dp), Color.LightGray)
                    Text("Nenhum orçamento", color = Color.Gray)
                }
            }
        } else {
            items(budgets) { budget ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(budget.clientName.uppercase(), fontWeight = FontWeight.Black, fontSize = 18.sp)
                            Text("R$ ${"%.2f".format(budget.totalValue)}", color = BrandRed, fontWeight = FontWeight.Bold)
                        }
                        Text("📍 ${budget.city}", fontSize = 12.sp, color = Color.Gray)
                        Text("📅 ${budget.eventDate} | Pacote: ${budget.packageName.uppercase()}", fontSize = 12.sp, color = Color.Gray)
                        
                        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (budget.status == "pendente") {
                                Button(
                                    onClick = { budget.status = "aceito"; onUpdate() },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                                    modifier = Modifier.height(36.dp),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("ACEITAR", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ACEITO", color = BrandGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            
                            Spacer(Modifier.weight(1f))
                            
                            IconButton(onClick = { onEdit(budget) }) {
                                Icon(Icons.Default.Edit, null, tint = Color.Gray)
                            }
                            IconButton(onClick = { generatePdf(context, budget) }) {
                                Icon(Icons.Default.Download, null, tint = BrandRed)
                            }
                            IconButton(onClick = { budgets.remove(budget); onUpdate() }) {
                                Icon(Icons.Default.DeleteOutline, null, tint = Color.LightGray)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(budgets: List<Budget>) {
    val total = budgets.sumOf { it.totalValue }
    val accepted = budgets.filter { it.status == "aceito" }.sumOf { it.totalValue }
    val scrollState = rememberScrollState()

    Column(Modifier.fillMaxSize().padding(20.dp).verticalScroll(scrollState)) {
        Text("Painel Financeiro", fontWeight = FontWeight.Black, fontSize = 22.sp)
        Spacer(Modifier.height(24.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = BrandDark), shape = RoundedCornerShape(24.dp)) {
            Column(Modifier.padding(24.dp)) {
                Text("RECEITA ESTIMADA", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                Text("R$ ${"%.2f".format(total)}", fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("ACEITO", color = BrandGreen, fontSize = 10.sp)
                        Text("R$ ${"%.2f".format(accepted)}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("PENDENTE", color = BrandAmber, fontSize = 10.sp)
                        Text("R$ ${"%.2f".format(total - accepted)}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarScreen(budgets: List<Budget>) {
    val cal = Calendar.getInstance()
    var month by remember { mutableIntStateOf(cal.get(Calendar.MONTH)) }
    var year by remember { mutableIntStateOf(cal.get(Calendar.YEAR)) }
    val displayCal = GregorianCalendar(year, month, 1)
    
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (month == 0) { month = 11; year-- } else month-- }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = BrandRed) }
            Text(SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("pt-BR")).format(displayCal.time).uppercase(), fontWeight = FontWeight.Black)
            IconButton(onClick = { if (month == 11) { month = 0; year++ } else month++ }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = BrandRed) }
        }
        Spacer(Modifier.height(16.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.height(300.dp)) {
            val firstDay = displayCal.get(Calendar.DAY_OF_WEEK) - 1
            items(firstDay) { Spacer(Modifier.size(40.dp)) }
            items(displayCal.getActualMaximum(Calendar.DAY_OF_MONTH)) { day ->
                val dayNum = day + 1
                val dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayNum)
                val hasEvent = budgets.any { it.eventDate == dateStr }
                Box(Modifier.aspectRatio(1f).padding(4.dp).clip(CircleShape).background(if (hasEvent) BrandRed else Color.White).border(1.dp, Color.LightGray, CircleShape), contentAlignment = Alignment.Center) {
                    Text(dayNum.toString(), color = if (hasEvent) Color.White else Color.Black, fontWeight = if (hasEvent) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
    }
}

fun generatePdf(context: Context, b: Budget) {
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = doc.startPage(pageInfo)
    val canvas: Canvas = page.canvas
    val paint = Paint()

    paint.isFakeBoldText = true
    paint.textSize = 24f
    canvas.drawText("DDRINKS - ORÇAMENTO", 50f, 50f, paint)
    
    paint.isFakeBoldText = false
    paint.textSize = 14f
    canvas.drawText("Cliente: ${b.clientName}", 50f, 100f, paint)
    canvas.drawText("Data: ${b.eventDate}", 50f, 120f, paint)
    canvas.drawText("Cidade: ${b.city}", 50f, 140f, paint)
    canvas.drawText("Pacote: ${b.packageName.uppercase()}", 50f, 160f, paint)
    
    canvas.drawText("--------------------------------------------------", 50f, 200f, paint)
    canvas.drawText("VALOR TOTAL: R$ ${"%.2f".format(b.totalValue)}", 50f, 230f, paint)
    canvas.drawText("(Taxa de serviço de 40% inclusa)", 50f, 250f, paint)

    doc.finishPage(page)
    val file = File(context.getExternalFilesDir(null), "Orcamento_${b.clientName.replace(" ", "_")}.pdf")
    try {
        doc.writeTo(FileOutputStream(file))
        doc.close()
        
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
