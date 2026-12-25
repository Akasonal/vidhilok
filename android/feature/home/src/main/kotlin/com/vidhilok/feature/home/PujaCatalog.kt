package com.vidhilok.feature.home

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.animation.core.tween
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vidhilok.core.designsystem.TiroFamily
import com.vidhilok.core.designsystem.formatRupees
import java.time.LocalDate

/*
 * The one puja list (design puja-shared.js): pictures, colours and descriptions. Home, Bookings and
 * the puja page all read it, so a change here changes every screen. Prices are never kept here:
 * they come from the server's price list ([PujaService]).
 */

/** A deity's picture and colours: [tint] card, [accent] buttons, [text]; [y] is where the picture is cropped from (0 top … 1 foot). */
internal enum class God(@param:DrawableRes val pic: Int, val tint: Color, val accent: Color, val text: Color, val y: Float) {
    VISHNU(R.drawable.puja_vishnu, Color(0xFFFBF4CB), Color(0xFF8A6A08), Color(0xFF51400A), .04f),
    SHIVA(R.drawable.puja_shiva, Color(0xFFE6EDF6), Color(0xFF456794), Color(0xFF263D5E), .14f),
    GANESH(R.drawable.puja_ganesh, Color(0xFFE7F1DC), Color(0xFF4A7530), Color(0xFF2B481A), .06f),
    HANUMAN(R.drawable.puja_hanuman, Color(0xFFFCE3CE), Color(0xFFB4501A), Color(0xFF6B2D0B), .04f),
    LAKSHMI(R.drawable.puja_lakshmi, Color(0xFFFBE1EB), Color(0xFFB03A6C), Color(0xFF691D3E), .22f),
    DURGA(R.drawable.puja_durga, Color(0xFFF8DAD5), Color(0xFFAE2A25), Color(0xFF641512), .18f),
    SURYA(R.drawable.puja_surya, Color(0xFFFDE6B4), Color(0xFF9C5A08), Color(0xFF5E3706), .22f),
    SARASWATI(R.drawable.puja_saraswati, Color(0xFFF3F0EA), Color(0xFF6E6552), Color(0xFF403A2E), .04f),
}

/** How a puja is done. */
enum class PujaMode { HOME, CALL, SAME_DAY }

/**
 * [id] is the server's service id. [call]: the line for "on call", or null when it is only done at
 * home. [muhurat]: the panchang's key when the puja needs a muhurat; its next date is then shown.
 */
internal class PujaInfo(
    val id: String, val god: God, val name: Localized, val deity: Localized, val best: Localized,
    val facts: List<Localized>, val why: Localized, val steps: Localized,
    val sameDay: Boolean = false, val call: Localized? = null, val muhurat: String? = null,
)

private fun L(mai: String, hi: String, en: String) = Localized(mai, hi, en)

private val NEEDS_MUHURAT = L("मुहूर्त जरूरी", "मुहूर्त ज़रूरी", "Needs a muhurat")
private val NOT_KHARMAS = L("खरमासमे नहि", "खरमास में नहीं", "Not in Kharmas")
private val FRIDAYS = L("शुक्र दिन", "शुक्रवार", "Fridays")

