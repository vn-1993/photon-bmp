package dev.frijol.photonbmp.desktop

import java.awt.BorderLayout
import java.awt.Color
import java.awt.ComponentOrientation
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Frame
import java.awt.GridLayout
import java.util.Locale
import javax.swing.BorderFactory
import javax.swing.JDialog
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JScrollPane

/**
 * Idiomas soportados por Photon BMP Desktop (mismo conjunto de 9 idiomas + Automático que Android).
 */
enum class DesktopLanguage(
    val code: String,
    val localeTag: String,
    val nativeName: String,
    val flag: String,
    val isRtl: Boolean = false,
) {
    SYSTEM("system", "", "Automático (Sistema)", "🌐", false),
    ES("es", "es", "Español", "🇪🇸", false),
    EN("en", "en", "English", "🇬🇧", false),
    FR("fr", "fr", "Français", "🇫🇷", false),
    PT("pt", "pt", "Português", "🇧🇷", false),
    IT("it", "it", "Italiano", "🇮🇹", false),
    TR("tr", "tr", "Türkçe", "🇹🇷", false),
    AR("ar", "ar", "العربية", "🇪🇬", true),
    UR("ur", "ur", "اردو", "🇵🇰", true),
    ZH("zh", "zh", "中文 (简体)", "🇨🇳", false);

    companion object {
        fun fromCode(code: String?): DesktopLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM

        fun resolveEffective(selected: DesktopLanguage, systemLocale: Locale = Locale.getDefault()): DesktopLanguage {
            if (selected != SYSTEM) return selected
            return when (systemLocale.language.lowercase(Locale.ROOT)) {
                "es" -> ES
                "fr" -> FR
                "pt" -> PT
                "it" -> IT
                "tr" -> TR
                "ar" -> AR
                "ur" -> UR
                "zh" -> ZH
                "en" -> EN
                else -> EN
            }
        }
    }
}

/**
 * Motor ligero de traducción multi-idioma (9 idiomas) para la interfaz Desktop.
 */
object DesktopI18n {
    var currentLanguage: DesktopLanguage = DesktopLanguage.SYSTEM
        set(value) {
            field = value
            effectiveLanguage = DesktopLanguage.resolveEffective(value)
        }

    var effectiveLanguage: DesktopLanguage = DesktopLanguage.resolveEffective(DesktopLanguage.SYSTEM)
        private set

    fun orientation(): ComponentOrientation =
        if (effectiveLanguage.isRtl) ComponentOrientation.RIGHT_TO_LEFT else ComponentOrientation.LEFT_TO_RIGHT

    private class Pack(
        val en: String,
        val fr: String,
        val pt: String,
        val it: String,
        val tr: String,
        val ar: String,
        val ur: String,
        val zh: String,
    ) {
        fun get(lang: DesktopLanguage): String = when (lang) {
            DesktopLanguage.EN -> en
            DesktopLanguage.FR -> fr
            DesktopLanguage.PT -> pt
            DesktopLanguage.IT -> it
            DesktopLanguage.TR -> tr
            DesktopLanguage.AR -> ar
            DesktopLanguage.UR -> ur
            DesktopLanguage.ZH -> zh
            DesktopLanguage.ES, DesktopLanguage.SYSTEM -> en
        }
    }

    private fun p(en: String, fr: String, pt: String, it: String, tr: String, ar: String, ur: String, zh: String) =
        Pack(en, fr, pt, it, tr, ar, ur, zh)

