package com.example.financeapp

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Устанавливаем Compose-контент приложения
        setContent { FinanceApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FinanceApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Список доступных категорий операций
    val categories = listOf("Остальное", "Еда", "Транспорт", "Развлечения", "Жильё", "Зарплата")

    // Список всех операций
    val transactions = remember { mutableStateListOf<Transaction>() }

    // Ввод суммы
    var amountText by remember { mutableStateOf("") }

    // Флаг: доход или расход
    var isIncome by remember { mutableStateOf(true) }

    // Выбранная категория
    var selectedCategory by remember { mutableStateOf(categories[0]) }

    // Операция, которая сейчас редактируется
    var editingTransaction by remember { mutableStateOf<Transaction?>(null) }

    // Операция, ожидающая подтверждения удаления
    var pendingDelete by remember { mutableStateOf<Transaction?>(null) }

    // Флаг показа диалога итогов за месяц
    var showSummary by remember { mutableStateOf(false) }

    // Загрузка операций при первом запуске экрана
    LaunchedEffect(Unit) {
        transactions.addAll(loadTransactions(context))
    }

    // Текущий баланс
    val balance = transactions.sumOf { if (it.isIncome) it.amount else -it.amount }

    // Немедленное сохранение списка операций
    fun saveNow() {
        val snapshot = transactions.toList()
        scope.launch(Dispatchers.IO) {
            saveTransactions(context, snapshot)
        }
    }

    Scaffold(
        topBar = {
            // Верхняя панель приложения
            TopAppBar(title = { Text("FinanceApp") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .fillMaxSize()
        ) {

            // Карточка с текущим балансом
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F1F1))
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Текущий баланс")
                    Text(
                        text = "$balance ₽",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Кнопка показа итогов за месяц
            Button(
                onClick = { showSummary = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6200EE),
                    contentColor = Color.White
                )
            ) {
                Text("Итоги за месяц")
            }

            Spacer(Modifier.height(12.dp))

            // Поле ввода суммы
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                label = { Text("Сумма") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                colors = financeTextFieldColors()
            )

            Spacer(Modifier.height(8.dp))

            // Переключатель доход / расход
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(
                    selected = isIncome,
                    onClick = { isIncome = true },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = Color(0xFF6200EE),
                        unselectedColor = Color.Gray
                    )
                )
                Text("Доход")

                Spacer(Modifier.width(16.dp))

                RadioButton(
                    selected = !isIncome,
                    onClick = { isIncome = false },
                    colors = RadioButtonDefaults.colors(
                        selectedColor = Color(0xFF6200EE),
                        unselectedColor = Color.Gray
                    )
                )
                Text("Расход")
            }

            Spacer(Modifier.height(8.dp))

            // Выбор категории операции
            var expanded by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = selectedCategory,
                onValueChange = {},
                readOnly = true,
                label = { Text("Категория") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { expanded = true }) {
                        Icon(Icons.Filled.ArrowDropDown, null)
                    }
                },
                colors = financeTextFieldColors()
            )

            // Выпадающий список категорий
            DropdownMenu(expanded, { expanded = false }) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category) },
                        onClick = {
                            selectedCategory = category
                            expanded = false
                        }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Кнопка добавления или сохранения операции
            Button(
                onClick = {
                    val amount = amountText.toIntOrNull() ?: return@Button
                    if (editingTransaction == null) {
                        // Добавление новой операции
                        transactions.add(0, Transaction(amount, isIncome, selectedCategory))
                    } else {
                        // Сохранение изменений существующей операции
                        val index = transactions.indexOf(editingTransaction!!)
                        if (index != -1) {
                            transactions[index] = editingTransaction!!.copy(
                                amount = amount,
                                isIncome = isIncome,
                                category = selectedCategory
                            )
                        }
                        editingTransaction = null
                    }
                    amountText = ""
                    saveNow()
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF6200EE),
                    contentColor = Color.White
                )
            ) {
                Text(if (editingTransaction == null) "Добавить операцию" else "Сохранить изменения")
            }

            Spacer(Modifier.height(16.dp))

            // Список всех операций
            LazyColumn {
                items(transactions) { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Короткое нажатие — редактирование, долгое — удаление
                            .combinedClickable(
                                onClick = {
                                    editingTransaction = t
                                    amountText = t.amount.toString()
                                    isIncome = t.isIncome
                                    selectedCategory = t.category
                                },
                                onLongClick = { pendingDelete = t }
                            )
                            .padding(8.dp)
                    ) {
                        val sign = if (t.isIncome) "+" else "-"
                        Text("$sign ${t.amount} ₽ — ${t.category}")
                    }
                    Divider()
                }
            }
        }
    }

    // Диалог подтверждения удаления операции
    pendingDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить операцию") },
            text = { Text("Удалить ${t.amount} ₽?") },
            confirmButton = {
                TextButton(onClick = {
                    transactions.remove(t)
                    saveNow()
                    pendingDelete = null
                }) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Отмена") }
            }
        )
    }

    // Диалог с итогами за текущий месяц
    if (showSummary) {
        MonthlySummaryDialog(
            transactions = transactions,
            onDismiss = { showSummary = false }
        )
    }
}

