package pt.personal.youtubeparado.phone.ui.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.personal.youtubeparado.phone.ui.components.EmptyState
import pt.personal.youtubeparado.phone.ui.components.ErrorState
import pt.personal.youtubeparado.phone.ui.components.LoadingOverlay
import pt.personal.youtubeparado.phone.ui.components.LoadingSkeleton
import pt.personal.youtubeparado.phone.ui.components.SectionTitle
import pt.personal.youtubeparado.phone.ui.components.VideoList

@Composable
fun SearchScreen(viewModel: SearchViewModel) {
    val ui by viewModel.ui.collectAsState()

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp)) {
        SectionTitle(
            title = "Pesquisar",
            subtitle = "Resultados vão para a fila do carro",
        )
        OutlinedTextField(
            value = ui.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Nome do vídeo ou canal") },
            trailingIcon = { Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary) },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                TextFieldDefaults.colors(
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
        )
        FilledTonalButton(
            onClick = viewModel::search,
            modifier = Modifier.padding(vertical = 12.dp),
        ) {
            Text("Pesquisar no YouTube")
        }

        when {
            ui.loading && ui.results.isEmpty() -> LoadingSkeleton()
            ui.error != null -> ErrorState(ui.error!!)
            ui.results.isEmpty() -> EmptyState("Escreve algo e toca em Pesquisar")
            else ->
                VideoList(
                    videos = ui.results,
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
                ) { video ->
                    viewModel.addToCar(video)
                }
        }
        LoadingOverlay(ui.loading && ui.results.isNotEmpty())
    }
}