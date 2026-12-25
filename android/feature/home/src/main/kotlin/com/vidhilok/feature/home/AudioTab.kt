package com.vidhilok.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily

private object AuTx {
    private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)
    val title = L("ऑडियो पाठ", "ऑडियो पाठ", "Audio paath")
    val soon = L("जल्दी आबि रहल अछि", "जल्द आ रहा है", "Coming soon")
    val line = L("किताब सुनू, पंडित जीक स्वरमे। पाठ रिकॉर्ड होइते एतय सुनि सकब।", "किताब सुनें, पंडित जी की आवाज़ में। पाठ रिकॉर्ड होते ही यहाँ सुन पाएँगे।", "Listen to the books in a Panditji’s voice. You can play them here once they are recorded.")
    val until = L("ताबत पढ़ू", "तब तक पढ़ें", "Until then, read")
}

/** The Audio tab. Nothing is recorded yet, so it says that, keeps the wish to be told, and offers the books to read. */
@Composable
internal fun AudioTab(library: Load<List<BookSummary>>, onLoad: () -> Unit, lang: String, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { onLoad() }
    var wanted by remember { mutableStateOf("audio" in SoonPrefs.wanted(ctx)) }
    val books = (library as? Load.Ready)?.value.orEmpty()
    LazyColumn(Modifier.fillMaxSize().background(HC.ivory), contentPadding = PaddingValues(bottom = 24.dp)) {
        item(key = "head") {
            val shape = RoundedCornerShape(24.dp)
            Column(Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 14.dp)) {
                Text(AuTx.title.pick(lang), fontFamily = TiroFamily, fontSize = 26.sp, lineHeight = 34.sp, color = HC.ink, modifier = Modifier.padding(top = 14.dp, bottom = 10.dp).semantics { heading() })
                Column(Modifier.fillMaxWidth().clip(shape).background(Color(0xFFE9E3F8)).border(1.dp, Color(0x475B47A0), shape)) {
                    Image(painterResource(R.drawable.soon_audio), null, Modifier.fillMaxWidth().height(190.dp), contentScale = ContentScale.Crop)
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(AuTx.soon.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = Color(0xFF33246E))
                        Text(AuTx.line.pick(lang), fontSize = 15.sp, lineHeight = 22.sp, color = Color(0xFF33246E))
                        NotifyButton(wanted, lang) { wanted = "audio" in SoonPrefs.toggle(ctx, "audio") }
                    }
                }
                if (books.isNotEmpty()) Text(AuTx.until.pick(lang), fontFamily = TiroFamily, fontSize = 21.sp, lineHeight = 28.sp, color = HC.ink, modifier = Modifier.padding(top = 22.dp, bottom = 4.dp).semantics { heading() })
            }
        }
        items(books, key = { it.id }) { b ->
            val shape = RoundedCornerShape(18.dp)
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 5.dp).fillMaxWidth().clip(shape).background(Color.White).border(1.dp, Color(0xFFEFE6D8), shape).clickable(role = Role.Button) { onOpen(b.id) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GranthCover(b.id, 40.dp, Modifier.size(40.dp, 56.dp))
                Text(b.title.pick(lang), fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, color = HC.ink, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                Text("›", fontSize = 22.sp, color = HC.ink2)
            }
        }
    }
}