    private val table: Map<String, Pack> = mapOf(
        // Menús principales
        "Archivo" to p("File", "Fichier", "Arquivo", "File", "Dosya", "ملف", "فائل", "文件"),
        "Edición" to p("Edit", "Édition", "Editar", "Modifica", "Düzenle", "تحرير", "ترمیم", "编辑"),
        "Imagen" to p("Image", "Image", "Imagem", "Immagine", "Görüntü", "صورة", "تصویر", "图像"),
        "Estudio" to p("Studio", "Studio", "Estúdio", "Studio", "Stüdyo", "استوديو", "اسٹوڈیو", "工作室"),
        "Patterns" to p("Patterns", "Motifs", "Padrões", "Motivi", "Desenler", "الأنماط", "پیٹرنز", "织纹图案"),
        "Vista" to p("View", "Affichage", "Exibir", "Visualizza", "Görünüm", "عرض", "منظر", "视图"),
        "Ayuda" to p("Help", "Aide", "Ajuda", "Aiuto", "Yardım", "مساعدة", "مدد", "帮助"),

        // Acciones comunes
        "Inicio" to p("Home", "Accueil", "Início", "Home", "Ana Sayfa", "الرئيسية", "ہوم", "主页"),
        "Nuevo" to p("New", "Nouveau", "Novo", "Nuovo", "Yeni", "جديد", "نیا", "新建"),
        "Nuevo lienzo" to p("New Canvas", "Nouveau canevas", "Nova tela", "Nuova tela", "Yeni tuval", "لوحة جديدة", "نیا کینوس", "新建画布"),
        "Abrir" to p("Open", "Ouvrir", "Abrir", "Apri", "Aç", "فتح", "کھولیں", "打开"),
        "Guardar" to p("Save", "Enregistrer", "Salvar", "Salva", "Kaydet", "حفظ", "محفوظ کریں", "保存"),
        "Guardar como…" to p("Save As…", "Enregistrer sous…", "Salvar como…", "Salva con nome…", "Farklı kaydet…", "حفظ باسم…", "بطور محفوظ کریں…", "另存为…"),
        "Guardar RLE8" to p("Save RLE8", "Enregistrer RLE8", "Salvar RLE8", "Salva RLE8", "RLE8 Kaydet", "حفظ RLE8", "RLE8 محفوظ کریں", "保存 RLE8"),
        "Exportar PNG…" to p("Export PNG…", "Exporter PNG…", "Exportar PNG…", "Esporta PNG…", "PNG Dışa Aktar…", "تصدير PNG…", "PNG برآمد کریں…", "导出 PNG…"),
        "Exportar SVG" to p("Export SVG", "Exporter SVG", "Exportar SVG", "Esporta SVG", "SVG Dışa Aktar", "تصدير SVG", "SVG برآمد کریں", "导出 SVG"),
        "Deshacer" to p("Undo", "Annuler", "Desfazer", "Annulla", "Geri Al", "تراجع", "واپس", "撤销"),
        "Rehacer" to p("Redo", "Rétablir", "Refazer", "Ripristina", "Yinele", "إعادة", "دوبارہ", "重做"),
        "Ajustar" to p("Fit", "Ajuster", "Ajustar", "Adatta", "Sığdır", "ملاءمة", "فٹ کریں", "适应窗口"),
        "Cancelar" to p("Cancel", "Annuler", "Cancelar", "Annulla", "İptal", "إلغاء", "منسوخ کریں", "取消"),
        "Aplicar" to p("Apply", "Appliquer", "Aplicar", "Applica", "Uygula", "تطبيق", "لاگو کریں", "应用"),
        "Cerrar" to p("Close", "Fermer", "Fechar", "Chiudi", "Kapat", "إغلاق", "بند کریں", "关闭"),
        "Salir" to p("Exit", "Quitter", "Sair", "Esci", "Çıkış", "خروج", "باہر نکلیں", "退出"),
        "Actualizar" to p("Refresh", "Actualiser", "Atualizar", "Aggiorna", "Yenile", "تحديث", "تازہ کریں", "刷新"),
        "Copiar" to p("Copy", "Copier", "Copiar", "Copia", "Kopyala", "نسخ", "کاپی", "复制"),
        "Cortar" to p("Cut", "Couper", "Recortar", "Taglia", "Kes", "قص", "کٹ", "剪切"),
        "Pegar" to p("Paste", "Coller", "Colar", "Incolla", "Yapıştır", "لصق", "پیسٹ", "粘贴"),
        "Duplicar" to p("Duplicate", "Dupliquer", "Duplicar", "Duplica", "Çoğalt", "تكرار", "ڈپلیکیٹ", "复制对象"),
        "Eliminar" to p("Delete", "Supprimer", "Excluir", "Elimina", "Sil", "حذف", "حذف کریں", "删除"),
        "Agrupar" to p("Group", "Grouper", "Agrupar", "Raggruppa", "Grupla", "تجميع", "گروپ", "编组"),
        "Desagrupar" to p("Ungroup", "Dégrouper", "Desagrupar", "Separa", "Grubu çöz", "فك التجميع", "ان گروپ", "取消编组"),
        "Aplanar" to p("Flatten", "Aplatir", "Achatar", "Unisci", "Düzleştir", "دمج الطبقات", "فلیٹ کریں", "拼合图层"),
        "Aplanar todo" to p("Flatten All", "Tout aplatir", "Achatar tudo", "Unisci tutto", "Tümünü düzleştir", "دمج الكل", "سب فلیٹ کریں", "全部拼合"),
        "Aplanar sel." to p("Flatten Sel.", "Aplatir sél.", "Achatar sel.", "Unisci sel.", "Seçiliyi düzleştir", "دمج المحدد", "منتخب فلیٹ", "拼合选中"),

        // Herramientas
        "HERRAMIENTAS" to p("TOOLS", "OUTILS", "FERRAMENTAS", "STRUMENTI", "ARAÇLAR", "الأدوات", "ٹولز", "工具"),
        "Seleccionar" to p("Select", "Sélection", "Selecionar", "Seleziona", "Seç", "تحديد", "منتخب کریں", "选择"),
        "Sel. Área" to p("Area Select", "Sél. zone", "Sel. área", "Sel. area", "Alan seçimi", "تحديد منطقة", "علاقہ منتخب کریں", "区域选择"),
        "Mover" to p("Pan", "Déplacer", "Mover", "Sposta", "Kaydır", "تحريك", "ہلائیں", "平移"),
        "Pincel" to p("Brush", "Pinceau", "Pincel", "Pennello", "Fırça", "فرشاة", "برش", "画笔"),
        "Lápiz" to p("Freehand", "Main levée", "Lápis", "Mano libera", "Serbest çizim", "رسم حر", "فری ہینڈ", "手绘"),
        "Línea" to p("Line", "Ligne", "Linha", "Linea", "Çizgi", "خط", "لائن", "直线"),
        "Curva" to p("Curve", "Courbe", "Curva", "Curva", "Eğri", "منحنى", "کرو", "曲线"),
        "Rectángulo" to p("Rectangle", "Rectangle", "Retângulo", "Rettangolo", "Dikdörtgen", "مستطيل", "مستطیل", "矩形"),
        "Elipse" to p("Ellipse", "Ellipse", "Elipse", "Ellisse", "Elips", "بيضوي", "بیضوی", "椭圆"),
        "Triángulo" to p("Triangle", "Triangle", "Triângulo", "Triangolo", "Üçgen", "مثلث", "مثلث", "三角形"),
        "Relleno Área" to p("Flood Fill", "Remplissage", "Preench. área", "Riempi area", "Alan dolgusu", "ملء منطقة", "علاقہ بھریں", "区域填充"),
        "Relleno Color" to p("Replace Color", "Remplacer coul.", "Trocar cor", "Sostituisci col.", "Renk değiştir", "استبدال اللون", "رنگ تبدیل کریں", "全局换色"),
        "Gotero" to p("Eyedropper", "Pipette", "Conta-gotas", "Contagocce", "Damlalık", "قطارة", "آئی ڈراپر", "吸管"),
        "Contorno" to p("Contour", "Contour", "Contorno", "Contorno", "Kontur", "إطار", "کنٹور", "轮廓"),

        // Funciones principales
        "Convertir a BMP" to p("Convert to BMP", "Convertir BMP", "Converter BMP", "Converti BMP", "BMP'ye Dönüştür", "تحويل إلى BMP", "BMP میں بدلیں", "转换为 BMP"),
        "Importar encima" to p("Import Overlay", "Importer calque", "Importar camada", "Importa livello", "Katman İçe Aktar", "استيراد طبقة", "لیئر درآمد کریں", "导入叠加层"),
        "Vectorizar" to p("Vectorize", "Vectoriser", "Vetorizar", "Vettorizza", "Vektörleştir", "تحويل لمتجهات", "ویکٹرائز", "矢量化"),
        "Perfección" to p("Perfection", "Perfection", "Perfeição", "Perfezione", "Mükemmellik", "تحسين متكامل", "پرفیکشن", "完美净化"),
        "Refinar Bordes" to p("Refine Edges", "Affiner bords", "Refinar bordas", "Raffina bordi", "Kenarları İyileştir", "تحسين الحواف", "کنارے صاف کریں", "边缘优化"),
        "Ortogonales H/V" to p("Straighten H/V", "Droites H/V", "Retas H/V", "Rette H/V", "Düzleştir H/V", "تسوية أفقي/عمودي", "سیدھی لکیریں H/V", "水平/垂直拉直"),
        "Colisiones 8S" to p("8S Clashes", "Collisions 8S", "Colisões 8S", "Collisioni 8S", "8S Çakışmaları", "تعارضات 8S", "8S ٹکراؤ", "8S 冲突闭合"),
        "Recortar" to p("Crop", "Recadrer", "Recortar", "Ritaglia", "Kırp", "قص اللوحة", "کروپ کریں", "裁剪"),
        "Redimensionar lienzo…" to p("Resize Canvas…", "Redim. canevas…", "Redim. tela…", "Ridim. tela…", "Tuvali Boyutlandır…", "تغيير حجم اللوحة…", "کینوس سائز بدلیں…", "调整画布大小…"),
        "Lote RLE8" to p("Batch RLE8", "Lot RLE8", "Lote RLE8", "Batch RLE8", "Toplu RLE8", "ضغط جماعي RLE8", "بیچ RLE8", "批量 RLE8"),
        "App Android (QR)" to p("Android App (QR)", "App Android (QR)", "App Android (QR)", "App Android (QR)", "Android Uygulama (QR)", "تطبيق أندرويد (QR)", "اینڈرائیڈ ایپ (QR)", "安卓应用 (QR)"),
        "Buscar actualizaciones" to p("Check Updates", "Mises à jour", "Buscar atualiz.", "Controlla aggiorn.", "Güncellemeleri Denetle", "البحث عن تحديثات", "اپ ڈیٹس چیک کریں", "检查更新"),
        "Atajos de teclado" to p("Keyboard Shortcuts", "Raccourcis clavier", "Atalhos de teclado", "Scorciatoie", "Klavye Kısayolları", "اختصارات لوحة المفاتيح", "کی بورڈ شارٹ کٹس", "键盘快捷键"),
        "Apariencia y Tema" to p("Appearance & Theme", "Apparence & Thème", "Aparência e Tema", "Aspetto e Tema", "Görünüm ve Tema", "المظهر والسمة", "تھیم اور پس منظر", "外观与主题"),
        "Idioma" to p("Language", "Langue", "Idioma", "Lingua", "Dil", "اللغة", "زبان", "语言"),
        "Idioma de la aplicación" to p("Application Language", "Langue de l'application", "Idioma do aplicativo", "Lingua dell'app", "Uygulama Dili", "لغة التطبيق", "ایپ کی زبان", "应用语言"),
        "Automático (Sistema)" to p("Automatic (System)", "Automatique (Système)", "Automático (Sistema)", "Automatico (Sistema)", "Otomatik (Sistem)", "تلقائي (النظام)", "خودکار (سسٹم)", "自动（跟随系统）"),

        // Paneles y controles
        "Colores" to p("Colors", "Couleurs", "Cores", "Colori", "Renkler", "الألوان", "رنگ", "颜色"),
        "Capas" to p("Layers", "Calques", "Camadas", "Livelli", "Katmanlar", "الطبقات", "لیئرز", "图层"),
        "Inspector" to p("Inspector", "Inspecteur", "Inspetor", "Ispettore", "Denetleyici", "الخصائص", "انسپکٹر", "属性"),
        "Solo en lienzo" to p("In canvas only", "Sur le canevas", "Só na tela", "Solo su tela", "Sadece tuvalde", "في اللوحة فقط", "صرف کینوس پر", "仅画布颜色"),
        "Grosor" to p("Width", "Épaisseur", "Espessura", "Spessore", "Kalınlık", "السُمك", "موٹائی", "粗细"),
        "Relleno" to p("Fill", "Rempli", "Preench.", "Pieno", "Dolgu", "تعبئة", "بھرائی", "填充"),
        "Espejo" to p("Mirror", "Miroir", "Espelho", "Specchio", "Ayna", "مرآة", "مرر", "镜像"),
        "Reglas" to p("Rulers", "Règles", "Réguas", "Righelli", "Cetveller", "المساطر", "رولرز", "标尺"),
        "Guías" to p("Guides", "Repères", "Guias", "Guide", "Kılavuzlar", "الأدلة", "گائیڈز", "参考线"),
        "Píxeles" to p("Pixels", "Pixels", "Pixels", "Pixel", "Pikseller", "البكسل", "پکسلز", "像素网格"),
        "Lupa" to p("Loupe", "Loupe", "Lupa", "Lente", "Büyüteç", "العدسة", "لوپ", "放大镜"),
        "Proteger usados" to p("Protect used", "Protéger utilisés", "Proteger usados", "Proteggi usati", "Kullanılanları koru", "حماية المستخدم", "استعمال شدہ محفوظ کریں", "保护已用色"),
        "Quitar protecciones" to p("Clear protections", "Retirer protections", "Limpar proteções", "Rimuovi protezioni", "Korumaları temizle", "إلغاء الحماية", "تحفظ ہٹائیں", "清除保护"),
        "Todos" to p("All", "Tous", "Todos", "Tutti", "Tümü", "الكل", "سب", "全部"),
        "Recientes" to p("Recent", "Récents", "Recentes", "Recenti", "Son Kullanılan", "الأخيرة", "حالیہ", "最近"),
        "Solo BMP" to p("BMP Only", "BMP seul.", "Só BMP", "Solo BMP", "Sadece BMP", "BMP فقط", "صرف BMP", "仅 BMP"),
        "Volver al lienzo" to p("Back to Canvas", "Retour au canevas", "Voltar à tela", "Torna alla tela", "Tuvale Dön", "العودة للوحة", "کینوس پر واپس", "返回画布"),
        "Elegir carpeta…" to p("Choose Folder…", "Choisir dossier…", "Escolher pasta…", "Scegli cartella…", "Klasör Seç…", "اختر مجلدًا…", "فولڈر منتخب کریں…", "选择文件夹…"),
        "Buscar…" to p("Search…", "Rechercher…", "Buscar…", "Cerca…", "Ara…", "بحث…", "تلاش…", "搜索…"),
        "Espejo H" to p("Flip H", "Miroir H", "Espelhar H", "Rifletti H", "Yatay Çevir", "قلب أفقي", "افقی عکس", "水平翻转"),
        "Espejo V" to p("Flip V", "Miroir V", "Espelhar V", "Rifletti V", "Dikey Çevir", "قلب عمودي", "عمودی عکس", "垂直翻转"),
        "Rotar 90°" to p("Rotate 90°", "Pivoter 90°", "Girar 90°", "Ruota 90°", "90° Döndür", "تدوير 90°", "90° گھمائیں", "旋转 90°"),

        // Temas y fondos
        "Medianoche CAD" to p("Midnight CAD", "Minuit CAD", "Meia-noite CAD", "Mezzanotte CAD", "Gece Yarısı CAD", "منتصف الليل CAD", "مڈنائٹ CAD", "午夜 CAD"),
        "Oscuro Pro (Photoshop)" to p("Dark Pro (Photoshop)", "Sombre Pro (Photoshop)", "Escuro Pro (Photoshop)", "Scuro Pro (Photoshop)", "Koyu Pro (Photoshop)", "داكن احترافي", "ڈارک پرو", "专业深色"),
        "Photon Clásico (Claro)" to p("Photon Classic (Light)", "Photon Classique (Clair)", "Photon Clássico (Claro)", "Photon Classico (Chiaro)", "Photon Klasik (Açık)", "فوتون كلاسيكي (فاتح)", "فوٹون کلاسک (روشن)", "Photon 经典浅色"),
        "Gris Neutro (Contraste)" to p("Neutral Gray (Contrast)", "Gris neutre (Contraste)", "Cinza neutro (Contraste)", "Grigio neutro (Contrasto)", "Nötr Gri (Kontrast)", "رمادي محايد", "نیوٹرل گرے", "中性灰（高对比）"),
        "Del tema" to p("From theme", "Du thème", "Do tema", "Dal tema", "Temadan", "من السمة", "تھیم سے", "跟随主题"),
        "Blanco" to p("White", "Blanc", "Branco", "Bianco", "Beyaz", "أبيض", "سفید", "白色"),
        "Gris suave" to p("Light gray", "Gris clair", "Cinza claro", "Grigio chiaro", "Açık gri", "رمادي فاتح", "ہلکا سرمئی", "浅灰"),
        "Gris 50%" to p("Gray 50%", "Gris 50%", "Cinza 50%", "Grigio 50%", "Gri %50", "رمادي 50%", "سرمئی 50%", "50% 灰"),
        "Carbón" to p("Charcoal", "Charbon", "Carvão", "Carbone", "Kömür", "فحمي", "چارکول", "炭黑"),
        "Negro puro" to p("Pure black", "Noir pur", "Preto puro", "Nero puro", "Saf siyah", "أسود نقي", "خالص سیاہ", "纯黑"),
        "Azul pizarra" to p("Slate blue", "Bleu ardoise", "Azul ardósia", "Blu ardesia", "Arduvaz mavisi", "أزرق داكن", "سلیٹ نیلا", "板岩蓝"),
        "Tema de la interfaz" to p("Interface Theme", "Thème de l'interface", "Tema da interface", "Tema interfaccia", "Arayüz Teması", "سمة الواجهة", "انٹرفیس تھیم", "界面主题"),
        "Fondo alrededor del lienzo" to p("Canvas Backdrop", "Arrière-plan canevas", "Fundo da tela", "Sfondo tela", "Tuval Arka Planı", "خلفية اللوحة", "کینوس پس منظر", "画布背景色"),
        "Ayudas visuales del lienzo" to p("Canvas Visual Aids", "Aides visuelles", "Auxílios visuais", "Aiuti visivi", "Görsel Yardımcılar", "المساعدات البصرية", "بصری مدد", "画布辅助显示"),
        "Reglas graduadas (Agujas / Pasadas)" to p("Graduated Rulers (Needles / Courses)", "Règles graduées", "Réguas graduadas", "Righelli graduati", "Ölçekli Cetveller", "مساطر مدرجة", "درجہ بند رولرز", "刻度标尺（针数/转数）"),
        "Guías Santoni (centro 50% y cuartos 25%/75%)" to p("Santoni Guides (50% center & 25%/75% quarters)", "Repères Santoni (50%, 25%, 75%)", "Guias Santoni (50%, 25%, 75%)", "Guide Santoni (50%, 25%, 75%)", "Santoni Kılavuzları (%50, %25, %75)", "أدلة Santoni (50% و 25%/75%)", "Santoni گائیڈز", "Santoni 参考线 (50% / 25% / 75%)"),
        "Cuadrícula de píxeles al acercar (≥550%)" to p("Pixel Grid when zoomed in (≥550%)", "Grille de pixels (≥550%)", "Grade de pixels (≥550%)", "Griglia pixel (≥550%)", "Piksel Izgarası (≥%550)", "شبكة البكسل (≥550%)", "پکسل گرڈ (≥550%)", "放大像素网格 (≥550%)"),
        "Lupa de precisión al dibujar / gotero" to p("Precision Loupe while drawing / picking", "Loupe de précision", "Lupa de precisão", "Lente di precisione", "Hassas Büyüteç", "عدسة دقة", "درست لوپ", "绘制/取色放大镜"),

        // Diálogos
        "Después" to p("After", "Après", "Depois", "Dopo", "Sonra", "بعد", "بعد", "处理后"),
        "Cambios (Magenta)" to p("Changes (Magenta)", "Changements (Magenta)", "Alterações (Magenta)", "Modifiche (Magenta)", "Değişiklikler (Macenta)", "التغييرات (أرجواني)", "تبدیلیاں (میجنٹا)", "差异（品红）"),
        "Antes" to p("Before", "Avant", "Antes", "Prima", "Önce", "قبل", "پہلے", "处理前"),
        "Resultado" to p("Result", "Résultat", "Resultado", "Risultato", "Sonuç", "النتيجة", "نتیجہ", "结果"),
        "Antes / Después" to p("Before / After", "Avant / Après", "Antes / Depois", "Prima / Dopo", "Önce / Sonra", "قبل / بعد", "پہلے / بعد", "前后对比"),
        "Líneas (Nodos)" to p("Wireframe (Nodes)", "Fil de fer (Nœuds)", "Linhas (Nós)", "Linee (Nodi)", "Tel kafes (Düğümler)", "خطوط (عقد)", "لائنیں (نوڈز)", "线框（节点）"),
        "Original" to p("Original", "Original", "Original", "Originale", "Orijinal", "الأصل", "اصل", "原图"),
        "Listo" to p("Ready", "Prêt", "Pronto", "Pronto", "Hazır", "جاهز", "تیار", "就绪"),
    )

