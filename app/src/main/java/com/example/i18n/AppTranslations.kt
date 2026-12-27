package com.example.i18n

/**
 * Diccionario completo de traducciones técnicas (CAD / tejido circular Santoni / CorelDRAW PowerTRACE)
 * para los 8 idiomas soportados: ES, EN, FR, PT, IT, TR, AR, ZH.
 */
object AppTranslations {

    private data class Pack(
        val en: String,
        val fr: String,
        val pt: String,
        val it: String,
        val tr: String,
        val ar: String,
        val zh: String,
        val ur: String = en,
    ) {
        fun forLang(lang: AppLanguage): String = when (lang) {
            AppLanguage.EN -> en
            AppLanguage.FR -> fr
            AppLanguage.PT -> pt
            AppLanguage.IT -> it
            AppLanguage.TR -> tr
            AppLanguage.AR -> ar
            AppLanguage.UR -> ur
            AppLanguage.ZH -> zh
            AppLanguage.ES, AppLanguage.SYSTEM -> en
        }
    }

    private fun p(en: String, fr: String, pt: String, it: String, tr: String, ar: String, zh: String, ur: String = en) =
        Pack(en, fr, pt, it, tr, ar, zh, ur)

    /** Traducciones clave al Urdu (🇵🇰 اردو) para diseñadores textiles y de calcetería de Pakistán. */
    private val urduCore: Map<String, String> = mapOf(
        "Idioma" to "زبان",
        "Idioma de la aplicación" to "ایپ کی زبان",
        "Automático (Sistema)" to "خودکار (سسٹم)",
        "Dibujar" to "ڈرا کریں",
        "Figuras" to "اشکال",
        "Relleno" to "بھرائی",
        "Patterns" to "پیٹرنز",
        "Importar" to "درآمد کریں",
        "Vista" to "منظر",
        "Capas" to "لیئرز",
        "Guardar" to "محفوظ کریں",
        "Cancelar" to "منسوخ کریں",
        "Cerrar" to "بند کریں",
        "Aplicar" to "لاگو کریں",
        "Listo" to "مکمل",
        "Actualizar" to "اپ ڈیٹ",
        "Vectorizar" to "ویکٹرائز",
        "Suavizado" to "ہموار کریں",
        "Exportar SVG" to "SVG برآمد کریں",
        "Bote de Pintura" to "پینٹ بکٹ",
        "Reemplazar Color" to "رنگ تبدیل کریں",
        "Refinar Bordes" to "کنارے صاف کریں",
        "Ortogonales H/V" to "سیدھی لکیریں H/V",
        "Colisiones 8S" to "ٹکراؤ درستگی 8S",
        "Trazado Vectorial" to "ویکٹر ٹریس",
        "Recortar" to "کروپ کریں",
        "Recortar Lienzo (Crop)" to "کینوس کروپ کریں",
        "Auto-recortar márgenes" to "اضافی حاشیہ خودکار کاٹیں",
        "Cuadrícula de Píxeles" to "پکسل گرڈ",
        "Apariencia y Tema" to "تھیم اور پس منظر",
        "Tema" to "تھیم",
        "Lienzo limpio" to "خالی کینوس",
        "Abrir" to "کھولیں",
        "Galería" to "گیلری",
        "Guardar BMP estándar (8-bit)" to "معیاری 8-bit BMP محفوظ کریں",
        "Guardar BMP comprimido (RLE8 sin pérdida)" to "کمپریسڈ BMP (RLE8) محفوظ کریں",
        "Confirmar" to "تصدیق کریں",
        "Anular" to "منسوخ",
        "Confirmar unión" to "جوڑ کی تصدیق",
        "Anular unión" to "جوڑ ختم کریں",
        "Unión fija" to "جوڑ مقفل",
        "Unión fija · Anular" to "جوڑ مقفل · ختم کریں",
        "¿Fijar este punto de unión?" to "کیا اس جوڑ کو مقفل کریں؟",
        "Curva" to "کرو",
        "Línea" to "لائن",
        "Rectángulo" to "مستطیل",
        "Elipse" to "بیضوی",
        "Triángulo" to "مثلث",
        "Trazo" to "فری ہینڈ",
        "Imagen" to "تصویر",
        "Punto unido fijo · Ajusta el centro o el otro extremo (o anula unión)" to "جوڑ مقفل ہے · درمیانی نقطہ یا دوسرا سرا ایڈجسٹ کریں (یا جوڑ ختم کریں)",
        "Punto unido fijo · Arrastra los nodos libres o anula la unión" to "جوڑ مقفل ہے · آزاد نقاط کھینچیں یا جوڑ ختم کریں",
        "Unión detectada · Confirma o anula la unión" to "جوڑ مل گیا · تصدیق یا منسوخ کریں",
        "Unión confirmada · Punto fijo, ajusta el resto de la curva" to "جوڑ کی تصدیق ہو گئی · نقطہ مقفل ہے، باقی کرو ایڈجسٹ کریں",
        "Unión anulada · Punto libre" to "جوڑ ختم ہو گیا · نقطہ آزاد ہے",
        "Trazo confirmado · Dibuja el siguiente" to "لائن مکمل ہو گئی · اگلی بنائیں",
        "Área entera" to "پورا کینوس",
        "CORTE (transp.)" to "کٹ (شفاف)",
        "COPIA (mantiene)" to "کاپی (اصل محفوظ)",
        "Espejo H" to "افقی عکس",
        "Espejo V" to "عمودی عکس",
        "Rotar 90°" to "90° گھمائیں",
        "Quitar" to "ہٹائیں",
        "Todos" to "سب",
        "Solo" to "صرف",
        "VISIBLE:" to "مرئی:",
        "Enviar versión PC (Windows .exe)" to "PC ورژن (Windows .exe) لنک بھیجیں",
        "Descarga Photon BMP para PC (Windows .exe portátil)" to "PC کے لیے Photon BMP ڈاؤن لوڈ کریں (Windows .exe)",
        "Todas las versiones" to "تمام ورژنز",
        "Buscar actualizaciones" to "اپ ڈیٹس چیک کریں",
        "Menú" to "مینو",
        "Abanico" to "پنکھا مینو",
        "Guías Santoni" to "گائیڈ لائنز",
        "Espejo" to "آئینہ (مرر)",
        "Lupa" to "میگنیفائر",
        "Visita guiada interactiva" to "انٹرایکٹو گائیڈ",
        "ACERCA DE" to "ایپ کے بارے میں",
        "Correo electrónico" to "ای میل",
        "Omitir guía" to "چھوڑ دیں",
        "Siguiente" to "اگلا",
        "¡Empezar!" to "شروع کریں!",
        "Perfección" to "پرفیکشن",
        "Auto + Capas" to "آٹو + لیئرز",
        "Comprimir" to "کمپریس",
        "Compresión Masiva (RLE8)" to "بیچ کمپریشن (RLE8)",
        "Restaurar original" to "اصل بحال کریں",
        "Vista global" to "مکمل منظر",
        "CAPAS POR COLOR" to "رنگوں کی لیئرز",
        "Rojo" to "لال",
        "Negro" to "کالا",
        "Blanco" to "سفید",
        "Azul rey" to "نیلا",
        "Amarillo limón" to "پیلا",
        "Verde bandera" to "ہرا",
    )