internal val PUJAS = listOf(
    PujaInfo(
        "satyanarayan-katha", God.VISHNU, L("सत्यनारायण कथा", "सत्यनारायण कथा", "Satyanarayan Katha"),
        L("भगवान विष्णु", "भगवान विष्णु", "Lord Vishnu"), L("पूर्णिमा", "पूर्णिमा", "Purnima"),
        listOf(L("खरमासमे सेहो शुभ", "खरमास में भी शुभ", "Good even in Kharmas"), L("गृह प्रवेशक बाद", "गृह प्रवेश के बाद", "After griha pravesh"), L("मनोकामना पूरा भेलापर", "मनोकामना पूरी होने पर", "When a wish comes true")),
        L(
            "सत्यनारायण भगवान विष्णुक सत्य-स्वरूप छथि। ई कथा घरमे शुभ शुरुआत लेल, मनोकामना पूरा भेलापर धन्यवाद देबाक लेल, वा पूर्णिमापर परिवारकेँ एक संग बैसेबाक लेल होइत अछि। पाँच छोट कथा एक्के बात कहैत अछि: वचन निभाउ, सत्यक संग रहू, आ जे भेटल तकर लेल कृतज्ञ रहू।",
            "सत्यनारायण भगवान विष्णु का सत्य-स्वरूप हैं। यह कथा घर में शुभ शुरुआत के लिए, मनोकामना पूरी होने पर धन्यवाद देने, या पूर्णिमा पर परिवार को साथ बैठाने के लिए की जाती है। पाँच छोटी कथाएँ एक ही बात कहती हैं: वचन निभाओ, सच के साथ रहो, और जो मिला उसके लिए कृतज्ञ रहो।",
            "Satyanarayan is Lord Vishnu in his form as truth. The katha is held to bless a new beginning, to give thanks when a wish is fulfilled, or to bring the family together on Purnima. Its five short stories say one thing: keep your word, stay with the truth, and be grateful for what you have.",
        ),
        L(
            "कलश स्थापना → गणेश-गौरी पूजन → नवग्रह → सत्यनारायण पूजन → पाँच अध्यायक कथा → आरती → प्रसाद",
            "कलश स्थापना → गणेश-गौरी पूजन → नवग्रह → सत्यनारायण पूजन → पाँच अध्याय की कथा → आरती → प्रसाद",
            "Kalash sthapana → Ganesh-Gauri puja → Navgraha → Satyanarayan puja → the five-chapter katha → aarti → prasad",
        ),
        sameDay = true, call = L("ऐप-कॉलपर संकल्प", "ऐप-कॉल पर संकल्प", "Sankalp on app call"),
    ),
    PujaInfo(
        "rudrabhishek", God.SHIVA, L("रुद्राभिषेक", "रुद्राभिषेक", "Rudrabhishek"),
        L("भगवान शिव", "भगवान शिव", "Lord Shiva"), L("सोम दिन", "सोमवार", "Mondays"),
        listOf(L("सोम दिन", "सोमवार", "Mondays"), L("प्रदोष", "प्रदोष", "Pradosh"), L("साओन, महाशिवरात्रि", "सावन, महाशिवरात्रि", "Shravan, Mahashivratri")),
        L(
            "रुद्राभिषेकमे रुद्र मंत्रक संग शिवलिंगकेँ जल, दूध, दही, मधु आ गंगाजलसँ स्नान कराओल जाइत अछि। परिवार ई मनक शांति, घरक स्वास्थ्य आ महादेवक प्रति प्रेम लेल करबैत अछि। सही तिथि पंडित जी अहाँक संग देखि कऽ तय करैत छथि।",
            "रुद्राभिषेक में रुद्र मंत्रों के साथ शिवलिंग को जल, दूध, दही, शहद और गंगाजल से स्नान कराया जाता है। परिवार इसे मन की शांति, घर के स्वास्थ्य और महादेव के प्रति प्रेम के लिए कराते हैं। सही तिथि पंडित जी आपके साथ देखकर तय करते हैं।",
            "In Rudrabhishek the Shivling is bathed with water, milk, curd, honey and ganga jal while the Rudra mantras are chanted. Families hold it for peace of mind, for health at home and out of love for Mahadev. Panditji checks the right tithi with you.",
        ),
        L(
            "संकल्प → गणेश पूजन → पंचामृत आ जलसँ अभिषेक → रुद्र पाठ → बेलपत्र अर्पण → आरती → प्रसाद",
            "संकल्प → गणेश पूजन → पंचामृत और जल से अभिषेक → रुद्र पाठ → बेलपत्र अर्पण → आरती → प्रसाद",
            "Sankalp → Ganesh puja → abhishek with panchamrit and water → Rudra path → offering of bel leaves → aarti → prasad",
        ),
        sameDay = true, call = L("मंदिरमे, अहाँक नामसँ", "मंदिर में, आपके नाम से", "At the temple, in your name"),
    ),
    PujaInfo(
        "griha-pravesh", God.GANESH, L("गृह प्रवेश", "गृह प्रवेश", "Griha Pravesh"),
        L("श्री गणेश", "श्री गणेश", "Shri Ganesh"), L("मुहूर्तपर", "मुहूर्त पर", "on a muhurat"),
        listOf(NEEDS_MUHURAT, NOT_KHARMAS, L("नव घर, फ्लैट", "नया घर, फ़्लैट", "New house or flat")),
        L(
            "नव घरमे रहब शुरू करबासँ पहिने ई पूजा होइत अछि। श्री गणेशसँ विघ्न दूर करबाक प्रार्थना होइत अछि, वास्तु देवताक सम्मान होइत अछि, आ परिवार कलशक संग पहिल बेर घरमे प्रवेश करैत अछि। एहि लेल शुभ मुहूर्त चाही।",
            "नए घर में रहना शुरू करने से पहले यह पूजा होती है। श्री गणेश से विघ्न दूर करने की प्रार्थना की जाती है, वास्तु देवता का सम्मान होता है, और परिवार कलश के साथ पहली बार घर में प्रवेश करता है। इसके लिए शुभ मुहूर्त चाहिए।",
            "This puja is held before a family starts living in a new home. Shri Ganesh is asked to remove obstacles, the Vastu deity is honoured, and the family enters together for the first time with the kalash. It needs an auspicious muhurat.",
        ),
        L(
            "द्वार पूजन → कलशक संग प्रवेश → गणेश पूजन → वास्तु आ नवग्रह पूजन → हवन → भनसाघरमे दूध औंटब → आरती",
            "द्वार पूजन → कलश के साथ प्रवेश → गणेश पूजन → वास्तु और नवग्रह पूजन → हवन → रसोई में दूध उबालना → आरती",
            "Puja at the door → entry with the kalash → Ganesh puja → Vastu and Navgraha puja → havan → boiling milk in the kitchen → aarti",
        ),
        muhurat = "गृहप्रवेश",
    ),
    PujaInfo(
        "sundarkand-path", God.HANUMAN, L("सुन्दरकाण्ड पाठ", "सुन्दरकाण्ड पाठ", "Sundarkand Path"),
        L("हनुमान जी", "हनुमान जी", "Hanuman ji"), L("मंगल, शनि", "मंगल, शनि", "Tue, Sat"),
        listOf(L("मंगल दिन", "मंगलवार", "Tuesdays"), L("शनि दिन", "शनिवार", "Saturdays"), L("हनुमान जयंती", "हनुमान जयंती", "Hanuman Jayanti")),
        L(
            "सुन्दरकाण्ड रामचरितमानसक ओ भाग अछि जाहिमे हनुमान जी समुद्र पार कऽ सीता माताकेँ ताकैत छथि। ई साहस आ भरोसाक कथा अछि। परिवार ई कठिन समयमे, नव काजसँ पहिने, वा संग बैसि कऽ गेबाक लेल करबैत अछि।",
            "सुन्दरकाण्ड रामचरितमानस का वह भाग है जिसमें हनुमान जी समुद्र पार करके सीता माता को ढूँढते हैं। यह हिम्मत और भरोसे की कथा है। परिवार इसे कठिन समय में, नए काम से पहले, या साथ बैठकर गाने के लिए कराते हैं।",
            "Sundarkand is the part of the Ramcharitmanas in which Hanuman ji crosses the ocean and finds Sita Mata. It is a story of courage and faith. Families hold it in hard times, before new work, or simply to sit and sing together.",
        ),
        L(
            "गणेश वंदना → हनुमान जीक पूजन → सुन्दरकाण्डक पूरा पाठ → हनुमान चालीसा → आरती → प्रसाद",
            "गणेश वंदना → हनुमान जी का पूजन → सुन्दरकाण्ड का पूरा पाठ → हनुमान चालीसा → आरती → प्रसाद",
            "Ganesh vandana → puja of Hanuman ji → the full Sundarkand path → Hanuman Chalisa → aarti → prasad",
        ),
        sameDay = true, call = L("मंगल, शनि", "मंगल, शनि", "Tue, Sat"),
    ),
    PujaInfo(
        "lakshmi-ganesh-puja", God.LAKSHMI, L("लक्ष्मी–गणेश पूजा", "लक्ष्मी–गणेश पूजा", "Lakshmi–Ganesh Puja"),
        L("माँ लक्ष्मी", "माँ लक्ष्मी", "Maa Lakshmi"), L("दोकान, घर", "दुकान, घर", "shop, home"),
        listOf(L("दीपावली", "दीपावली", "Deepavali"), L("नव दोकान", "नई दुकान", "New shop"), FRIDAYS),
        L(
            "माँ लक्ष्मी समृद्धिक आ श्री गणेश बुद्धि आ शुभ आरंभक देवता छथि, तेँ दुनूक पूजा संगे होइत अछि। दीपावलीपर, नव दोकान खोलैत काल, वा बही-खाताक शुरुआतपर परिवार आ व्यापारी ई पूजा करबैत छथि।",
            "माँ लक्ष्मी समृद्धि की और श्री गणेश बुद्धि और शुभ आरंभ के देवता हैं, इसलिए दोनों की पूजा साथ होती है। दीपावली पर, नई दुकान खोलते समय, या बही-खाते की शुरुआत पर परिवार और व्यापारी यह पूजा कराते हैं।",
            "Maa Lakshmi brings prosperity and Shri Ganesh brings wisdom and good beginnings, so they are worshipped together. Families and shopkeepers hold this puja on Deepavali, when opening a shop, or when starting new account books.",
        ),
        L(
            "कलश स्थापना → गणेश पूजन → लक्ष्मी पूजन → बही वा गल्लाक पूजन → दीप जराएब → आरती → प्रसाद",
            "कलश स्थापना → गणेश पूजन → लक्ष्मी पूजन → बही या गल्ले का पूजन → दीप जलाना → आरती → प्रसाद",
            "Kalash sthapana → Ganesh puja → Lakshmi puja → puja of the account book or cash box → lighting of lamps → aarti → prasad",
        ),
        sameDay = true,
    ),
    PujaInfo(
        "durga-saptashati-path", God.DURGA, L("दुर्गा सप्तशती पाठ", "दुर्गा सप्तशती पाठ", "Durga Saptashati Path"),
        L("माँ दुर्गा", "माँ दुर्गा", "Maa Durga"), L("नवरात्र", "नवरात्र", "Navratri"),
        listOf(L("नवरात्र", "नवरात्र", "Navratri"), L("अष्टमी", "अष्टमी", "Ashtami"), FRIDAYS),
        L(
            "दुर्गा सप्तशतीक तेरह अध्यायमे माँ दुर्गाक महिमा आ असुरपर हुनक विजयक वर्णन अछि। मिथिलामे नवरात्रपर घर-घर एकर पाठ होइत अछि। परिवार ई साहस, रक्षा आ माँक आशीर्वाद लेल करबैत अछि।",
            "दुर्गा सप्तशती के तेरह अध्यायों में माँ दुर्गा की महिमा और असुरों पर उनकी विजय का वर्णन है। मिथिला में नवरात्र पर घर-घर इसका पाठ होता है। परिवार इसे साहस, रक्षा और माँ के आशीर्वाद के लिए कराते हैं।",
            "The thirteen chapters of the Durga Saptashati tell of Maa Durga’s glory and her victory over the asuras. In Mithila it is read in many homes during Navratri. Families hold it for courage, protection and the Mother’s blessing.",
        ),
        L(
            "कलश स्थापना → गणेश पूजन → कवच, अर्गला, कीलक → तेरह अध्यायक पाठ → क्षमा प्रार्थना → आरती → प्रसाद",
            "कलश स्थापना → गणेश पूजन → कवच, अर्गला, कीलक → तेरह अध्याय का पाठ → क्षमा प्रार्थना → आरती → प्रसाद",
            "Kalash sthapana → Ganesh puja → Kavach, Argala, Keelak → path of the thirteen chapters → kshama prarthana → aarti → prasad",
        ),
    ),
    PujaInfo(
        "navgraha-shanti", God.SURYA, L("नवग्रह शांति", "नवग्रह शांति", "Navgraha Shanti"),
        L("सूर्य देव", "सूर्य देव", "Surya Dev"), L("नव साल", "नया साल", "new year"),
        listOf(L("नव साल", "नया साल", "New year"), L("जन्मदिन", "जन्मदिन", "Birthdays"), L("पैघ काजसँ पहिने", "बड़े काम से पहले", "Before a big step")),
        L(
            "एहि पूजामे सूर्य देवक संग नौ ग्रहक आदरसँ पूजन होइत अछि आ घरक शांति लेल प्रार्थना होइत अछि। परिवार ई नव साल, जन्मदिन वा कोनो पैघ काजसँ पहिने करबैत अछि। ई प्रार्थना अछि; हम कुंडली वा भविष्य नहि कहैत छी।",
            "इस पूजा में सूर्य देव के साथ नौ ग्रहों का आदर से पूजन होता है और घर की शांति के लिए प्रार्थना की जाती है। परिवार इसे नए साल, जन्मदिन या किसी बड़े काम से पहले कराते हैं। यह प्रार्थना है; हम कुंडली या भविष्य नहीं बताते।",
            "This puja honours the nine grahas, led by Surya Dev, with a prayer for peace at home. Families hold it at the new year, on a birthday or before a big step. It is a prayer; we do not offer horoscopes or predictions.",
        ),
        L(
            "संकल्प → गणेश पूजन → नवग्रह मंडल → हर ग्रहक मंत्र आ अर्पण → हवन → शांति पाठ → आरती",
            "संकल्प → गणेश पूजन → नवग्रह मंडल → हर ग्रह का मंत्र और अर्पण → हवन → शांति पाठ → आरती",
            "Sankalp → Ganesh puja → the Navgraha mandala → mantra and offering for each graha → havan → shanti path → aarti",
        ),
        sameDay = true, call = L("जाप अहाँक नामसँ", "जाप आपके नाम से", "Jaap in your name"),
    ),
    PujaInfo(
        "mundan", God.GANESH, L("मुंडन संस्कार", "मुंडन संस्कार", "Mundan Sanskar"),
        L("श्री गणेश", "श्री गणेश", "Shri Ganesh"), L("मुहूर्तपर", "मुहूर्त पर", "on a muhurat"),
        listOf(NEEDS_MUHURAT, NOT_KHARMAS, L("नेनाक संस्कार", "बच्चे का संस्कार", "A child’s sanskar")),
        L(
            "मुंडन नेनाक पहिल केश उतारबाक संस्कार अछि। परिवार नेनाक दीर्घ आयु, स्वास्थ्य आ नीक संस्कारक प्रार्थना करैत अछि। शुरुआत श्री गणेशक पूजनसँ होइत अछि। कोन वर्षमे हो, ई कुलक परंपरा आ मुहूर्तसँ तय होइत अछि।",
            "मुंडन बच्चे के पहले केश उतारने का संस्कार है। परिवार बच्चे की लंबी आयु, स्वास्थ्य और अच्छे संस्कार की प्रार्थना करता है। शुरुआत श्री गणेश के पूजन से होती है। किस वर्ष में हो, यह कुल की परंपरा और मुहूर्त से तय होता है।",
            "Mundan is the sanskar of a child’s first haircut. The family prays for long life, health and good values. It begins with the puja of Shri Ganesh. The right year depends on family tradition and the muhurat.",
        ),
        L(
            "संकल्प → गणेश पूजन → कुलदेवताक स्मरण → केश उतारब → स्नान आ नव वस्त्र → हवन → बूढ़-पुरानक आशीर्वाद",
            "संकल्प → गणेश पूजन → कुलदेवता का स्मरण → केश उतारना → स्नान और नए वस्त्र → हवन → बड़ों का आशीर्वाद",
            "Sankalp → Ganesh puja → remembering the family deity → the haircut → bath and new clothes → havan → blessings of the elders",
        ),
        muhurat = "मुण्डन",
    ),
    PujaInfo(
        "upanayan", God.SARASWATI, L("उपनयन (जनेउ)", "उपनयन (जनेऊ)", "Upanayan (Janeu)"),
        L("माँ सरस्वती", "माँ सरस्वती", "Maa Saraswati"), L("मुहूर्तपर", "मुहूर्त पर", "on a muhurat"),
        listOf(NEEDS_MUHURAT, NOT_KHARMAS, L("कएक दिनक तैयारी", "कई दिन की तैयारी", "Plan well ahead")),
        L(
            "उपनयनसँ विद्याक जीवन शुरू होइत अछि। बरुआ जनेउ धारण करैत छथि आ गुरुसँ गायत्री मंत्रक दीक्षा लैत छथि। मिथिलामे ई पैघ पारिवारिक संस्कार अछि। चित्र विद्याक देवी माँ सरस्वतीक अछि।",
            "उपनयन से विद्या का जीवन शुरू होता है। बालक जनेऊ धारण करता है और गुरु से गायत्री मंत्र की दीक्षा लेता है। मिथिला में यह बड़ा पारिवारिक संस्कार है। चित्र विद्या की देवी माँ सरस्वती का है।",
            "Upanayan marks the start of a life of learning. The boy receives the sacred thread and is taught the Gayatri mantra by his guru. In Mithila it is a major family sanskar. The picture shows Maa Saraswati, goddess of learning.",
        ),
        L(
            "गणेश पूजन → मातृका पूजन → मुंडन आ स्नान → जनेउ धारण → गायत्री मंत्र दीक्षा → हवन → भिक्षा → आशीर्वाद",
            "गणेश पूजन → मातृका पूजन → मुंडन और स्नान → जनेऊ धारण → गायत्री मंत्र दीक्षा → हवन → भिक्षा → आशीर्वाद",
            "Ganesh puja → Matrika puja → mundan and bath → wearing the janeu → Gayatri mantra diksha → havan → bhiksha → blessings",
        ),
        muhurat = "उपनयन",
    ),
)

