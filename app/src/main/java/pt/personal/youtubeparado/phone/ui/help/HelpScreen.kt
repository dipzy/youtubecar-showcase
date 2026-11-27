package pt.personal.youtubeparado.phone.ui.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pt.personal.youtubeparado.phone.ui.components.SectionTitle

@Composable
fun HelpScreen() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionTitle(
                title = "Ajuda",
                subtitle = "Instalação, carro e limitações",
            )
        }
        item { HelpBlock("Instalar", INSTALL) }
        item { HelpBlock("Android Auto", ANDROID_AUTO) }
        item { HelpBlock("Primeira viagem (SEAT)", CHECKLIST) }
        item { HelpBlock("Android 14+ (sideload)", SIDELOAD) }
        item { HelpBlock("Sessão Google / pesquisa", GOOGLE) }
        item { HelpBlock("Widget no ecrã", WIDGET) }
        item { HelpBlock("Crashes (Firebase)", FIREBASE) }
    }
}

@Composable
private fun HelpBlock(title: String, body: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp),
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
        )
    }
}

private const val INSTALL =
    "APK em GitHub Releases. Ativa «fontes desconhecidas». Permite localização e notificações."

private const val ANDROID_AUTO =
    "Definições → Android Auto → 10× na versão (programador) → Unknown sources ON → " +
        "Personalizar launcher → Parado."

private const val CHECKLIST =
    "Parado: app no rádio, vídeo visível, play/pausa ok.\n" +
        "Em movimento: sem vídeo, mensagem de segurança, áudio no telemóvel.\n" +
        "Prepara vídeos no telemóvel antes de ligar o cabo."

private const val SIDELOAD =
    "Em telemóveis recentes, apps de vídeo sideloaded podem NÃO aparecer no launcher do Android Auto. " +
        "Unknown sources não garante visibilidade. Testa com USB; anota marca do telemóvel."

private const val GOOGLE =
    "Não é obrigatório para o carro. Só para playlists/pesquisa API no separador Biblioteca/Pesquisa. " +
        "APK GitHub = modo Partilhar. APK compilado com local.properties = pesquisa."

private const val WIDGET =
    "No telemóvel: ecrã principal → menu widgets → Parado. Mostra a fila e abre a app ao tocar."

private const val FIREBASE =
    "Opcional: coloca google-services.json (ver docs/FIREBASE_CRASHLYTICS.md) e recompila para relatórios de crash."