    private val exact: Map<String, Pack> = linkedMapOf(
        // === Idioma / General ===
        "Idioma" to p("Language", "Langue", "Idioma", "Lingua", "Dil", "اللغة", "语言"),
        "Idioma de la aplicación" to p("App language", "Langue de l'application", "Idioma do aplicativo", "Lingua dell'app", "Uygulama dili", "لغة التطبيق", "应用语言"),
        "Automático (Sistema)" to p("Automatic (System)", "Automatique (Système)", "Automático (Sistema)", "Automatico (Sistema)", "Otomatik (Sistem)", "تلقائي (النظام)", "自动（跟随系统）"),
        "Cambia el idioma al instante sin perder tu diseño actual." to p(
            "Switches language instantly without losing your current design.",
            "Change la langue instantanément sans perdre votre dessin.",
            "Muda o idioma na hora sem perder seu desenho atual.",
            "Cambia lingua all'istante senza perdere il disegno.",
            "Mevcut tasarımınızı kaybetmeden dili anında değiştirir.",
            "يبدّل اللغة فوراً دون فقدان تصميمك الحالي.",
            "立即切换语言，不会丢失当前设计。",
        ),
        "Cancelar" to p("Cancel", "Annuler", "Cancelar", "Annulla", "İptal", "إلغاء", "取消"),
        "Cerrar" to p("Close", "Fermer", "Fechar", "Chiudi", "Kapat", "إغلاق", "关闭"),
        "Aplicar" to p("Apply", "Appliquer", "Aplicar", "Applica", "Uygula", "تطبيق", "应用"),
        "Guardar" to p("Save", "Enregistrer", "Salvar", "Salva", "Kaydet", "حفظ", "保存"),
        "Aceptar" to p("OK", "OK", "OK", "OK", "Tamam", "موافق", "确定"),
        "Más tarde" to p("Later", "Plus tard", "Mais tarde", "Più tardi", "Daha sonra", "لاحقاً", "稍后"),
        "Listo" to p("Done", "Terminé", "Pronto", "Fatto", "Hazır", "تم", "完成"),

        // === Categorías Dock Inferior ===
        "Dibujar" to p("Draw", "Dessiner", "Desenhar", "Disegna", "Çiz", "رسم", "绘制"),
        "Figuras" to p("Shapes", "Formes", "Formas", "Forme", "Şekiller", "أشكال", "图形"),
        "Relleno" to p("Fill", "Remplir", "Preencher", "Riempi", "Dolgu", "تعبئة", "填充"),
        "Patterns" to p("Patterns", "Motifs", "Padrões", "Punti", "Desenler", "أنماط", "组织花型"),
        "Importar" to p("Import", "Importer", "Importar", "Importa", "İçe Aktar", "استيراد", "导入"),
        "Vista" to p("View", "Vue", "Vista", "Vista", "Görünüm", "عرض", "视图"),
        "Capas" to p("Layers", "Calques", "Camadas", "Livelli", "Katmanlar", "طبقات", "图层"),

        // === Herramientas de Dibujo / Selección / Dock Flotante ===
        "ACCESO RÁPIDO" to p("QUICK ACCESS", "ACCÈS RAPIDE", "ACESSO RÁPIDO", "ACCESSO RAPIDO", "HIZLI ERİŞİM", "وصول سريع", "快捷工具"),
        "Izq" to p("Left", "Gau", "Esq", "Sin", "Sol", "يسار", "左"),
        "Arr" to p("Top", "Haut", "Topo", "Alto", "Üst", "أعلى", "顶"),
        "Selec." to p("Select", "Sélec.", "Selec.", "Selez.", "Seç", "تحديد", "选择"),
        "Seleccionar" to p("Select", "Sélectionner", "Selecionar", "Seleziona", "Seç", "تحديد", "选择"),
        "Área" to p("Area", "Zone", "Área", "Area", "Alan", "منطقة", "区域"),
        "Sel. Área" to p("Area Sel.", "Sél. Zone", "Sel. Área", "Sel. Area", "Alan Seç", "تحديد منطقة", "区域选择"),
        "Área entera" to p("Full area", "Zone totale", "Área total", "Area intera", "Tüm alan", "كل المساحة", "全选区域"),
        "Seleccionar área entera" to p("Select entire canvas", "Sélectionner tout", "Selecionar área inteira", "Seleziona tutta l'area", "Tüm alanı seç", "تحديد كامل اللوحة", "选择整个画布"),
        "Mover" to p("Pan", "Déplacer", "Mover", "Sposta", "Kaydır", "تحريك", "移动"),
        "Mover Vista" to p("Pan View", "Déplacer vue", "Mover Vista", "Sposta vista", "Görünümü Kaydır", "تحريك العرض", "平移视图"),
        "Curva" to p("Curve", "Courbe", "Curva", "Curva", "Eğri", "منحنى", "曲线"),
        "Curva Bézier" to p("Bézier Curve", "Courbe Bézier", "Curva Bézier", "Curva Bézier", "Bézier Eğrisi", "منحنى بيزيه", "贝塞尔曲线"),
        "Línea" to p("Line", "Ligne", "Linha", "Linea", "Çizgi", "خط", "直线"),
        "Línea V6" to p("Line", "Ligne", "Linha", "Linea", "Çizgi", "خط", "直线"),
        "Trazo" to p("Freehand", "Main levée", "Traço", "Mano libera", "Serbest", "رسم حر", "手绘"),
        "Trazo Libre" to p("Freehand", "Main levée", "Traço Livre", "Mano libera", "Serbest Çizim", "رسم حر", "自由画笔"),
        "Lápiz" to p("Pencil", "Crayon", "Lápis", "Matita", "Kalem", "قلم", "铅笔"),
        "Cuadro" to p("Rect", "Rect.", "Retâng.", "Rett.", "Kare", "مستطيل", "矩形"),
        "Rectángulo" to p("Rectangle", "Rectangle", "Retângulo", "Rettangolo", "Dikdörtgen", "مستطيل", "矩形"),
        "Elipse" to p("Ellipse", "Ellipse", "Elipse", "Ellisse", "Elips", "بيضوي", "椭圆"),
        "Triángulo" to p("Triangle", "Triangle", "Triângulo", "Triangolo", "Üçgen", "مثلث", "三角形"),
        "Gotero" to p("Eyedropper", "Pipette", "Conta-gotas", "Contagocce", "Damlalık", "قطّارة", "取色器"),
        "Contorno" to p("Contour", "Contour", "Contorno", "Contorno", "Kontur", "حدود", "描边轮廓"),
        "Relleno Área" to p("Area Fill", "Rempl. Zone", "Preench. Área", "Riempi Area", "Alan Dolgu", "تعبئة منطقة", "区域填充"),
        "Relleno Color" to p("Color Replace", "Rempl. Couleur", "Trocar Cor", "Sost. Colore", "Renk Değiştir", "استبدال لون", "全局换色"),
        "Relleno: Sí" to p("Fill: On", "Rempli: Oui", "Cheio: Sim", "Pieno: Sì", "Dolgu: Açık", "تعبئة: نعم", "填充：开"),
        "Solo borde" to p("Outline only", "Contour seul", "Só borda", "Solo bordo", "Sadece kenar", "إطار فقط", "仅描边"),
        "Grosor" to p("Width", "Épaisseur", "Espessura", "Spessore", "Kalınlık", "السُمك", "线宽"),
        "Snap 15°" to p("Snap 15°", "Aimant 15°", "Alinhar 15°", "Snap 15°", "15° Hizala", "زاوية 15°", "15°对齐"),
        "EXTENDER:" to p("EXTEND:", "ÉTENDRE :", "ESTENDER:", "ESTENDI:", "UZAT:", "تمديد:", "延伸："),
        "EXTENDER" to p("EXTEND", "ÉTENDRE", "ESTENDER", "ESTENDI", "UZAT", "تمديد", "延伸"),
        "Sin espejo" to p("No mirror", "Sans miroir", "Sem espelho", "No specchio", "Ayna yok", "بدون مرآة", "无镜像"),
        "Cara 360|360" to p("Face 360|360", "Face 360|360", "Face 360|360", "Lato 360|360", "Yüz 360|360", "وجه 360|360", "单面 360|360"),
        "Cilindro 720|720" to p("Cylinder 720|720", "Cylindre 720|720", "Cilindro 720|720", "Cilindro 720|720", "Silindir 720|720", "أسطوانة 720|720", "整筒 720|720"),
        "LUPA:" to p("LOUPE:", "LOUPE :", "LUPA:", "LENTE:", "BÜYÜTEÇ:", "عدسة:", "放大镜："),
        "Zoom -" to p("Zoom -", "Zoom -", "Zoom -", "Zoom -", "Uzaklaştır", "تصغير", "缩小"),
        "Ajustar" to p("Fit", "Ajuster", "Ajustar", "Adatta", "Sığdır", "ملاءمة", "适应"),
        "Zoom +" to p("Zoom +", "Zoom +", "Zoom +", "Zoom +", "Yakınlaştır", "تكبير", "放大"),
        "Quitar Pattern" to p("Clear Pattern", "Retirer motif", "Remover Padrão", "Rimuovi punto", "Deseni Kaldır", "إزالة النمط", "清除花型"),

        // === Barra Superior / Tablet / Acciones ===
        "Galería" to p("Gallery", "Galerie", "Galeria", "Galleria", "Galeri", "المعرض", "图库"),
        "Vectorizar" to p("Vectorize", "Vectoriser", "Vetorizar", "Vettorizza", "Vektörleştir", "تحويل لمتجه", "矢量化"),
        "Vectorizar (Corel)" to p("Vectorize (Corel)", "Vectoriser (Corel)", "Vetorizar (Corel)", "Vettorizza (Corel)", "Vektörleştir (Corel)", "تحويل لمتجه (كوريل)", "矢量化 (Corel)"),
        "Importar encima" to p("Import overlay", "Importer calque", "Importar sobre", "Importa sopra", "Üzerine aktar", "استيراد طبقة", "叠加导入"),
        "Importar encima (PNG/JPG/BMP)" to p("Import overlay (PNG/JPG/BMP)", "Importer calque (PNG/JPG/BMP)", "Importar sobre (PNG/JPG/BMP)", "Importa sopra (PNG/JPG/BMP)", "Üzerine aktar (PNG/JPG/BMP)", "استيراد صورة فوق التصميم", "叠加导入图片 (PNG/JPG/BMP)"),
        "Actualizar" to p("Update", "Mise à jour", "Atualizar", "Aggiorna", "Güncelle", "تحديث", "检查更新"),
        "Buscando…" to p("Checking…", "Recherche…", "Buscando…", "Verifica…", "Kontrol…", "جارٍ الفحص…", "检查中…"),
        "Colores" to p("Colors", "Couleurs", "Cores", "Colori", "Renkler", "الألوان", "颜色"),
        "Pattern" to p("Pattern", "Motif", "Padrão", "Punto", "Desen", "نمط", "花型"),
        "Capa Base" to p("Base Layer", "Calque base", "Camada Base", "Livello base", "Taban Katman", "الطبقة الأساسية", "基础层"),
        "Objetos" to p("Objects", "Objets", "Objetos", "Oggetti", "Nesneler", "العناصر", "对象"),

        // === PowerTRACE Vectorizar ===
        "Vectorizar (PowerTRACE)" to p("Vectorize (PowerTRACE)", "Vectoriser (PowerTRACE)", "Vetorizar (PowerTRACE)", "Vettorizza (PowerTRACE)", "Vektörleştir (PowerTRACE)", "تحويل إلى متجه (PowerTRACE)", "矢量化 (PowerTRACE)"),
        "Vectorizar · PowerTRACE" to p("Vectorize · PowerTRACE", "Vectoriser · PowerTRACE", "Vetorizar · PowerTRACE", "Vettorizza · PowerTRACE", "Vektörleştir · PowerTRACE", "متجهات · PowerTRACE", "矢量化 · PowerTRACE"),
        "Convierte mapas de bits a curvas Bézier cúbicas suaves (como CorelDRAW): control de detalle, suavizado, esquinas, eliminación de fondo y exportación SVG o BMP limpio." to p(
            "Converts bitmaps to smooth cubic Bézier curves (like CorelDRAW): detail, smoothing, corners, background removal, and SVG or clean BMP export.",
            "Convertit les bitmaps en courbes de Bézier lisses (comme CorelDRAW) : détail, lissage, coins, suppression du fond et export SVG ou BMP propre.",
            "Converte bitmaps em curvas Bézier suaves (como no CorelDRAW): detalhe, suavização, cantos, remoção de fundo e exportação SVG ou BMP limpo.",
            "Converte bitmap in curve Bézier fluide (come CorelDRAW): dettaglio, levigatura, angoli, rimozione sfondo ed export SVG o BMP pulito.",
            "Bitmap görüntüleri düzgün Bézier eğrilerine dönüştürür (CorelDRAW gibi): detay, yumuşatma, köşe ayarı, arka plan silme ve SVG/BMP dışa aktarım.",
            "يحوّل الصور النقطية إلى منحنيات بيزيه ناعمة (مثل CorelDRAW): التحكم بالتفاصيل والتنعيم والزوايا وإزالة الخلفية وتصدير SVG أو BMP نظيف.",
            "将位图转换为平滑三次贝塞尔曲线（类似 CorelDRAW）：细节、平滑度、拐角控制、自动去背景以及导出 SVG 或无锯齿 BMP。",
        ),
        "Vectorizar imagen (PNG / JPG / BMP)…" to p("Vectorize image (PNG / JPG / BMP)…", "Vectoriser une image (PNG / JPG / BMP)…", "Vetorizar imagem (PNG / JPG / BMP)…", "Vettorizza immagine (PNG / JPG / BMP)…", "Görüntü vektörleştir (PNG / JPG / BMP)…", "تحويل صورة (PNG / JPG / BMP)…", "矢量化图片 (PNG / JPG / BMP)…"),
        "Vectorizar lienzo actual" to p("Vectorize current canvas", "Vectoriser le canevas actuel", "Vetorizar tela atual", "Vettorizza tela corrente", "Mevcut tuvali vektörleştir", "تحويل اللوحة الحالية", "矢量化当前画布"),
        "Configuración" to p("Settings", "Paramètres", "Configurações", "Impostazioni", "Ayarlar", "الإعدادات", "设置"),
        "TIPO DE VECTORIZACIÓN (COREL)" to p("TRACE TYPE (COREL)", "TYPE DE VECTORISATION (COREL)", "TIPO DE VETORIZAÇÃO (COREL)", "TIPO DI VETTORIZZAZIONE (COREL)", "VEKTÖR TİPİ (COREL)", "نوع التحويل (COREL)", "矢量化类型 (COREL)"),
        "Logotipo" to p("Logo", "Logo", "Logotipo", "Logo", "Logo", "شعار", "徽标"),
        "Pocos colores, bordes muy limpios" to p("Few colors, very crisp edges", "Peu de couleurs, bords nets", "Poucas cores, bordas limpas", "Pochi colori, bordi nitidi", "Az renk, keskin kenarlar", "ألوان قليلة وحواف نظيفة", "少色、极清晰边缘"),
        "Logo detallado" to p("Detailed Logo", "Logo détaillé", "Logo detalhado", "Logo dettagliato", "Detaylı Logo", "شعار مفصل", "精细徽标"),
        "Conserva texto fino y detalles" to p("Keeps fine text and details", "Préserve texte fin et détails", "Mantém texto fino e detalhes", "Mantiene testi fini e dettagli", "İnce yazı ve detayları korur", "يحافظ على النصوص الدقيقة", "保留精细文字和细节"),
        "Clipart" to p("Clipart", "Clipart", "Clipart", "Clipart", "Küçük Resim", "رسم توضيحي", "剪贴画"),
        "Ilustraciones y dibujos a color" to p("Color illustrations & artwork", "Illustrations et dessins couleur", "Ilustrações e desenhos coloridos", "Illustrazioni e disegni a colori", "Renkli çizimler ve grafikler", "رسومات توضيحية ملونة", "彩色插图与图形"),
        "Dibujo lineal" to p("Line Art", "Dessin au trait", "Desenho linear", "Disegno al tratto", "Çizgi Sanatı", "رسم خطي", "线条图"),
        "Alto contraste (2 colores)" to p("High contrast (2 colors)", "Haut contraste (2 couleurs)", "Alto contraste (2 cores)", "Alto contrasto (2 colori)", "Yüksek kontrast (2 renk)", "تباين عالٍ (لونان)", "高对比度（2色）"),
        "Alta calidad" to p("High Quality", "Haute qualité", "Alta qualidade", "Alta qualità", "Yüksek Kalite", "جودة عالية", "高质量"),
        "Máxima fidelidad y colores" to p("Maximum fidelity & colors", "Fidélité et couleurs maximales", "Máxima fidelidade e cores", "Massima fedeltà e colori", "Maksimum doğruluk ve renk", "أعلى دقة وألوان", "最高还原度与多色"),
        "Resultado" to p("Result", "Résultat", "Resultado", "Risultato", "Sonuç", "النتيجة", "结果"),
        "Antes / Después" to p("Before / After", "Avant / Après", "Antes / Depois", "Prima / Dopo", "Önce / Sonra", "قبل / بعد", "对比"),
        "Líneas (Nodos)" to p("Wireframe", "Filaire (Nœuds)", "Linhas (Nós)", "Contorni (Nodi)", "Tel Kafes", "الخطوط والعقد", "线框节点"),
        "Original" to p("Original", "Original", "Original", "Originale", "Orijinal", "الأصل", "原图"),
        "Detalle" to p("Detail", "Détail", "Detalhe", "Dettaglio", "Detay", "التفاصيل", "细节"),
        "Conserva formas pequeñas y precisión del contorno" to p("Preserves small shapes and contour accuracy", "Conserve les petites formes et la précision", "Preserva formas pequenas e precisão", "Conserva piccole forme e precisione", "Küçük şekilleri ve hat doğruluğunu korur", "يحافظ على الأشكال الصغيرة ودقة الحدود", "保留小图形和轮廓精度"),
        "Suavizado" to p("Smoothing", "Lissage", "Suavização", "Levigatura", "Yumuşatma", "التنعيم", "平滑度"),
        "Elimina dientes de sierra y suaviza curvas Bézier" to p("Removes jagged pixels and smooths Bézier curves", "Supprime les escaliers et lisse les courbes Bézier", "Remove serrilhado e suaviza curvas Bézier", "Elimina scalettature e leviga le curve Bézier", "Merdiven etkisini giderir ve eğrileri yumuşatır", "يزيل التعرجات وينعّم منحنيات بيزيه", "消除锯齿并平滑贝塞尔曲线"),
        "Suavizado de esquinas" to p("Corner smoothness", "Lissage des coins", "Suavização de cantos", "Levigatura angoli", "Köşe yumuşatma", "تنعيم الزوايا", "拐角平滑度"),
        "Bajo = esquinas rectas vivas · Alto = esquinas redondeadas" to p("Low = sharp corners · High = rounded corners", "Bas = coins vifs · Haut = coins arrondis", "Baixo = cantos vivos · Alto = arredondados", "Basso = angoli vivi · Alto = arrotondati", "Düşük = keskin köşeler · Yüksek = yuvarlak köşeler", "منخفض = زوايا حادة · مرتفع = زوايا مستديرة", "低 = 锐利拐角 · 高 = 圆润拐角"),
        "Eliminar color de fondo automáticamente" to p("Remove background color automatically", "Supprimer automatiquement la couleur de fond", "Remover cor de fundo automaticamente", "Rimuovi automaticamente lo sfondo", "Arka plan rengini otomatik sil", "إزالة لون الخلفية تلقائياً", "自动移除背景色"),
        "Realzar bordes y limpiar ruido JPEG antes de vectorizar" to p("Sharpen edges and clean JPEG noise before tracing", "Renforcer les bords et nettoyer le bruit JPEG", "Realçar bordas e limpar ruído JPEG", "Migliora i bordi e pulisci il rumore JPEG", "Kenarları keskinleştir ve JPEG gürültüsünü temizle", "تحسين الحواف وتنظيف ضوضاء JPEG", "矢量化前锐化边缘并去除 JPEG 噪点"),
        "Ancho salida (agujas)" to p("Output width (needles)", "Largeur (aiguilles)", "Largura (agulhas)", "Larghezza (aghi)", "Genişlik (iğne)", "العرض (إبر)", "输出宽度（针数）"),
        "Alto salida (pasadas)" to p("Output height (courses)", "Hauteur (rangs)", "Altura (carreiras)", "Altezza (ranghi)", "Yükseklik (sıra)", "الارتفاع (صفوف)", "输出高度（路数）"),
        "N.º colores:" to p("Colors:", "Nb couleurs :", "N.º cores:", "N. colori:", "Renk sayısı:", "عدد الألوان:", "颜色数："),
        "Eliminado / Transparente" to p("Removed / Transparent", "Supprimé / Transparent", "Removido / Transparente", "Rimosso / Trasparente", "Kaldırıldı / Şeffaf", "محذوف / شفاف", "已移除/透明"),
        "Exportar SVG" to p("Export SVG", "Exporter SVG", "Exportar SVG", "Esporta SVG", "SVG Dışa Aktar", "تصدير SVG", "导出 SVG"),
        "Usar como BMP" to p("Use as BMP", "Utiliser en BMP", "Usar como BMP", "Usa come BMP", "BMP Olarak Kullan", "استخدام كـ BMP", "用作 BMP"),
        "Insertar Vectores" to p("Insert Vectors", "Insérer Vecteurs", "Inserir Vetores", "Inserisci Vettori", "Vektörleri Ekle", "إدراج متجهات", "插入矢量层"),
        "Reemplazar con Vectores" to p("Replace with Vectors", "Remplacer par Vecteurs", "Substituir por Vetores", "Sostituisci con Vettori", "Vektörlerle Değiştir", "استبدال بمتجهات", "替换为矢量"),
        "Calculando contornos Bézier…" to p("Tracing Bézier contours…", "Calcul des courbes Bézier…", "Calculando curvas Bézier…", "Calcolo curve Bézier…", "Bézier hatları hesaplanıyor…", "جارٍ حساب المنحنيات…", "正在计算贝塞尔轮廓…"),
        "Trazando curvas Bézier…" to p("Tracing Bézier curves…", "Tracé des courbes Bézier…", "Traçando curvas Bézier…", "Tracciamento curve Bézier…", "Bézier eğrileri çiziliyor…", "جارٍ رسم منحنيات بيزيه…", "正在绘制贝塞尔曲线…"),
        "Marca 2+ colores para fusionarlos, toca el ojo para ocultar/quitar fondo o toca el color Photon para cambiar su índice." to p(
            "Select 2+ colors to merge, tap the eye to hide/remove background, or tap the Photon color to remap its index.",
            "Cochez 2+ couleurs pour fusionner, touchez l'œil pour masquer le fond ou la couleur Photon pour changer son index.",
            "Marque 2+ cores para unir, toque no olho para ocultar o fundo ou na cor Photon para trocar seu índice.",
            "Seleziona 2+ colori per unirli, tocca l'occhio per nascondere lo sfondo o il colore Photon per cambiare indice.",
            "Birleştirmek için 2+ renk seçin, arka planı gizlemek için göze veya indeksi değiştirmek için Photon rengine dokunun.",
            "حدد لونين أو أكثر للدمج، أو اضغط على العين لإخفاء الخلفية، أو لون Photon لتغيير رقمه.",
            "勾选 2 个及以上颜色以合并，点眼睛图标隐藏/去背景，点 Photon 颜色可更改色号。",
        ),

        // === Guardar / Conversión SDI → DIS ===
        "Guardar 💾" to p("Save 💾", "Enregistrer 💾", "Salvar 💾", "Salva 💾", "Kaydet 💾", "حفظ 💾", "保存 💾"),
        "Convertir a DIS…" to p("Convert to DIS…", "Convertir en DIS…", "Converter para DIS…", "Converti in DIS…", "DIS'e Dönüştür…", "تحويل إلى DIS…", "转换为 DIS…"),
        "Guardar diseño actual en SDI" to p("Save current design to SDI", "Enregistrer le modèle dans SDI", "Salvar desenho atual em SDI", "Salva disegno attuale in SDI", "Mevcut tasarımı SDI'ye kaydet", "حفظ التصميم الحالي في SDI", "保存当前设计到 SDI"),
        "Guardar BMP en…" to p("Save BMP as…", "Enregistrer BMP sous…", "Salvar BMP em…", "Salva BMP in…", "BMP Olarak Kaydet…", "حفظ BMP في…", "另存 BMP 到…"),
        "Convertir SDI → DIS" to p("Convert SDI → DIS", "Convertir SDI → DIS", "Converter SDI → DIS", "Converti SDI → DIS", "SDI → DIS Dönüştür", "تحويل SDI ← DIS", "转换 SDI → DIS"),
        "COLORES DEL MACHOTE" to p("TEMPLATE COLORS (SDI)", "COULEURS DU MODÈLE (SDI)", "CORES DO MOLDE (SDI)", "COLORI DEL MODELLO (SDI)", "ŞABLON RENKLERİ (SDI)", "ألوان القالب (SDI)", "样板颜色 (SDI)"),
        "Sin puntada" to p("No stitch", "Sans point", "Sem ponto", "Senza punto", "Desen yok", "بدون غرزة", "无组织"),
        "Sin puntada (dejar sólido)" to p("No stitch (keep solid)", "Sans point (laisser uni)", "Sem ponto (deixar sólido)", "Senza punto (lascia pieno)", "Desen yok (düz bırak)", "بدون غرزة (لون مصمت)", "无组织（保持纯色）"),
        "CARPETA BASE (SDI / DIS)" to p("BASE FOLDER (SDI / DIS)", "DOSSIER BASE (SDI / DIS)", "PASTA BASE (SDI / DIS)", "CARTELLA BASE (SDI / DIS)", "ANA KLASÖR (SDI / DIS)", "المجلد الأساسي (SDI / DIS)", "基础文件夹 (SDI / DIS)"),
        "Elegir carpeta" to p("Choose folder", "Choisir dossier", "Escolher pasta", "Scegli cartella", "Klasör seç", "اختيار مجلد", "选择文件夹"),
        "Guardar machote en SDI" to p("Save template in SDI", "Enregistrer dans SDI", "Salvar molde em SDI", "Salva modello in SDI", "Şablonu SDI'ye kaydet", "حفظ القالب في SDI", "保存样板到 SDI"),
        "RECETAS (color sólido → puntada)" to p("RECIPES (solid color → stitch)", "RECETTES (couleur → point)", "RECEITAS (cor → ponto)", "RICETTE (colore → punto)", "REÇETELER (renk → desen)", "الوصفات (لون ← غرزة)", "配方（纯色 → 组织）"),
        "Nombre de la receta" to p("Recipe name", "Nom de la recette", "Nome da receita", "Nome ricetta", "Reçete adı", "اسم الوصفة", "配方名称"),
        "Guardar receta" to p("Save recipe", "Enregistrer", "Salvar receita", "Salva ricetta", "Reçeteyi kaydet", "حفظ الوصفة", "保存配方"),
        "Convertir a DIS" to p("Convert to DIS", "Convertir en DIS", "Converter para DIS", "Converti in DIS", "DIS'e Dönüştür", "تحويل إلى DIS", "转换为 DIS"),
        "Aún no hay recetas guardadas." to p("No saved recipes yet.", "Aucune recette enregistrée.", "Nenhuma receita salva ainda.", "Nessuna ricetta salvata.", "Henüz kayıtlı reçete yok.", "لا توجد وصفات محفوظة بعد.", "暂无已保存的配方。"),
        "No se detectaron colores en el lienzo." to p("No colors detected on canvas.", "Aucune couleur détectée.", "Nenhuma cor detectada na tela.", "Nessun colore rilevato.", "Tuvalde renk algılanmadı.", "لم يتم اكتشاف ألوان في اللوحة.", "画布中未检测到颜色。"),

        // === Conversión a BMP Photon ===
        "Convertir a BMP Photon" to p("Convert to Photon BMP", "Convertir en BMP Photon", "Converter para BMP Photon", "Converti in BMP Photon", "Photon BMP'ye Dönüştür", "تحويل إلى Photon BMP", "转换为 Photon BMP"),
        "Abrir directo (BMP nativo, sin reconvertir)" to p("Open directly (native BMP, no reconversion)", "Ouvrir directement (BMP natif)", "Abrir direto (BMP nativo)", "Apri diretto (BMP nativo)", "Doğrudan aç (yerel BMP)", "فتح مباشر (BMP أصلي)", "直接打开（原生 BMP，不重新转换）"),
        "Mejorar nitidez y limpiar ruido (anti-JPEG)" to p("Sharpen & denoise (anti-JPEG)", "Netteté et débruitage (anti-JPEG)", "Melhorar nitidez e ruído (anti-JPEG)", "Nitidezza e pulizia (anti-JPEG)", "Netleştir ve parazit temizle", "تحسين الحدة وتنظيف ضوضاء JPEG", "锐化并降噪（抗 JPEG 噪点）"),
        "Colores:" to p("Colors:", "Couleurs :", "Cores:", "Colori:", "Renkler:", "الألوان:", "颜色数："),
        "Brillo · limpia claros contaminados de oscuros" to p("Highlights · cleans dark speckles in light areas", "Haute lumière · nettoie les zones claires", "Brilho · limpa áreas claras", "Luci · pulisce zone chiare", "Parlaklık · açık alanları temizler", "الإضاءة · تنظيف المناطق الفاتحة", "高光 · 清理亮部杂点"),
        "Sombras · limpia oscuros contaminados de claros" to p("Shadows · cleans light speckles in dark areas", "Ombres · nettoie les zones sombres", "Sombras · limpa áreas escuras", "Ombre · pulisce zone scure", "Gölgeler · koyu alanları temizler", "الظلال · تنظيف المناطق الداكنة", "阴影 · 清理暗部杂点"),
        "LIMPIEZA PROFESIONAL" to p("PROFESSIONAL CLEANUP", "NETTOYAGE PROFESSIONNEL", "LIMPEZA PROFISSIONAL", "PULIZIA PROFESSIONALE", "PROFESYONEL TEMİZLİK", "تنظيف احترافي", "专业清理"),
        "Limpiar motas" to p("Remove speckles", "Retirer taches", "Limpar manchas", "Rimuovi macchie", "Benek temizle", "إزالة الشوائب", "去杂点"),
        "Suavizar bordes" to p("Smooth edges", "Lisser les bords", "Suavizar bordas", "Leviga bordi", "Kenar yumuşat", "تنعيم الحواف", "平滑边缘"),
        "Vectorizar como CorelDRAW (PowerTRACE)…" to p("Vectorize like CorelDRAW (PowerTRACE)…", "Vectoriser comme CorelDRAW (PowerTRACE)…", "Vetorizar como CorelDRAW (PowerTRACE)…", "Vettorizza come CorelDRAW (PowerTRACE)…", "CorelDRAW gibi vektörleştir (PowerTRACE)…", "تحويل لمتجه مثل CorelDRAW (PowerTRACE)…", "像 CorelDRAW 一样矢量化 (PowerTRACE)…"),
        "Ancho (agujas)" to p("Width (needles)", "Largeur (aiguilles)", "Largura (agulhas)", "Larghezza (aghi)", "Genişlik (iğne)", "العرض (إبر)", "宽度（针数）"),
        "Alto (pasadas)" to p("Height (courses)", "Hauteur (rangs)", "Altura (carreiras)", "Altezza (ranghi)", "Yükseklik (sıra)", "الارتفاع (صفوف)", "高度（路数）"),
        "Usar como lienzo" to p("Use as canvas", "Utiliser comme canevas", "Usar como tela", "Usa come tela", "Tuval olarak kullan", "استخدام كلوحة", "设为画布"),

        // === Contorno ===
        "COLOR DEL CONTORNO" to p("CONTOUR COLOR", "COULEUR DU CONTOUR", "COR DO CONTORNO", "COLORE CONTORNO", "KONTUR RENGİ", "لون الحد", "描边颜色"),
        "GROSOR" to p("THICKNESS", "ÉPAISSEUR", "ESPESSURA", "SPESSORE", "KALINLIK", "السُمك", "粗细"),
        "Proteger" to p("Protect", "Protéger", "Proteger", "Proteggi", "Koru", "حماية", "保护"),
        "Quitar protección" to p("Unprotect", "Déprotéger", "Desproteger", "Sblocca", "Korumayı kaldır", "إلغاء الحماية", "取消保护"),
        "Protegido: el contorno no lo toca" to p("Protected: untouched by contour", "Protégé : intact", "Protegido: o contorno não toca", "Protetto: il contorno non lo tocca", "Korumalı: kontur dokunmaz", "محمي: لا يتأثر بالحد", "已保护：描边不会覆盖"),
        "Calculando vista previa…" to p("Calculating preview…", "Calcul de l'aperçu…", "Calculando prévia…", "Calcolo anteprima…", "Önizleme hesaplanıyor…", "جارٍ حساب المعاينة…", "正在计算预览…"),

        // === Importar Encima ===
        "Importar Encima del BMP" to p("Import Overlay on BMP", "Importer sur le BMP", "Importar sobre o BMP", "Importa sopra il BMP", "BMP Üzerine Aktar", "استيراد فوق BMP", "叠加导入到 BMP"),
        "Colores y Tamaño de Imagen" to p("Image Colors & Size", "Couleurs et taille", "Cores e Tamanho da Imagem", "Colori e dimensioni", "Görüntü Renkleri ve Boyutu", "ألوان وحجم الصورة", "图片颜色与尺寸"),
        "Colocar en lienzo" to p("Place on canvas", "Placer sur le canevas", "Colocar na tela", "Posiziona su tela", "Tuvale yerleştir", "وضع على اللوحة", "放置到画布"),
        "Guardar cambios" to p("Save changes", "Enregistrer", "Salvar alterações", "Salva modifiche", "Değişiklikleri kaydet", "حفظ التغييرات", "保存更改"),

        // === Galería ===
        "Más recientes primero · Toca un archivo para convertirlo a BMP" to p("Newest first · Tap a file to convert to BMP", "Plus récents d'abord · Touchez pour convertir en BMP", "Mais recentes primeiro · Toque para converter em BMP", "Più recenti prima · Tocca per convertire in BMP", "En yeniler üstte · BMP'ye dönüştürmek için dokunun", "الأحدث أولاً · اضغط على ملف لتحويله إلى BMP", "按最新排序 · 点击文件转换为 BMP"),
        "Faltan las fotos del equipo (MediaStore)." to p("Device photos access needed.", "Accès aux photos requis.", "Falta acesso às fotos do aparelho.", "Accesso alle foto necessario.", "Cihaz fotoğraflarına erişim gerekli.", "يلزم إذن الوصول لصور الجهاز.", "需要设备相册访问权限。"),
        "Permitir acceso" to p("Allow access", "Autoriser", "Permitir acesso", "Consenti", "İzin ver", "السماح بالوصول", "允许访问"),
        "Buscando imágenes…" to p("Searching images…", "Recherche d'images…", "Buscando imagens…", "Ricerca immagini…", "Görüntüler aranıyor…", "جارٍ البحث عن الصور…", "正在搜索图片…"),
        "No se encontraron imágenes." to p("No images found.", "Aucune image trouvée.", "Nenhuma imagem encontrada.", "Nessuna immagine trovata.", "Görüntü bulunamadı.", "لم يتم العثور على صور.", "未找到图片。"),
        "Equipo" to p("Device", "Appareil", "Aparelho", "Dispositivo", "Cihaz", "الجهاز", "本机"),

        // === Actualizaciones GitHub ===
        "Nueva actualización disponible" to p("New update available", "Nouvelle mise à jour disponible", "Nova atualização disponível", "Nuovo aggiornamento disponibile", "Yeni güncelleme mevcut", "تحديث جديد متوفر", "发现新版本更新"),
        "Descargar e instalar" to p("Download & install", "Télécharger et installer", "Baixar e instalar", "Scarica e installa", "İndir ve kur", "تنزيل وتثبيت", "下载并安装"),
        "Ver release en GitHub" to p("View release on GitHub", "Voir sur GitHub", "Ver release no GitHub", "Vedi su GitHub", "GitHub'da görüntüle", "عرض الإصدار على GitHub", "在 GitHub 查看版本"),
        "Permitir instalación" to p("Allow installation", "Autoriser l'installation", "Permitir instalação", "Consenti installazione", "Kuruluma izin ver", "السماح بالتثبيت", "允许安装"),
        "Instalar ahora" to p("Install now", "Installer maintenant", "Instalar agora", "Installa ora", "Şimdi kur", "تثبيت الآن", "立即安装"),
        "Instalar APK descargado" to p("Install downloaded APK", "Installer l'APK téléchargé", "Instalar APK baixado", "Installa APK scaricato", "İndirilen APK'yı kur", "تثبيت APK الذي تم تنزيله", "安装已下载的 APK"),
        "APK descargado. Activa «Permitir desde esta fuente» para Photon BMP y luego toca «Instalar ahora»." to p(
            "APK downloaded. Enable 'Allow from this source' for Photon BMP, then tap 'Install now'.",
            "APK téléchargé. Activez « Autoriser cette source » pour Photon BMP, puis touchez « Installer maintenant ».",
            "APK baixado. Ative 'Permitir desta fonte' para o Photon BMP e toque em 'Instalar agora'.",
            "APK scaricato. Attiva 'Consenti da questa origine' per Photon BMP, poi tocca 'Installa ora'.",
            "APK indirildi. Photon BMP için 'Bu kaynaktan izin ver' seçeneğini açın, ardından 'Şimdi kur'a dokunun.",
            "تم تنزيل APK. فعّل «السماح من هذا المصدر» لـ Photon BMP ثم اضغط «تثبيت الآن».",
            "APK 已下载。请为 Photon BMP 开启“允许安装来自此来源的应用”，然后点击“立即安装”。",
        ),

        // === Limpieza 1:1 (Dentado y Choques 8S) ===
        "Limpieza 1:1 · Dentado y Choques 8S" to p("1:1 Cleanup · De-jag & 8S Clashes", "Nettoyage 1:1 · Crénelage & Chocs 8S", "Limpeza 1:1 · Serrilhado e Choques 8S", "Pulizia 1:1 · Seghettatura e Scontri 8S", "1:1 Temizlik · Tırtık ve 8S Çakışma", "تنظيف 1:1 · الحواف المسننة وتصادمات 8S", "1:1 清理 · 去锯齿与 8S 碰撞"),
        "Limpiar Dentado" to p("Clean Jagged Edges", "Lisser crénelage", "Limpar Serrilhado", "Pulisci seghettatura", "Tırtıkları Temizle", "تنظيف الحواف المسننة", "清理锯齿"),
        "Dentado" to p("De-jag", "Crénelage", "Serrilhado", "Seghettat.", "Tırtık", "المسنن", "去锯齿"),
        "Choques 8S" to p("8S Clashes", "Chocs 8S", "Choques 8S", "Scontri 8S", "8S Çakışma", "تصادمات 8S", "8S 碰撞"),
        "Vista previa de limpieza" to p("Cleanup preview", "Aperçu nettoyage", "Prévia da limpeza", "Anteprima pulizia", "Temizlik önizlemesi", "معاينة التنظيف", "清理预览"),
        "Después" to p("After", "Après", "Depois", "Dopo", "Sonra", "بعد", "处理后"),
        "Cambios" to p("Changes", "Changements", "Alterações", "Modifiche", "Değişiklikler", "التغييرات", "更改处"),
        "Antes" to p("Before", "Avant", "Antes", "Prima", "Önce", "قبل", "处理前"),
        "Zoom cambio" to p("Zoom change", "Zoom zone", "Zoom mudança", "Zoom modifica", "Değişime odaklan", "تكبير التغيير", "缩放更改处"),
        "Sin cambios con esta configuración" to p("No changes with current settings", "Aucun changement avec ces réglages", "Sem alterações com esta configuração", "Nessuna modifica con questi parametri", "Bu ayarlarla değişiklik yok", "لا توجد تغييرات بهذه الإعدادات", "当前设置下无更改"),
        "Corregidos" to p("Fixed", "Corrigés", "Corrigidos", "Corretti", "Düzeltilen", "المصحح", "已修复"),
        "Bordes" to p("Edges", "Bords", "Bordas", "Bordi", "Kenarlar", "الحواف", "边缘"),
        "Choques cerrados" to p("Clashes closed", "Chocs fermés", "Choques fechados", "Scontri chiusi", "Kapatılan çakışma", "التصادمات المغلقة", "已关闭碰撞"),
        "Aplicar al BMP" to p("Apply to BMP", "Appliquer au BMP", "Aplicar ao BMP", "Applica al BMP", "BMP'ye uygula", "تطبيق على BMP", "应用到 BMP"),
        "Suaviza escalones y dientes en diagonales o curvas a resolución 1:1 sin romper rayas finas." to p(
            "Smooths jagged teeth on diagonals and curves at 1:1 native resolution without breaking thin stripes.",
            "Lisse les dents de scie sur les diagonales et courbes en 1:1 sans casser les rayures fines.",
            "Suaviza degraus e dentes em diagonais ou curvas em 1:1 sem quebrar listras finas.",
            "Leviga i denti su diagonali e curve a risoluzione 1:1 senza spezzare le righe sottili.",
            "İnce çizgileri kırmadan 1:1 çözünürlükte çapraz ve eğri kenar tırtıklarını yumuşatır.",
            "ينعّم التعرجات والأسنان على الخطوط المائلة والمنحنيات بدقة 1:1 دون كسر الخطوط الرفيعة.",
            "以 1:1 原生分辨率平滑斜线与曲线的锯齿，不会断开细条纹。",
        ),
        "Color a limpiar (dentado)" to p("Color to clean (jagged)", "Couleur à lisser", "Cor a limpar (serrilhado)", "Colore da pulire", "Temizlenecek renk", "اللون المراد تنظيفه", "要清理锯齿的颜色"),
        "Solo contra color de fondo (opcional)" to p("Only against background color (optional)", "Seulement contre fond (optionnel)", "Somente contra cor de fundo (opcional)", "Solo contro colore di sfondo (opzionale)", "Yalnızca arka plan rengine karşı (isteğe bağlı)", "ضد لون الخلفية فقط (اختياري)", "仅针对背景色（可选）"),
        "Todos" to p("All", "Tous", "Todos", "Tutti", "Tümü", "الكل", "全部"),
        "Cualquiera" to p("Any", "Tous", "Qualquer", "Qualsiasi", "Herhangi", "أي لون", "任意"),
        "Intensidad de suavizado" to p("Smoothing strength", "Intensité du lissage", "Intensidade da suavização", "Intensità levigatura", "Yumuşatma gücü", "قوة التنعيم", "平滑强度"),
        "Pasadas" to p("Passes", "Passes", "Passadas", "Passaggi", "Geçiş", "مرات", "次数"),
        "Dirección" to p("Direction", "Direction", "Direção", "Direzione", "Yön", "الاتجاه", "方向"),
        "Ambos" to p("Both", "Les deux", "Ambos", "Entrambi", "İkisi", "كلاهما", "双向"),
        "Quitar dientes 1 px" to p("Remove 1px teeth", "Retirer dents 1 px", "Remover dentes 1 px", "Rimuovi denti 1 px", "1 px tırtıkları kaldır", "إزالة أسنان 1 بكسل", "去除 1px 锯齿"),
        "Proteger rayas finas" to p("Protect thin stripes", "Protéger rayures fines", "Proteger listras finas", "Proteggi righe sottili", "İnce çizgileri koru", "حماية الخطوط الرفيعة", "保护细条纹"),
        "Cierra bloques conectados del color objetivo que chocan con la frontera, deteniéndose al topar con divisores." to p(
            "Closes connected blocks of the target color that clash with the border color, stopping cleanly at divider lines.",
            "Ferme les blocs connectés de la couleur cible touchant la bordure, en s'arrêtant aux séparateurs.",
            "Fecha blocos conectados da cor alvo que colidem com a fronteira, parando nas linhas divisórias.",
            "Chiude i blocchi connessi del colore target che toccano il bordo, fermandosi ai divisori.",
            "Sınır rengiyle çakışan hedef renk bloklarını kapatır, ayırıcı çizgilerde durur.",
            "يغلق الكتل المتصلة من اللون المستهدف عند تصادمها مع الحد، ويتوقف عند الخطوط الفاصلة.",
            "关闭与边界色碰撞的目标色连通块，遇到分隔线自动停止。",
        ),
        "Color a cerrar (ej. Azul #9)" to p("Color to close (e.g. Blue #9)", "Couleur à fermer (ex. Bleu #9)", "Cor a fechar (ex. Azul #9)", "Colore da chiudere (es. Blu #9)", "Kapatılacak renk (örn. Mavi #9)", "اللون المراد إغلاقه (مثل الأزرق #9)", "要关闭的颜色（如宝蓝 #9）"),
        "Si choca con (ej. Cian #50)" to p("If clashing with (e.g. Cyan #50)", "Si contact avec (ex. Cyan #50)", "Se colidir com (ex. Ciano #50)", "Se tocca (es. Ciano #50)", "Çakıştığı renk (örn. Camgöbeği #50)", "إذا تصادم مع (مثل السماوي #50)", "若碰撞颜色（如青色 #50）"),
        "Cambiar a (ej. Negro #1)" to p("Change to (e.g. Black #1)", "Changer en (ex. Noir #1)", "Alterar para (ex. Preto #1)", "Cambia in (es. Nero #1)", "Dönüştürülecek renk (örn. Siyah #1)", "تغيير إلى (مثل الأسود #1)", "替换为（如黑色 #1）"),
        "Tolerancia antes del choque" to p("Gap tolerance before clash", "Tolérance avant contact", "Tolerância antes do choque", "Tolleranza prima dello scontro", "Çakışma öncesi boşluk toleransı", "سماحية الفجوة قبل التصادم", "碰撞前间隙容差"),
        "Incluir toque diagonal" to p("Include diagonal contact", "Inclure contact diagonal", "Incluir toque diagonal", "Includi contatto diagonale", "Çapraz teması dahil et", "تضمين التلامس القطري", "包含对角接触"),
        "Más" to p("More", "Plus", "Mais", "Altro", "Daha fazla", "المزيد", "更多"),
        "Ocultar" to p("Hide", "Masquer", "Ocultar", "Nascondi", "Gizle", "إخفاء", "隐藏"),
        "Paleta" to p("Palette", "Palette", "Paleta", "Palette", "Palet", "لوحة الألوان", "调色板"),
        "Rectas H/V" to p("Straight H/V", "Droites H/V", "Retas H/V", "Rette H/V", "Düz Y/D", "خطوط أفقية/عمودية", "水平/垂直拉直"),
        "Endereza rayas y bordes casi horizontales o verticales (elimina escalones largos de 1–4 px) sin tocar diagonales ni curvas." to p(
            "Straightens nearly horizontal or vertical stripes and edges (fixes long 1–4 px steps) without touching diagonals or curves.",
            "Redresse les lignes presque horizontales ou verticales (corrige les décalages de 1 à 4 px) sans toucher aux diagonales ni aux courbes.",
            "Endireita listras e bordas quase horizontais ou verticais (remove degraus longos de 1–4 px) sem tocar diagonais ou curvas.",
            "Raddrizza righe e bordi quasi orizzontali o verticali (elimina scalini di 1–4 px) senza toccare diagonali o curve.",
            "Çapraz ve eğrilere dokunmadan neredeyse yatay veya dikey çizgileri ve kenarları (1–4 px kaymaları) düzleştirir.",
            "يقوّم الخطوط والحواف شبه الأفقية أو العمودية (يزيل الانحرافات الطويلة 1–4 بكسل) دون المساس بالخطوط المائلة أو المنحنيات.",
            "拉直近似水平或垂直的条纹和边缘（消除 1–4 px 的长台阶偏移），不影响斜线与曲线。",
        ),
        "Color a enderezar (H/V)" to p("Color to straighten (H/V)", "Couleur à redresser (H/V)", "Cor a endireitar (H/V)", "Colore da raddrizzare (H/V)", "Düzeltilecek renk (Y/D)", "اللون المراد تقويمه", "要拉直的颜色（水平/垂直）"),
        "Tolerancia de desvío" to p("Drift tolerance", "Tolérance d'écart", "Tolerância de desvio", "Tolleranza scarto", "Sapma toleransı", "سماحية الانحراف", "偏移容差"),
        "Largo mínimo" to p("Min length", "Long. min.", "Comp. mín.", "Lung. min.", "Min. uzunluk", "أقل طول", "最小长度"),

        // === Pantalla inicial estilo PicsArt y Biblioteca GitHub (SDI / DIS / PAT) ===
        "Biblioteca · SDI / DIS / PAT" to p("Library · SDI / DIS / PAT", "Bibliothèque · SDI / DIS / PAT", "Biblioteca · SDI / DIS / PAT", "Libreria · SDI / DIS / PAT", "Kitaplık · SDI / DIS / PAT", "المكتبة · SDI / DIS / PAT", "模板库 · SDI / DIS / PAT"),
        "Lienzo" to p("Canvas", "Canevas", "Tela", "Tela", "Tuval", "اللوحة", "画布"),
        "Actualizar biblioteca" to p("Refresh library", "Actualiser", "Atualizar biblioteca", "Aggiorna libreria", "Kitaplığı yenile", "تحديث المكتبة", "刷新模板库"),
        "Cargando plantillas desde GitHub…" to p("Loading templates from GitHub…", "Chargement depuis GitHub…", "Carregando modelos do GitHub…", "Caricamento modelli da GitHub…", "GitHub'dan şablonlar yükleniyor…", "جارٍ تحميل القوالب من GitHub…", "正在从 GitHub 加载模板…"),
        "Empezar nuevo diseño" to p("Start a new design", "Nouveau design", "Iniciar novo design", "Inizia nuovo design", "Yeni tasarıma başla", "ابدأ تصميماً جديداً", "开始新设计"),
        "Lienzo limpio" to p("Blank canvas", "Canevas vierge", "Tela em branco", "Tela vuota", "Boş tuval", "لوحة فارغة", "空白画布"),
        "Crear BMP nuevo (1440×4360, etc.)" to p("Create a new BMP (1440×4360, etc.)", "Créer un BMP neuf (1440×4360, etc.)", "Criar novo BMP (1440×4360, etc.)", "Crea un nuovo BMP (1440×4360, ecc.)", "Yeni BMP oluştur (1440×4360 vb.)", "إنشاء ملف BMP جديد (1440×4360 وغيرها)", "新建 BMP 画布（1440×4360 等）"),
        "Abrir BMP o imagen" to p("Open BMP or image", "Ouvrir BMP ou image", "Abrir BMP ou imagem", "Apri BMP o immagine", "BMP veya görüntü aç", "فتح BMP أو صورة", "打开 BMP 或图片"),
        "Seleccionar archivo desde el dispositivo" to p("Choose file from device", "Choisir un fichier", "Escolher arquivo do aparelho", "Scegli file dal dispositivo", "Cihazdan dosya seç", "اختر ملفاً من الجهاز", "从设备选择文件"),
        "Galería (Convertir a BMP)" to p("Gallery (Convert to BMP)", "Galerie (Convertir en BMP)", "Galeria (Converter para BMP)", "Galleria (Converti in BMP)", "Galeri (BMP'ye dönüştür)", "المعرض (تحويل إلى BMP)", "相册（转换为 BMP）"),
        "Fotos recientes del teléfono y carpeta SDI/DIS" to p("Recent device photos & SDI/DIS folder", "Photos récentes et dossier SDI/DIS", "Fotos recentes e pasta SDI/DIS", "Foto recenti e cartella SDI/DIS", "Son fotoğraflar ve SDI/DIS klasörü", "صور الجهاز الحديثة ومجلد SDI/DIS", "手机近期照片与 SDI/DIS 文件夹"),
        "Importar logos y patterns a curvas limpias" to p("Trace logos & patterns to clean curves", "Vectoriser logos et motifs", "Vetorizar logos e padrões", "Vettorializza loghi e pattern", "Logo ve desenleri vektörize et", "تحويل الشعارات والأنماط إلى منحنيات", "将标志和图案矢量化为平滑曲线"),
        "Abrir" to p("Open", "Ouvrir", "Abrir", "Apri", "Aç", "فتح", "打开"),
        "Abriendo BMP…" to p("Opening BMP…", "Ouverture BMP…", "Abrindo BMP…", "Apertura BMP…", "BMP açılıyor…", "جارٍ فتح BMP…", "正在打开 BMP…"),
        "Foto" to p("Photo", "Photo", "Foto", "Foto", "Foto", "صورة", "照片"),
        "Importar como capa" to p("Import as layer", "Importer en calque", "Importar como camada", "Importa come livello", "Katman olarak aktar", "استيراد كطبقة", "作为图层导入"),
        "Aún no hay archivos .bmp en" to p("No .bmp files yet in", "Aucun .bmp dans", "Ainda não há .bmp em", "Nessun file .bmp in", "Henüz .bmp dosyası yok:", "لا توجد ملفات .bmp بعد في", "暂无 .bmp 文件："),
        "Aún no hay plantillas .bmp en SDI, DIS o PAT" to p("No .bmp templates yet in SDI, DIS or PAT", "Aucun modèle .bmp dans SDI, DIS ou PAT", "Ainda não há modelos .bmp em SDI, DIS ou PAT", "Nessun modello .bmp in SDI, DIS o PAT", "SDI, DIS veya PAT içinde henüz .bmp şablonu yok", "لا توجد قوالب .bmp بعد في SDI أو DIS أو PAT", "SDI、DIS 或 PAT 中暂无 .bmp 模板"),
        "Toca + abajo para empezar un lienzo limpio o abrir un archivo del teléfono." to p("Tap + below to start a blank canvas or open a local file.", "Touchez + ci-dessous pour créer un canevas ou ouvrir un fichier.", "Toque em + abaixo para começar uma tela limpa ou abrir um arquivo.", "Tocca + in basso per iniziare una tela vuota o aprire un file.", "Boş tuval başlatmak veya dosya açmak için alttaki + düğmesine dokunun.", "اضغط + بالأسفل لبدء لوحة فارغة أو فتح ملف من الهاتف.", "点击下方 + 号新建空白画布或打开本地文件。"),
        "Reintentar" to p("Retry", "Réessayer", "Tentar novamente", "Riprova", "Tekrar dene", "إعادة المحاولة", "重试"),

        // === Nombres técnicos estándar (Photoshop / CorelDRAW / CAD Textil) + Crop + Tema + RLE8 ===
        "Bote de Pintura" to p("Paint Bucket", "Pot de peinture", "Balde de tinta", "Secchiello", "Boya Kovası", "دلو الطلاء", "油漆桶"),
        "Reemplazar Color" to p("Replace Color", "Remplacer couleur", "Substituir cor", "Sostituisci colore", "Renk Değiştir", "استبدال اللون", "替换颜色"),
        "Refinar Bordes" to p("Edge Refine", "Affiner bords", "Refinar bordas", "Rifinisci bordi", "Kenar İyileştir", "تحسين الحواف", "优化边缘"),
        "Refinar Bordes (De-jag)" to p("Edge Refine (De-jag)", "Affiner bords (De-jag)", "Refinar bordas (De-jag)", "Rifinisci bordi (De-jag)", "Kenar İyileştir (De-jag)", "تحسين الحواف (إزالة التعرج)", "优化边缘（去锯齿）"),
        "Refinar Bordes · 1:1 Pro" to p("Edge Refine · 1:1 Pro", "Affiner bords · 1:1 Pro", "Refinar bordas · 1:1 Pro", "Rifinisci bordi · 1:1 Pro", "Kenar İyileştir · 1:1 Pro", "تحسين الحواف · 1:1 Pro", "边缘优化 · 1:1 专业版"),
        "Ortogonales H/V" to p("Orthogonal H/V", "Orthogonales H/V", "Ortogonais H/V", "Ortogonali H/V", "Dik Çizgiler Y/D", "متعامدة أفقية/عمودية", "水平/垂直正交"),
        "Alinear Ortogonales (H/V)" to p("Align Orthogonal (H/V)", "Aligner orthogonales (H/V)", "Alinhar ortogonais (H/V)", "Allinea ortogonali (H/V)", "Dik Çizgileri Hizala (Y/D)", "محاذاة الخطوط المتعامدة", "正交对齐（水平/垂直）"),
        "Colisiones 8S" to p("Collision Fix 8S", "Collisions 8S", "Colisões 8S", "Collisioni 8S", "8S Çakışma", "إصلاح التصادم 8S", "8S 碰撞修复"),
        "Trazado Vectorial" to p("Image Trace", "Vectorisation", "Rastreio vetorial", "Ricalco vettoriale", "Vektör İzleme", "التتبع المتجهي", "图像描摹（矢量）"),
        "Trazado Vectorial (PowerTRACE)" to p("Image Trace (PowerTRACE)", "Vectorisation (PowerTRACE)", "Rastreio vetorial (PowerTRACE)", "Ricalco vettoriale (PowerTRACE)", "Vektör İzleme (PowerTRACE)", "التتبع المتجهي (PowerTRACE)", "图像描摹（PowerTRACE）"),
        "Recortar" to p("Crop", "Recadrer", "Cortar", "Ritaglia", "Kırp", "قص", "裁剪"),
        "Recortar Lienzo (Crop)" to p("Crop Canvas", "Recadrer le canevas", "Cortar tela (Crop)", "Ritaglia tela (Crop)", "Tuvali Kırp (Crop)", "قص اللوحة (Crop)", "裁剪画布 (Crop)"),
        "Auto-recortar márgenes" to p("Auto-trim margins", "Recadrage auto", "Corte automático", "Ritaglio auto margini", "Kenarları oto-kırp", "قص الهوامش تلقائياً", "自动裁边"),
        "Todo" to p("Reset", "Tout", "Tudo", "Tutto", "Tümü", "الكل", "重置"),
        "Izquierda (X1)" to p("Left (X1)", "Gauche (X1)", "Esquerda (X1)", "Sinistra (X1)", "Sol (X1)", "يسار (X1)", "左边界 (X1)"),
        "Arriba (Y1)" to p("Top (Y1)", "Haut (Y1)", "Topo (Y1)", "Alto (Y1)", "Üst (Y1)", "أعلى (Y1)", "上边界 (Y1)"),
        "Derecha (X2)" to p("Right (X2)", "Droite (X2)", "Direita (X2)", "Destra (X2)", "Sağ (X2)", "يمين (X2)", "右边界 (X2)"),
        "Abajo (Y2)" to p("Bottom (Y2)", "Bas (Y2)", "Base (Y2)", "Basso (Y2)", "Alt (Y2)", "أسفل (Y2)", "下边界 (Y2)"),
        "Tema" to p("Theme", "Thème", "Tema", "Tema", "Tema", "المظهر", "主题"),
        "Apariencia y Tema" to p("Appearance & Theme", "Apparence et thème", "Aparência e tema", "Aspetto e tema", "Görünüm ve Tema", "المظهر والسمة", "外观与主题"),
        "TEMA DEL ESTUDIO" to p("STUDIO THEME", "THÈME DU STUDIO", "TEMA DO ESTÚDIO", "TEMA STUDIO", "STÜDYO TEMASI", "سمة الاستوديو", "工作区主题"),
        "FONDO ALREDEDOR DEL LIENZO" to p("CANVAS BACKDROP", "FOND DU CANEVAS", "FUNDO DA TELA", "SFONDO TELA", "TUVAL ARKA PLANI", "خلفية اللوحة", "画布外背景"),
        "Photon Clásico (Claro)" to p("Photon Classic (Light)", "Photon Classique (Clair)", "Photon Clássico (Claro)", "Photon Classico (Chiaro)", "Photon Klasik (Açık)", "كلاسيكي (فاتح)", "经典浅色"),
        "Oscuro Pro (Photoshop)" to p("Dark Pro (Photoshop)", "Sombre Pro (Photoshop)", "Escuro Pro (Photoshop)", "Scuro Pro (Photoshop)", "Koyu Pro (Photoshop)", "داكن احترافي (Photoshop)", "专业深色 (Photoshop)"),
        "Medianoche CAD" to p("Midnight CAD", "Minuit CAD", "Meia-noite CAD", "Mezzanotte CAD", "Gece Yarısı CAD", "أزرق داكن CAD", "午夜深蓝 CAD"),
        "Gris Neutro (Contraste)" to p("Neutral Gray (Contrast)", "Gris neutre (Contraste)", "Cinza neutro (Contraste)", "Grigio neutro (Contrasto)", "Nötr Gri (Kontrast)", "رمادي محايد (تباين)", "中性灰（高对比）"),
        "Del tema" to p("Theme", "Thème", "Tema", "Tema", "Tema", "السمة", "跟随主题"),
        "Gris suave" to p("Soft Gray", "Gris doux", "Cinza suave", "Grigio chiaro", "Açık Gri", "رمادي ناعم", "浅灰"),
        "Gris 50%" to p("50% Gray", "Gris 50%", "Cinza 50%", "Grigio 50%", "%50 Gri", "رمادي 50%", "50% 灰"),
        "Carbón" to p("Charcoal", "Charbon", "Carvão", "Carbone", "Kömür", "فحمي", "炭灰"),
        "Negro puro" to p("Pure Black", "Noir pur", "Preto puro", "Nero puro", "Saf Siyah", "أسود خالص", "纯黑"),
        "Azul pizarra" to p("Slate Blue", "Bleu ardoise", "Azul ardósia", "Blu ardesia", "Koyu Mavi", "أزرق داكن", "深石板蓝"),
        "Cuadrícula de Píxeles" to p("Pixel Grid", "Grille de pixels", "Grade de pixels", "Griglia pixel", "Piksel Izgarası", "شبكة البكسل", "像素网格"),
        "Líneas entre cada píxel al hacer zoom (como Paint / Photoshop)" to p("Lines between pixels when zoomed in (like Paint / Photoshop)", "Lignes entre pixels au zoom (Paint / Photoshop)", "Linhas entre pixels ao ampliar (Paint / Photoshop)", "Linee tra pixel allo zoom (Paint / Photoshop)", "Yakınlaştırınca piksel çizgileri (Paint / Photoshop)", "خطوط بين كل بكسل عند التكبير (مثل Paint / Photoshop)", "放大时显示像素网格线（类似 Paint / Photoshop）"),
        "Cuadrícula de mesa CAD" to p("Drafting table grid", "Grille de fond CAD", "Grade da mesa CAD", "Griglia tavolo CAD", "Çizim masası ızgarası", "شبكة خلفية العمل", "工作台背景网格"),
        "Rejilla sutil sobre el fondo fuera del BMP" to p("Subtle background grid outside the BMP", "Grille discrète autour du BMP", "Grade sutil fora do BMP", "Griglia leggera fuori dal BMP", "BMP dışındaki arka plan ızgarası", "شبكة خفيفة خارج حدود BMP", "画布外的辅助背景网格"),
        "Listo" to p("Done", "Terminé", "Pronto", "Fatto", "Tamam", "تم", "完成"),
        "Guardar BMP estándar (8-bit)" to p("Save standard 8-bit BMP", "Enregistrer BMP 8-bit standard", "Salvar BMP 8-bit padrão", "Salva BMP 8-bit standard", "Standart 8-bit BMP kaydet", "حفظ BMP قياسي (8-bit)", "保存标准 8-bit BMP"),
        "Guardar BMP comprimido (RLE8 sin pérdida)" to p("Save compressed BMP (Lossless RLE8)", "Enregistrer BMP compressé (RLE8 sans perte)", "Salvar BMP comprimido (RLE8 sem perda)", "Salva BMP compresso (RLE8 senza perdita)", "Sıkıştırılmış BMP kaydet (Kayıpsız RLE8)", "حفظ BMP مضغوط (RLE8 بدون فقدان)", "保存无损压缩 BMP (RLE8)"),
        "Calcetín / Jacquard (Agujas × Pasadas)" to p("Sock / Jacquard (Needles × Courses)", "Chaussette / Jacquard (Aiguilles × Rangs)", "Meia / Jacquard (Agulhas × Carreiras)", "Calza / Jacquard (Aghi × Ranghi)", "Çorap / Jakar (İğne × Sıra)", "جوارب / جاكار (إبر × صفوف)", "袜机 / 提花（针数 × 行数）"),
        "ARCHIVO Y PLANTILLAS" to p("FILE & TEMPLATES", "FICHIER ET MODÈLES", "ARQUIVO E MODELOS", "FILE E MODELLI", "DOSYA VE ŞABLONLAR", "الملف والقوالب", "文件与模板"),
        "EDICIÓN Y LIMPIEZA PRO (1:1)" to p("PRO EDITING & 1:1 CLEANUP", "ÉDITION ET NETTOYAGE 1:1", "EDIÇÃO E LIMPEZA 1:1", "MODIFICA E PULIZIA 1:1", "PROFESYONEL DÜZENLEME 1:1", "التحرير والتنظيف الاحترافي 1:1", "专业编辑与 1:1 清理"),
        "VISTA, APARIENCIA E IDIOMA" to p("VIEW, APPEARANCE & LANGUAGE", "AFFICHAGE, THÈME ET LANGUE", "VISUAL, TEMA E IDIOMA", "VISTA, ASPETTO E LINGUA", "GÖRÜNÜM, TEMA VE DİL", "العرض والمظهر واللغة", "视图、外观与语言"),
        "Inicio · Plantillas (SDI / DIS / PAT)" to p("Home · Templates (SDI / DIS / PAT)", "Accueil · Modèles (SDI / DIS / PAT)", "Início · Modelos (SDI / DIS / PAT)", "Home · Modelli (SDI / DIS / PAT)", "Ana Sayfa · Şablonlar (SDI / DIS / PAT)", "الرئيسية · القوالب (SDI / DIS / PAT)", "主页 · 模板库 (SDI / DIS / PAT)"),
        "Nuevo Lienzo (Santoni / Calcetín)" to p("New Canvas (Santoni / Sock)", "Nouveau canevas (Santoni / Chaussette)", "Nova tela (Santoni / Meia)", "Nuova tela (Santoni / Calza)", "Yeni Tuval (Santoni / Çorap)", "لوحة جديدة (Santoni / جوارب)", "新建画布（圣东尼 / 袜机）"),
        "Importar Capa Encima" to p("Import Overlay Layer", "Importer calque par-dessus", "Importar camada por cima", "Importa livello sopra", "Üst Katman İçe Aktar", "استيراد طبقة علوية", "叠加导入图层"),
        "Colores en diseño" to p("Colors in design", "Couleurs", "Cores no desenho", "Colori nel disegno", "Tasarımdaki renkler", "الألوان في التصميم", "设计颜色数"),
        "Máx. por pasada (fila)" to p("Max per course (row)", "Max par rang", "Máx. por carreira", "Max per rango", "Sıra başı maks.", "الأقصى في كل صف", "单行最多颜色"),
        "Toca ℹ️ para ver qué hace cada función" to p("Tap ℹ️ to see what each tool does", "Touchez ℹ️ pour voir chaque fonction", "Toque em ℹ️ para ver cada função", "Tocca ℹ️ per vedere ogni funzione", "Açıklama için ℹ️ simgesine dokunun", "اضغط ℹ️ لمعرفة وظيفة كل أداة", "点击 ℹ️ 查看每项功能说明"),

        // === Curva, Unión y Confirmación de Trazos ===
        "Confirmar" to p("Confirm", "Confirmer", "Confirmar", "Conferma", "Onayla", "تأكيد", "确认"),
        "Anular" to p("Cancel", "Annuler", "Anular", "Annulla", "İptal", "إلغاء", "取消"),
        "Confirmar unión" to p("Confirm join", "Confirmer jonction", "Confirmar união", "Conferma unione", "Birleştirmeyi onayla", "تأكيد الوصل", "确认连接"),
        "Anular unión" to p("Unpin join", "Annuler jonction", "Anular união", "Annulla unione", "Birleştirmeyi iptal et", "إلغاء الوصل", "取消连接"),
        "Unión fija" to p("Pinned join", "Jonction fixe", "União fixa", "Unione fissa", "Sabit bağlantı", "وصلة مثبتة", "已固定连接"),
        "Unión fija · Anular" to p("Pinned join · Unpin", "Jonction fixe · Annuler", "União fixa · Anular", "Unione fissa · Annulla", "Sabit · İptal et", "مثبت · إلغاء", "已固定 · 取消"),
        "¿Fijar este punto de unión?" to p("Pin this join point?", "Fixer ce point de jonction ?", "Fixar este ponto de união?", "Fissare questo punto di unione?", "Bu bağlantı noktası sabitlensin mi?", "هل تريد تثبيت نقطة الوصل؟", "固定此连接点？"),
        "Imagen" to p("Image", "Image", "Imagem", "Immagine", "Görüntü", "صورة", "图像"),
        "Punto unido fijo · Ajusta el centro o el otro extremo (o anula unión)" to p(
            "Joined point pinned · Adjust the curve center or other end (or unpin)",
            "Point joint fixé · Ajustez le centre ou l'autre extrémité (ou annulez la jonction)",
            "Ponto unido fixo · Ajuste o centro ou a outra ponta (ou anule a união)",
            "Punto unito fisso · Regola il centro o l'altro estremo (o annulla l'unione)",
            "Bağlantı noktası sabit · Ortayı veya diğer ucu ayarlayın (veya iptal edin)",
            "نقطة الوصل مثبتة · عدّل المركز أو الطرف الآخر (أو ألغِ الوصل)",
            "连接点已固定 · 调整中点或另一端（或取消连接）",
        ),
        "Punto unido fijo · Arrastra los nodos libres o anula la unión" to p(
            "Joined point pinned · Drag the free handles or unpin join",
            "Point joint fixé · Déplacez les poignées libres ou annulez la jonction",
            "Ponto unido fixo · Arraste os nós livres ou anule a união",
            "Punto unito fisso · Trascina i nodi liberi o annulla l'unione",
            "Bağlantı noktası sabit · Serbest noktaları sürükleyin veya iptal edin",
            "نقطة الوصل مثبتة · اسحب النقاط الحرة أو ألغِ الوصل",
            "连接点已固定 · 拖动自由节点或取消连接",
        ),
        "Unión detectada · Confirma o anula la unión" to p(
            "Join detected · Confirm or cancel join",
            "Jonction détectée · Confirmez ou annulez",
            "União detectada · Confirme ou anule",
            "Unione rilevata · Conferma o annulla",
            "Birleşme algılandı · Onaylayın veya iptal edin",
            "تم اكتشاف وصل · أكّد أو ألغِ الوصل",
            "检测到连接点 · 请确认或取消",
        ),
        "Unión confirmada · Punto fijo, ajusta el resto de la curva" to p(
            "Join confirmed · Point pinned, adjust the rest of the curve",
            "Jonction confirmée · Point fixé, ajustez le reste de la courbe",
            "União confirmada · Ponto fixo, ajuste o resto da curva",
            "Unione confermata · Punto fisso, regola il resto della curva",
            "Birleşme onaylandı · Nokta sabit, eğrinin kalanını ayarlayın",
            "تم تأكيد الوصل · النقطة مثبتة، عدّل بقية المنحنى",
            "连接已确认 · 节点已固定，可继续调整曲线",
        ),
        "Unión anulada · Punto libre" to p(
            "Join cancelled · Point is free",
            "Jonction annulée · Point libre",
            "União anulada · Ponto livre",
            "Unione annullata · Punto libero",
            "Birleşme iptal edildi · Nokta serbest",
            "تم إلغاء الوصل · النقطة حرة",
            "已取消连接 · 节点已解锁",
        ),
        "Trazo confirmado · Dibuja el siguiente" to p(
            "Stroke confirmed · Draw the next one",
            "Tracé confirmé · Dessinez le suivant",
            "Traço confirmado · Desenhe o próximo",
            "Tratto confermato · Disegna il successivo",
            "Çizim onaylandı · Sonrakini çizin",
            "تم تأكيد الرسم · ارسم التالي",
            "线条已确认 · 可绘制下一条",
        ),

        // === Barra de Selección de Área, Opciones de Color, Contorno y Patterns ===
        "CORTE (transp.)" to p("CUT (transp.)", "COUPER (transp.)", "CORTAR (transp.)", "TAGLIA (trasp.)", "KES (şeffaf)", "قص (شفاف)", "剪切（透明）"),
        "COPIA (mantiene)" to p("COPY (keeps)", "COPIER (garde)", "COPIAR (mantém)", "COPIA (mantiene)", "KOPYALA (korur)", "نسخ (يبقي الأصل)", "复制（保留原图）"),
        "Espejo H" to p("Flip H", "Miroir H", "Espelho H", "Specchio O", "Yatay Çevir", "قلب أفقي", "水平翻转"),
        "Espejo V" to p("Flip V", "Miroir V", "Espelho V", "Specchio V", "Dikey Çevir", "قلب عمودي", "垂直翻转"),
        "Rotar 90°" to p("Rotate 90°", "Pivoter 90°", "Girar 90°", "Ruota 90°", "90° Döndür", "تدوير 90°", "旋转 90°"),
        "Quitar" to p("Clear", "Retirer", "Limpar", "Rimuovi", "Kaldır", "مسح", "清除"),
        "Arrastra en el lienzo o pulsa Área entera" to p("Drag on canvas or tap Full area", "Glissez sur le canevas ou touchez Zone totale", "Arraste na tela ou toque em Área total", "Trascina sulla tela o tocca Area intera", "Tuvalde sürükleyin veya Tüm alan'a dokunun", "اسحب على اللوحة أو اضغط كل المساحة", "在画布上拖动或点击全选区域"),
        "VISIBLE:" to p("VISIBLE:", "VISIBLE :", "VISÍVEL:", "VISIBILE:", "GÖRÜNÜR:", "مرئي:", "可见："),
        "Solo" to p("Only", "Seul", "Só", "Solo", "Sadece", "فقط", "仅"),
        "Der" to p("Right", "Dr", "Dir", "Des", "Sağ", "يمين", "右"),
        "Abj" to p("Bot", "Bas", "Inf", "Bas", "Alt", "أسفل", "底"),
        "LUPA" to p("LOUPE", "LOUPE", "LUPA", "LENTE", "BÜYÜTEÇ", "عدسة", "放大镜"),
        "ALINEACIÓN PX" to p("PIXEL ALIGN", "ALIGNEMENT PX", "ALINHAMENTO PX", "ALLINEAMENTO PX", "PİKSEL HİZALA", "محاذاة البكسل", "像素对齐"),
        "Aguja" to p("Needle", "Aiguille", "Agulha", "Ago", "İğne", "إبرة", "针"),
        "Pasada" to p("Course", "Rang", "Carreira", "Rango", "Sıra", "صف", "路"),
        "ESTADO: PROTEGIDO" to p("STATUS: PROTECTED", "ÉTAT : PROTÉGÉ", "STATUS: PROTEGIDO", "STATO: PROTETTO", "DURUM: KORUMALI", "الحالة: محمي", "状态：已保护"),
        "ESTADO: EDITABLE" to p("STATUS: EDITABLE", "ÉTAT : MODIFIABLE", "STATUS: EDITÁVEL", "STATO: MODIFICABILE", "DURUM: DÜZENLENEBİLİR", "الحالة: قابل للتعديل", "状态：可编辑"),
        "Paleta TOP2" to p("TOP2 Palette", "Palette TOP2", "Paleta TOP2", "Tavolozza TOP2", "TOP2 Paleti", "لوحة TOP2", "TOP2 调色板"),
        "Paleta EVO" to p("EVO Palette", "Palette EVO", "Paleta EVO", "Tavolozza EVO", "EVO Paleti", "لوحة EVO", "EVO 调色板"),
        "Quitar protección a este color" to p("Unprotect this color", "Déprotéger cette couleur", "Desproteger esta cor", "Sblocca questo colore", "Bu rengin korumasını kaldır", "إلغاء حماية هذا اللون", "取消保护此颜色"),
        "Proteger este color" to p("Protect this color", "Protéger cette couleur", "Proteger esta cor", "Proteggi questo colore", "Bu rengi koru", "حماية هذا اللون", "保护此颜色"),
        "Proteger TODO menos este color" to p("Protect ALL except this color", "Protéger TOUT sauf cette couleur", "Proteger TUDO menos esta cor", "Proteggi TUTTO tranne questo", "Bu hariç TÜMÜNÜ koru", "حماية الكل ما عدا هذا اللون", "保护除此颜色外的所有颜色"),
        "Contorno de este color…" to p("Contour this color…", "Contour de cette couleur…", "Contorno desta cor…", "Contorno di questo colore…", "Bu rengin konturu…", "تحديد حدود هذا اللون…", "为此颜色描边…"),
        "Usar como Color 2 (secundario / pattern)" to p("Use as Color 2 (secondary / pattern)", "Utiliser en Couleur 2 (motif)", "Usar como Cor 2 (secundária / padrão)", "Usa come Colore 2 (punto)", "Renk 2 olarak kullan (desen)", "استخدام كلون ثانٍ (للنمط)", "设为颜色 2（辅助/花型）"),
        "Bloquear / desbloquear objetos de este color" to p("Lock / unlock objects of this color", "Verrouiller / déverrouiller les objets", "Bloquear / desbloquear objetos desta cor", "Blocca / sblocca oggetti di questo colore", "Bu renkteki nesneleri kilitle / aç", "قفل / فتح عناصر هذا اللون", "锁定/解锁此颜色对象"),
        "Dimensiones" to p("Dimensions", "Dimensions", "Dimensões", "Dimensioni", "Boyutlar", "الأبعاد", "尺寸"),
        "Guardar imagen en Patterns" to p("Save image to Patterns", "Enregistrer dans Motifs", "Salvar imagem em Padrões", "Salva immagine nei Punti", "Desenlere kaydet", "حفظ الصورة في الأنماط", "保存图像到花型库"),
        "Nombre del pattern" to p("Pattern name", "Nom du motif", "Nome do padrão", "Nome del punto", "Desen adı", "اسم النمط", "花型名称"),
        "Ancho (2-128)" to p("Width (2-128)", "Largeur (2-128)", "Largura (2-128)", "Larghezza (2-128)", "Genişlik (2-128)", "العرض (2-128)", "宽度 (2-128)"),
        "Alto (2-128)" to p("Height (2-128)", "Hauteur (2-128)", "Altura (2-128)", "Altezza (2-128)", "Yükseklik (2-128)", "الارتفاع (2-128)", "高度 (2-128)"),
        "Se guardará en el contenedor existente" to p("Will save in existing folder", "Sera enregistré dans le dossier existant", "Será salvo na pasta existente", "Verrà salvato nella cartella esistente", "Mevcut klasöre kaydedilecek", "سيتم الحفظ في المجلد الحالي", "将保存到现有文件夹"),
        "Se creará un contenedor nuevo" to p("Will create new folder", "Un nouveau dossier sera créé", "Será criada uma nova pasta", "Verrà creata una nuova cartella", "Yeni klasör oluşturulacak", "سيتم إنشاء مجلد جديد", "将创建新文件夹"),
        "Guardar en Patterns" to p("Save to Patterns", "Enregistrer dans Motifs", "Salvar em Padrões", "Salva nei Punti", "Desenlere Kaydet", "حفظ في الأنماط", "保存到花型库"),
        "Contorno de" to p("Contour of", "Contour de", "Contorno de", "Contorno di", "Kontur:", "حدود", "描边对象："),
        "Su borde se pinta con el color elegido sobre los colores vecinos, salvo los protegidos" to p(
            "Its edge is painted with the chosen color over neighboring colors, except protected ones",
            "Son bord est peint avec la couleur choisie sur les voisins non protégés",
            "Sua borda é pintada com a cor escolhida sobre os vizinhos, exceto os protegidos",
            "Il bordo viene dipinto con il colore scelto sui vicini, esclusi quelli protetti",
            "Kenarı korumalı olanlar hariç komşu renklerin üzerine seçilen renkle boyanır",
            "يُطلى حده باللون المختار فوق الألوان المجاورة باستثناء المحمية",
            "边缘将用所选颜色覆盖相邻颜色（受保护颜色除外）",
        ),
        "El borde se pinta con el color que elijas aquí. No puede ser el mismo color objetivo (borde rojo)." to p(
            "The edge is painted with the color you pick here. It cannot be the same target color (red border).",
            "Le bord est peint avec cette couleur. Elle doit être différente de la couleur cible (bord rouge).",
            "A borda é pintada com a cor escolhida aqui. Não pode ser a mesma cor alvo (borda vermelha).",
            "Il bordo viene dipinto con questo colore. Non può essere uguale al colore target (bordo rosso).",
            "Kenar burada seçtiğiniz renkle boyanır. Hedef renkle (kırmızı kenarlı) aynı olamaz.",
            "يُطلى الحد باللون الذي تختاره هنا. لا يمكن أن يكون نفس اللون المستهدف (إطار أحمر).",
            "边缘将使用此处选择的颜色，不能与目标色（红框）相同。",
        ),
        "COLORES AFECTADOS" to p("AFFECTED COLORS", "COULEURS AFFECTÉES", "CORES AFETADAS", "COLORI INTERESSATI", "ETKİLENEN RENKLER", "الألوان المتأثرة", "受影响的颜色"),
        "Toca «Proteger» en los colores que el contorno NO debe tocar. El preview se actualiza con zoom." to p(
            "Tap 'Protect' on colors the contour must NOT touch. Preview updates with zoom.",
            "Touchez « Protéger » sur les couleurs à ne PAS toucher. L'aperçu est zoomable.",
            "Toque em 'Proteger' nas cores que o contorno NÃO deve tocar. A prévia tem zoom.",
            "Tocca 'Proteggi' sui colori che il contorno NON deve toccare. L'anteprima ha lo zoom.",
            "Konturun dokunmaması gereken renklerde 'Koru'ya dokunun. Önizleme yakınlaştırılabilir.",
            "اضغط «حماية» للألوان التي لا يجب لمسها. تتحدث المعاينة مع إمكانية التكبير.",
            "点击“保护”可防止描边覆盖该颜色，上方预览支持缩放。",
        ),
        "Este color no toca a ningún otro color en el BMP (sin vecinos)." to p(
            "This color does not touch any other color in the BMP (no neighbors).",
            "Cette couleur ne touche aucune autre couleur dans le BMP.",
            "Esta cor não toca nenhuma outra cor no BMP.",
            "Questo colore non tocca nessun altro colore nel BMP.",
            "Bu renk BMP içinde başka hiçbir renge dokunmuyor.",
            "هذا اللون لا يلامس أي لون آخر في ملف BMP.",
            "此颜色在 BMP 中未接触任何其他颜色。",
        ),
        "Col 1" to p("Col 1", "Coul 1", "Cor 1", "Col 1", "Renk 1", "لون 1", "色 1"),
        "Col 2" to p("Col 2", "Coul 2", "Cor 2", "Col 2", "Renk 2", "لون 2", "色 2"),
        "Color 1" to p("Color 1", "Couleur 1", "Cor 1", "Colore 1", "Renk 1", "اللون 1", "颜色 1"),
        "Color 2" to p("Color 2", "Couleur 2", "Cor 2", "Colore 2", "Renk 2", "اللون 2", "颜色 2"),
        "Intercambiar colores" to p("Swap colors", "Inverser couleurs", "Inverter cores", "Scambia colori", "Renkleri değiştir", "تبديل الألوان", "交换颜色"),
        "Aplicar todo" to p("Flatten all", "Tout fusionner", "Aplicar tudo", "Unisci tutto", "Tümünü uygula", "دمج الكل", "全部合并"),
        "Desbloquear" to p("Unlock", "Déverrouiller", "Desbloquear", "Sblocca", "Kilidi aç", "إلغاء القفل", "解锁"),
        "Color 2 transparente" to p("Transparent Color 2", "Couleur 2 transparente", "Cor 2 transparente", "Colore 2 trasparente", "Renk 2 şeffaf", "اللون 2 شفاف", "颜色 2 透明"),
        "Usar color guardado" to p("Use saved color", "Couleur enregistrée", "Usar cor salva", "Usa colore salvato", "Kayıtlı rengi kullan", "استخدام اللون المحفوظ", "使用已存颜色"),
        "CARPETAS" to p("FOLDERS", "DOSSIERS", "PASTAS", "CARTELLE", "KLASÖRLER", "المجلدات", "文件夹"),
        "Nuevo contenedor" to p("New folder", "Nouveau dossier", "Nova pasta", "Nuova cartella", "Yeni klasör", "مجلد جديد", "新建文件夹"),
        "Ancho" to p("Width", "Largeur", "Largura", "Larghezza", "Genişlik", "العرض", "宽度"),
        "Alto" to p("Height", "Hauteur", "Altura", "Altezza", "Yükseklik", "الارتفاع", "高度"),
        "Nombre (opcional, ej. Jacquard 10×14)" to p("Name (optional, e.g. Jacquard 10×14)", "Nom (optionnel, ex. Jacquard 10×14)", "Nome (opcional, ex. Jacquard 10×14)", "Nome (opzionale, es. Jacquard 10×14)", "Ad (isteğe bağlı, örn. Jakar 10×14)", "الاسم (اختياري، مثل جاكار 10×14)", "名称（可选，如提花 10×14）"),
        "Crear carpeta" to p("Create folder", "Créer dossier", "Criar pasta", "Crea cartella", "Klasör oluştur", "إنشاء مجلد", "创建文件夹"),
        "Carpeta" to p("Folder", "Dossier", "Pasta", "Cartella", "Klasör", "مجلد", "文件夹"),
        "Nueva puntada" to p("New stitch", "Nouveau point", "Novo ponto", "Nuovo punto", "Yeni desen", "غرزة جديدة", "新建组织"),
        "Detallada" to p("List", "Liste", "Lista", "Elenco", "Liste", "قائمة", "列表"),
        "Íconos" to p("Icons", "Icônes", "Ícones", "Icone", "Simgeler", "أيقونات", "图标"),
        "Carpeta vacía" to p("Empty folder", "Dossier vide", "Pasta vazia", "Cartella vuota", "Boş klasör", "مجلد فارغ", "空文件夹"),
        "Toca «Nueva puntada» para diseñar un pattern o mantén presionada 2s una imagen importada para guardarla aquí." to p(
            "Tap 'New stitch' to draw a pattern, or hold an imported image for 2s to save it here.",
            "Touchez « Nouveau point » pour créer un motif, ou maintenez 2s une image importée.",
            "Toque em 'Novo ponto' para criar um padrão ou segure 2s uma imagem importada.",
            "Tocca 'Nuovo punto' per creare un motivo o tieni premuta 2s un'immagine importata.",
            "Desen çizmek için 'Yeni desen'e dokunun veya içe aktarılan görsele 2 sn basılı tutun.",
            "اضغط «غرزة جديدة» لرسم نمط أو اضغط مطولاً ثانيتين على صورة مستوردة لحفظها هنا.",
            "点击“新建组织”绘制花型，或长按导入的图片 2 秒保存到此处。",
        ),
        "PUNTADA" to p("STITCH", "POINT", "PONTO", "PUNTO", "DESEN", "الغرزة", "组织"),
        "ACCIONES" to p("ACTIONS", "ACTIONS", "AÇÕES", "AZIONI", "İŞLEMLER", "الإجراءات", "操作"),
        "Usar Color Sólido" to p("Use Solid Color", "Couleur unie", "Usar cor sólida", "Usa colore pieno", "Düz Renk Kullan", "استخدام لون مصمت", "使用纯色"),
        "Editor de Puntada" to p("Stitch Editor", "Éditeur de point", "Editor de ponto", "Editor punto", "Desen Düzenleyici", "محرر الغرزة", "组织编辑器"),
        "Arrastra para trazar un cuadro" to p("Drag to draw a rectangle", "Glissez pour tracer un rectangle", "Arraste para desenhar um retângulo", "Trascina per disegnare un rettangolo", "Dikdörtgen çizmek için sürükleyin", "اسحب لرسم مستطيل", "拖动绘制矩形"),
        "Toca o desliza para pintar" to p("Tap or drag to paint", "Touchez ou glissez pour peindre", "Toque ou arraste para pintar", "Tocca o trascina per dipingere", "Boyamak için dokunun veya sürükleyin", "اضغط أو اسحب للتلوين", "点击或滑动绘制"),
        "Nombre de la puntada" to p("Stitch name", "Nom du point", "Nome do ponto", "Nome del punto", "Desen adı", "اسم الغرزة", "组织名称"),
        "Extender cuadro:" to p("Extend rect:", "Étendre :", "Estender:", "Estendi:", "Uzat:", "تمديد:", "延伸矩形："),
        "Invertir" to p("Invert", "Inverser", "Inverter", "Inverti", "Ters Çevir", "عكس", "反转"),
        "Limpiar" to p("Clear", "Effacer", "Limpar", "Pulisci", "Temizle", "مسح", "清空"),
        "Llenar" to p("Fill", "Remplir", "Preencher", "Riempi", "Doldur", "تعبئة", "填满"),
        "Guardar Puntada" to p("Save Stitch", "Enregistrer point", "Salvar ponto", "Salva punto", "Deseni Kaydet", "حفظ الغرزة", "保存组织"),
        "O ajusta grupos/limpieza abajo y usa «Usar como lienzo» para guardar una copia reconvertida." to p(
            "Or adjust color groups/cleanup below and tap 'Use as canvas' for a converted copy.",
            "Ou ajustez les couleurs/nettoyage ci-dessous puis touchez « Utiliser comme canevas ».",
            "Ou ajuste grupos/limpeza abaixo e toque em 'Usar como tela' para salvar reconvertido.",
            "Oppure regola gruppi/pulizia sotto e tocca 'Usa come tela' per una copia convertita.",
            "Veya aşağıdan renk/temizlik ayarı yapıp 'Tuval olarak kullan'a dokunun.",
            "أو عدّل مجموعات الألوان بالأسفل واضغط «استخدام كلوحة» لحفظ نسخة محوّلة.",
            "或在下方调整颜色分组/清理后点击“设为画布”生成转换副本。",
        ),
        "Las motas absorben solo píxeles aislados; la textura (canalé, malla, puntillismo) no se toca." to p(
            "Despeckle removes isolated pixels only; knit textures (rib, mesh, dots) stay intact.",
            "Supprime uniquement les pixels isolés ; la texture (côtes, maille) reste intacte.",
            "Remove apenas pixels isolados; a textura (ribana, malha) permanece intacta.",
            "Rimuove solo pixel isolati; la texture (costine, rete) resta intatta.",
            "Yalnızca izole pikselleri temizler; doku (ribana, file) bozulmaz.",
            "يزيل البكسلات المعزولة فقط؛ وتبقى النقوش والنسيج سليمة.",
            "仅清除孤立杂点，保留罗纹、网眼等针织纹理。",
        ),
        "GRUPOS DE COLOR" to p("COLOR GROUPS", "GROUPES DE COULEURS", "GRUPOS DE CORES", "GRUPPI DI COLORI", "RENK GRUPLARI", "مجموعات الألوان", "颜色分组"),
        "Marca la casilla de 2 o más grupos parecidos y únelos en uno solo; toca el color Photon para cambiar su índice destino." to p(
            "Check 2+ similar groups to merge them; tap the Photon swatch to change its target index.",
            "Cochez 2+ groupes similaires pour les fusionner ; touchez la couleur Photon pour changer son index.",
            "Marque 2+ grupos parecidos para unir; toque na cor Photon para mudar o índice.",
            "Seleziona 2+ gruppi simili per unirli; tocca il colore Photon per cambiare indice.",
            "Birleştirmek için 2+ benzer grubu seçin; hedef indeksi değiştirmek için Photon rengine dokunun.",
            "حدد مجموعتين أو أكثر لدمجها؛ اضغط لون Photon لتغيير رقمه.",
            "勾选 2 个以上相近分组即可合并；点击 Photon 色块更改目标色号。",
        ),
        "del área" to p("of area", "de la zone", "da área", "dell'area", "alan", "من المساحة", "面积"),
        "COLORES DETECTADOS" to p("DETECTED COLORS", "COULEURS DÉTECTÉES", "CORES DETECTADAS", "COLORI RILEVATI", "ALGILANAN RENKLER", "الألوان المكتشفة", "检测到的颜色"),
        "Toca para cambiar color o hacer transparente" to p("Tap to remap color or make transparent", "Touchez pour changer ou rendre transparent", "Toque para trocar cor ou deixar transparente", "Tocca per cambiare colore o rendere trasparente", "Rengi değiştirmek veya şeffaf yapmak için dokunun", "اضغط لتغيير اللون أو جعله شفافاً", "点击更改颜色或设为透明"),
        "Transparente" to p("Transparent", "Transparent", "Transparente", "Trasparente", "Şeffaf", "شفاف", "透明"),
        "doble toque = restablecer" to p("double tap = reset", "double tap = réinitialiser", "toque duplo = redefinir", "doppio tocco = ripristina", "çift dokunuş = sıfırla", "نقر مزدوج = إعادة ضبط", "双击重置"),
        "pellizca para zoom · doble toque = restablecer" to p("pinch to zoom · double tap = reset", "pincez pour zoomer · double tap = réinitialiser", "pinça para zoom · toque duplo = redefinir", "pizzica per zoom · doppio tocco = ripristina", "yakınlaştır · çift dokunuş = sıfırla", "قرّب بالإصبعين · نقر مزدوج = إعادة ضبط", "双指缩放 · 双击重置"),
        "Descargando…" to p("Downloading…", "Téléchargement…", "Baixando…", "Download…", "İndiriliyor…", "جارٍ التنزيل…", "正在下载…"),

        // === Menú del Estudio (títulos, info ℹ️ y enlace PC) ===
        "Abrir BMP / Imagen" to p("Open BMP / Image", "Ouvrir BMP / Image", "Abrir BMP / Imagem", "Apri BMP / Immagine", "BMP / Görüntü Aç", "فتح BMP / صورة", "打开 BMP / 图片"),
        "Guardar / Exportar BMP (Estándar o RLE8)" to p("Save / Export BMP (Standard or RLE8)", "Enregistrer / Exporter BMP (Standard ou RLE8)", "Salvar / Exportar BMP (Padrão ou RLE8)", "Salva / Esporta BMP (Standard o RLE8)", "BMP Kaydet / Dışa Aktar (Standart / RLE8)", "حفظ / تصدير BMP (قياسي أو RLE8)", "保存/导出 BMP（标准或 RLE8）"),
        "Buscar actualizaciones" to p("Check for updates", "Rechercher des mises à jour", "Buscar atualizações", "Cerca aggiornamenti", "Güncellemeleri kontrol et", "البحث عن تحديثات", "检查更新"),
        "Enviar versión PC (Windows .exe)" to p("Send PC version (Windows .exe)", "Envoyer version PC (Windows .exe)", "Enviar versão PC (Windows .exe)", "Invia versione PC (Windows .exe)", "PC sürümünü gönder (Windows .exe)", "إرسال نسخة الكمبيوتر (Windows .exe)", "发送电脑版下载链接 (Windows .exe)"),
        "Descarga Photon BMP para PC (Windows .exe portátil)" to p("Download Photon BMP for PC (portable Windows .exe)", "Télécharger Photon BMP pour PC (Windows .exe portable)", "Baixe o Photon BMP para PC (Windows .exe portátil)", "Scarica Photon BMP per PC (Windows .exe portatile)", "PC için Photon BMP indir (taşınabilir Windows .exe)", "حمّل Photon BMP للكمبيوتر (Windows .exe محمول)", "下载 Photon BMP 电脑版（Windows .exe 便携版）"),
        "Todas las versiones" to p("All releases", "Toutes les versions", "Todas as versões", "Tutte le versioni", "Tüm sürümler", "جميع الإصدارات", "所有版本"),
        "Te envía por WhatsApp, correo o portapapeles el enlace directo para descargar Photon BMP en tu computadora Windows." to p(
            "Share the direct download link for the Windows PC (.exe) version to yourself via WhatsApp, email, or clipboard.",
            "Partagez le lien direct de téléchargement de la version Windows PC (.exe) par WhatsApp, e-mail ou presse-papiers.",
            "Envie para você o link direto de download da versão Windows PC (.exe) via WhatsApp, e-mail ou área de transferência.",
            "Invia a te stesso il link diretto per scaricare la versione Windows PC (.exe) via WhatsApp, email o appunti.",
            "Windows PC (.exe) sürümünün doğrudan indirme bağlantısını WhatsApp, e-posta veya panoya gönderin.",
            "أرسل لنفسك الرابط المباشر لتنزيل نسخة Windows PC (.exe) عبر واتساب أو البريد أو الحافظة.",
            "通过 WhatsApp、邮件或剪贴板将 Windows 电脑版 (.exe) 直链发送给自己。",
        ),
        "Abre el catálogo visual conectado a GitHub donde se ven tus fotos asociadas a cada BMP." to p(
            "Opens the visual GitHub catalog showing your preview photos linked to each .bmp file.",
            "Ouvre le catalogue visuel GitHub affichant les photos associées à chaque fichier .bmp.",
            "Abre o catálogo visual do GitHub com as fotos associadas a cada arquivo .bmp.",
            "Apre il catalogo visivo GitHub con le foto associate a ogni file .bmp.",
            "Her .bmp dosyasına bağlı önizleme fotoğraflarını gösteren GitHub kataloğunu açar.",
            "يفتح الكتالوج المرئي المرتبط بـ GitHub مع عرض صور المعاينة المرتبطة بكل ملف BMP.",
            "打开连接 GitHub 的可视化模板库，浏览每个 BMP 关联的实拍图。",
        ),
        "Crea un BMP indexado desde cero eligiendo agujas × pasadas (1440×4360, 168×220 calcetín, etc.)." to p(
            "Creates an indexed BMP from scratch choosing needles × courses (1440×4360, 168×220 sock, etc.).",
            "Crée un BMP indexé en choisissant aiguilles × rangs (1440×4360, 168×220 chaussette, etc.).",
            "Cria um BMP indexado do zero escolhendo agulhas × carreiras (1440×4360, 168×220 meia, etc.).",
            "Crea un BMP indicizzato scegliendo aghi × ranghi (1440×4360, 168×220 calza, ecc.).",
            "İğne × sıra seçerek sıfırdan indeksli BMP oluşturur (1440×4360, 168×220 çorap vb.).",
            "ينشئ ملف BMP مفهرس من الصفر باختيار الإبر × الصفوف (1440×4360، جوارب 168×220 وغيرها).",
            "从零创建索引 BMP，可选针数×路数（1440×4360、168×220 袜机等）。",
        ),
        "Abre cualquier BMP 8-bit sin pérdida (estándar o comprimido RLE8) o convierte PNG/JPG a paleta Photon." to p(
            "Opens any lossless 8-bit BMP (standard or RLE8 compressed) or converts PNG/JPG to Photon palette.",
            "Ouvre tout BMP 8-bit sans perte (standard ou RLE8) ou convertit PNG/JPG vers la palette Photon.",
            "Abre qualquer BMP 8-bit sem perda (padrão ou RLE8) ou converte PNG/JPG para a paleta Photon.",
            "Apre qualsiasi BMP 8-bit (standard o RLE8) o converte PNG/JPG nella tavolozza Photon.",
            "Herhangi bir 8-bit BMP (standart veya RLE8) açar ya da PNG/JPG'yi Photon paletine dönüştürür.",
            "يفتح أي ملف BMP 8-bit بدون فقدان (قياسي أو RLE8) أو يحوّل PNG/JPG إلى لوحة Photon.",
            "打开任意无损 8 位 BMP（标准或 RLE8 压缩），或将 PNG/JPG 转为 Photon 调色板。",
        ),
        "Coloca un logo, dibujo técnico o motivo sobre tu BMP actual con alineación píxel a píxel." to p(
            "Places a logo, technical sketch, or motif over your BMP with pixel-accurate alignment.",
            "Place un logo, croquis technique ou motif sur votre BMP avec alignement au pixel près.",
            "Coloca um logo, desenho técnico ou motivo sobre o BMP com alinhamento pixel a pixel.",
            "Posiziona un logo o disegno tecnico sul BMP con allineamento pixel per pixel.",
            "Mevcut BMP üzerine piksel hassasiyetinde logo, teknik çizim veya motif yerleştirir.",
            "يضع شعاراً أو رسماً فنياً فوق ملف BMP الحالي مع محاذاة دقيقة بالبكسل.",
            "将徽标、工艺图或图案以像素级精度叠加到当前 BMP 上。",
        ),
        "Explora las fotos recientes del teléfono y tu carpeta SDI/DIS para cuantizarlas a paleta exacta." to p(
            "Browse recent phone photos and your SDI/DIS folder to quantize them to exact Photon indices.",
            "Parcourez vos photos récentes et votre dossier SDI/DIS pour les convertir en palette exacte.",
            "Explore fotos recentes do celular e sua pasta SDI/DIS para converter à paleta exata.",
            "Esplora foto recenti e cartella SDI/DIS per quantizzarle nella tavolozza esatta.",
            "Telefon fotoğraflarınıza ve SDI/DIS klasörüne göz atıp tam palete dönüştürün.",
            "تصفح صور الهاتف الحديثة ومجلد SDI/DIS لتحويلها إلى لوحة ألوان دقيقة.",
            "浏览手机近期照片及 SDI/DIS 文件夹，精确量化为 Photon 调色板。",
        ),
        "Guarda tu archivo en BMP 8-bit clásico, BMP comprimido sin pérdida (RLE8, hasta 85% menos peso), SDI o DIS." to p(
            "Save as classic 8-bit BMP, lossless RLE8 compressed BMP (up to 85% smaller), SDI, or DIS.",
            "Enregistrez en BMP 8-bit classique, BMP RLE8 sans perte (jusqu'à 85% plus léger), SDI ou DIS.",
            "Salve em BMP 8-bit clássico, BMP RLE8 sem perda (até 85% menor), SDI ou DIS.",
            "Salva in BMP 8-bit classico, BMP RLE8 senza perdita (fino all'85% più leggero), SDI o DIS.",
            "Klasik 8-bit BMP, kayıpsız RLE8 BMP (%85'e kadar küçük), SDI veya DIS olarak kaydedin.",
            "احفظ ملفك بصيغة BMP 8-bit كلاسيكي أو مضغوط RLE8 بدون فقدان (أصغر حتى 85%) أو SDI أو DIS.",
            "保存为经典 8 位 BMP、无损 RLE8 压缩 BMP（体积最多减小 85%）、SDI 或 DIS。",
        ),
        "Recorta visualmente los 4 bordes del BMP o escribe las medidas exactas en píxeles (agujas × pasadas)." to p(
            "Visually drag all 4 edges of the BMP or type exact pixel bounds (needles × courses).",
            "Recadrez visuellement les 4 bords du BMP ou saisissez les dimensions exactes en pixels.",
            "Corte visualmente as 4 bordas do BMP ou digite as medidas exatas em pixels.",
            "Ritaglia visivamente i 4 bordi del BMP o inserisci le misure esatte in pixel.",
            "BMP'nin 4 kenarını görsel olarak kırpın veya tam piksel ölçülerini (iğne × sıra) girin.",
            "قصّ حواف ملف BMP الأربع بصرياً أو أدخل الأبعاد الدقيقة بالبكسل (إبر × صفوف).",
            "可视化拖动裁剪 BMP 四边，或直接输入精确像素尺寸（针数×路数）。",
        ),
        "Elimina escalones irregulares (dientes de sierra) en diagonales y curvas a 1:1 sin anti-aliasing ni romper líneas finas." to p(
            "Removes jagged steps on diagonals and curves at 1:1 without anti-aliasing or breaking thin lines.",
            "Élimine les crénelages sur diagonales et courbes en 1:1 sans antialiasing ni casser les lignes fines.",
            "Elimina degraus serrilhados em diagonais e curvas em 1:1 sem anti-aliasing nem quebrar listras.",
            "Elimina seghettature su diagonali e curve a 1:1 senza anti-aliasing né rompere linee sottili.",
            "İnce çizgileri bozmadan ve anti-aliasing olmadan 1:1 çapraz ve eğri tırtıklarını giderir.",
            "يزيل التعرجات في الخطوط المائلة والمنحنيات بدقة 1:1 دون تنعيم ضبابي أو كسر الخطوط الرفيعة.",
            "在 1:1 分辨率下去除斜线与曲线锯齿，不产生抗锯齿杂色、不断开细线。",
        ),
        "Endereza rayas horizontales y verticales con desvíos largos de 1–4 px dejando intactas las diagonales y curvas." to p(
            "Straightens horizontal and vertical stripes with 1–4 px drift while keeping diagonals and curves intact.",
            "Redresse les lignes H/V avec décalage de 1 à 4 px tout en préservant diagonales et courbes.",
            "Endireita listras horizontais e verticais com desvios de 1–4 px mantendo diagonais e curvas.",
            "Raddrizza righe orizzontali e verticali con scarti di 1–4 px lasciando intatte diagonali e curve.",
            "Çapraz ve eğrilere dokunmadan 1–4 px sapmalı yatay/dikey çizgileri düzleştirir.",
            "يقوّم الخطوط الأفقية والعمودية ذات الانحراف 1–4 بكسل مع إبقاء الخطوط المائلة والمنحنيات سليمة.",
            "拉直带有 1–4 px 偏移的水平和垂直条纹，完整保留斜线与曲线。",
        ),
        "Cierra automáticamente bloques conectados de un color cuando chocan con una frontera (8 sistemas Santoni)." to p(
            "Automatically closes connected color blocks when they clash with a border (8-feed Santoni).",
            "Ferme automatiquement les blocs de couleur en contact avec une bordure (8 chutes Santoni).",
            "Fecha automaticamente blocos de cor que colidem com uma fronteira (8 sistemas Santoni).",
            "Chiude automaticamente blocchi di colore a contatto con un bordo (8 cadute Santoni).",
            "Bir sınırla çakışan renk bloklarını otomatik kapatır (8 sistem Santoni).",
            "يغلق كتل اللون المتصلة تلقائياً عند تصادمها مع حد فاصل (8 أنظمة Santoni).",
            "自动闭合与边界色冲突的连通色块（适用于圣东尼 8 路机）。",
        ),
        "Convierte logos o ilustraciones a curvas Bézier editables (estilo CorelDRAW / Illustrator Image Trace) y exporta SVG." to p(
            "Converts logos or illustrations to editable Bézier curves (CorelDRAW / Illustrator Image Trace) and exports SVG.",
            "Convertit logos et illustrations en courbes Bézier éditables (CorelDRAW / Illustrator) et exporte SVG.",
            "Converte logos ou ilustrações em curvas Bézier editáveis (CorelDRAW / Illustrator) e exporta SVG.",
            "Converte loghi o illustrazioni in curve Bézier modificabili (CorelDRAW / Illustrator) ed esporta SVG.",
            "Logo veya çizimleri düzenlenebilir Bézier eğrilerine dönüştürür ve SVG dışa aktarır.",
            "يحوّل الشعارات والرسومات إلى منحنيات بيزيه قابلة للتعديل (مثل CorelDRAW) ويصدّر SVG.",
            "将徽标或插图转换为可编辑贝塞尔曲线（CorelDRAW / Illustrator 风格）并导出 SVG。",
        ),
        "Muestra líneas divisorias entre cada píxel (aguja/pasada) al acercar el zoom, igual que MS Paint y Photoshop." to p(
            "Shows crisp grid lines between every pixel (needle/course) when zoomed in, just like MS Paint and Photoshop.",
            "Affiche des lignes entre chaque pixel (aiguille/rang) au zoom, comme dans Paint et Photoshop.",
            "Mostra linhas entre cada pixel (agulha/carreira) ao aproximar o zoom, como no Paint e Photoshop.",
            "Mostra linee tra ogni pixel (ago/rango) allo zoom, come in Paint e Photoshop.",
            "Yakınlaştırıldığında MS Paint ve Photoshop gibi her piksel (iğne/sıra) arasına çizgi çizer.",
            "يعرض خطوطاً فاصلة بين كل بكسل (إبرة/صف) عند التكبير مثل Paint و Photoshop.",
            "放大时在每个像素（针/路）之间显示网格线，如同 MS Paint 和 Photoshop。",
        ),
        "Personaliza el tema visual (Claro CAD, Oscuro Photoshop, Gris Neutro) y el color de fondo del lienzo." to p(
            "Customize the app theme (Light CAD, Dark Photoshop, Neutral Gray) and canvas backdrop color.",
            "Personnalisez le thème (Clair CAD, Sombre Photoshop, Gris neutre) et la couleur de fond.",
            "Personalize o tema visual (Claro CAD, Escuro Photoshop, Cinza Neutro) e o fundo da tela.",
            "Personalizza il tema (Chiaro CAD, Scuro Photoshop, Grigio Neutro) e lo sfondo della tela.",
            "Uygulama temasını (Açık CAD, Koyu Photoshop, Nötr Gri) ve tuval arka planını özelleştirin.",
            "خصّص مظهر التطبيق (فاتح CAD، داكن Photoshop، رمادي محايد) ولون خلفية اللوحة.",
            "自定义界面主题（浅色 CAD、深色 Photoshop、中性灰）及画布外背景色。",
        ),
        "Cambia al instante entre 9 idiomas (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文)." to p(
            "Switch instantly between 9 languages (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Changez instantanément parmi 9 langues (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Alterne na hora entre 9 idiomas (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Cambia subito tra 9 lingue (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "9 dil arasında anında geçiş yapın (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "بدّل فوراً بين 9 لغات (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "在 9 种语言之间即时切换（Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文）。",
        ),
        "Comprueba si hay una versión más reciente en GitHub Releases y la descarga e instala directo en el teléfono." to p(
            "Checks GitHub Releases for a newer version and downloads & installs it directly on your phone.",
            "Vérifie GitHub Releases et télécharge/installe directement la mise à jour sur votre téléphone.",
            "Verifica o GitHub Releases e baixa e instala a atualização direto no celular.",
            "Controlla GitHub Releases e scarica/installa l'aggiornamento direttamente sul telefono.",
            "GitHub Releases üzerinden yeni sürümü kontrol edip doğrudan telefonunuza indirip kurar.",
            "يتحقق من وجود إصدار أحدث على GitHub Releases ويقوم بتنزيله وتثبيته مباشرة على الهاتف.",
            "检查 GitHub Releases 新版本，并直接在手机上下载安装。",
        ),

        // === Toasts exactos de StudioViewModel / StudioScreen / ConversionDialog ===
        "No se pudo leer el archivo BMP o imagen" to p("Could not read BMP or image file", "Impossible de lire le fichier BMP ou image", "Não foi possível ler o BMP ou imagem", "Impossibile leggere il file BMP o immagine", "BMP veya görüntü dosyası okunamadı", "تعذر قراءة ملف BMP أو الصورة", "无法读取 BMP 或图像文件"),
        "Error al guardar el archivo BMP" to p("Error saving BMP file", "Erreur lors de l'enregistrement BMP", "Erro ao salvar o arquivo BMP", "Errore nel salvataggio del BMP", "BMP dosyası kaydedilemedi", "خطأ في حفظ ملف BMP", "保存 BMP 文件失败"),
        "Comprimiendo BMP 8-bit sin pérdida (RLE8)…" to p("Compressing lossless 8-bit BMP (RLE8)…", "Compression BMP 8-bit sans perte (RLE8)…", "Comprimindo BMP 8-bit sem perda (RLE8)…", "Compressione BMP 8-bit senza perdita (RLE8)…", "Kayıpsız 8-bit BMP (RLE8) sıkıştırılıyor…", "جارٍ ضغط BMP 8-bit بدون فقدان (RLE8)…", "正在无损压缩 8 位 BMP (RLE8)…"),
        "Generando BMP 8-bit indexado para Photon…" to p("Generating 8-bit indexed BMP for Photon…", "Génération BMP 8-bit indexé pour Photon…", "Gerando BMP 8-bit indexado para Photon…", "Generazione BMP 8-bit indicizzato per Photon…", "Photon için 8-bit indeksli BMP oluşturuluyor…", "جارٍ إنشاء BMP 8-bit مفهرس لـ Photon…", "正在生成 Photon 8 位索引 BMP…"),
        "No se pudo descargar la puntada" to p("Could not download stitch", "Impossible de télécharger le point", "Não foi possível baixar o ponto", "Impossibile scaricare il punto", "Desen indirilemedi", "تعذر تنزيل الغرزة", "无法下载组织文件"),
        "No hay BMP cargado para recortar" to p("No BMP loaded to crop", "Aucun BMP chargé à recadrer", "Nenhum BMP carregado para cortar", "Nessun BMP caricato da ritagliare", "Kırpılacak BMP yüklü değil", "لا يوجد ملف BMP محمّل للقص", "未加载可裁剪的 BMP"),
        "Elige al menos un patrón para convertir" to p("Select at least one pattern to convert", "Choisissez au moins un motif à convertir", "Escolha pelo menos um padrão para converter", "Scegli almeno un motivo da convertire", "Dönüştürmek için en az bir desen seçin", "اختر نمطاً واحداً على الأقل للتحويل", "请至少选择一个花型进行转换"),
        "No hay colores activos en el BMP" to p("No active colors in BMP", "Aucune couleur active dans le BMP", "Nenhuma cor ativa no BMP", "Nessun colore attivo nel BMP", "BMP'de aktif renk yok", "لا توجد ألوان نشطة في BMP", "BMP 中无活动颜色"),
        "Todos los colores desprotegidos" to p("All colors unprotected", "Toutes les couleurs déprotégées", "Todas as cores desprotegidas", "Tutti i colori sbloccati", "Tüm renk korumaları kaldırıldı", "تم إلغاء حماية جميع الألوان", "已取消保护所有颜色"),
        "No se encontró ningún color ahí" to p("No color found there", "Aucune couleur trouvée ici", "Nenhuma cor encontrada aí", "Nessun colore trovato lì", "Orada renk bulunamadı", "لم يتم العثور على لون هنا", "此处未检测到颜色"),
        "No hay BMP cargado" to p("No BMP loaded", "Aucun BMP chargé", "Nenhum BMP carregado", "Nessun BMP caricato", "Yüklü BMP yok", "لا يوجد ملف BMP محمّل", "未加载 BMP"),
        "El contorno se pinta con OTRO color: elige uno distinto al color objetivo" to p("Contour uses a DIFFERENT color: pick one different from the target color", "Le contour utilise une AUTRE couleur : choisissez-en une différente", "O contorno usa OUTRA cor: escolha uma diferente da cor alvo", "Il contorno usa un ALTRO colore: scegline uno diverso dal target", "Kontur FARKLI bir renkle boyanır: hedef renkten farklı seçin", "يُطلى الحد بلون مختلف: اختر لوناً غير اللون المستهدف", "描边必须使用其他颜色：请选择与目标色不同的颜色"),
        "Puntada eliminada" to p("Stitch deleted", "Point supprimé", "Ponto excluído", "Punto eliminato", "Desen silindi", "تم حذف الغرزة", "组织已删除"),
        "Modo color sólido activo" to p("Solid color mode active", "Mode couleur unie actif", "Modo cor sólida ativo", "Modalità colore pieno attiva", "Düz renk modu aktif", "وضع اللون المصمت نشط", "已启用纯色模式"),
        "No se pudo importar la imagen" to p("Could not import image", "Impossible d'importer l'image", "Não foi possível importar a imagem", "Impossibile importare l'immagine", "Görüntü içe aktarılamadı", "تعذر استيراد الصورة", "无法导入图片"),
        "Colores y dimensiones actualizados" to p("Colors and dimensions updated", "Couleurs et dimensions mises à jour", "Cores e dimensões atualizadas", "Colori e dimensioni aggiornati", "Renkler ve boyutlar güncellendi", "تم تحديث الألوان والأبعاد", "颜色与尺寸已更新"),
        "Modo alineación activo · Ajusta X/Y píxel por píxel y confirma" to p("Align mode active · Adjust X/Y pixel by pixel and confirm", "Mode alignement actif · Ajustez X/Y au pixel près et confirmez", "Modo alinhamento ativo · Ajuste X/Y pixel a pixel e confirme", "Allineamento attivo · Regola X/Y pixel per pixel e conferma", "Hizalama modu aktif · X/Y piksel piksel ayarlayıp onaylayın", "وضع المحاذاة نشط · اضبط X/Y بالبكسل ثم أكّد", "对齐模式已开启 · 逐像素微调 X/Y 后确认"),
        "No se pudo leer la imagen para convertir" to p("Could not read image to convert", "Impossible de lire l'image à convertir", "Não foi possível ler a imagem", "Impossibile leggere l'immagine", "Dönüştürülecek görüntü okunamadı", "تعذر قراءة الصورة للتحويل", "无法读取要转换的图片"),
        "Grupos unidos en un solo color" to p("Groups merged into one color", "Groupes fusionnés en une couleur", "Grupos unidos em uma só cor", "Gruppi uniti in un solo colore", "Gruplar tek renkte birleştirildi", "تم دمج المجموعات في لون واحد", "已合并为单一颜色"),
        "No se pudo abrir la imagen para vectorizar" to p("Could not open image to vectorize", "Impossible d'ouvrir l'image à vectoriser", "Não foi possível abrir a imagem", "Impossibile aprire l'immagine", "Vektörleştirilecek görüntü açılamadı", "تعذر فتح الصورة للتحويل لمتجه", "无法打开要矢量化的图片"),
        "No hay lienzo activo para vectorizar" to p("No active canvas to vectorize", "Aucun canevas actif à vectoriser", "Nenhuma tela ativa para vetorizar", "Nessuna tela attiva da vettorizzare", "Vektörleştirilecek aktif tuval yok", "لا توجد لوحة نشطة للتحويل", "没有可矢量化的画布"),
        "Colores fusionados en uno solo" to p("Colors merged into one", "Couleurs fusionnées en une seule", "Cores unidas em uma só", "Colori uniti in uno solo", "Renkler tek renkte birleştirildi", "تم دمج الألوان في لون واحد", "颜色已合并"),
        "No se pudo trazar la imagen; prueba con menos colores o una imagen más pequeña" to p("Could not trace image; try fewer colors or a smaller image", "Échec de la vectorisation ; essayez moins de couleurs", "Não foi possível rastrear; tente menos cores", "Impossibile ricalcare; prova con meno colori", "Görüntü izlenemedi; daha az renk deneyin", "تعذر التتبع؛ جرّب ألواناً أقل أو صورة أصغر", "无法描摹图像，请减少颜色数或缩小图片"),
        "No se detectaron contornos vectoriales para insertar" to p("No vector paths detected to insert", "Aucun contour vectoriel détecté", "Nenhum contorno vetorial detectado", "Nessun tracciato vettoriale rilevato", "Eklenecek vektör yolu bulunamadı", "لم يتم اكتشاف مسارات متجهية", "未检测到可插入的矢量轮廓"),
        "No se detectaron contornos para aplicar al BMP" to p("No paths detected to apply to BMP", "Aucun contour détecté pour le BMP", "Nenhum contorno para aplicar ao BMP", "Nessun tracciato da applicare al BMP", "BMP'ye uygulanacak yol bulunamadı", "لم يتم اكتشاف مسارات للتطبيق على BMP", "未检测到可应用到 BMP 的轮廓"),
        "No hay curvas vectoriales para exportar a SVG" to p("No vector curves to export to SVG", "Aucune courbe à exporter en SVG", "Nenhuma curva para exportar SVG", "Nessuna curva da esportare in SVG", "SVG'ye aktarılacak vektör eğrisi yok", "لا توجد منحنيات لتصدير SVG", "没有可导出为 SVG 的曲线"),
        "Error al guardar el archivo SVG" to p("Error saving SVG file", "Erreur lors de l'enregistrement SVG", "Erro ao salvar o arquivo SVG", "Errore nel salvataggio SVG", "SVG dosyası kaydedilemedi", "خطأ في حفظ ملف SVG", "保存 SVG 失败"),
        "Activa «Permitir desde esta fuente» para completar la instalación" to p("Enable 'Allow from this source' to complete installation", "Activez « Autoriser cette source » pour installer", "Ative 'Permitir desta fonte' para concluir", "Attiva 'Consenti da questa origine' per installare", "Kurulumu tamamlamak için 'Bu kaynaktan izin ver'i açın", "فعّل «السماح من هذا المصدر» لإكمال التثبيت", "请开启“允许来自此来源的应用”以完成安装"),
        "Imagen bloqueada — desbloquéala primero" to p("Image locked — unlock it first", "Image verrouillée — déverrouillez-la d'abord", "Imagem bloqueada — desbloqueie primeiro", "Immagine bloccata — sbloccala prima", "Görüntü kilitli — önce kilidi açın", "الصورة مقفلة — افتح قفلها أولاً", "图像已锁定 — 请先解锁"),
        "No hay capas para aplicar" to p("No layers to flatten", "Aucun calque à appliquer", "Nenhuma camada para aplicar", "Nessun livello da applicare", "Uygulanacak katman yok", "لا توجد طبقات للدمج", "没有可合并的图层"),
        "MODO CORTE activo: mover/voltear dejará el área original transparente" to p("CUT MODE active: moving/flipping leaves original area transparent", "MODE COUPER actif : déplacer/retourner laisse l'original transparent", "MODO CORTE ativo: mover/espelhar deixa a área original transparente", "MODALITÀ TAGLIO attiva: spostare/capovolgere lascia l'originale trasparente", "KESME MODU aktif: taşıma/çevirme orijinal alanı şeffaf bırakır", "وضع القص نشط: التحريك أو القلب يترك الأصل شفافاً", "剪切模式已激活：移动或翻转后原区域将变为透明"),
        "MODO CORTE: dejará el espacio original transparente" to p("CUT MODE: will leave original area transparent", "MODE COUPER : laissera l'espace original transparent", "MODO CORTE: deixará o espaço original transparente", "MODALITÀ TAGLIO: lascerà l'area originale trasparente", "KESME MODU: orijinal alanı şeffaf bırakır", "وضع القص: سيترك المكان الأصلي شفافاً", "剪切模式：原区域将变为透明"),
        "MODO COPIA: conservará el original intacto" to p("COPY MODE: will keep original intact", "MODE COPIER : conservera l'original intact", "MODO CÓPIA: manterá o original intacto", "MODALITÀ COPIA: manterrà l'originale intatto", "KOPYALAMA MODU: orijinali korur", "وضع النسخ: سيحافظ على الأصل سليماً", "复制模式：保留原区域不变"),
        "Todos los colores visibles en el área" to p("All colors visible in area", "Toutes les couleurs visibles dans la zone", "Todas as cores visíveis na área", "Tutti i colori visibili nell'area", "Alandaki tüm renkler görünür", "جميع الألوان مرئية في المنطقة", "区域内所有颜色可见"),
        "El área seleccionada no tiene píxeles visibles con ese filtro" to p("Selected area has no visible pixels with that filter", "Aucun pixel visible avec ce filtre", "Nenhum pixel visível com esse filtro", "Nessun pixel visibile con quel filtro", "Seçili alanda bu filtreyle görünür piksel yok", "لا توجد بكسلات مرئية بهذا الفلتر", "此筛选条件下选区无可见像素"),
        "Corte volteado (espejo H)" to p("Cut flipped horizontally", "Découpe inversée (miroir H)", "Corte espelhado (H)", "Taglio capovolto (specchio O)", "Kesim yatay çevrildi", "تم قلب القص أفقياً", "剪切内容已水平翻转"),
        "Copia creada en espejo H (original intacto)" to p("Horizontal mirror copy created (original intact)", "Copie miroir H créée (original intact)", "Cópia espelhada H criada (original intacto)", "Copia specchio O creata (originale intatto)", "Yatay ayna kopya oluşturuldu (orijinal korundu)", "تم إنشاء نسخة معكوسة أفقياً (الأصل سليم)", "已创建水平镜像副本（原图不变）"),
        "Corte volteado (espejo V)" to p("Cut flipped vertically", "Découpe inversée (miroir V)", "Corte espelhado (V)", "Taglio capovolto (specchio V)", "Kesim dikey çevrildi", "تم قلب القص عمودياً", "剪切内容已垂直翻转"),
        "Copia creada en espejo V (original intacto)" to p("Vertical mirror copy created (original intact)", "Copie miroir V créée (original intact)", "Cópia espelhada V criada (original intacto)", "Copia specchio V creata (originale intatto)", "Dikey ayna kopya oluşturuldu (orijinal korundu)", "تم إنشاء نسخة معكوسة عمودياً (الأصل سليم)", "已创建垂直镜像副本（原图不变）"),
        "Corte girado 90°" to p("Cut rotated 90°", "Découpe pivotée de 90°", "Corte girado 90°", "Taglio ruotato 90°", "Kesim 90° döndürüldü", "تم تدوير القص 90°", "剪切内容已旋转 90°"),
        "Copia girada 90° (original intacto)" to p("Copy rotated 90° (original intact)", "Copie pivotée de 90° (original intact)", "Cópia girada 90° (original intacto)", "Copia ruotata 90° (originale intatto)", "Kopya 90° döndürüldü (orijinal korundu)", "تم تدوير النسخة 90° (الأصل سليم)", "已创建旋转 90° 副本（原图不变）"),
        "Área cortada" to p("Area cut", "Zone coupée", "Área cortada", "Area tagliata", "Alan kesildi", "تم قص المنطقة", "区域已剪切"),
        "Copia de área creada" to p("Area copy created", "Copie de zone créée", "Cópia de área criada", "Copia area creata", "Alan kopyası oluşturuldu", "تم إنشاء نسخة للمنطقة", "已创建选区副本"),
        "Modo espejo desactivado" to p("Mirror mode off", "Mode miroir désactivé", "Modo espelho desativado", "Modalità specchio disattivata", "Ayna modu kapalı", "تم إيقاف وضع المرآة", "已关闭镜像模式"),
        "Espejo activo: Cara 360|360" to p("Mirror active: Face 360|360", "Miroir actif : Face 360|360", "Espelho ativo: Face 360|360", "Specchio attivo: Lato 360|360", "Ayna aktif: Yüz 360|360", "المرآة نشطة: وجه 360|360", "镜像已开启：单面 360|360"),
        "Espejo activo: Cilindro 720|720" to p("Mirror active: Cylinder 720|720", "Miroir actif : Cylindre 720|720", "Espelho ativo: Cilindro 720|720", "Specchio attivo: Cilindro 720|720", "Ayna aktif: Silindir 720|720", "المرآة نشطة: أسطوانة 720|720", "镜像已开启：整筒 720|720"),
        "Tocaste un trazo — toca dentro del área a rellenar" to p("You tapped a stroke — tap inside the area to fill", "Vous avez touché un trait — touchez l'intérieur de la zone", "Você tocou num traço — toque dentro da área para preencher", "Hai toccato un tratto — tocca dentro l'area da riempire", "Bir çizgiye dokundunuz — doldurulacak alanın içine dokunun", "لمست خطاً — اضغط داخل المنطقة المراد تعبئتها", "您点到了线条 — 请点击要填充区域的内部"),
        "Todo el color rellenado con pattern" to p("All color filled with pattern", "Toute la couleur remplie avec le motif", "Toda a cor preenchida com padrão", "Tutto il colore riempito con punto", "Tüm renk desenle dolduruldu", "تمت تعبئة كامل اللون بالنمط", "已用花型填充全部该颜色"),
        "Todo el color reemplazado" to p("All color replaced", "Toute la couleur remplacée", "Toda a cor substituída", "Tutto il colore sostituito", "Tüm renk değiştirildi", "تم استبدال كامل اللون", "已替换全部该颜色"),
        "Objeto bloqueado — desbloquéalo en TOOLS o manteniendo 2s el color" to p("Object locked — unlock in Layers or hold color 2s", "Objet verrouillé — déverrouillez dans Calques", "Objeto bloqueado — desbloqueie em Camadas", "Oggetto bloccato — sblocca nei Livelli", "Nesne kilitli — Katmanlar'dan kilidi açın", "العنصر مقفل — افتح القفل من الطبقات", "对象已锁定 — 请在图层中解锁"),
        "Objeto bloqueado — toca el candado para desbloquearlo" to p("Object locked — tap the lock icon to unlock", "Objet verrouillé — touchez le cadenas pour déverrouiller", "Objeto bloqueado — toque no cadeado para desbloquear", "Oggetto bloccato — tocca il lucchetto per sbloccare", "Nesne kilitli — kilidi açmak için kilide dokunun", "العنصر مقفل — اضغط القفل لفتحه", "对象已锁定 — 点击锁图标解锁"),
        "Objeto bloqueado (desbloquéalo en panel TOOLS)" to p("Object locked (unlock in Layers)", "Objet verrouillé (déverrouiller dans Calques)", "Objeto bloqueado (desbloqueie em Camadas)", "Oggetto bloccato (sblocca nei Livelli)", "Nesne kilitli (Katmanlar'dan açın)", "العنصر مقفل (افتحه من الطبقات)", "对象已锁定（请在图层中解锁）"),
        "Objeto copiado — arrastra para moverlo libremente" to p("Object copied — drag to move freely", "Objet copié — glissez pour déplacer librement", "Objeto copiado — arraste para mover livremente", "Oggetto copiato — trascina per spostarlo", "Nesne kopyalandı — serbestçe taşıyın", "تم نسخ العنصر — اسحب لتحريكه بحرية", "已复制对象 — 拖动自由移动"),
        "Objeto bloqueado — desbloquéalo para rotar" to p("Object locked — unlock to rotate", "Objet verrouillé — déverrouillez pour pivoter", "Objeto bloqueado — desbloqueie para girar", "Oggetto bloccato — sblocca per ruotare", "Nesne kilitli — döndürmek için kilidi açın", "العنصر مقفل — افتح القفل للتدوير", "对象已锁定 — 解锁后才能旋转"),
        "Objeto bloqueado — desbloquéalo para voltear" to p("Object locked — unlock to flip", "Objet verrouillé — déverrouillez pour retourner", "Objeto bloqueado — desbloqueie para espelhar", "Oggetto bloccato — sblocca per capovolgere", "Nesne kilitli — çevirmek için kilidi açın", "العنصر مقفل — افتح القفل للقلب", "对象已锁定 — 解锁后才能翻转"),
        "Volteado en espejo horizontal" to p("Flipped horizontally", "Retourné horizontalement", "Espelhado horizontalmente", "Capovolto orizzontalmente", "Yatay çevrildi", "تم القلب أفقياً", "已水平翻转"),
        "Volteado en espejo vertical" to p("Flipped vertically", "Retourné verticalement", "Espelhado verticalmente", "Capovolto verticalmente", "Dikey çevrildi", "تم القلب عمودياً", "已垂直翻转"),
        "Rectángulo bloqueado — desbloquéalo primero" to p("Rectangle locked — unlock it first", "Rectangle verrouillé — déverrouillez d'abord", "Retângulo bloqueado — desbloqueie primeiro", "Rettangolo bloccato — sblocca prima", "Dikdörtgen kilitli — önce kilidi açın", "المستطيل مقفل — افتحه أولاً", "矩形已锁定 — 请先解锁"),
        "Copia en espejo creada" to p("Mirror copy created", "Copie miroir créée", "Cópia espelhada criada", "Copia speculare creata", "Ayna kopyası oluşturuldu", "تم إنشاء نسخة مرآة", "已创建镜像副本"),
        "Carpeta base SDI/DIS guardada" to p("SDI/DIS base folder saved", "Dossier de base SDI/DIS enregistré", "Pasta base SDI/DIS salva", "Cartella base SDI/DIS salvata", "SDI/DIS ana klasörü kaydedildi", "تم حفظ المجلد الأساسي SDI/DIS", "SDI/DIS 基础文件夹已保存"),
        "Machote guardado en SDI" to p("Template saved in SDI", "Modèle enregistré dans SDI", "Molde salvo em SDI", "Modello salvato in SDI", "Şablon SDI'ye kaydedildi", "تم حفظ القالب في SDI", "样板已保存到 SDI"),
        "No se pudo guardar en SDI" to p("Could not save in SDI", "Impossible d'enregistrer dans SDI", "Não foi possível salvar em SDI", "Impossibile salvare in SDI", "SDI'ye kaydedilemedi", "تعذر الحفظ في SDI", "无法保存到 SDI"),
        "Primero elige la carpeta base" to p("Choose base folder first", "Choisissez d'abord le dossier de base", "Escolha a pasta base primeiro", "Scegli prima la cartella base", "Önce ana klasörü seçin", "اختر المجلد الأساسي أولاً", "请先选择基础文件夹"),
        "No se pudo generar el BMP del machote" to p("Could not generate template BMP", "Impossible de générer le BMP modèle", "Não foi possível gerar o BMP do molde", "Impossibile generare il BMP modello", "Şablon BMP oluşturulamadı", "تعذر إنشاء BMP القالب", "无法生成样板 BMP"),
        "No se pudo guardar el machote en SDI" to p("Could not save template in SDI", "Impossible d'enregistrer le modèle dans SDI", "Não foi possível salvar o molde em SDI", "Impossibile salvare il modello in SDI", "Şablon SDI'ye kaydedilemedi", "تعذر حفظ القالب في SDI", "无法保存样板到 SDI"),
        "Escribe un nombre para la receta" to p("Enter a recipe name", "Saisissez un nom de recette", "Digite um nome para a receita", "Inserisci un nome per la ricetta", "Reçete için bir ad girin", "أدخل اسماً للوصفة", "请输入配方名称"),
        "Asigna al menos un patrón antes de guardar la receta" to p("Assign at least one pattern before saving recipe", "Assignez au moins un motif avant d'enregistrer", "Atribua pelo menos um padrão antes de salvar", "Assegna almeno un punto prima di salvare", "Kaydetmeden önce en az bir desen atayın", "عيّن نمطاً واحداً على الأقل قبل حفظ الوصفة", "保存配方前请至少分配一个花型"),

        // === v25: Menús Flotantes 4 Lados / 4 Esquinas (Abanico), Guía Interactiva y Acerca de ===
        "Menú" to p("Menu", "Menu", "Menu", "Menu", "Menü", "القائمة", "菜单"),
        "Abanico" to p("Fan", "Éventail", "Leque", "Ventaglio", "Yelpaze", "مروحة", "扇形"),
        "Arrastra a un lado o esquina" to p("Drag to any side or corner", "Glissez vers un bord ou coin", "Arraste para um lado ou canto", "Trascina su un lato o angolo", "Kenara veya köşeye sürükleyin", "اسحب لأي جانب أو زاوية", "拖动到任意边或角"),
        "No hay capas flotantes aún. Dibuja una figura o importa una imagen encima." to p(
            "No floating layers yet. Draw a shape or import an overlay image.",
            "Aucun calque flottant. Dessinez une forme ou importez une image.",
            "Nenhuma camada flutuante ainda. Desenhe uma forma ou importe uma imagem.",
            "Nessun livello flottante. Disegna una forma o importa un'immagine.",
            "Henüz yüzen katman yok. Bir şekil çizin veya üst görüntü aktarın.",
            "لا توجد طبقات عائمة بعد. ارسم شكلاً أو استورد صورة فوق التصميم.",
            "暂无浮动图层。绘制图形或叠加导入图片后将显示在此处。",
        ),
        "Guías Santoni" to p("Santoni Guides", "Guides Santoni", "Guias Santoni", "Guide Santoni", "Santoni Kılavuzları", "أدلة Santoni", "圣东尼辅助线"),
        "Muestra el eje central (50%) y los cuartos (25% / 75%) del cilindro sobre el lienzo." to p(
            "Shows the cylinder center axis (50%) and quarter guides (25% / 75%) on the canvas.",
            "Affiche l'axe central (50%) et les quarts (25% / 75%) du cylindre sur le canevas.",
            "Mostra o eixo central (50%) e os quartos (25% / 75%) do cilindro na tela.",
            "Mostra l'asse centrale (50%) e i quarti (25% / 75%) del cilindro sulla tela.",
            "Tuval üzerinde silindir merkez eksenini (%50) ve çeyrek çizgilerini (%25 / %75) gösterir.",
            "يعرض المحور المركزي (50%) وأرباع الأسطوانة (25% / 75%) على اللوحة.",
            "在画布上显示针筒中心线（50%）和四分线（25% / 75%）。",
        ),
        "Espejo" to p("Mirror", "Miroir", "Espelho", "Specchio", "Ayna", "مرآة", "镜像"),
        "Dibuja en espejo simultáneo por cara (360|360) o cilindro completo (720|720)." to p(
            "Draw with live symmetry across one face (360|360) or full cylinder (720|720).",
            "Dessinez en symétrie en direct par face (360|360) ou cylindre entier (720|720).",
            "Desenhe em espelho ao vivo por face (360|360) ou cilindro completo (720|720).",
            "Disegna in simmetria dal vivo per lato (360|360) o cilindro intero (720|720).",
            "Tek yüz (360|360) veya tam silindir (720|720) canlı ayna simetrisiyle çizin.",
            "ارسم بتماثل مباشر لوجه واحد (360|360) أو للأسطوانة كاملة (720|720).",
            "支持单面 (360|360) 或整筒 (720|720) 实时对称绘制。",
        ),
        "Lupa" to p("Loupe", "Loupe", "Lupa", "Lente", "Büyüteç", "العدسة المكبرة", "放大镜"),
        "Activa la lupa de precisión al dibujar o rellenar para ver exactamente qué píxel estás tocando." to p(
            "Enables the precision magnifier while drawing or filling to see the exact pixel under your finger.",
            "Active la loupe de précision en dessinant pour voir le pixel exact sous votre doigt.",
            "Ativa a lupa de precisão ao desenhar para ver o pixel exato sob o dedo.",
            "Attiva la lente di precisione mentre disegni per vedere il pixel esatto sotto il dito.",
            "Çizerken parmağınızın altındaki tam pikseli görmek için büyüteci etkinleştirir.",
            "يفعّل العدسة الدقيقة أثناء الرسم لرؤية البكسل الدقيق تحت إصبعك.",
            "绘图或填充时启用精准放大镜，清晰查看指尖下的每个像素。",
        ),
        "Visita guiada interactiva" to p("Interactive guided tour", "Visite guidée interactive", "Tour guiado interativo", "Tour guidato interattivo", "Etkileşimli rehber tur", "جولة إرشادية تفاعلية", "交互式新手引导"),
        "Recorrido paso a paso que señala cada botón y te explica cómo usar los menús flotantes y el modo abanico." to p(
            "Step-by-step walkthrough highlighting each button and explaining the floating docks and corner fan mode.",
            "Parcours pas à pas qui met en lumière chaque bouton, les menus flottants et le mode éventail.",
            "Passo a passo destacando cada botão, os menus flutuantes e o modo leque nos cantos.",
            "Percorso guidato che evidenzia ogni pulsante, i menu flottanti e la modalità ventaglio.",
            "Her düğmeyi vurgulayıp yüzen menüleri ve köşe yelpaze modunu anlatan adım adım rehber.",
            "جولة خطوة بخطوة تضيء كل زر وتشرح القوائم العائمة ووضع المروحة في الزوايا.",
            "分步高亮每个按钮，手把手教你使用浮动菜单和四角扇形模式。",
        ),
        "ACERCA DE" to p("ABOUT", "À PROPOS", "SOBRE", "INFORMAZIONI", "HAKKINDA", "حول التطبيق", "关于"),
        "Estudio CAD 8-bit exacto para tejido circular Santoni, calcetería y Jacquard. Sin anti-aliasing." to p(
            "Exact 8-bit CAD studio for Santoni seamless knitting, hosiery/socks, and Jacquard. Zero anti-aliasing.",
            "Studio CAD 8-bit exact pour tricotage circulaire Santoni, chaussettes et Jacquard. Sans antialiasing.",
            "Estúdio CAD 8-bit exato para malharia circular Santoni, meias e Jacquard. Zero anti-aliasing.",
            "Studio CAD 8-bit esatto per maglieria circolare Santoni, calze e Jacquard. Zero anti-aliasing.",
            "Santoni dikişsiz örme, çorap ve Jakar için tam 8-bit CAD stüdyosu. Sıfır anti-aliasing.",
            "استوديو CAD دقيق 8-bit لماكينات Santoni والجوارب والجاكار. بدون أي تنعيم ضبابي.",
            "面向圣东尼无缝机、袜机及提花的精准 8 位索引 CAD 工作室，零抗锯齿。",
        ),
        "Correo electrónico" to p("Email", "E-mail", "E-mail", "Email", "E-posta", "البريد الإلكتروني", "电子邮箱"),
        "Solo soporte técnico y diseño textil (no ventas ni spam)" to p(
            "Technical support & textile design only (no sales or spam)",
            "Support technique et design textile uniquement (pas de spam)",
            "Apenas suporte técnico e design têxtil (sem vendas ou spam)",
            "Solo supporto tecnico e design tessile (no vendite o spam)",
            "Yalnızca teknik destek ve tekstil tasarımı (reklam/satış yasak)",
            "للدعم الفني وتصميم النسيج فقط (يُمنع البيع والإعلانات)",
            "仅限技术支持与纺织设计交流（谢绝推销与垃圾信息）",
        ),
        "Omitir guía" to p("Skip tour", "Passer", "Pular guia", "Salta guida", "Turu geç", "تخطي الجولة", "跳过引导"),
        "Siguiente" to p("Next", "Suivant", "Próximo", "Avanti", "İleri", "التالي", "下一步"),
        "¡Empezar!" to p("Start designing!", "Commencer !", "Começar!", "Inizia!", "Başla!", "ابدأ التصميم!", "开始设计！"),

        // === Pasos de la Visita Guiada Interactiva ===
        "1/5 · Menú Principal (☰)" to p("1/5 · Main Menu (☰)", "1/5 · Menu Principal (☰)", "1/5 · Menu Principal (☰)", "1/5 · Menu Principale (☰)", "1/5 · Ana Menü (☰)", "1/5 · القائمة الرئيسية (☰)", "1/5 · 主菜单 (☰)", "1/5 · مین مینو (☰)"),
        "Aquí viven TODAS las herramientas avanzadas sin estorbarte: Plantillas GitHub, Recortar Lienzo, Refinar Bordes (De-jag), Ortogonales H/V, Colisiones 8S, Vectorizado PowerTRACE, Temas, Idioma y Acerca de." to p(
            "ALL advanced tools live here out of your way: GitHub Templates, Crop Canvas, Edge Refine (De-jag), Align Orthogonal H/V, Collision Fix 8S, PowerTRACE, Themes, Language & About.",
            "TOUS les outils avancés sont ici sans encombrer l'écran : Modèles GitHub, Recadrer, Affiner bords, Orthogonales H/V, Collisions 8S, PowerTRACE, Thèmes, Langue et À propos.",
            "TODAS as ferramentas avançadas ficam aqui sem atrapalhar: Modelos GitHub, Cortar, Refinar Bordas, Ortogonais H/V, Colisões 8S, PowerTRACE, Temas, Idioma e Sobre.",
            "TUTTI gli strumenti avanzati sono qui senza ingombrare: Modelli GitHub, Ritaglia, Rifinisci bordi, Ortogonali H/V, Collisioni 8S, PowerTRACE, Temi, Lingua e Info.",
            "TÜM gelişmiş araçlar burada düzenli durur: GitHub Şablonları, Kırp, Kenar İyileştir, Dik Çizgiler, 8S Çakışma, PowerTRACE, Tema, Dil ve Hakkında.",
            "توجد هنا جميع الأدوات المتقدمة دون ازدحام: قوالب GitHub، قص اللوحة، تحسين الحواف، محاذاة الخطوط، إصلاح 8S، PowerTRACE، المظهر، اللغة وحول التطبيق.",
            "所有高级功能都集中在这里，不占用画布空间：GitHub 模板、裁剪画布、边缘去锯齿、正交拉直、8S 碰撞修复、PowerTRACE 矢量化、主题、语言和关于。",
            "تمام ایڈوانس ٹولز یہاں منظم ہیں: GitHub ٹیمپلیٹس، کینوس کروپ، کنارے صاف کریں، سیدھی لکیریں H/V، ویکٹر ٹریس، تھیم، زبان اور رابطہ۔",
        ),
        "Toca el ícono iluminado arriba a la izquierda" to p("Tap the highlighted icon at top-left", "Touchez l'icône illuminée en haut à gauche", "Toque no ícone iluminado no topo esquerdo", "Tocca l'icona illuminata in alto a sinistra", "Sol üstteki ışıklı simgeye dokunun", "اضغط الأيقونة المضيئة في الأعلى", "点击左上角高亮图标", "اوپر بائیں جانب روشن آئیکن پر کلک کریں"),
        "2/5 · Menú Flotante de Herramientas" to p("2/5 · Floating Tools Menu", "2/5 · Menu Flottant d'Outils", "2/5 · Menu Flutuante de Ferramentas", "2/5 · Menu Flottante Strumenti", "2/5 · Yüzen Araçlar Menüsü", "2/5 · قائمة الأدوات العائمة", "2/5 · 浮动工具菜单", "2/5 · فلوٹنگ ٹولز مینو"),
        "Tus herramientas de dibujo (Curva, Línea, Trazo, Formas, Bote de Pintura, Contorno, Patterns y Capas). Arrástralo a cualquiera de los 4 lados o a las 4 esquinas: ¡en las esquinas se abre en Modo Abanico!" to p(
            "Your drawing tools (Curve, Line, Freehand, Shapes, Paint Bucket, Contour, Patterns & Layers). Drag it to any of the 4 sides or 4 corners — in corners it opens in Radial Fan Mode!",
            "Vos outils de dessin (Courbe, Ligne, Main levée, Formes, Pot de peinture, Contour, Motifs, Calques). Glissez-le sur les 4 bords ou 4 coins : dans les coins il s'ouvre en Mode Éventail !",
            "Suas ferramentas de desenho (Curva, Linha, Traço, Formas, Balde, Contorno, Padrões e Camadas). Arraste para qualquer um dos 4 lados ou 4 cantos — nos cantos abre em Modo Leque!",
            "I tuoi strumenti di disegno (Curva, Linea, Mano libera, Forme, Secchiello, Contorno, Punti, Livelli). Trascinalo sui 4 lati o 4 angoli: negli angoli si apre a Ventaglio!",
            "Çizim araçlarınız (Eğri, Çizgi, Serbest, Şekiller, Boya Kovası, Kontur, Desenler ve Katmanlar). 4 kenara veya 4 köşeye sürükleyin — köşelerde Yelpaze Modunda açılır!",
            "أدوات الرسم (منحنى، خط، رسم حر، أشكال، دلو طلاء، حدود، أنماط وطبقات). اسحبها لأي من الجوانب الأربعة أو الزوايا الأربع — في الزوايا تفتح بوضع المروحة!",
            "核心绘图工具（曲线、直线、手绘、图形、油漆桶、描边、花型与图层）。可拖动吸附到四边或四角——贴在四角时自动展开为扇形菜单！",
            "آپ کے ڈرائنگ ٹولز (کرو، لائن، اشکال، پینٹ بکٹ، پیٹرنز اور لیئرز)۔ اسے چاروں کناروں یا کونوں میں کھینچیں — کونوں میں یہ پنکھے (فین) کی طرح کھلتا ہے!",
        ),
        "Toca el botón iluminado para probar el abanico" to p("Tap the highlighted button to try Fan Mode", "Touchez le bouton illuminé pour tester l'éventail", "Toque no botão iluminado para testar o leque", "Tocca il pulsante illuminato per provare il ventaglio", "Yelpaze modunu denemek için ışıklı düğmeye dokunun", "اضغط الزر المضيء لتجربة وضع المروحة", "点击高亮按钮体验扇形展开", "پنکھا مینو دیکھنے کے لیے روشن بٹن دبائیں"),
        "3/5 · Menú Flotante de Colores (8-bit)" to p("3/5 · Floating Colors Menu (8-bit)", "3/5 · Menu Flottant de Couleurs (8-bit)", "3/5 · Menu Flutuante de Cores (8-bit)", "3/5 · Menu Flottante Colori (8-bit)", "3/5 · Yüzen Renkler Menüsü (8-bit)", "3/5 · قائمة الألوان العائمة (8-bit)", "3/5 · 浮动调色板 (8-bit)", "3/5 · فلوٹنگ کلر پیلٹ (8-bit)"),
        "Paleta oficial Santoni TOP2 / EVO sin anti-aliasing. Toca un color para pintar o mantén presionado para protegerlo 🛡️. También se pega a los 4 lados y a las 4 esquinas en Modo Abanico." to p(
            "Official Santoni TOP2 / EVO palette with zero anti-aliasing. Tap a color to paint or long-press to protect it 🛡️. Also snaps to all 4 sides & 4 corners in Fan Mode.",
            "Palette officielle Santoni TOP2 / EVO sans antialiasing. Touchez pour peindre ou maintenez pour protéger 🛡️. S'aimante aussi aux 4 bords et 4 coins en Mode Éventail.",
            "Paleta oficial Santoni TOP2 / EVO sem anti-aliasing. Toque para pintar ou segure para proteger 🛡️. Também encaixa nos 4 lados e 4 cantos em Modo Leque.",
            "Tavolozza ufficiale Santoni TOP2 / EVO senza anti-aliasing. Tocca per dipingere o tieni premuto per proteggere 🛡️. Si aggancia anche ai 4 lati e 4 angoli a Ventaglio.",
            "Anti-aliasing olmayan resmi Santoni TOP2 / EVO paleti. Boyamak için dokunun, korumak için basılı tutun 🛡️. 4 kenara ve 4 köşeye (Yelpaze) yapışır.",
            "لوحة Santoni TOP2 / EVO الرسمية بدون تنعيم ضبابي. اضغط للرسم أو اضغط مطولاً للحماية 🛡️. وتلتصق أيضاً بالجوانب الأربعة والزوايا بوضع المروحة.",
            "官方圣东尼 TOP2 / EVO 零抗锯齿调色板。点击选色，长按保护颜色 🛡️。同样支持四边吸附与四角扇形模式。",
            "سرکاری Santoni TOP2 / EVO کلر پیلٹ۔ رنگ چننے کے لیے کلک کریں یا تحفظ 🛡️ کے لیے دبا کر رکھیں۔ یہ بھی چاروں کناروں اور کونوں میں چپک جاتا ہے۔",
        ),
        "Toca la paleta iluminada para continuar" to p("Tap the highlighted palette to continue", "Touchez la palette illuminée pour continuer", "Toque na paleta iluminada para continuar", "Tocca la tavolozza illuminata per continuare", "Devam etmek için ışıklı palete dokunun", "اضغط لوحة الألوان المضيئة للمتابعة", "点击高亮调色板继续", "آگے بڑھنے کے لیے روشن کلر پیلٹ پر کلک کریں"),
        "4/5 · Zoom y Cuadrícula de Píxeles" to p("4/5 · Zoom & Pixel Grid", "4/5 · Zoom et Grille de pixels", "4/5 · Zoom e Grade de pixels", "4/5 · Zoom e Griglia pixel", "4/5 · Yakınlaştırma ve Piksel Izgarası", "4/5 · التكبير وشبكة البكسل", "4/5 · 缩放与像素网格", "4/5 · زوم اور پکسل گرڈ"),
        "Pellizca la pantalla para acercar y ver cada aguja/pasada con líneas de píxeles (como Paint y Photoshop). Toca el porcentaje de zoom para centrar todo el diseño." to p(
            "Pinch to zoom in and see every needle/course with crisp pixel grid lines (like Paint & Photoshop). Tap the zoom percentage to fit the entire design.",
            "Pincez pour zoomer et voir chaque aiguille/rang avec la grille de pixels (comme Paint et Photoshop). Touchez le pourcentage pour recentrer.",
            "Faça pinça para ampliar e ver cada agulha/carreira com linhas de pixel (como Paint e Photoshop). Toque na porcentagem para centralizar.",
            "Pizzica per zoomare e vedere ogni ago/rango con la griglia pixel (come Paint e Photoshop). Tocca la percentuale per centrare tutto.",
            "Her iğne/sırayı piksel çizgileriyle görmek için parmaklarınızla yakınlaştırın. Tasarımı ortalamak için yüzdeye dokunun.",
            "قرّب بإصبعيك لرؤية كل إبرة وصف بخطوط البكسل الواضحة (مثل Paint و Photoshop). اضغط نسبة التكبير لتوسيط التصميم.",
            "双指缩放即可看到清晰的像素网格线（如同 Paint 与 Photoshop），点击顶部百分比一键居中适应画布。",
            "ہر سوئی اور پکسل کو واضح گرڈ کے ساتھ دیکھنے کے لیے زوم کریں۔ پورا ڈیزائن سینٹر کرنے کے لیے زوم فیصد پر کلک کریں۔",
        ),
        "Toca el botón de Zoom iluminado" to p("Tap the highlighted Zoom chip", "Touchez le bouton Zoom illuminé", "Toque no botão de Zoom iluminado", "Tocca il pulsante Zoom illuminato", "Işıklı Yakınlaştırma düğmesine dokunun", "اضغط زر التكبير المضيء", "点击高亮的缩放按钮", "روشن زوم بٹن پر کلک کریں"),
        "5/5 · Guardar BMP / RLE8" to p("5/5 · Save BMP / RLE8", "5/5 · Enregistrer BMP / RLE8", "5/5 · Salvar BMP / RLE8", "5/5 · Salva BMP / RLE8", "5/5 · BMP / RLE8 Kaydet", "5/5 · حفظ BMP / RLE8", "5/5 · 保存 BMP / RLE8", "5/5 · BMP / RLE8 محفوظ کریں"),
        "Exporta tu archivo en BMP 8-bit exacto clásico, BMP comprimido sin pérdida (RLE8, hasta 85% más ligero), SDI o DIS. ¡Listo para diseñar!" to p(
            "Export as classic exact 8-bit BMP, lossless RLE8 compressed BMP (up to 85% smaller), SDI, or DIS. You're ready to design!",
            "Exportez en BMP 8-bit exact, BMP compressé RLE8 sans perte (jusqu'à 85% plus léger), SDI ou DIS. À vous de créer !",
            "Exporte em BMP 8-bit exato clássico, BMP RLE8 sem perda (até 85% menor), SDI ou DIS. Pronto para criar!",
            "Esporta in BMP 8-bit classico, BMP RLE8 senza perdita (fino all'85% più leggero), SDI o DIS. Pronto a creare!",
            "Klasik 8-bit BMP, kayıpsız RLE8 sıkıştırılmış BMP (%85'e kadar hafif), SDI veya DIS olarak kaydedin. Hazırsınız!",
            "صدّر تصميمك بصيغة BMP 8-bit قياسي أو مضغوط RLE8 بدون فقدان (أصغر حتى 85%) أو SDI أو DIS. أنت جاهز للإبداع!",
            "支持导出经典无损 8 位 BMP、无损 RLE8 压缩 BMP（体积最多减小 85%）、SDI 或 DIS。开始创作吧！",
            "معیاری 8-bit BMP، کمپریسڈ RLE8 BMP (85% تک ہلکا)، SDI یا DIS میں محفوظ کریں۔ اب آپ ڈیزائننگ کے لیے تیار ہیں!",
        ),
        "Toca el botón Guardar o «¡Empezar!»" to p("Tap Save or 'Start designing!'", "Touchez Enregistrer ou « Commencer ! »", "Toque em Salvar ou 'Começar!'", "Tocca Salva o 'Inizia!'", "Kaydet veya 'Başla!' düğmesine dokunun", "اضغط حفظ أو «ابدأ التصميم!»", "点击保存或“开始设计！”", "محفوظ کریں یا «شروع کریں!» دبائیں"),

        // === v27: Perfección, Capas por Color y Compresión Masiva (RLE8) ===
        "Perfección" to p("Perfection", "Perfection", "Perfeição", "Perfezione", "Mükemmellik", "الإتقان التلقائي", "一键完美"),
        "Auto + Capas" to p("Auto + Layers", "Auto + Calques", "Auto + Camadas", "Auto + Livelli", "Oto + Katmanlar", "تلقائي + طبقات", "自动+分色层"),
        "Comprimir" to p("Compress", "Compresser", "Comprimir", "Comprimi", "Sıkıştır", "ضغط جماعي", "批量压缩"),
        "Perfección (Auto + Capas)" to p("Perfection (Auto + Layers)", "Perfection (Auto + Calques)", "Perfeição (Auto + Camadas)", "Perfezione (Auto + Livelli)", "Mükemmellik (Oto + Katmanlar)", "الإتقان (تلقائي + طبقات)", "一键完美（自动+分色层）"),
        "Perfección · Automático y Capas" to p("Perfection · Auto & Color Layers", "Perfection · Auto et Calques", "Perfeição · Auto e Camadas", "Perfezione · Auto e Livelli", "Mükemmellik · Oto ve Katmanlar", "الإتقان · تلقائي وطبقات الألوان", "一键完美 · 自动清理与分色图层"),
        "Ejecuta toda la limpieza en automático y te permite separar el diseño en capas por color con opacidad y cambio de fondo." to p(
            "Runs all cleanup tools automatically and separates your design into color layers with opacity and backdrop controls.",
            "Exécute tout le nettoyage automatiquement et sépare le dessin en calques de couleur avec opacité et fond.",
            "Executa toda a limpeza automaticamente e separa o desenho em camadas por cor com opacidade e fundo.",
            "Esegue tutta la pulizia automaticamente e separa il disegno in livelli colore con opacità e sfondo.",
            "Tüm temizlik araçlarını otomatik çalıştırır ve tasarımı opaklık/arka plan ayarlı renk katmanlarına ayırır.",
            "يشغّل جميع أدوات التنظيف تلقائياً ويفصل التصميم إلى طبقات ألوان مع التحكم بالشفافية والخلفية.",
            "自动执行全部清理工具，并将设计按颜色拆分为独立图层，支持透明度与背景切换。",
        ),
        "Compresión Masiva (RLE8)" to p("Batch Compression (RLE8)", "Compression par lot (RLE8)", "Compressão em Lote (RLE8)", "Compressione Batch (RLE8)", "Toplu Sıkıştırma (RLE8)", "الضغط الجماعي (RLE8)", "批量无损压缩 (RLE8)"),
        "Comprime todos los archivos .bmp de una carpeta a RLE8 sin pérdida dentro de RLE8_Comprimidos sin tocar los originales." to p(
            "Losslessly compresses all .bmp files in a folder to RLE8 inside RLE8_Comprimidos without touching originals.",
            "Compresse sans perte tous les .bmp d'un dossier en RLE8 dans RLE8_Comprimidos sans modifier les originaux.",
            "Comprime sem perda todos os .bmp de uma pasta para RLE8 em RLE8_Comprimidos sem alterar os originais.",
            "Comprime senza perdita tutti i .bmp di una cartella in RLE8 dentro RLE8_Comprimidos senza toccare gli originali.",
            "Bir klasördeki tüm .bmp dosyalarını orijinallere dokunmadan RLE8_Comprimidos içine kayıpsız sıkıştırır.",
            "يضغط جميع ملفات .bmp في مجلد بدون فقدان داخل RLE8_Comprimidos دون المساس بالأصل.",
            "将文件夹内所有 .bmp 无损压缩为 RLE8 并保存至 RLE8_Comprimidos 子目录，绝不覆盖原文件。",
        ),
        "LIMPIEZA AUTOMATIZADA" to p("AUTOMATED CLEANUP", "NETTOYAGE AUTOMATISÉ", "LIMPEZA AUTOMATIZADA", "PULIZIA AUTOMATICA", "OTOMATİK TEMİZLİK", "التنظيف التلقائي", "自动清理流程"),
        "Auto Pro" to p("Auto Pro", "Auto Pro", "Auto Pro", "Auto Pro", "Oto Pro", "تلقائي احترافي", "专业自动"),
        "Calcetín" to p("Sock", "Chaussette", "Meia", "Calza", "Çorap", "جوارب", "袜机"),
        "Suave" to p("Gentle", "Doux", "Suave", "Leggero", "Hafif", "خفيف", "轻柔"),
        "Perfeccionar" to p("Run Perfection", "Perfectionner", "Aperfeiçoar", "Perfeziona", "Mükemmelleştir", "تنفيذ الإتقان", "一键完美处理"),
        "Restaurar original" to p("Restore original", "Restaurer l'original", "Restaurar original", "Ripristina originale", "Orijinali geri yükle", "استعادة الأصل", "恢复原图"),
        "CAPAS POR COLOR" to p("COLOR LAYERS", "CALQUES PAR COULEUR", "CAMADAS POR COR", "LIVELLI COLORE", "RENK KATMANLARI", "طبقات الألوان", "分色图层"),
        "Vista global" to p("Global view", "Vue globale", "Visão global", "Vista globale", "Genel görünüm", "العرض الكامل", "全局预览"),
        "Blanco" to p("White", "Blanc", "Branco", "Bianco", "Beyaz", "أبيض", "白色"),
        "Gris 50%" to p("50% Gray", "Gris 50%", "Cinza 50%", "Grigio 50%", "%50 Gri", "رمادي 50%", "50% 灰"),
        "Ajedrez" to p("Checker", "Damier", "Xadrez", "Scacchiera", "Dama", "شطرنجي", "棋盘格"),
        "colores" to p("colors", "couleurs", "cores", "colori", "renk", "ألوان", "种颜色"),
        "Ver a pantalla completa" to p("View fullscreen", "Plein écran", "Ver em tela cheia", "Schermo intero", "Tam ekran", "ملء الشاشة", "全屏查看"),
        "Elige una carpeta con archivos .bmp. Todos los BMP 8-bit se comprimirán 100% sin pérdida dentro de la subcarpeta RLE8_Comprimidos (sin tocar los originales)." to p(
            "Choose a folder containing .bmp files. All 8-bit BMPs will be losslessly compressed into RLE8_Comprimidos without modifying originals.",
            "Choisissez un dossier de fichiers .bmp. Tous les BMP 8-bit seront compressés sans perte dans RLE8_Comprimidos sans toucher aux originaux.",
            "Escolha uma pasta com arquivos .bmp. Todos os BMP 8-bit serão comprimidos sem perda em RLE8_Comprimidos sem alterar os originais.",
            "Scegli una cartella con file .bmp. Tutti i BMP 8-bit saranno compressi senza perdita in RLE8_Comprimidos senza toccare gli originali.",
            ".bmp dosyaları içeren bir klasör seçin. Tüm 8-bit BMP'ler orijinallere dokunulmadan RLE8_Comprimidos içine kayıpsız sıkıştırılır.",
            "اختر مجلداً يحتوي على ملفات .bmp. سيتم ضغط جميع ملفات 8-bit بدون فقدان داخل RLE8_Comprimidos دون تغيير الأصل.",
            "选择包含 .bmp 文件的文件夹，所有 8 位 BMP 将无损压缩至 RLE8_Comprimidos 子目录（原文件保持不变）。",
        ),
        "No se encontraron archivos .bmp en esa carpeta" to p("No .bmp files found in that folder", "Aucun fichier .bmp dans ce dossier", "Nenhum arquivo .bmp encontrado", "Nessun file .bmp trovato", "Bu klasörde .bmp dosyası bulunamadı", "لا توجد ملفات .bmp في هذا المجلد", "该文件夹中未找到 .bmp 文件"),
        "No se pudo crear la carpeta RLE8_Comprimidos" to p("Could not create RLE8_Comprimidos folder", "Impossible de créer RLE8_Comprimidos", "Não foi possível criar RLE8_Comprimidos", "Impossibile creare RLE8_Comprimidos", "RLE8_Comprimidos klasörü oluşturulamadı", "تعذر إنشاء مجلد RLE8_Comprimidos", "无法创建 RLE8_Comprimidos 文件夹"),
        "Error al comprimir carpeta" to p("Error compressing folder", "Erreur de compression", "Erro ao comprimir pasta", "Errore di compressione", "Klasör sıkıştırma hatası", "خطأ أثناء ضغط المجلد", "压缩文件夹出错"),
        "comprimidos" to p("compressed", "compressés", "comprimidos", "compressi", "sıkıştırıldı", "تم ضغطها", "已压缩"),
        "omitidos" to p("skipped", "ignorés", "ignorados", "saltati", "atlandı", "تم تخطيها", "已跳过"),

        // v28 Minimalist Polish, Recientes, Conditional Docs & Tool Help
        "Estudio 8-bit y Vectorial" to p("8-bit & Vector Studio", "Studio 8-bit et Vectoriel", "Estúdio 8-bit e Vetorial", "Studio 8-bit e Vettoriale", "8-bit ve Vektör Stüdyosu", "استوديو 8-بت وفيكتور", "8位与矢量工作室", "8-bit اور ویکٹر اسٹوڈیو"),
        "Recientes" to p("Recent", "Récents", "Recentes", "Recenti", "Son Çalışmalar", "الأخيرة", "最近打开", "حالیہ کام"),
        "Explorar plantillas" to p("Explore templates", "Explorer les modèles", "Explorar modelos", "Esplora modelli", "Şablonları keşfet", "استكشاف القوالب", "浏览模板", "ٹیمپلیٹس دیکھیں"),
        "Plantillas" to p("Templates", "Modèles", "Modelos", "Modelli", "Şablonlar", "قوالب", "模板", "ٹیمپلیٹس"),
        "Diseños" to p("Designs", "Designs", "Designs", "Design", "Tasarımlar", "تصاميم", "设计", "ڈیزائنز"),
        "Patrones" to p("Patterns", "Motifs", "Padrões", "Motivi", "Desenler", "أنماط", "图案", "پیٹرنز"),
        "Cargando plantillas…" to p("Loading templates…", "Chargement des modèles…", "Carregando modelos…", "Caricamento modelli…", "Şablonlar yükleniyor…", "جارٍ تحميل القوالب…", "正在加载模板…", "ٹیمپلیٹس لوڈ ہو رہے ہیں…"),
        "Aún no hay plantillas disponibles" to p("No templates available yet", "Aucun modèle disponible", "Nenhum modelo disponível", "Nessun modello disponibile", "Henüz şablon yok", "لا توجد قوالب متاحة بعد", "暂无可用模板", "ابھی کوئی ٹیمپلیٹ دستیاب نہیں"),
        "Actualiza la biblioteca para abrir esta plantilla" to p("Refresh library to open this template", "Actualisez la bibliothèque pour ouvrir ce modèle", "Atualize a biblioteca para abrir este modelo", "Aggiorna la libreria per aprire questo modello", "Bu şablonu açmak için kütüphaneyi yenileyin", "حدّث المكتبة لفتح هذا القالب", "请刷新模板库以打开此模板", "یہ ٹیمپلیٹ کھولنے کے لیے لائبریری ریفریش کریں"),
        "Abrir archivo" to p("Open file", "Ouvrir un fichier", "Abrir arquivo", "Apri file", "Dosya aç", "فتح ملف", "打开文件", "فائل کھولیں"),
        "ARCHIVO" to p("FILE", "FICHIER", "ARQUIVO", "FILE", "DOSYA", "ملف", "文件", "فائل"),
        "VISTA Y APARIENCIA" to p("VIEW & APPEARANCE", "VUE ET APPARENCE", "VISUAL E APARÊNCIA", "VISTA E ASPETTO", "GÖRÜNÜM VE TEMA", "العرض والمظهر", "视图与外观", "منظر اور تھیم"),
        "AYUDA Y ENLACES" to p("HELP & LINKS", "AIDE ET LIENS", "AJUDA E LINKS", "AIUTO E LINK", "YARDIM VE BAĞLANTILAR", "المساعدة والروابط", "帮助与链接", "مدد اور لنکس"),
        "Inicio · Recientes y Plantillas" to p("Home · Recent & Templates", "Accueil · Récents et Modèles", "Início · Recentes e Modelos", "Home · Recenti e Modelli", "Ana Sayfa · Sonlar ve Şablonlar", "الرئيسية · الأخيرة والقوالب", "主页 · 最近与模板", "ہوم · حالیہ اور ٹیمپلیٹس"),
        "Nuevo Lienzo" to p("New Canvas", "Nouveau Canevas", "Novo Canvas", "Nuova Tela", "Yeni Tuval", "لوحة جديدة", "新建画布", "نیا کینوس"),
        "Guías de Simetría" to p("Symmetry Guides", "Guides de symétrie", "Guias de simetria", "Guide di simmetria", "Simetri Kılavuzları", "خطوط التناظر", "对称辅助线", "توازن گائیڈز"),
        "Mitad" to p("Half", "Moitié", "Metade", "Metà", "Yarım", "نصف", "半幅", "نصف"),
        "Completo" to p("Full", "Complet", "Completo", "Completo", "Tam", "كامل", "完整", "مکمل"),
        "Manual de usuario" to p("User Manual", "Manuel d'utilisation", "Manual do usuário", "Manuale utente", "Kullanım Kılavuzu", "دليل المستخدم", "用户手册", "صارف دستی"),
        "Video tutorial" to p("Video Tutorial", "Tutoriel vidéo", "Vídeo tutorial", "Video tutorial", "Video Eğitim", "فيديو تعليمي", "视频教程", "ویڈیو ٹیوٹوریل"),
        "PROTECCIÓN" to p("PROTECTION", "PROTECTION", "PROTEÇÃO", "PROTEZIONE", "KORUMA", "الحماية", "保护", "تحفظ"),
        "ACCIONES" to p("ACTIONS", "ACTIONS", "AÇÕES", "AZIONI", "EYLEMLER", "إجراءات", "操作", "اقدامات"),
        "Activos" to p("Active", "Actifs", "Ativos", "Attivi", "Aktifler", "النشطة", "使用中", "فعال رنگ"),
        "Solo este libre" to p("Only this free", "Seulement libre", "Só este livre", "Solo questo libero", "Sadece bu serbest", "هذا فقط حر", "仅保留此色", "صرف یہ آزاد"),
        "Quitar protección" to p("Remove protection", "Retirer la protection", "Remover proteção", "Rimuovi protezione", "Korumayı kaldır", "إزالة الحماية", "取消保护", "تحفظ ہٹائیں"),
        "Usar como Color 2 (secundario)" to p("Use as Color 2 (secondary)", "Utiliser comme Couleur 2", "Usar como Cor 2", "Usa come Colore 2", "Renk 2 olarak kullan", "استخدام كلون 2 (ثانوي)", "设为辅色 (颜色 2)", "رنگ 2 کے طور پر استعمال کریں"),
        "Bloquear / desbloquear capas de este color" to p("Lock / unlock layers of this color", "Verrouiller / déverrouiller les calques", "Bloquear / desbloquear camadas", "Blocca / sblocca livelli di questo colore", "Bu renkteki katmanları kilitle / aç", "قفل / فتح طبقات هذا اللون", "锁定/解锁此颜色图层", "اس رنگ کی لیئرز مقفل / غیر مقفل کریں"),
        "Entendido" to p("Got it", "Compris", "Entendi", "Capito", "Anlaşıldı", "فهمت", "知道了", "سمجھ گیا"),
        "Ayuda de herramienta" to p("Tool Help", "Aide outil", "Ajuda da ferramenta", "Guida strumento", "Araç Yardımı", "مساعدة الأداة", "工具说明", "ٹول مدد"),
        "Refinar" to p("Refine", "Affiner", "Refinar", "Rifinisci", "İyileştir", "تحسين", "精修", "صفائی"),
        "Seleccionar" to p("Select", "Sélectionner", "Selecionar", "Seleziona", "Seç", "تحديد", "选择", "منتخب کریں"),
        "Mover Lienzo" to p("Pan Canvas", "Déplacer le canevas", "Mover tela", "Sposta tela", "Tuvali kaydır", "تحريك اللوحة", "平移画布", "کینوس حرکت دیں"),
        "Trazo / Lápiz" to p("Freehand / Pencil", "Tracé / Crayon", "Traço / Lápis", "Tratto / Matita", "Serbest / Kalem", "رسم حر / قلم", "手绘 / 画笔", "فری ہینڈ / پنسل"),
        "Línea Recta" to p("Straight Line", "Ligne droite", "Linha reta", "Linea retta", "Düz Çizgi", "خط مستقيم", "直线", "سیدھی لکیر"),
        "Curva Bézier" to p("Bézier Curve", "Courbe Bézier", "Curva Bézier", "Curva Bézier", "Bézier Eğrisi", "منحنى بيزييه", "贝塞尔曲线", "بیزیئر کرو"),
        "Grosor y Relleno" to p("Stroke & Fill", "Épaisseur et remplissage", "Espessura e preenchimento", "Spessore e riempimento", "Kalınlık ve Dolgu", "السُمك والتعبئة", "粗细与填充", "موٹائی اور بھرائی"),
        "Solo soporte técnico (no ventas ni spam)" to p("Technical support only (no sales or spam)", "Support technique uniquement", "Apenas suporte técnico", "Solo supporto tecnico", "Yalnızca teknik destek", "دعم فني فقط", "仅限技术支持", "صرف تکنیکی معاونت"),
        "Estudio de diseño pixel-exacto 8-bit y trazado vectorial sin anti-aliasing. Ideal para creadores digitales y perfecto para el rubro textil." to p(
            "Pixel-exact 8-bit design & vector tracing studio without anti-aliasing. Built for all digital creators and ideal for textile design.",
            "Studio 8-bit pixel-exact et vectorisation sans anticrénelage. Pour tous les créateurs et idéal pour le textile.",
            "Estúdio 8-bit exato e vetorização sem anti-aliasing. Ideal para criadores digitais e perfeito para o setor têxtil.",
            "Studio 8-bit pixel-esatto e vettorializzazione senza anti-aliasing. Perfetto per tutti i creativi e per il tessile.",
            "Anti-aliasing olmayan 8-bit piksel hassas tasarım ve vektör stüdyosu. Tüm tasarımcılar için ideal, tekstil için mükemmel.",
            "استوديو تصميم 8-بت دقيق وفيكتور بدون تنعيم للحواف. مناسب لجميع المصممين ومثالي للتصميم النسيجي.",
            "无抗锯齿 8 位像素精确设计与矢量描摹工作室。适合所有创作者，更是纺织设计的理想之选。",
            "بغیر اینٹی ایلیسنگ کے درست 8-bit اور ویکٹر ڈیزائن اسٹوڈیو۔ تمام تخلیق کاروں اور ٹیکسٹائل ڈیزائن کے لیے بہترین۔",
        ),
        "Solo BMP" to p("BMP Only", "BMP uniquement", "Apenas BMP", "Solo BMP", "Sadece BMP", "BMP فقط", "仅 BMP", "صرف BMP"),
        "PNG / JPG" to p("PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG"),
        "Carpeta" to p("Folder", "Dossier", "Pasta", "Cartella", "Klasör", "مجلد", "文件夹", "فولڈر"),
        "Elegir carpeta" to p("Choose folder", "Choisir un dossier", "Escolher pasta", "Scegli cartella", "Klasör seç", "اختر مجلداً", "选择文件夹", "فولڈر منتخب کریں"),
        "Inicio · Galería y Recientes" to p("Home · Gallery & Recent", "Accueil · Galerie et Récents", "Início · Galeria e Recentes", "Home · Galleria e Recenti", "Ana Sayfa · Galeri ve Sonlar", "الرئيسية · المعرض والأخيرة", "主页 · 图库与最近", "ہوم · گیلری اور حالیہ"),
        "Acceso a tu galería" to p("Gallery access", "Accès à votre galerie", "Acesso à sua galeria", "Accesso alla galleria", "Galeri erişimi", "الوصول إلى المعرض", "访问图库", "گیلری تک رسائی"),
        "Permitir acceso al almacenamiento" to p("Allow storage access", "Autoriser le stockage", "Permitir armazenamento", "Consenti archivio", "Depolama izni ver", "السماح بالوصول للتخزين", "允许存储访问", "اسٹوریج کی اجازت دیں"),
        "Abrir ajustes" to p("Open settings", "Ouvrir paramètres", "Abrir configurações", "Apri impostazioni", "Ayarları aç", "فتح الإعدادات", "打开设置", "ترتیبات کھولیں"),
        "Aún no tienes trabajos recientes" to p("No recent works yet", "Aucun travail récent", "Nenhum trabalho recente", "Nessun lavoro recente", "Henüz son çalışma yok", "لا توجد أعمال أخيرة بعد", "暂无最近作品", "ابھی کوئی حالیہ کام نہیں"),
        "No se encontraron archivos .bmp" to p("No .bmp files found", "Aucun fichier .bmp trouvé", "Nenhum arquivo .bmp encontrado", "Nessun file .bmp trovato", ".bmp dosyası bulunamadı", "لم يتم العثور على ملفات .bmp", "未找到 .bmp 文件", "کوئی .bmp فائل نہیں ملی"),
        "No se encontraron imágenes PNG/JPG" to p("No PNG/JPG images found", "Aucune image PNG/JPG trouvée", "Nenhuma imagem PNG/JPG encontrada", "Nessuna immagine PNG/JPG trovata", "PNG/JPG görsel bulunamadı", "لم يتم العثور على صور PNG/JPG", "未找到 PNG/JPG 图片", "کوئی PNG/JPG تصویر نہیں ملی"),
        "Pantalla activa" to p("Keep screen on", "Garder l'écran allumé", "Manter tela ligada", "Mantieni schermo attivo", "Ekranı açık tut", "إبقاء الشاشة قيد التشغيل", "保持屏幕常亮", "اسکرین روشن رکھیں"),
        "Mantiene encendida la pantalla del celular mientras trabajas en tu diseño." to p(
            "Keeps your phone screen awake while you work on your design.",
            "Garde l'écran allumé pendant que vous travaillez.",
            "Mantém a tela do celular acesa enquanto você trabalha.",
            "Mantiene lo schermo acceso mentre lavori.",
            "Çalışırken telefon ekranını açık tutar.",
            "يبقي شاشة الهاتف مضاءة أثناء العمل.",
            "在编辑设计时保持手机屏幕常亮。",
            "کام کے دوران فون کی اسکرین روشن رکھتا ہے۔",
        ),
        "Guardar BMP (Pictures/Photon)" to p("Save BMP (Pictures/Photon)", "Enregistrer BMP (Pictures/Photon)", "Salvar BMP (Pictures/Photon)", "Salva BMP (Pictures/Photon)", "BMP Kaydet (Pictures/Photon)", "حفظ BMP (Pictures/Photon)", "保存 BMP (Pictures/Photon)", "BMP محفوظ کریں (Pictures/Photon)"),
        "Guarda tu diseño automáticamente en la carpeta Pictures/Photon sin pedir carpeta cada vez." to p(
            "Automatically saves your design to Pictures/Photon without asking for a folder every time.",
            "Enregistre automatiquement dans Pictures/Photon sans demander de dossier.",
            "Salva automaticamente em Pictures/Photon sem pedir pasta toda vez.",
            "Salva automaticamente in Pictures/Photon senza chiedere la cartella.",
            "Her seferinde klasör sormadan Pictures/Photon içine kaydeder.",
            "يحفظ تصميمك تلقائياً في Pictures/Photon دون طلب مجلد كل مرة.",
            "自动保存至 Pictures/Photon，无需每次选择文件夹。",
            "ہر بار فولڈر پوچھے بغیر Pictures/Photon میں خودکار محفوظ کرتا ہے۔",
        ),
        "Guardado en" to p("Saved to", "Enregistré dans", "Salvo em", "Salvato in", "Kaydedildi", "تم الحفظ في", "已保存至", "محفوظ ہو گیا"),
        "No se pudo guardar en Pictures/Photon" to p("Could not save to Pictures/Photon", "Impossible d'enregistrer dans Pictures/Photon", "Não foi possível salvar em Pictures/Photon", "Impossibile salvare in Pictures/Photon", "Pictures/Photon içine kaydedilemedi", "تعذر الحفظ في Pictures/Photon", "无法保存到 Pictures/Photon", "Pictures/Photon میں محفوظ نہیں ہو سکا"),
        "¿Salir de Photon BMP?" to p("Exit Photon BMP?", "Quitter Photon BMP ?", "Sair do Photon BMP?", "Uscire da Photon BMP?", "Photon BMP'den çıkılsın mı?", "هل تريد الخروج من Photon BMP؟", "退出 Photon BMP？", "کیا Photon BMP سے باہر نکلنا ہے؟"),
        "¿Quieres guardar tu trabajo en Pictures/Photon antes de salir?" to p(
            "Do you want to save your work to Pictures/Photon before exiting?",
            "Voulez-vous enregistrer votre travail dans Pictures/Photon avant de quitter ?",
            "Deseja salvar seu trabalho em Pictures/Photon antes de sair?",
            "Vuoi salvare il lavoro in Pictures/Photon prima di uscire?",
            "Çıkmadan önce çalışmanızı Pictures/Photon içine kaydetmek ister misiniz?",
            "هل تريد حفظ عملك في Pictures/Photon قبل الخروج؟",
            "退出前是否将作品保存到 Pictures/Photon？",
            "باہر نکلنے سے پہلے اپنا کام Pictures/Photon میں محفوظ کرنا چاہتے ہیں؟",
        ),
        "Guardar y salir" to p("Save & exit", "Enregistrer et quitter", "Salvar e sair", "Salva ed esci", "Kaydet ve çık", "حفظ وخروج", "保存并退出", "محفوظ کر کے باہر نکلیں"),
        "Salir sin guardar" to p("Exit without saving", "Quitter sans enregistrer", "Sair sem salvar", "Esci senza salvare", "Kaydetmeden çık", "خروج دون حفظ", "不保存退出", "محفوظ کیے بغیر باہر نکلیں"),
        "Seguir editando" to p("Keep editing", "Continuer l'édition", "Continuar editando", "Continua a modificare", "Düzenlemeye devam et", "متابعة التعديل", "继续编辑", "ایڈیٹنگ جاری رکھیں"),
        "ag" to p("ndl", "aig", "ag", "aghi", "iğ", "إبر", "针", "سوئیاں"),
        "pas" to p("crs", "rgs", "car", "righe", "sır", "صف", "行", "قطاریں"),
        "capas" to p("layers", "calques", "camadas", "livelli", "katman", "طبقات", "图层", "لیئرز"),
        "GRUPO" to p("GROUP", "GROUPE", "GRUPO", "GRUPPO", "GRUP", "مجموعة", "编组", "گروپ"),
        "SELECCIÓN" to p("SELECTION", "SÉLECTION", "SELEÇÃO", "SELEZIONE", "SEÇİM", "تحديد", "选区", "انتخاب"),
        "Refinar Bordes · Contornos Limpios" to p("Refine Edges · Clean Contours", "Affiner les bords · Contours nets", "Refinar bordas · Contornos limpos", "Rifinisci bordi · Contorni puliti", "Kenarları İyileştir · Temiz Hatlar", "تحسين الحواف · حدود نظيفة", "优化边缘 · 清晰轮廓", "کنارے صاف کریں · ہموار خاکے"),
        "Abrir BMP / Imagen para limpiar…" to p("Open BMP / Image to refine…", "Ouvrir BMP / image à affiner…", "Abrir BMP / imagem para refinar…", "Apri BMP / immagine da rifinire…", "Temizlemek için BMP / Görsel aç…", "افتح BMP / صورة للتنقية…", "打开要优化的 BMP / 图片…", "صفائی کے لیے BMP / تصویر کھولیں…"),
        "Refinar lienzo actual" to p("Refine current canvas", "Affiner le canevas actuel", "Refinar tela atual", "Rifinisci tela attuale", "Mevcut tuvali temizle", "تنقية اللوحة الحالية", "优化当前画布", "موجودہ کینوس صاف کریں"),
        "Capas detectadas en el área" to p("Layers detected in area", "Calques détectés dans la zone", "Camadas detectadas na área", "Livelli rilevati nell'area", "Alanda katmanlar algılandı", "تم اكتشاف طبقات في المنطقة", "选区内检测到图层", "ایریا میں لیئرز موجود ہیں"),
        "¿Dónde deseas trabajar?" to p("Where do you want to work?", "Où voulez-vous travailler ?", "Onde deseja trabalhar?", "Dove vuoi lavorare?", "Nerede çalışmak istersiniz?", "أين تريد العمل؟", "您想在哪里操作？", "آپ کہاں کام کرنا چاہتے ہیں؟"),
        "Lienzo principal (quemadas)" to p("Main canvas (baked)", "Canevas principal (aplatis)", "Tela principal (queimadas)", "Tela principale (unite)", "Ana tuval (birleşik)", "اللوحة الرئيسية (مدمجة)", "主画布（已合并）", "مرکزی کینوس (مرج شدہ)"),
        "Capas por encima" to p("Layers above", "Calques au-dessus", "Camadas acima", "Livelli sopra", "Üst katmanlar", "الطبقات العلوية", "上方图层", "اوپر کی لیئرز"),
        "Lienzo base" to p("Base canvas", "Canevas de base", "Tela base", "Tela base", "Ana tuval", "اللوحة الأساسية", "基础画布", "بیس کینوس"),
        "Agrupar" to p("Group", "Grouper", "Agrupar", "Raggruppa", "Grupla", "تجميع", "编组", "گروپ کریں"),
        "Desagrupar todo" to p("Ungroup all", "Tout dissocier", "Desagrupar tudo", "Separa tutto", "Tüm grubu çöz", "فك جميع المجموعات", "全部取消编组", "سب ان گروپ کریں"),
        "Desconectar unión" to p("Disconnect joint", "Déconnecter le joint", "Desconectar união", "Scollega giunzione", "Bağlantıyı ayır", "فصل الوصلة", "断开连接", "جوڑ الگ کریں"),
        "Seleccionar unión a desconectar" to p("Select joint to disconnect", "Choisir le joint à déconnecter", "Selecionar união para desconectar", "Seleziona giunzione da scollegare", "Ayrılacak bağlantıyı seç", "اختر الوصلة لفصلها", "选择要断开的连接", "الگ کرنے کے لیے جوڑ منتخب کریں"),
        "Desconectar" to p("Disconnect", "Déconnecter", "Desconectar", "Scollega", "Ayır", "فصل", "断开", "الگ کریں"),
        "Unión desconectada" to p("Joint disconnected", "Joint déconnecté", "União desconectada", "Giunzione scollegata", "Bağlantı ayrıldı", "تم فصل الوصلة", "连接已断开", "جوڑ الگ ہو گیا"),
        "Capas desagrupadas" to p("Layers ungrouped", "Calques dissociés", "Camadas desagrupadas", "Livelli separati", "Katmanlar ayrıldı", "تم فك تجميع الطبقات", "图层已取消编组", "لیئرز ان گروپ ہو گئیں"),
        "Selección de área" to p("Area selection", "Sélection de zone", "Seleção de área", "Selezione area", "Alan seçimi", "تحديد المنطقة", "区域选区", "ایریا سلیکشن"),
        "Selección confirmada" to p("Selection confirmed", "Sélection confirmée", "Seleção confirmada", "Selezione confermata", "Seçim onaylandı", "تم تأكيد التحديد", "已确认选区", "سلیکشن کی تصدیق ہو گئی"),
        "No hay uniones activas en la selección" to p("No active joints in selection", "Aucun joint actif dans la sélection", "Não há uniões ativas na seleção", "Nessuna giunzione attiva nella selezione", "Seçimde aktif bağlantı yok", "لا توجد وصلات نشطة في التحديد", "选区内无有效连接", "سلیکشن میں کوئی جوڑ نہیں ہے"),
        "Selecciona al menos 2 capas o une trazos para agrupar" to p("Select at least 2 layers or join strokes to group", "Sélectionnez au moins 2 calques ou joignez des tracés", "Selecione pelo menos 2 camadas ou una traços", "Seleziona almeno 2 livelli o unisci i tratti", "Gruplamak için en az 2 katman seçin veya çizgileri birleştirin", "حدد طبقتين على الأقل أو صل الخطوط للتجميع", "请至少选择 2 个图层或连接线条后再编组", "گروپ کرنے کے لیے کم از کم 2 لیئرز چنیں یا لائنیں جوڑیں"),
        "Elige abajo: Lienzo principal o Capas por encima" to p("Choose below: Main canvas or Layers above", "Choisissez ci-dessous : Canevas ou Calques", "Escolha abaixo: Tela principal ou Camadas acima", "Scegli sotto: Tela principale o Livelli sopra", "Aşağıdan seçin: Ana tuval veya Üst katmanlar", "اختر بالأسفل: اللوحة أو الطبقات", "请在下方选择：主画布或上方图层", "نیچے سے چنیں: مرکزی کینوس یا اوپر کی لیئرز"),
    )

    private val colorNames: Map<String, Pack> = linkedMapOf(
        "Negro" to p("Black", "Noir", "Preto", "Nero", "Siyah", "أسود", "黑色"),
        "Blanco" to p("White", "Blanc", "Branco", "Bianco", "Beyaz", "أبيض", "白色"),
        "Gris claro" to p("Light Gray", "Gris clair", "Cinza claro", "Grigio chiaro", "Açık Gri", "رمادي فاتح", "浅灰"),
        "Verde bosque" to p("Forest Green", "Vert forêt", "Verde floresta", "Verde bosco", "Orman Yeşili", "أخضر داكن", "森林绿"),
        "Verde bandera" to p("Flag Green", "Vert drapeau", "Verde bandeira", "Verde bandiera", "Bayrak Yeşili", "أخضر علم", "正绿"),
        "Verde neón" to p("Neon Green", "Vert néon", "Verde neon", "Verde neon", "Neon Yeşil", "أخضر نيون", "荧光绿"),
        "Verde oliva" to p("Olive Green", "Vert olive", "Verde oliva", "Verde oliva", "Zeytin Yeşili", "أخضر زيتوني", "橄榄绿"),
        "Rojo" to p("Red", "Rouge", "Vermelho", "Rosso", "Kırmızı", "أحمر", "红色"),
        "Vino oscuro" to p("Dark Wine", "Bordeaux foncé", "Vinho escuro", "Bordeaux scuro", "Koyu Bordo", "عنابي داكن", "深酒红"),
        "Salmón corte" to p("Cut Salmon", "Saumon coupe", "Salmão corte", "Salmone taglio", "Somon", "سلموني", "鲑鱼粉"),
        "Magenta" to p("Magenta", "Magenta", "Magenta", "Magenta", "Eflatun", "أرجواني", "品红"),
        "Amarillo limón" to p("Lemon Yellow", "Jaune citron", "Amarelo limão", "Giallo limone", "Limon Sarısı", "أصفر ليموني", "柠檬黄"),
        "Ámbar" to p("Amber", "Ambre", "Âmbar", "Ambra", "Kehribar", "كهرماني", "琥珀黄"),
        "Naranja vivo" to p("Bright Orange", "Orange vif", "Laranja vivo", "Arancio vivo", "Parlak Turuncu", "برتقالي ساطع", "亮橙"),
        "Café quemado" to p("Burnt Brown", "Marron foncé", "Marrom queimado", "Marrone scuro", "Koyu Kahve", "بني محروق", "焦棕"),
        "Ocre / Mostaza" to p("Ochre / Mustard", "Ocre / Moutarde", "Ocre / Mostarda", "Ocra / Senape", "Hardal", "خردلي", "赭黄/芥末黄"),
        "Azul rey" to p("Royal Blue", "Bleu roi", "Azul royal", "Blu reale", "Kral Mavisi", "أزرق ملكي", "宝蓝"),
        "Celeste / Cian" to p("Sky / Cyan", "Cyan / Ciel", "Ciano / Celeste", "Celeste / Ciano", "Camgöbeği", "سماوي", "天蓝/青色"),
        "Turquesa" to p("Turquoise", "Turquoise", "Turquesa", "Turchese", "Turkuaz", "فيروزي", "绿松石"),
        "Morado puño" to p("Cuff Purple", "Violet bord", "Roxo punho", "Viola polsino", "Mor", "بنفسجي", "袖口紫"),
        "Lavanda" to p("Lavender", "Lavande", "Lavanda", "Lavanda", "Lavanta", "خزامي", "薰衣草紫"),
    )

    fun translate(esText: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ES || lang == AppLanguage.SYSTEM) return esText
        if (lang == AppLanguage.UR) {
            urduCore[esText]?.let { return it }
        }
        exact[esText]?.let { return it.forLang(lang) }
        colorNames[esText]?.let { return it.forLang(lang) }
        return translateDynamic(esText, lang)
    }