    fun translate(esText: String, lang: DesktopLanguage = effectiveLanguage): String {
        if (lang == DesktopLanguage.ES) return esText
        val pack = table[esText] ?: return esText
        return pack.get(lang)
    }
}

fun dtr(esText: String): String = DesktopI18n.translate(esText)

/**
 * Selector modal de idioma para Windows Desktop (9 idiomas + Automático del sistema).
 */
class DesktopLanguageDialog(
    owner: Frame,
    initialLanguage: DesktopLanguage,
    private val onSelect: (DesktopLanguage) -> Unit,
) : JDialog(owner, dtr("Idioma de la aplicación"), true) {

    init {
        val tc = DesktopThemeManager.colors
        setSize(400, 460)
        isResizable = false
        setLocationRelativeTo(owner)
        layout = BorderLayout()
        contentPane.background = tc.bg

        val header = JPanel(BorderLayout()).apply {
            background = tc.surface
            border = BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, tc.border),
                BorderFactory.createEmptyBorder(12, 16, 12, 16),
            )
            add(JLabel(dtr("Idioma de la aplicación"), DesktopIcons.action(DesktopActionIcon.LANGUAGE, 18, tc.accent), JLabel.LEFT).apply {
                foreground = tc.textPrimary; font = Font("Segoe UI", Font.BOLD, 15); iconTextGap = 8
            }, BorderLayout.WEST)
        }
        add(header, BorderLayout.NORTH)

        val list = JPanel(GridLayout(0, 1, 6, 6)).apply {
            background = tc.bg
            border = BorderFactory.createEmptyBorder(12, 16, 12, 16)
        }
        for (lang in DesktopLanguage.entries) {
            val active = lang == initialLanguage
            val btn = FlatButton(
                text = "${lang.flag}  ${lang.nativeName}${if (lang == DesktopLanguage.SYSTEM) "" else "  (${lang.code.uppercase()})"}",
                bg = if (active) tc.accentBg else tc.surfaceElevated,
                fg = if (active) Color.WHITE else tc.textPrimary,
                borderColor = if (active) tc.accent else tc.border,
                cornerRadius = 8,
            ).apply {
                preferredSize = Dimension(340, 34)
                font = Font("Segoe UI", if (active) Font.BOLD else Font.PLAIN, 13)
                addActionListener {
                    onSelect(lang)
                    dispose()
                }
            }
            list.add(btn)
        }
        add(JScrollPane(list).apply { border = null; viewport.background = tc.bg }, BorderLayout.CENTER)

        val footer = JPanel(FlowLayout(FlowLayout.RIGHT, 10, 8)).apply {
            background = tc.surface
            border = BorderFactory.createMatteBorder(1, 0, 0, 0, tc.border)
            add(FlatButton(dtr("Cerrar"), bg = tc.surfaceElevated, fg = tc.textPrimary, borderColor = tc.border).apply {
                addActionListener { dispose() }
            })
        }
        add(footer, BorderLayout.SOUTH)
    }
}
