package com.rafay.worldcurrency

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.text.NumberFormat
import java.util.Locale

data class RatesResponse(
    val result: String,
    val base_code: String,
    val time_last_update_utc: String,
    val rates: Map<String, Double>
)

interface ExchangeRateApi {
    @GET("v6/latest/{base}")
    suspend fun latest(@Path("base") base: String): RatesResponse
}

private val api: ExchangeRateApi by lazy {
    Retrofit.Builder()
        .baseUrl("https://open.er-api.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(FrankfurterApi::class.java)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WorldCurrencyScreen() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldCurrencyScreen() {
    var base by remember { mutableStateOf("PKR") }
    var amount by remember { mutableStateOf("1") }
    var search by remember { mutableStateOf("") }
    var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var currencyNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var date by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            loading = true
            error = null
            try {
                val result = api.latest(base)
                if (result.result != "success") throw IllegalStateException("Rate provider error")
                rates = result.rates + (result.base_code to 1.0)
                currencyNames = result.rates.keys.associateWith { code ->
                    try { java.util.Currency.getInstance(code).getDisplayName(Locale.ENGLISH) } catch (_: Exception) { code }
                }
                date = result.time_last_update_utc
            } catch (e: Exception) {
                error = "Rates load nahi ho sake. Internet check karke dobara try karein."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(base) { refresh() }

    val number = amount.toDoubleOrNull() ?: 0.0
    val query = search.trim()
    val filteredRates = rates.entries
        .filter { (code, _) ->
            code != base && (
                code.contains(query, ignoreCase = true) ||
                (currencyNames[code] ?: "").contains(query, ignoreCase = true)
            )
        }
        .sortedBy { it.key }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("WorldCurrency", fontWeight = FontWeight.Bold) },
                    actions = {
                        IconButton(onClick = { refresh() }, enabled = !loading) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh rates")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
            ) {
                Text("Live currency converter", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded }
                ) {
                    OutlinedTextField(
                        value = if (currencyNames.isEmpty()) base else "$base — ${currencyNames[base] ?: base}",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Convert from") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        currencyNames.toSortedMap().forEach { (code, name) ->
                            DropdownMenuItem(
                                text = { Text("$code — $name") },
                                onClick = { base = code; expanded = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text(
                    if (date.isNotBlank()) "Rate date: $date" else "Rates are provided by Frankfurter",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp))
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search currency code or name (e.g. PKR, Pakistani Rupee)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Converted values",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredRates.toList()) { entry ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(entry.key, fontWeight = FontWeight.Bold)
                                    Text(currencyNames[entry.key] ?: entry.key, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(NumberFormat.getNumberInstance(Locale.US).format(number * entry.value))
                            }
                        }
                    }
                }
            }
        }
    }
}
