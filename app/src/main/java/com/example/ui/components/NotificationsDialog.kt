package com.example.ui.components

import com.example.i18n.L

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.notify.ReadyItem

private val NOTIF_TYPES = listOf(
    "build" to L.t("🏗️ اكتمال البناء"),
    "boat" to L.t("⛵ وصول المراكب"),
    "prod" to L.t("💎 جاهزية السوق والورشة والمعصرة"),
    "wheel" to L.t("🎡 عجلة الحظ"),
    "wish" to L.t("🌠 أمنية النافورة اليومية")
)

/** جرس الإشعارات: ما هو جاهز الآن (يعمل حتى لو إشعارات الموبايل مقفولة) + مفاتيح تشغيل كل نوع. */
@Composable
fun NotificationsDialog(
    items: List<ReadyItem>,
    enabled: (String) -> Boolean,
    onToggle: (String, Boolean) -> Unit,
    systemAllowed: () -> Boolean,
    onOpenSystemSettings: () -> Unit,
    onItem: (Int) -> Unit,
    onClose: () -> Unit
) {
    val states = remember { mutableStateMapOf<String, Boolean>().apply { NOTIF_TYPES.forEach { put(it.first, enabled(it.first)) } } }
    Dialog(onDismissRequest = onClose) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xF008241A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(L.t("🔔 الإشعارات"), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)

                if (!systemAllowed()) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x33E76F51)).padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(L.t("إشعارات الموبايل مقفولة لهذه اللعبة، فلن يصلك تنبيه وأنت خارج اللعبة. ما هو جاهز يظهر هنا دائمًا."), color = Color.White, fontSize = 13.sp)
                        TextButton(onClick = onOpenSystemSettings) { Text(L.t("فتح إعدادات الإشعارات"), color = Color(0xFFFFD166)) }
                    }
                }

                Text(L.t("جاهز الآن"), color = Color(0xFFFFD166), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                if (items.isEmpty()) {
                    Text(L.t("لا شيء جاهز حاليًا ✨"), color = Color(0xFFB8F2E0), fontSize = 14.sp)
                } else {
                    for (it in items) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x2202C39A))
                                .border(1.dp, Color(0x6602C39A), RoundedCornerShape(12.dp))
                                .clickable { onItem(it.target); onClose() }.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(it.text, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("◀", color = Color(0xFFFFD166))
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(L.t("تنبيهات الموبايل"), color = Color(0xFFFFD166), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                for ((key, label) in NOTIF_TYPES) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Switch(checked = states[key] ?: true, onCheckedChange = { on -> states[key] = on; onToggle(key, on) })
                    }
                }
                Text(L.t("لا تصلك تنبيهات بين ١١ م و٨ ص."), color = Color(0xFFB8F2E0), fontSize = 12.sp)
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(L.t("إغلاق")) }
            }
        }
    }
}