internal fun pujaInfo(id: String): PujaInfo? = PUJAS.firstOrNull { it.id == id }

/** The next muhurat for a puja that needs one ("from 21 January"), or its usual time. */
internal fun PujaInfo.bestTime(p: Panchang?, today: LocalDate, lang: String): String {
    val d = muhurat?.let { k -> p?.muhurat?.firstOrNull { it.key == k }?.dates?.filter { !it.isBefore(today) }?.minOrNull() } ?: return best.pick(lang)
    val s = dateLabel(d, lang)
    return when (lang) { "en" -> "from $s"; "mai" -> "$s सँ"; else -> "$s से" }
}

internal object PjC {
    val sub = L("अहाँक नाम आ गोत्रसँ संकल्प", "आपके नाम और गोत्र से संकल्प", "Sankalp in your name and gotra")
    val title = L("पंडित जीसँ पूजा", "पंडित जी से पूजा", "Puja from Panditji")
    val all = L("सभ ›", "सब ›", "All ›")
    val home = L("🏠 घरपर", "🏠 घर पर", "🏠 At home")
    val call = L("📞 कॉलपर", "📞 कॉल पर", "📞 On call")
    val same = L("⚡ आइए", "⚡ आज ही", "⚡ Same day")
    val sameToo = L("⚡ आइए सेहो", "⚡ आज ही भी", "⚡ Same day too")
    val full = L("पूरा कीमत", "पूरी कीमत", "full price")
    val priceSoon = L("कीमत जल्दी", "कीमत जल्द", "Price soon")
    val see = L("देखू", "देखें", "See")
    val sdTitle = L("आइए पूजा चाही?", "आज ही पूजा चाहिए?", "Need a puja today?")
    val sdSub = L("ई सुविधा जल्दी खुजत", "यह सुविधा जल्द खुलेगी", "This opens soon")
    val sdSteps = listOf(
        L("पूजा आ कारण बताउ", "पूजा और कारण बताएँ", "Tell us the puja and why"),
        L("हम कॉल कऽ पंडित जी ताकब", "हम कॉल करके पंडित जी खोजेंगे", "We call and find a Panditji"),
        L("समय तय, टोकन, पुष्टि", "समय तय, टोकन, पुष्टि", "Time fixed, token, confirmed"),
    )
    val sdOpen = L("आइक पूजा कोना होएत, देखू", "आज की पूजा कैसे होगी, देखें", "See how a same-day puja works")
    val sdFine = L("पंडित जी भेटलापर मात्र टोकन। पहिने किछु नहि।", "पंडित जी मिलने पर ही टोकन। पहले कुछ नहीं।", "Token only once a Panditji is found. Nothing before that.")
}