    fun translateColorName(esName: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ES || lang == AppLanguage.SYSTEM) return esName
        if (lang == AppLanguage.UR) urduCore[esName]?.let { return it }
        return colorNames[esName]?.forLang(lang) ?: esName
    }

    /**
     * Traduce mensajes dinámicos comunes (contadores, toasts del ViewModel y etiquetas con números).
     */
    fun translateDynamic(text: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ES || lang == AppLanguage.SYSTEM) return text
        if (lang == AppLanguage.UR) {
            urduCore[text]?.let { return it }
        }
        exact[text]?.let { return it.forLang(lang) }

        // "N capas agrupadas"
        Regex("^(\\d+) capas agrupadas$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("$n layers grouped", "$n calques groupés", "$n camadas agrupadas", "$n livelli raggruppati", "$n katman gruplandı", "تم تجميع $n طبقات", "已编组 $n 个图层", "$n لیئرز گروپ ہو گئیں").forLang(lang)
        }
        // "Se detectaron N capas en el área..."
        Regex("^Se detectaron (\\d+) capas en el área.*$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p(
                "$n layers detected in area · Choose where to work",
                "$n calques détectés · Choisissez où travailler",
                "$n camadas detectadas · Escolha onde trabalhar",
                "$n livelli rilevati · Scegli dove lavorare",
                "Alanda $n katman algılandı · Nerede çalışılacağını seçin",
                "تم اكتشاف $n طبقات · اختر مكان العمل",
                "选区内检测到 $n 个图层 · 请选择操作对象",
                "ایریا میں $n لیئرز موجود · کام کی جگہ منتخب کریں",
            ).forLang(lang)
        }
        // "N capas activas"
        Regex("^(\\d+) capas activas$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("$n active layers", "$n calques actifs", "$n camadas ativas", "$n livelli attivi", "$n aktif katman", "$n طبقات نشطة", "$n 个活动图层", "$n فعال لیئرز").forLang(lang)
        }
        // "Carpetas (N)"
        Regex("^Carpetas \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Folders ($n)", "Dossiers ($n)", "Pastas ($n)", "Cartelle ($n)", "Klasörler ($n)", "المجلدات ($n)", "文件夹 ($n)", "فولڈرز ($n)").forLang(lang)
        }
        // "Desproteger (N)" / "Desproteger todos los colores (N)"
        Regex("^Desproteger \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Unprotect ($n)", "Déprotéger ($n)", "Desproteger ($n)", "Sblocca ($n)", "Korumayı kaldır ($n)", "إلغاء الحماية ($n)", "取消保护 ($n)", "تحفظ ہٹائیں ($n)").forLang(lang)
        }
        Regex("^Desproteger todos los colores \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Unprotect all colors ($n)", "Tout déprotéger ($n)", "Desproteger todas as cores ($n)", "Sblocca tutti i colori ($n)", "Tüm renklerin korumasını kaldır ($n)", "إلغاء حماية جميع الألوان ($n)", "取消保护所有颜色 ($n)", "تمام رنگوں کا تحفظ ہٹائیں ($n)").forLang(lang)
        }
        // "Unión con trazo #N"
        Regex("^Unión con trazo #(\\d+)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Join with stroke #$n", "Jonction avec tracé #$n", "União com traço #$n", "Unione con tratto #$n", "Çizgi #$n ile birleştir", "وصل مع الخط #$n", "与线条 #$n 连接", "لائن #$n سے جوڑ").forLang(lang)
        }
        // "Colores (A/B)"
        Regex("^Colores \\((\\d+)/(\\d+)\\)$").matchEntire(text)?.let { m ->
            val a = m.groupValues[1]
            val b = m.groupValues[2]
            return "${translate("Colores", lang)} ($a/$b)"
        }
        // "Fusionar N"
        Regex("^Fusionar (\\d+)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Merge $n", "Fusionner $n", "Unir $n", "Unisci $n", "$n Birleştir", "دمج $n", "合并 $n", "$n ضم کریں").forLang(lang)
        }
        // "Unir N grupos"
        Regex("^Unir (\\d+) grupos$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Merge $n groups", "Fusionner $n groupes", "Unir $n grupos", "Unisci $n gruppi", "$n grubu birleştir", "دمج $n مجموعات", "合并 $n 组", "$n گروپس ضم کریں").forLang(lang)
        }
        // "Aplicar contorno (N px)"
        Regex("^Aplicar contorno \\((\\d+) px\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Apply contour ($n px)", "Appliquer le contour ($n px)", "Aplicar contorno ($n px)", "Applica contorno ($n px)", "Konturu uygula ($n px)", "تطبيق الحد ($n بكسل)", "应用描边 ($n px)", "کنٹور لاگو کریں ($n px)").forLang(lang)
        }
        // "Se tocarían N píxeles"
        Regex("^Se tocarían (\\d+) píxeles$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("$n pixels affected", "$n pixels touchés", "$n pixels afetados", "$n pixel interessati", "$n piksel etkilenecek", "سيتأثر $n بكسل", "将影响 $n 像素", "$n پکسلز متاثر ہوں گے").forLang(lang)
        }
        // "Lienzo recortado a W×H px"
        Regex("^Lienzo recortado a (\\d+×\\d+) px$").matchEntire(text)?.let { m ->
            val dim = m.groupValues[1]
            return p("Canvas cropped to $dim px", "Canevas recadré en $dim px", "Tela cortada para $dim px", "Tela ritagliata a $dim px", "Tuval $dim px kırpıldı", "تم قص اللوحة إلى $dim بكسل", "画布已裁剪为 $dim px", "کینوس $dim px پر کروپ ہو گیا").forLang(lang)
        }
        // "Márgenes detectados: W×H px"
        Regex("^Márgenes detectados: (\\d+×\\d+) px$").matchEntire(text)?.let { m ->
            val dim = m.groupValues[1]
            return p("Margins detected: $dim px", "Marges détectées : $dim px", "Margens detectadas: $dim px", "Margini rilevati: $dim px", "Kenar boşlukları algılandı: $dim px", "تم اكتشاف الهوامش: $dim بكسل", "检测到边距：$dim px", "حاشیہ مل گیا: $dim px").forLang(lang)
        }
        // "Dentado limpiado: N px corregidos"
        Regex("^Dentado limpiado: (\\d+) px corregidos$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Edges refined: $n px fixed", "Bords lissés : $n px corrigés", "Bordas refinadas: $n px corrigidos", "Bordi rifiniti: $n px corretti", "Kenarlar iyileştirildi: $n px düzeltildi", "تم تحسين الحواف: تصحيح $n بكسل", "锯齿已清理：修复 $n 像素", "کنارے صاف ہو گئے: $n پکسلز درست").forLang(lang)
        }
        // "Rectas H/V enderezadas: N px (R bordes)"
        Regex("^Rectas H/V enderezadas: (\\d+) px \\((\\d+) bordes\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            val r = m.groupValues[2]
            return p("H/V lines straightened: $n px ($r edges)", "Droites H/V redressées : $n px ($r bords)", "Retas H/V endireitadas: $n px ($r bordas)", "Rette H/V raddrizzate: $n px ($r bordi)", "Y/D çizgiler düzeltildi: $n px ($r kenar)", "تم تقويم الخطوط: $n بكسل ($r حواف)", "水平/垂直已拉直：$n px（$r 条边）", "سیدھی لکیریں درست: $n px ($r کنارے)").forLang(lang)
        }
        // "Choques cerrados: R bloques (N px)"
        Regex("^Choques cerrados: (\\d+) bloques \\((\\d+) px\\)$").matchEntire(text)?.let { m ->
            val r = m.groupValues[1]
            val n = m.groupValues[2]
            return p("Clashes closed: $r blocks ($n px)", "Chocs fermés : $r blocs ($n px)", "Choques fechados: $r blocos ($n px)", "Collisioni chiuse: $r blocchi ($n px)", "Çakışmalar kapatıldı: $r blok ($n px)", "تم إغلاق التصادمات: $r كتل ($n بكسل)", "已关闭碰撞：$r 块（$n px）", "ٹکراؤ درست: $r بلاکس ($n px)").forLang(lang)
        }
        // "Rotado N°"
        Regex("^Rotado (-?\\d+)°$").matchEntire(text)?.let { m ->
            val deg = m.groupValues[1]
            return p("Rotated ${deg}°", "Pivoté de ${deg}°", "Girado ${deg}°", "Ruotato di ${deg}°", "${deg}° döndürüldü", "تم التدوير ${deg}°", "已旋转 ${deg}°", "${deg}° گھمایا گیا").forLang(lang)
        }
        // "Tamaño ajustado a W×H px"
        Regex("^Tamaño ajustado a (\\d+×\\d+) px$").matchEntire(text)?.let { m ->
            val dim = m.groupValues[1]
            return p("Resized to $dim px", "Redimensionné à $dim px", "Redimensionado para $dim px", "Ridimensionato a $dim px", "$dim px olarak boyutlandırıldı", "تم تغيير الحجم إلى $dim بكسل", "尺寸已调整为 $dim px", "سائز $dim px مقرر ہو گیا").forLang(lang)
        }
        // "Cargado W×H · ..."
        if (text.startsWith("Cargado ")) {
            val rest = text.removePrefix("Cargado ")
            return p("Loaded $rest", "Chargé $rest", "Carregado $rest", "Caricato $rest", "Yüklendi $rest", "تم التحميل $rest", "已加载 $rest", "لوڈ ہو گیا $rest").forLang(lang)
        }
        // "Guardado W×H · ..."
        if (text.startsWith("Guardado ")) {
            val rest = text.removePrefix("Guardado ")
            return p("Saved $rest", "Enregistré $rest", "Salvo $rest", "Salvato $rest", "Kaydedildi $rest", "تم الحفظ $rest", "已保存 $rest", "محفوظ ہو گیا $rest").forLang(lang)
        }
        // "Puntada descargada: ..."
        if (text.startsWith("Puntada descargada: ")) {
            val rest = text.removePrefix("Puntada descargada: ")
            return p("Stitch downloaded: $rest", "Point téléchargé : $rest", "Ponto baixado: $rest", "Punto scaricato: $rest", "Desen indirildi: $rest", "تم تنزيل الغرزة: $rest", "已下载组织：$rest", "پیٹرن ڈاؤن لوڈ ہو گیا: $rest").forLang(lang)
        }
        // "Color protegido: ..." / "Protección quitada: ..." / "Todo protegido EXCEPTO ..." / "Todo transparente EXCEPTO ..."
        if (text.startsWith("Color protegido: ")) {
            val rest = text.removePrefix("Color protegido: ")
            return p("Color protected: $rest", "Couleur protégée : $rest", "Cor protegida: $rest", "Colore protetto: $rest", "Renk korundu: $rest", "تمت حماية اللون: $rest", "已保护颜色：$rest", "رنگ محفوظ ہو گیا: $rest").forLang(lang)
        }
        if (text.startsWith("Protección quitada: ")) {
            val rest = text.removePrefix("Protección quitada: ")
            return p("Protection removed: $rest", "Protection retirée : $rest", "Proteção removida: $rest", "Protezione rimossa: $rest", "Koruma kaldırıldı: $rest", "تمت إزالة الحماية: $rest", "已取消保护：$rest", "تحفظ ہٹا دیا گیا: $rest").forLang(lang)
        }
        if (text.startsWith("Todo protegido EXCEPTO ")) {
            val rest = text.removePrefix("Todo protegido EXCEPTO ")
            return p("All protected EXCEPT $rest", "Tout protégé SAUF $rest", "Tudo protegido EXCETO $rest", "Tutto protetto ECCETTO $rest", "$rest HARİÇ tümü korundu", "الكل محمي ما عدا $rest", "除 $rest 外全部已保护", "$rest کے علاوہ سب محفوظ").forLang(lang)
        }
        if (text.startsWith("Todo transparente EXCEPTO ")) {
            val rest = text.removePrefix("Todo transparente EXCEPTO ")
            return p("All transparent EXCEPT $rest", "Tout transparent SAUF $rest", "Tudo transparente EXCETO $rest", "Tutto trasparente ECCETTO $rest", "$rest HARİÇ tümü şeffaf", "الكل شفاف ما عدا $rest", "除 $rest 外全部透明", "$rest کے علاوہ سب شفاف").forLang(lang)
        }
        // "N color(es) activos del BMP protegidos"
        Regex("^(\\d+) color\\(es\\) activos del BMP protegidos$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("$n active BMP color(s) protected", "$n couleur(s) active(s) protégée(s)", "$n cor(es) ativa(s) protegida(s)", "$n colori attivi protetti", "$n aktif BMP rengi korundu", "تمت حماية $n لون نشط", "已保护 $n 种活动颜色", "$n فعال رنگ محفوظ ہو گئے").forLang(lang)
        }
        // "N objeto(s) desbloqueado(s)"
        Regex("^(\\d+) objeto\\(s\\) desbloqueado\\(s\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("$n object(s) unlocked", "$n objet(s) déverrouillé(s)", "$n objeto(s) desbloqueado(s)", "$n oggetti sbloccati", "$n nesnenin kilidi açıldı", "تم فتح قفل $n عنصر", "已解锁 $n 个对象", "$n اشیاء ان لاک ہو گئیں").forLang(lang)
        }
        // "Área W×Hpx · Arrastra para COPIAR · Mantén 2s para CORTAR"
        Regex("^Área (\\d+×\\d+)px · Arrastra para COPIAR · Mantén 2s para CORTAR$").matchEntire(text)?.let { m ->
            val dim = m.groupValues[1]
            return p(
                "Area ${dim}px · Drag to COPY · Hold 2s to CUT",
                "Zone ${dim}px · Glissez pour COPIER · Maintenez 2s pour COUPER",
                "Área ${dim}px · Arraste para COPIAR · Segure 2s para CORTAR",
                "Area ${dim}px · Trascina per COPIARE · Tieni 2s per TAGLIARE",
                "Alan ${dim}px · KOPYALA için sürükle · KES için 2 sn basılı tut",
                "المنطقة ${dim}px · اسحب للنسخ · اضغط مطولاً ثانيتين للقص",
                "选区 ${dim}px · 拖动复制 · 长按 2 秒剪切",
                "ایریا ${dim}px · کاپی کے لیے کھینچیں · کٹ کے لیے 2 سیکنڈ دبائیں",
            ).forLang(lang)
        }
        // "Área entera seleccionada (W×H) · Elige color visible y pulsa Espejo H"
        Regex("^Área entera seleccionada \\((\\d+×\\d+)\\) · .*$").matchEntire(text)?.let { m ->
            val dim = m.groupValues[1]
            return p(
                "Full canvas selected ($dim) · Pick visible color & tap Flip H",
                "Zone totale sélectionnée ($dim) · Choisissez une couleur et touchez Miroir H",
                "Área inteira selecionada ($dim) · Escolha a cor e toque em Espelho H",
                "Area intera selezionata ($dim) · Scegli colore e tocca Specchio O",
                "Tüm tuval seçildi ($dim) · Görünür renk seçip Yatay Çevir'e dokunun",
                "تم تحديد اللوحة بالكامل ($dim) · اختر اللون واضغط قلب أفقي",
                "已全选画布 ($dim) · 选择可见颜色后可水平翻转",
                "پورا کینوس منتخب ($dim) · رنگ چنیں اور افقی عکس دبائیں",
            ).forLang(lang)
        }
        // "Motas absorbidas: N px" / "Bordes suavizados: N px"
        Regex("^Motas absorbidas: (\\d+) px$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Speckles removed: $n px", "Taches retirées : $n px", "Manchas removidas: $n px", "Macchie rimosse: $n px", "Benekler temizlendi: $n px", "تمت إزالة الشوائب: $n بكسل", "已去除杂点：$n px", "داغ صاف: $n px").forLang(lang)
        }
        Regex("^Bordes suavizados: (\\d+) px$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Edges smoothed: $n px", "Bords lissés : $n px", "Bordas suavizadas: $n px", "Bordi levigati: $n px", "Kenarlar yumuşatıldı: $n px", "تم تنعيم الحواف: $n بكسل", "已平滑边缘：$n px", "کنارے ہموار: $n px").forLang(lang)
        }
        // "Convertido a DIS: N colores con puntada"
        Regex("^Convertido a DIS: (\\d+) colores con puntada$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Converted to DIS: $n stitched colors", "Converti en DIS : $n couleurs avec point", "Convertido para DIS: $n cores com ponto", "Convertito in DIS: $n colori con punto", "DIS'e dönüştürüldü: $n desenli renk", "تم التحويل إلى DIS: $n ألوان بغرز", "已转换为 DIS：$n 种带组织颜色", "DIS میں تبدیل: $n رنگ پیٹرن کے ساتھ").forLang(lang)
        }
        // Toasts comunes
        if (text.startsWith("Buscando actualizaciones en GitHub")) {
            return p(
                "Checking GitHub for updates…",
                "Recherche de mises à jour sur GitHub…",
                "Buscando atualizações no GitHub…",
                "Controllo aggiornamenti su GitHub…",
                "GitHub güncellemeleri kontrol ediliyor…",
                "جارٍ البحث عن تحديثات على GitHub…",
                "正在检查 GitHub 更新…",
                "GitHub پر اپ ڈیٹس چیک ہو رہی ہیں…",
            ).forLang(lang)
        }
        if (text.startsWith("Photon BMP está al día")) {
            val ver = text.substringAfter("(").substringBefore(")")
            return p(
                "Photon BMP is up to date ($ver)",
                "Photon BMP est à jour ($ver)",
                "Photon BMP está atualizado ($ver)",
                "Photon BMP è aggiornato ($ver)",
                "Photon BMP güncel ($ver)",
                "Photon BMP محدّث ($ver)",
                "Photon BMP 已是最新版本 ($ver)",
                "Photon BMP اپ ٹو ڈیٹ ہے ($ver)",
            ).forLang(lang)
        }
        if (text.startsWith("Idioma cambiado a ")) {
            val name = text.removePrefix("Idioma cambiado a ")
            return p(
                "Language set to $name",
                "Langue définie sur $name",
                "Idioma alterado para $name",
                "Lingua impostata su $name",
                "Dil ayarlandı: $name",
                "تم تغيير اللغة إلى $name",
                "语言已切换为 $name",
                "زبان تبدیل ہو گئی: $name",
            ).forLang(lang)
        }
        if (text.startsWith("Listo · Herramientas abajo")) {
            return p(
                "Ready · Tools at bottom and fixed palette on the right",
                "Prêt · Outils en bas et palette fixe à droite",
                "Pronto · Ferramentas abaixo e paleta fixa à direita",
                "Pronto · Strumenti in basso e tavolozza fissa a destra",
                "Hazır · Araçlar altta, sabit palet sağda",
                "جاهز · الأدوات بالأسفل ولوحة الألوان ثابتة على اليمين",
                "就绪 · 底部为工具栏，右侧为固定调色板",
                "تیار · ٹولز نیچے اور کلر پیلٹ دائیں جانب ہے",
            ).forLang(lang)
        }
        if (text.startsWith("SVG exportado")) {
            return p(
                "SVG exported — ready for CorelDRAW",
                "SVG exporté — prêt pour CorelDRAW",
                "SVG exportado — pronto para CorelDRAW",
                "SVG esportato — pronto per CorelDRAW",
                "SVG dışa aktarıldı — CorelDRAW için hazır",
                "تم تصدير SVG — جاهز لـ CorelDRAW",
                "SVG 已导出 — 可直接用 CorelDRAW 打开",
                "SVG برآمد ہو گیا — CorelDRAW کے لیے تیار",
            ).forLang(lang)
        }
        if (text.startsWith("Capa aplicada al BMP base")) {
            return p(
                "Layer applied to base BMP",
                "Calque appliqué au BMP de base",
                "Camada aplicada ao BMP base",
                "Livello applicato al BMP base",
                "Katman taban BMP'ye uygulandı",
                "تم دمج الطبقة في BMP الأساسي",
                "图层已合并到基础 BMP",
                "لیئر بنیادی BMP میں ضم ہو گئی",
            ).forLang(lang)
        }
        if (text.startsWith("Todas las capas aplicadas al BMP")) {
            return p(
                "All layers applied to base BMP",
                "Tous les calques appliqués au BMP",
                "Todas as camadas aplicadas ao BMP",
                "Tutti i livelli applicati al BMP",
                "Tüm katmanlar BMP'ye uygulandı",
                "تم دمج جميع الطبقات في BMP",
                "所有图层已合并到 BMP",
                "تمام لیئرز BMP میں ضم ہو گئیں",
            ).forLang(lang)
        }

        return text
    }
}