@Composable
fun financeTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF6200EE),
    unfocusedBorderColor = Color.Gray,
    focusedContainerColor = Color(0xFFF1F1F1),
    unfocusedContainerColor = Color(0xFFF1F1F1)
)

// Диалог с итогами за месяц
@Composable
fun MonthlySummaryDialog(
    transactions: List<Transaction>,
    onDismiss: () -> Unit
) {
    val now = Calendar.getInstance()
    val month = now.get(Calendar.MONTH)
    val year = now.get(Calendar.YEAR)

    // Операции только за текущий месяц
    val monthTx = transactions.filter {
        val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
        c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
    }

    // Подсчёт доходов и расходов
    val income = monthTx.filter { it.isIncome }.sumOf { it.amount }
    val expenses = monthTx.filter { !it.isIncome }
    val totalExpense = expenses.sumOf { it.amount }
    val netResult = income - totalExpense

    // Группировка расходов по категориям
    val byCategory = expenses.groupBy { it.category }
        .mapValues { it.value.sumOf { tx -> tx.amount } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Итоги за месяц") },
        text = {
            Column {
                Text("Доход за месяц: $income ₽")
                Text("Расход за месяц: $totalExpense ₽")
                Text(
                    text = "Итог: ${if (netResult >= 0) "+" else ""}$netResult ₽",
                    color = if (netResult >= 0)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(12.dp))
                Divider()
                Spacer(Modifier.height(12.dp))

                if (byCategory.isEmpty()) {
                    Text("Нет расходов за этот месяц")
                } else {
                    byCategory.forEach { (category, sum) ->
                        val percent =
                            if (totalExpense > 0) sum.toFloat() / totalExpense else 0f
                        Column(Modifier.fillMaxWidth()) {
                            Text("$category — $sum ₽ (${(percent * 100).toInt()}%)")
                            LinearProgressIndicator(
                                progress = percent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("ОК") }
        }
    )
}

// Сохранение операций в SharedPreferences
fun saveTransactions(context: Context, list: List<Transaction>) {
    val arr = JSONArray().apply {
        list.forEach {
            put(JSONObject().apply {
                put("amount", it.amount)
                put("isIncome", it.isIncome)
                put("category", it.category)
                put("timestamp", it.timestamp)
            })
        }
    }
    context.getSharedPreferences("finance", Context.MODE_PRIVATE)
        .edit()
        .putString("data", arr.toString())
        .apply()
}

// Загрузка операций из SharedPreferences
fun loadTransactions(context: Context): List<Transaction> {
    val prefs = context.getSharedPreferences("finance", Context.MODE_PRIVATE)
    val s = prefs.getString("data", null) ?: return emptyList()
    val arr = JSONArray(s)
    return List(arr.length()) {
        val o = arr.getJSONObject(it)
        Transaction(
            o.getInt("amount"),
            o.getBoolean("isIncome"),
            o.getString("category"),
            o.getLong("timestamp")
        )
    }
}