@Composable
internal fun GodPicture(god: God, modifier: Modifier = Modifier, description: String? = null) {
    Image(
        painterResource(god.pic), description, modifier, contentScale = ContentScale.Crop,
        alignment = BiasAlignment(0f, god.y * 2 - 1),
        colorFilter = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.9f) }) },
    )
}

/** The rounded switch between ways of doing a puja. */
@Composable
internal fun <T> ModeSwitch(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, on: Color = HC.ink, onText: Color = Color(0xFFFFE8B8), onSelect: (T) -> Unit) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFEDE5D7)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        options.forEach { (k, text) ->
            val sel = k == selected
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(if (sel) on else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(k) }.semantics { this.selected = sel }.padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) { Text(text, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = if (sel) onText else Color(0xFF655E6E)) }
        }
    }
}

/** A puja's card: its deity, name, when it is done, its full price if we have one. */
@Composable
internal fun PujaPicCard(c: PujaInfo, mode: PujaMode, price: PujaService?, p: Panchang?, today: LocalDate, lang: String, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val g = c.god
    val shape = RoundedCornerShape(20.dp)
    Column(modifier.clip(shape).background(g.tint).border(1.dp, g.accent.copy(alpha = .28f), shape).clickable(role = Role.Button) { onOpen() }) {
        Box(Modifier.fillMaxWidth().height(128.dp)) {
            GodPicture(g, Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(34.dp).background(Brush.verticalGradient(listOf(g.tint.copy(alpha = 0f), g.tint))))
            if (mode == PujaMode.HOME && c.sameDay) Text(
                PjC.sameToo.pick(lang), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, color = g.text,
                modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).clip(CircleShape).background(Color(0xFFFFFCF6)).padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
        Column(Modifier.padding(start = 12.dp, end = 10.dp, top = 2.dp, bottom = 10.dp)) {
            Box(Modifier.heightIn(min = 42.dp), contentAlignment = Alignment.CenterStart) {
                Text(c.name.pick(lang), fontFamily = TiroFamily, fontSize = 16.sp, lineHeight = 20.sp, color = g.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text(
                if (mode == PujaMode.CALL) c.call!!.pick(lang) else c.deity.pick(lang) + " · " + c.bestTime(p, today, lang),
                fontSize = 11.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = g.text.copy(alpha = .85f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(Modifier.padding(top = 7.dp).heightIn(min = 34.dp), verticalAlignment = Alignment.CenterVertically) {
                val s = price.takeIf { mode == PujaMode.HOME }
                Column(Modifier.weight(1f)) {
                    if (s != null) {
                        Text(formatRupees(s.dakshinaPaise + s.kitPaise), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = g.text)
                        Text(PjC.full.pick(lang), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = g.text.copy(alpha = .85f), maxLines = 1)
                    } else if (mode == PujaMode.CALL) Text(PjC.priceSoon.pick(lang), fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = g.text.copy(alpha = .85f))
                }
                Text(PjC.see.pick(lang), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, modifier = Modifier.clip(CircleShape).background(g.accent).padding(horizontal = 13.dp, vertical = 6.dp))
            }
        }
    }
}

/**
 * Moves a row of cards on by one ([step]) every few seconds, and back to the start after the last. It stops for good once
 * the person swipes the row, and never moves with animations off or a screen reader on. [key]: a new list starts afresh.
 */
@Composable
internal fun DriftingRow(state: LazyListState, key: Any?, step: Dp) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { step.toPx() }
    val still = remember { stillPhone(ctx) || ctx.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    val dragged by state.interactionSource.collectIsDraggedAsState()
    var held by remember(key) { mutableStateOf(false) }
    LaunchedEffect(dragged, key) { if (dragged) held = true }
    LaunchedEffect(key, held) {
        if (still || held) return@LaunchedEffect
        while (true) {
            delay(3000)
            if (state.canScrollForward) state.animateScrollBy(px, tween(900)) else state.animateScrollToItem(0)
        }
    }
}

/** The swipeable row of puja cards for [mode], with a dot for each. Without a price list, cards still open their page. */
@Composable
internal fun PujaRow(mode: PujaMode, services: ServicesState, p: Panchang?, today: LocalDate, lang: String, onOpen: (String, PujaMode) -> Unit) {
    val prices = (services as? ServicesState.Ready)?.services?.associateBy { it.id }.orEmpty()
    val list = PUJAS.filter { if (mode == PujaMode.CALL) it.call != null else prices.isEmpty() || it.id in prices }
    val state = rememberLazyListState()
    DriftingRow(state, mode, 170.dp)
    Column {
        LazyRow(state = state, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), flingBehavior = rememberSnapFlingBehavior(state)) {
            items(list, key = { it.id }) { c -> PujaPicCard(c, mode, prices[c.id], p, today, lang, Modifier.width(158.dp)) { onOpen(c.id, mode) } }
        }
        val at by remember { derivedStateOf { if (!state.canScrollForward) Int.MAX_VALUE else state.firstVisibleItemIndex } }
        Row(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(list.size) { val on = it == at.coerceAtMost(list.lastIndex); Box(Modifier.height(6.dp).width(if (on) 20.dp else 6.dp).clip(CircleShape).background(if (on) HC.gold else Color(0xFFE2D8C6))) }
        }
        if (services is ServicesState.NotInYourCity) {
            Text(stringResource(R.string.not_in_city_short), fontSize = 12.5.sp, lineHeight = 18.sp, color = HC.ink2, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
        }
    }
}

/** "Need a puja today?": what will happen. It takes no message yet, because nothing on the server would receive it. */
@Composable
internal fun SameDayCard(lang: String, modifier: Modifier = Modifier, onOpen: (() -> Unit)? = null) {
    val shape = RoundedCornerShape(24.dp)
    Column(modifier.padding(horizontal = 14.dp).fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(Color(0xFF2A1418), Color(0xFF4A1E22), Color(0xFF7A3A1E)))).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFFF6C873), Color(0xFFD9862A)))), contentAlignment = Alignment.Center) { Text("⚡", fontSize = 19.sp) }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(PjC.sdTitle.pick(lang), fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFF4DE))
                Text(PjC.sdSub.pick(lang), fontSize = 12.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF6C873))
            }
        }
        Row(Modifier.padding(top = 11.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PjC.sdSteps.forEachIndexed { i, s ->
                Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .08f)).padding(8.dp)) {
                    Text(num(i + 1, lang), fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFFFE2A8))
                    Text(s.pick(lang), fontSize = 11.5.sp, lineHeight = 15.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF1DDBF))
                }
            }
        }
        Text(PjC.sdFine.pick(lang), fontSize = 12.sp, lineHeight = 16.sp, color = Color(0xFFE9CFA8), modifier = Modifier.padding(top = 10.dp))
        if (onOpen != null) PanSlab(PjC.sdOpen.pick(lang), Pan.book, Pan.bookFoot, Modifier.padding(top = 12.dp).fillMaxWidth()) { onOpen() }
    }
}
