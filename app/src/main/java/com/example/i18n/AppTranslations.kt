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
        "Actualizar" to "اپ ڈیٹ کریں",
        "Vectorizar" to "ویکٹرائز",
        "Suavizado" to "ہمواری",
        "Exportar SVG" to "SVG برآمد کریں",
        "Bote de Pintura" to "پینٹ بکٹ",
        "Reemplazar Color" to "رنگ تبدیل کریں",
        "Refinar Bordes" to "کنارے صاف کریں",
        "Ortogonales H/V" to "سیدھی لکیریں H/V",
        "Colisiones 8S" to "8S ٹکراؤ کی اصلاح",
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
        "Anular" to "منسوخ کریں",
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
        "Enviar versión PC (Windows .exe)" to "PC ورژن بھیجیں (Windows .exe)",
        "Descarga Photon BMP para PC (Windows .exe instalable)" to "PC کے لیے Photon BMP ڈاؤن لوڈ کریں (قابلِ تنصیب Windows .exe)",
        "Todas las versiones" to "تمام ورژنز",
        "Buscar actualizaciones" to "اپ ڈیٹس چیک کریں",
        "Menú" to "مینو",
        "Abanico" to "پنکھا مینو",
        "Guías Santoni" to "Santoni گائیڈز",
        "Espejo" to "مرر (آئینہ عکس)",
        "Lupa" to "میگنیفائر",
        "Visita guiada interactiva" to "انٹرایکٹو گائیڈ",
        "ACERCA DE" to "ایپ کے بارے میں",
        "Correo electrónico" to "ای میل",
        "Omitir guía" to "گائیڈ چھوڑیں",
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
        "Azul rey" to "شاہی نیلا",
        "Amarillo limón" to "لیموں پیلا",
        "Verde bandera" to "پرچم سبز",
    )

    private val exact: Map<String, Pack> = linkedMapOf(
        // === Idioma / General ===
        "Idioma" to p("Language", "Langue", "Idioma", "Lingua", "Dil", "اللغة", "语言", "زبان"),
        "Idioma de la aplicación" to p("App language", "Langue de l'application", "Idioma do aplicativo", "Lingua dell'app", "Uygulama dili", "لغة التطبيق", "应用语言", "ایپ کی زبان"),
        "Automático (Sistema)" to p("Automatic (System)", "Automatique (Système)", "Automático (Sistema)", "Automatico (Sistema)", "Otomatik (Sistem)", "تلقائي (النظام)", "自动（跟随系统）", "خودکار (سسٹم)"),
        "Cambia el idioma al instante sin perder tu diseño actual." to p(
            "Switch the language instantly without losing your current design.",
            "Change la langue instantanément sans perdre votre dessin.",
            "Muda o idioma na hora sem perder seu desenho atual.",
            "Cambia lingua all'istante senza perdere il disegno.",
            "Mevcut tasarımınızı kaybetmeden dili anında değiştirir.",
            "يبدّل اللغة فوراً دون فقدان تصميمك الحالي.",
            "立即切换语言，不会丢失当前设计。", "موجودہ ڈیزائن کھوئے بغیر زبان فوراً تبدیل کرتا ہے۔",
        ),
        "Cancelar" to p("Cancel", "Annuler", "Cancelar", "Annulla", "İptal", "إلغاء", "取消", "منسوخ کریں"),
        "Cerrar" to p("Close", "Fermer", "Fechar", "Chiudi", "Kapat", "إغلاق", "关闭", "بند کریں"),
        "Aplicar" to p("Apply", "Appliquer", "Aplicar", "Applica", "Uygula", "تطبيق", "应用", "لاگو کریں"),
        "Guardar" to p("Save", "Enregistrer", "Salvar", "Salva", "Kaydet", "حفظ", "保存", "محفوظ کریں"),
        "Aceptar" to p("OK", "OK", "OK", "OK", "Tamam", "موافق", "确定", "ٹھیک ہے"),
        "Más tarde" to p("Later", "Plus tard", "Mais tarde", "Più tardi", "Daha sonra", "لاحقاً", "稍后", "بعد میں"),
        "Listo" to p("Done", "Terminé", "Pronto", "Fatto", "Bitti", "تم", "完成", "مکمل"),

        // === Categorías Dock Inferior ===
        "Dibujar" to p("Draw", "Dessiner", "Desenhar", "Disegna", "Çiz", "رسم", "绘制", "ڈرا کریں"),
        "Figuras" to p("Shapes", "Formes", "Formas", "Forme", "Şekiller", "أشكال", "图形", "اشکال"),
        "Relleno" to p("Fill", "Remplissage", "Preencher", "Riempi", "Dolgu", "تعبئة", "填充", "بھرائی"),
        "Patterns" to p("Patterns", "Motifs", "Padrões", "Motivi", "Desenler", "أنماط", "图案", "پیٹرنز"),
        "Importar" to p("Import", "Importer", "Importar", "Importa", "İçe Aktar", "استيراد", "导入", "درآمد کریں"),
        "Vista" to p("View", "Vue", "Vista", "Vista", "Görünüm", "عرض", "视图", "منظر"),
        "Capas" to p("Layers", "Calques", "Camadas", "Livelli", "Katmanlar", "طبقات", "图层", "لیئرز"),

        // === Herramientas de Dibujo / Selección / Dock Flotante ===
        "ACCESO RÁPIDO" to p("QUICK ACCESS", "ACCÈS RAPIDE", "ACESSO RÁPIDO", "ACCESSO RAPIDO", "HIZLI ERİŞİM", "وصول سريع", "快捷工具", "فوری رسائی"),
        "Izq" to p("Lft", "G.", "Esq", "Sin", "Sol", "يسار", "左", "بائیں"),
        "Arr" to p("Top", "Haut", "Topo", "Su", "Üst", "أعلى", "顶", "اوپر"),
        "Selec." to p("Sel.", "Sélec.", "Selec.", "Selez.", "Seç", "تحديد", "选择", "منتخب"),
        "Seleccionar" to p("Select", "Sélectionner", "Selecionar", "Seleziona", "Seç", "تحديد", "选择", "منتخب کریں"),
        "Área" to p("Area", "Zone", "Área", "Area", "Alan", "منطقة", "区域", "ایریا"),
        "Sel. Área" to p("Area Sel.", "Sél. Zone", "Sel. Área", "Sel. Area", "Alan Seç", "تحديد منطقة", "区域选择", "ایریا منتخب"),
        "Área entera" to p("Full area", "Zone totale", "Área total", "Area intera", "Tüm alan", "كل المساحة", "全选区域", "پورا ایریا"),
        "Seleccionar área entera" to p("Select entire canvas", "Sélectionner tout", "Selecionar área inteira", "Seleziona tutta l'area", "Tüm alanı seç", "تحديد كامل اللوحة", "选择整个画布", "پورا کینوس منتخب کریں"),
        "Mover" to p("Move", "Déplacer", "Mover", "Sposta", "Kaydır", "تحريك", "移动", "حرکت دیں"),
        "Mover Vista" to p("Pan View", "Déplacer vue", "Mover Vista", "Sposta vista", "Görünümü Kaydır", "تحريك العرض", "平移视图", "منظر حرکت دیں"),
        "Curva" to p("Curve", "Courbe", "Curva", "Curva", "Eğri", "منحنى", "曲线", "کرو"),
        "Curva Bézier" to p("Bézier Curve", "Courbe Bézier", "Curva Bézier", "Curva Bézier", "Bézier Eğrisi", "منحنى بيزيه", "贝塞尔曲线", "بیزیئر کرو"),
        "Línea" to p("Line", "Ligne", "Linha", "Linea", "Çizgi", "خط", "直线", "لائن"),
        "Línea V6" to p("Line", "Ligne", "Linha", "Linea", "Çizgi", "خط", "直线", "لائن"),
        "Trazo" to p("Freehand", "Main levée", "Traço", "Mano libera", "Serbest", "رسم حر", "手绘", "فری ہینڈ"),
        "Trazo Libre" to p("Freehand", "Main levée", "Traço Livre", "Mano libera", "Serbest Çizim", "رسم حر", "自由画笔", "فری ہینڈ"),
        "Lápiz" to p("Pencil", "Crayon", "Lápis", "Matita", "Kalem", "قلم", "铅笔", "پنسل"),
        "Cuadro" to p("Rect", "Rect.", "Retâng.", "Rett.", "Dikdörtgen", "مستطيل", "矩形", "مستطیل"),
        "Rectángulo" to p("Rectangle", "Rectangle", "Retângulo", "Rettangolo", "Dikdörtgen", "مستطيل", "矩形", "مستطیل"),
        "Elipse" to p("Ellipse", "Ellipse", "Elipse", "Ellisse", "Elips", "بيضوي", "椭圆", "بیضوی"),
        "Triángulo" to p("Triangle", "Triangle", "Triângulo", "Triangolo", "Üçgen", "مثلث", "三角形", "مثلث"),
        "Gotero" to p("Eyedropper", "Pipette", "Conta-gotas", "Contagocce", "Damlalık", "قطّارة", "取色器", "آئی ڈراپر"),
        "Contorno" to p("Contour", "Contour", "Contorno", "Contorno", "Kontur", "حدود", "描边轮廓", "خاکہ (کنٹور)"),
        "Relleno Área" to p("Area Fill", "Rempl. Zone", "Preench. Área", "Riempi Area", "Alan Dolgu", "تعبئة منطقة", "区域填充", "ایریا بھریں"),
        "Relleno Color" to p("Color Replace", "Rempl. Couleur", "Trocar Cor", "Sost. Colore", "Renk Değiştir", "استبدال لون", "全局换色", "رنگ تبدیل کریں"),
        "Relleno: Sí" to p("Fill: On", "Remplissage : Oui", "Preench.: Sim", "Riemp.: Sì", "Dolgu: Açık", "تعبئة: نعم", "填充：开", "بھرائی: آن"),
        "Solo borde" to p("Outline only", "Contour seul", "Só borda", "Solo bordo", "Sadece kenar", "إطار فقط", "仅描边", "صرف کنارہ"),
        "Grosor" to p("Width", "Épaisseur", "Espessura", "Spessore", "Kalınlık", "السُمك", "线宽", "موٹائی"),
        "Snap 15°" to p("Snap 15°", "Accrochage 15°", "Alinhar 15°", "Snap 15°", "15° Hizala", "محاذاة 15°", "15°对齐", "15° پر چپکائیں"),
        "EXTENDER:" to p("EXTEND:", "ÉTENDRE :", "ESTENDER:", "ESTENDI:", "UZAT:", "تمديد:", "延伸：", "پھیلائیں:"),
        "EXTENDER" to p("EXTEND", "ÉTENDRE", "ESTENDER", "ESTENDI", "UZAT", "تمديد", "延伸", "پھیلائیں"),
        "Sin espejo" to p("No mirror", "Sans miroir", "Sem espelho", "Senza specchio", "Ayna Kapalı", "بدون مرآة", "无镜像", "مرر نہیں"),
        "Cara 360|360" to p("Face 360|360", "Face 360|360", "Face 360|360", "Lato 360|360", "Yüz 360|360", "وجه 360|360", "单面 360|360", "ایک رخ 360|360"),
        "Cilindro 720|720" to p("Cylinder 720|720", "Cylindre 720|720", "Cilindro 720|720", "Cilindro 720|720", "Silindir 720|720", "أسطوانة 720|720", "整筒 720|720", "سلنڈر 720|720"),
        "LUPA:" to p("LOUPE:", "LOUPE :", "LUPA:", "LENTE:", "BÜYÜTEÇ:", "عدسة:", "放大镜：", "لوپ:"),
        "Zoom -" to p("Zoom -", "Zoom -", "Zoom -", "Zoom -", "Uzaklaştır", "تصغير", "缩小", "زوم آؤٹ"),
        "Ajustar" to p("Fit", "Adapter", "Ajustar", "Adatta", "Sığdır", "ملاءمة", "适应", "فٹ کریں"),
        "Zoom +" to p("Zoom +", "Zoom +", "Zoom +", "Zoom +", "Yakınlaştır", "تكبير", "放大", "زوم اِن"),
        "Quitar Pattern" to p("Clear Pattern", "Retirer motif", "Remover padrão", "Rimuovi motivo", "Deseni Kaldır", "إزالة النمط", "清除花型", "پیٹرن صاف کریں"),

        // === Barra Superior / Tablet / Acciones ===
        "Galería" to p("Gallery", "Galerie", "Galeria", "Galleria", "Galeri", "المعرض", "图库", "گیلری"),
        "Vectorizar" to p("Vectorize", "Vectoriser", "Vetorizar", "Vettorizza", "Vektörleştir", "تحويل لمتجه", "矢量化", "ویکٹرائز کریں"),
        "Vectorizar (Corel)" to p("Vectorize (Corel)", "Vectoriser (Corel)", "Vetorizar (Corel)", "Vettorizza (Corel)", "Vektörleştir (Corel)", "تحويل لمتجه (كوريل)", "矢量化 (Corel)", "ویکٹرائز (Corel)"),
        "Importar encima" to p("Import overlay", "Importer calque", "Importar sobre", "Importa sopra", "Üzerine aktar", "استيراد طبقة", "叠加导入", "اوپر درآمد کریں"),
        "Importar encima (PNG/JPG/BMP)" to p("Import overlay (PNG/JPG/BMP)", "Importer calque (PNG/JPG/BMP)", "Importar sobre (PNG/JPG/BMP)", "Importa sopra (PNG/JPG/BMP)", "Üzerine aktar (PNG/JPG/BMP)", "استيراد صورة فوق التصميم (PNG/JPG/BMP)", "叠加导入图片 (PNG/JPG/BMP)", "اوپر درآمد کریں (PNG/JPG/BMP)"),
        "Actualizar" to p("Update", "Mettre à jour", "Atualizar", "Aggiorna", "Güncelle", "تحديث", "检查更新", "اپ ڈیٹ چیک کریں"),
        "Buscando…" to p("Checking…", "Vérification…", "Buscando…", "Verifica…", "Kontrol…", "جارٍ الفحص…", "检查中…", "چیک ہو رہا ہے…"),
        "Colores" to p("Colors", "Couleurs", "Cores", "Colori", "Renkler", "الألوان", "颜色", "رنگ"),
        "Pattern" to p("Pattern", "Motif", "Padrão", "Motivo", "Desen", "نمط", "花型", "پیٹرن"),
        "Capa Base" to p("Base Layer", "Calque base", "Camada Base", "Livello base", "Taban Katmanı", "الطبقة الأساسية", "基础层", "بیس لیئر"),
        "Objetos" to p("Objects", "Objets", "Objetos", "Oggetti", "Nesneler", "العناصر", "对象", "آبجیکٹس"),

        // === PowerTRACE Vectorizar ===
        "Vectorizar (PowerTRACE)" to p("Vectorize (PowerTRACE)", "Vectoriser (PowerTRACE)", "Vetorizar (PowerTRACE)", "Vettorizza (PowerTRACE)", "Vektörleştir (PowerTRACE)", "تحويل إلى متجه (PowerTRACE)", "矢量化 (PowerTRACE)", "ویکٹرائز (PowerTRACE)"),
        "Vectorizar · PowerTRACE" to p("Vectorize · PowerTRACE", "Vectoriser · PowerTRACE", "Vetorizar · PowerTRACE", "Vettorizza · PowerTRACE", "Vektörleştir · PowerTRACE", "تحويل لمتجه · PowerTRACE", "矢量化 · PowerTRACE", "ویکٹرائز · PowerTRACE"),
        "Convierte mapas de bits a curvas Bézier cúbicas suaves (como CorelDRAW): control de detalle, suavizado, esquinas, eliminación de fondo y exportación SVG o BMP limpio." to p(
            "Converts bitmaps to smooth cubic Bézier curves (like CorelDRAW): detail, smoothing, corners, background removal, and SVG or clean BMP export.",
            "Convertit les bitmaps en courbes de Bézier lisses (comme CorelDRAW) : détail, lissage, coins, suppression du fond et export SVG ou BMP propre.",
            "Converte bitmaps em curvas Bézier suaves (como no CorelDRAW): detalhe, suavização, cantos, remoção de fundo e exportação SVG ou BMP limpo.",
            "Converte bitmap in curve Bézier fluide (come CorelDRAW): dettaglio, levigatura, angoli, rimozione sfondo ed export SVG o BMP pulito.",
            "Bitmap görüntüleri düzgün Bézier eğrilerine dönüştürür (CorelDRAW gibi): detay, yumuşatma, köşe ayarı, arka plan silme ve SVG/BMP dışa aktarım.",
            "يحوّل الصور النقطية إلى منحنيات بيزيه ناعمة (مثل CorelDRAW): التحكم بالتفاصيل والتنعيم والزوايا وإزالة الخلفية وتصدير SVG أو BMP نظيف.",
            "将位图转换为平滑三次贝塞尔曲线（类似 CorelDRAW）：细节、平滑度、拐角控制、自动去背景以及导出 SVG 或无锯齿 BMP。", "بٹ میپس کو ہموار کیوبک بیزیئر کروز میں بدلتا ہے (CorelDRAW کی طرح): تفصیل، ہمواری، کونوں کا کنٹرول، پس منظر ہٹانا اور SVG یا صاف BMP برآمد۔",
        ),
        "Vectorizar imagen (PNG / JPG / BMP)…" to p("Vectorize image (PNG / JPG / BMP)…", "Vectoriser une image (PNG / JPG / BMP)…", "Vetorizar imagem (PNG / JPG / BMP)…", "Vettorizza immagine (PNG / JPG / BMP)…", "Görüntü vektörleştir (PNG / JPG / BMP)…", "تحويل صورة (PNG / JPG / BMP)…", "矢量化图片 (PNG / JPG / BMP)…", "تصویر ویکٹرائز کریں (PNG / JPG / BMP)…"),
        "Vectorizar lienzo actual" to p("Vectorize current canvas", "Vectoriser le canevas actuel", "Vetorizar tela atual", "Vettorizza tela attuale", "Mevcut tuvali vektörleştir", "تحويل اللوحة الحالية", "矢量化当前画布", "موجودہ کینوس ویکٹرائز کریں"),
        "Configuración" to p("Settings", "Paramètres", "Configurações", "Impostazioni", "Ayarlar", "الإعدادات", "设置", "ترتیبات"),
        "TIPO DE VECTORIZACIÓN (COREL)" to p("TRACE TYPE (COREL)", "TYPE DE VECTORISATION (COREL)", "TIPO DE VETORIZAÇÃO (COREL)", "TIPO DI VETTORIZZAZIONE (COREL)", "VEKTÖR TİPİ (COREL)", "نوع التحويل (COREL)", "矢量化类型 (COREL)", "ویکٹرائز کی قسم (COREL)"),
        "Logotipo" to p("Logo", "Logo", "Logotipo", "Logo", "Logo", "شعار", "徽标", "لوگو"),
        "Pocos colores, bordes muy limpios" to p("Few colors, very crisp edges", "Peu de couleurs, bords nets", "Poucas cores, bordas limpas", "Pochi colori, bordi nitidi", "Az renk, keskin kenarlar", "ألوان قليلة وحواف نظيفة", "少色、极清晰边缘", "کم رنگ، بہت صاف کنارے"),
        "Logo detallado" to p("Detailed Logo", "Logo détaillé", "Logo detalhado", "Logo dettagliato", "Detaylı Logo", "شعار مفصل", "精细徽标", "تفصیلی لوگو"),
        "Conserva texto fino y detalles" to p("Keeps fine text and details", "Préserve texte fin et détails", "Mantém texto fino e detalhes", "Mantiene testi fini e dettagli", "İnce yazı ve detayları korur", "يحافظ على النصوص الدقيقة", "保留精细文字和细节", "باریک متن اور تفصیلات برقرار رکھتا ہے"),
        "Clipart" to p("Clipart", "Clipart", "Clipart", "Clipart", "Klip Art", "رسم توضيحي", "剪贴画", "کلپ آرٹ"),
        "Ilustraciones y dibujos a color" to p("Color illustrations & artwork", "Illustrations et dessins couleur", "Ilustrações e desenhos coloridos", "Illustrazioni e disegni a colori", "Renkli çizimler ve grafikler", "رسومات توضيحية ملونة", "彩色插图与图形", "رنگین تصویریں اور ڈرائنگز"),
        "Dibujo lineal" to p("Line Art", "Dessin au trait", "Desenho linear", "Disegno al tratto", "Çizgi Sanatı", "رسم خطي", "线条图", "لائن آرٹ"),
        "Alto contraste (2 colores)" to p("High contrast (2 colors)", "Haut contraste (2 couleurs)", "Alto contraste (2 cores)", "Alto contrasto (2 colori)", "Yüksek kontrast (2 renk)", "تباين عالٍ (لونان)", "高对比度（2色）", "زیادہ کنٹراسٹ (2 رنگ)"),
        "Alta calidad" to p("High Quality", "Haute qualité", "Alta qualidade", "Alta qualità", "Yüksek Kalite", "جودة عالية", "高质量", "اعلیٰ معیار"),
        "Máxima fidelidad y colores" to p("Maximum fidelity & colors", "Fidélité et couleurs maximales", "Máxima fidelidade e cores", "Massima fedeltà e colori", "Maksimum doğruluk ve renkler", "أعلى دقة وألوان", "最高还原度与多色", "زیادہ سے زیادہ درستگی اور رنگ"),
        "Resultado" to p("Result", "Résultat", "Resultado", "Risultato", "Sonuç", "النتيجة", "结果", "نتیجہ"),
        "Antes / Después" to p("Before / After", "Avant / Après", "Antes / Depois", "Prima / Dopo", "Önce / Sonra", "قبل / بعد", "前后对比", "پہلے / بعد"),
        "Líneas (Nodos)" to p("Wireframe (Nodes)", "Filaire (Nœuds)", "Linhas (Nós)", "Contorni (Nodi)", "Tel Kafes", "الخطوط والعقد", "线框节点", "لائنیں (نوڈز)"),
        "Original" to p("Original", "Original", "Original", "Originale", "Orijinal", "الأصل", "原图", "اصل"),
        "Detalle" to p("Detail", "Détail", "Detalhe", "Dettaglio", "Detay", "التفاصيل", "细节", "تفصیل"),
        "Conserva formas pequeñas y precisión del contorno" to p("Preserves small shapes and contour accuracy", "Conserve les petites formes et la précision", "Preserva formas pequenas e precisão", "Conserva piccole forme e precisione", "Küçük şekilleri ve hat doğruluğunu korur", "يحافظ على الأشكال الصغيرة ودقة الحدود", "保留小图形和轮廓精度", "چھوٹی اشکال اور خاکے کی درستگی برقرار رکھتا ہے"),
        "Suavizado" to p("Smoothing", "Lissage", "Suavização", "Levigatura", "Yumuşatma", "التنعيم", "平滑度", "ہمواری"),
        "Elimina dientes de sierra y suaviza curvas Bézier" to p("Removes jagged pixels and smooths Bézier curves", "Supprime les escaliers et lisse les courbes Bézier", "Remove serrilhado e suaviza curvas Bézier", "Elimina scalettature e leviga le curve Bézier", "Merdiven etkisini giderir ve eğrileri yumuşatır", "يزيل التعرجات وينعّم منحنيات بيزيه", "消除锯齿并平滑贝塞尔曲线", "دانتے دار کنارے ختم کر کے بیزیئر کروز ہموار کرتا ہے"),
        "Suavizado de esquinas" to p("Corner smoothness", "Lissage des coins", "Suavização de cantos", "Levigatura degli angoli", "Köşe yumuşatma", "تنعيم الزوايا", "拐角平滑度", "کونوں کی ہمواری"),
        "Bajo = esquinas rectas vivas · Alto = esquinas redondeadas" to p("Low = sharp corners · High = rounded corners", "Bas = coins vifs · Haut = coins arrondis", "Baixo = cantos vivos · Alto = arredondados", "Basso = angoli vivi · Alto = arrotondati", "Düşük = keskin köşeler · Yüksek = yuvarlak köşeler", "منخفض = زوايا حادة · مرتفع = زوايا مستديرة", "低 = 锐利拐角 · 高 = 圆润拐角", "کم = تیز کونے · زیادہ = گول کونے"),
        "Eliminar color de fondo automáticamente" to p("Remove background color automatically", "Supprimer automatiquement la couleur de fond", "Remover cor de fundo automaticamente", "Rimuovi automaticamente lo sfondo", "Arka plan rengini otomatik sil", "إزالة لون الخلفية تلقائياً", "自动移除背景色", "پس منظر کا رنگ خودکار طور پر ہٹائیں"),
        "Realzar bordes y limpiar ruido JPEG antes de vectorizar" to p("Sharpen edges and clean JPEG noise before tracing", "Renforcer les bords et nettoyer le bruit JPEG", "Realçar bordas e limpar ruído JPEG", "Migliora i bordi e pulisci il rumore JPEG", "Kenarları keskinleştir ve JPEG gürültüsünü temizle", "تحسين الحواف وتنظيف ضوضاء JPEG", "矢量化前锐化边缘并去除 JPEG 噪点", "ویکٹرائز سے پہلے کنارے واضح کریں اور JPEG شور صاف کریں"),
        "Ancho salida (agujas)" to p("Output width (needles)", "Largeur (aiguilles)", "Largura (agulhas)", "Larghezza (aghi)", "Genişlik (iğne)", "العرض (إبر)", "输出宽度（针数）", "آؤٹ پٹ چوڑائی (سوئیاں)"),
        "Alto salida (pasadas)" to p("Output height (courses)", "Hauteur (rangs)", "Altura (carreiras)", "Altezza (ranghi)", "Yükseklik (sıra)", "الارتفاع (صفوف)", "输出高度（横列）", "آؤٹ پٹ اونچائی (قطاریں)"),
        "N.º colores:" to p("Colors:", "Nb couleurs :", "N.º cores:", "N. colori:", "Renk sayısı:", "عدد الألوان:", "颜色数：", "رنگوں کی تعداد:"),
        "Eliminado / Transparente" to p("Removed / Transparent", "Supprimé / Transparent", "Removido / Transparente", "Rimosso / Trasparente", "Kaldırıldı / Şeffaf", "محذوف / شفاف", "已移除/透明", "ہٹایا گیا / شفاف"),
        "Exportar SVG" to p("Export SVG", "Exporter SVG", "Exportar SVG", "Esporta SVG", "SVG Dışa Aktar", "تصدير SVG", "导出 SVG", "SVG برآمد کریں"),
        "Usar como BMP" to p("Use as BMP", "Utiliser en BMP", "Usar como BMP", "Usa come BMP", "BMP Olarak Kullan", "استخدام كـ BMP", "用作 BMP", "BMP کے طور پر استعمال کریں"),
        "Insertar Vectores" to p("Insert Vectors", "Insérer les vecteurs", "Inserir Vetores", "Inserisci Vettori", "Vektörleri Ekle", "إدراج متجهات", "插入矢量层", "ویکٹر لیئرز شامل کریں"),
        "Reemplazar con Vectores" to p("Replace with Vectors", "Remplacer par les vecteurs", "Substituir por Vetores", "Sostituisci con Vettori", "Vektörlerle Değiştir", "استبدال بمتجهات", "替换为矢量", "ویکٹرز سے تبدیل کریں"),
        "Calculando contornos Bézier…" to p("Tracing Bézier contours…", "Calcul des courbes Bézier…", "Calculando curvas Bézier…", "Calcolo curve Bézier…", "Bézier konturları hesaplanıyor…", "جارٍ حساب المنحنيات…", "正在计算贝塞尔轮廓…", "بیزیئر خاکے گنے جا رہے ہیں…"),
        "Trazando curvas Bézier…" to p("Tracing Bézier curves…", "Tracé des courbes Bézier…", "Traçando curvas Bézier…", "Tracciamento curve Bézier…", "Bézier eğrileri çiziliyor…", "جارٍ رسم منحنيات بيزيه…", "正在绘制贝塞尔曲线…", "بیزیئر کروز بنائے جا رہے ہیں…"),
        "Marca 2+ colores para fusionarlos, toca el ojo para ocultar/quitar fondo o toca el color Photon para cambiar su índice." to p(
            "Select 2+ colors to merge, tap the eye to hide/remove background, or tap the Photon color to remap its index.",
            "Cochez 2+ couleurs pour fusionner, touchez l'œil pour masquer le fond ou la couleur Photon pour changer son index.",
            "Marque 2+ cores para unir, toque no olho para ocultar o fundo ou na cor Photon para trocar seu índice.",
            "Seleziona 2+ colori per unirli, tocca l'occhio per nascondere lo sfondo o il colore Photon per cambiare indice.",
            "Birleştirmek için 2+ renk seçin, arka planı gizlemek için göze veya indeksi değiştirmek için Photon rengine dokunun.",
            "حدد لونين أو أكثر للدمج، أو اضغط على العين لإخفاء الخلفية، أو لون Photon لتغيير رقمه.",
            "勾选 2 个及以上颜色以合并，点眼睛图标隐藏/去背景，点 Photon 颜色可更改色号。", "ضم کرنے کے لیے 2 یا زیادہ رنگ منتخب کریں، پس منظر چھپانے/ہٹانے کے لیے آنکھ پر ٹیپ کریں، یا انڈیکس بدلنے کے لیے Photon رنگ پر ٹیپ کریں۔",
        ),

        // === Guardar / Conversión SDI → DIS ===
        "Guardar 💾" to p("Save 💾", "Enregistrer 💾", "Salvar 💾", "Salva 💾", "Kaydet 💾", "حفظ 💾", "保存 💾", "محفوظ کریں 💾"),
        "Convertir a DIS…" to p("Convert to DIS…", "Convertir en DIS…", "Converter para DIS…", "Converti in DIS…", "DIS'e Dönüştür…", "تحويل إلى DIS…", "转换为 DIS…", "DIS میں بدلیں…"),
        "Guardar diseño actual en SDI" to p("Save current design to SDI", "Enregistrer le dessin actuel dans SDI", "Salvar desenho atual em SDI", "Salva disegno attuale in SDI", "Mevcut tasarımı SDI'ye kaydet", "حفظ التصميم الحالي في SDI", "保存当前设计到 SDI", "موجودہ ڈیزائن SDI میں محفوظ کریں"),
        "Guardar BMP en…" to p("Save BMP as…", "Enregistrer BMP sous…", "Salvar BMP como…", "Salva BMP come…", "BMP Olarak Kaydet…", "حفظ BMP في…", "另存 BMP 到…", "BMP اس میں محفوظ کریں…"),
        "Convertir SDI → DIS" to p("Convert SDI → DIS", "Convertir SDI → DIS", "Converter SDI → DIS", "Converti SDI → DIS", "SDI → DIS Dönüştür", "تحويل SDI ← DIS", "转换 SDI → DIS", "SDI → DIS بدلیں"),
        "COLORES DEL MACHOTE" to p("TEMPLATE COLORS (SDI)", "COULEURS DU MODÈLE (SDI)", "CORES DO MOLDE (SDI)", "COLORI DEL MODELLO (SDI)", "ŞABLON RENKLERİ (SDI)", "ألوان القالب (SDI)", "样板颜色 (SDI)", "ٹیمپلیٹ کے رنگ (SDI)"),
        "Sin puntada" to p("No stitch", "Sans point", "Sem ponto", "Senza punto", "İlmek yok", "بدون غرزة", "未设置组织", "کوئی سلائی (اسٹچ) نہیں"),
        "Sin puntada (dejar sólido)" to p("No stitch (keep solid)", "Sans point (laisser uni)", "Sem ponto (deixar sólido)", "Senza punto (lascia pieno)", "İlmek yok (düz bırak)", "بدون غرزة (لون مصمت)", "未设置组织（保持纯色）", "کوئی سلائی نہیں (ٹھوس رہنے دیں)"),
        "CARPETA BASE (SDI / DIS)" to p("BASE FOLDER (SDI / DIS)", "DOSSIER BASE (SDI / DIS)", "PASTA BASE (SDI / DIS)", "CARTELLA BASE (SDI / DIS)", "ANA KLASÖR (SDI / DIS)", "المجلد الأساسي (SDI / DIS)", "基础文件夹 (SDI / DIS)", "بیس فولڈر (SDI / DIS)"),
        "Elegir carpeta" to p("Choose folder", "Choisir dossier", "Escolher pasta", "Scegli cartella", "Klasör seç", "اختيار مجلد", "选择文件夹", "فولڈر منتخب کریں"),
        "Guardar machote en SDI" to p("Save template in SDI", "Enregistrer le modèle dans SDI", "Salvar molde em SDI", "Salva modello in SDI", "Şablonu SDI'ye kaydet", "حفظ القالب في SDI", "保存样板到 SDI", "ٹیمپلیٹ SDI میں محفوظ کریں"),
        "RECETAS (color sólido → puntada)" to p("RECIPES (solid color → stitch)", "RECETTES (couleur → point)", "RECEITAS (cor → ponto)", "RICETTE (colore → punto)", "REÇETELER (düz renk → ilmek)", "الوصفات (لون ← غرزة)", "配方（纯色 → 组织）", "ترکیبیں (ٹھوس رنگ → سلائی)"),
        "Nombre de la receta" to p("Recipe name", "Nom de la recette", "Nome da receita", "Nome ricetta", "Reçete adı", "اسم الوصفة", "配方名称", "ترکیب کا نام"),
        "Guardar receta" to p("Save recipe", "Enregistrer la recette", "Salvar receita", "Salva ricetta", "Reçeteyi kaydet", "حفظ الوصفة", "保存配方", "ترکیب محفوظ کریں"),
        "Convertir a DIS" to p("Convert to DIS", "Convertir en DIS", "Converter para DIS", "Converti in DIS", "DIS'e Dönüştür", "تحويل إلى DIS", "转换为 DIS", "DIS میں بدلیں"),
        "Aún no hay recetas guardadas." to p("No saved recipes yet.", "Aucune recette enregistrée.", "Nenhuma receita salva ainda.", "Nessuna ricetta salvata.", "Henüz kayıtlı reçete yok.", "لا توجد وصفات محفوظة بعد.", "暂无已保存的配方。", "ابھی کوئی ترکیب محفوظ نہیں۔"),
        "No se detectaron colores en el lienzo." to p("No colors detected on canvas.", "Aucune couleur détectée.", "Nenhuma cor detectada na tela.", "Nessun colore rilevato sulla tela.", "Tuvalde renk algılanmadı.", "لم يتم اكتشاف ألوان في اللوحة.", "画布中未检测到颜色。", "کینوس پر کوئی رنگ نہیں ملا۔"),

        // === Conversión a BMP Photon ===
        "Convertir a BMP Photon" to p("Convert to Photon BMP", "Convertir en BMP Photon", "Converter para BMP Photon", "Converti in BMP Photon", "Photon BMP'ye Dönüştür", "تحويل إلى Photon BMP", "转换为 Photon BMP", "Photon BMP میں بدلیں"),
        "Abrir directo (BMP nativo, sin reconvertir)" to p("Open directly (native BMP, no reconversion)", "Ouvrir directement (BMP natif, sans reconversion)", "Abrir direto (BMP nativo)", "Apri direttamente (BMP nativo, senza riconvertire)", "Doğrudan aç (yerel BMP, yeniden dönüştürmeden)", "فتح مباشر (BMP أصلي)", "直接打开（原生 BMP，不重新转换）", "براہِ راست کھولیں (اصل BMP، دوبارہ بدلے بغیر)"),
        "Mejorar nitidez y limpiar ruido (anti-JPEG)" to p("Sharpen & denoise (anti-JPEG)", "Améliorer la netteté et réduire le bruit (anti-JPEG)", "Melhorar nitidez e limpar ruído (anti-JPEG)", "Aumenta nitidezza e rimuovi rumore (anti-JPEG)", "Netleştir ve gürültüyü temizle (anti-JPEG)", "تحسين الحدة وتنظيف ضوضاء JPEG", "锐化并降噪（抗 JPEG 噪点）", "وضاحت بڑھائیں اور شور صاف کریں (اینٹی JPEG)"),
        "Colores:" to p("Colors:", "Couleurs :", "Cores:", "Colori:", "Renkler:", "الألوان:", "颜色数：", "رنگ:"),
        "Brillo · limpia claros contaminados de oscuros" to p("Highlights · cleans dark speckles in light areas", "Haute lumière · nettoie les zones claires", "Brilho · limpa áreas claras", "Luci · pulisce zone chiare", "Parlaklık · açık alanları temizler", "الإضاءة · تنظيف المناطق الفاتحة", "高光 · 清理亮部杂点", "روشن حصے · ہلکے حصوں میں گہرے دھبے صاف کرتا ہے"),
        "Sombras · limpia oscuros contaminados de claros" to p("Shadows · cleans light speckles in dark areas", "Ombres · nettoie les zones sombres", "Sombras · limpa áreas escuras", "Ombre · pulisce zone scure", "Gölgeler · koyu alanları temizler", "الظلال · تنظيف المناطق الداكنة", "阴影 · 清理暗部杂点", "سائے · گہرے حصوں میں ہلکے دھبے صاف کرتا ہے"),
        "LIMPIEZA PROFESIONAL" to p("PROFESSIONAL CLEANUP", "NETTOYAGE PROFESSIONNEL", "LIMPEZA PROFISSIONAL", "PULIZIA PROFESSIONALE", "PROFESYONEL TEMİZLİK", "تنظيف احترافي", "专业清理", "پیشہ ورانہ صفائی"),
        "Limpiar motas" to p("Remove speckles", "Supprimer les taches", "Limpar pontinhos", "Rimuovi puntini", "Benek temizle", "إزالة الشوائب", "去杂点", "دھبے صاف کریں"),
        "Suavizar bordes" to p("Smooth edges", "Lisser les bords", "Suavizar bordas", "Leviga bordi", "Kenar yumuşat", "تنعيم الحواف", "平滑边缘", "کنارے ہموار کریں"),
        "Vectorizar como CorelDRAW (PowerTRACE)…" to p("Vectorize like CorelDRAW (PowerTRACE)…", "Vectoriser comme CorelDRAW (PowerTRACE)…", "Vetorizar como CorelDRAW (PowerTRACE)…", "Vettorizza come CorelDRAW (PowerTRACE)…", "CorelDRAW gibi vektörleştir (PowerTRACE)…", "تحويل لمتجه مثل CorelDRAW (PowerTRACE)…", "像 CorelDRAW 一样矢量化 (PowerTRACE)…", "CorelDRAW کی طرح ویکٹرائز کریں (PowerTRACE)…"),
        "Ancho (agujas)" to p("Width (needles)", "Largeur (aiguilles)", "Largura (agulhas)", "Larghezza (aghi)", "Genişlik (iğne)", "العرض (إبر)", "宽度（针数）", "چوڑائی (سوئیاں)"),
        "Alto (pasadas)" to p("Height (courses)", "Hauteur (rangs)", "Altura (carreiras)", "Altezza (ranghi)", "Yükseklik (sıra)", "الارتفاع (صفوف)", "高度（横列）", "اونچائی (قطاریں)"),
        "Usar como lienzo" to p("Use as canvas", "Utiliser comme canevas", "Usar como tela", "Usa come tela", "Tuval olarak kullan", "استخدام كلوحة", "设为画布", "کینوس کے طور پر استعمال کریں"),

        // === Contorno ===
        "COLOR DEL CONTORNO" to p("CONTOUR COLOR", "COULEUR DU CONTOUR", "COR DO CONTORNO", "COLORE CONTORNO", "KONTUR RENGİ", "لون الحد", "描边颜色", "خاکے کا رنگ"),
        "GROSOR" to p("THICKNESS", "ÉPAISSEUR", "ESPESSURA", "SPESSORE", "KALINLIK", "السُمك", "粗细", "موٹائی"),
        "Proteger" to p("Protect", "Protéger", "Proteger", "Proteggi", "Koru", "حماية", "保护", "محفوظ کریں"),
        "Quitar protección" to p("Unprotect", "Retirer la protection", "Remover proteção", "Rimuovi protezione", "Korumayı kaldır", "إلغاء الحماية", "取消保护", "تحفظ ختم کریں"),
        "Protegido: el contorno no lo toca" to p("Protected: untouched by contour", "Protégé : le contour ne le touche pas", "Protegido: o contorno não toca", "Protetto: il contorno non lo tocca", "Korumalı: kontur dokunmaz", "محمي: لا يتأثر بالحد", "已保护：描边不会覆盖", "محفوظ: خاکہ اسے نہیں چھوتا"),
        "Calculando vista previa…" to p("Calculating preview…", "Calcul de l'aperçu…", "Calculando prévia…", "Calcolo anteprima…", "Önizleme hesaplanıyor…", "جارٍ حساب المعاينة…", "正在计算预览…", "پریویو گنا جا رہا ہے…"),

        // === Importar Encima ===
        "Importar Encima del BMP" to p("Import Overlay on BMP", "Importer sur le BMP", "Importar sobre o BMP", "Importa sopra il BMP", "BMP Üzerine Aktar", "استيراد فوق BMP", "叠加导入到 BMP", "BMP کے اوپر درآمد کریں"),
        "Colores y Tamaño de Imagen" to p("Image Colors & Size", "Couleurs et taille de l'image", "Cores e Tamanho da Imagem", "Colori e dimensioni", "Görüntü Renkleri ve Boyutu", "ألوان وحجم الصورة", "图片颜色与尺寸", "تصویر کے رنگ اور سائز"),
        "Colocar en lienzo" to p("Place on canvas", "Placer sur le canevas", "Colocar na tela", "Posiziona su tela", "Tuvale yerleştir", "وضع على اللوحة", "放置到画布", "کینوس پر رکھیں"),
        "Guardar cambios" to p("Save changes", "Enregistrer les modifications", "Salvar alterações", "Salva modifiche", "Değişiklikleri kaydet", "حفظ التغييرات", "保存更改", "تبدیلیاں محفوظ کریں"),

        // === Galería ===
        "Más recientes primero · Toca un archivo para convertirlo a BMP" to p("Newest first · Tap a file to convert to BMP", "Plus récents d'abord · Touchez pour convertir en BMP", "Mais recentes primeiro · Toque para converter em BMP", "Più recenti prima · Tocca per convertire in BMP", "En yeniler üstte · BMP'ye dönüştürmek için dokunun", "الأحدث أولاً · اضغط على ملف لتحويله إلى BMP", "按最新排序 · 点击文件转换为 BMP", "نئے پہلے · BMP میں بدلنے کے لیے فائل پر ٹیپ کریں"),
        "Faltan las fotos del equipo (MediaStore)." to p("Access to device photos is required.", "Accès aux photos requis.", "Falta acesso às fotos do aparelho.", "Accesso alle foto necessario.", "Cihaz fotoğraflarına erişim gerekli.", "يلزم إذن الوصول لصور الجهاز.", "需要设备相册访问权限。", "ڈیوائس کی تصاویر تک رسائی درکار ہے۔"),
        "Permitir acceso" to p("Allow access", "Autoriser", "Permitir acesso", "Consenti", "İzin ver", "السماح بالوصول", "允许访问", "رسائی کی اجازت دیں"),
        "Buscando imágenes…" to p("Searching images…", "Recherche d'images…", "Buscando imagens…", "Ricerca immagini…", "Görüntüler aranıyor…", "جارٍ البحث عن الصور…", "正在搜索图片…", "تصویریں تلاش ہو رہی ہیں…"),
        "No se encontraron imágenes." to p("No images found.", "Aucune image trouvée.", "Nenhuma imagem encontrada.", "Nessuna immagine trovata.", "Görüntü bulunamadı.", "لم يتم العثور على صور.", "未找到图片。", "کوئی تصویر نہیں ملی۔"),
        "Equipo" to p("Device", "Appareil", "Aparelho", "Dispositivo", "Cihaz", "الجهاز", "本机", "ڈیوائس"),

        // === Actualizaciones GitHub ===
        "Nueva actualización disponible" to p("New update available", "Nouvelle mise à jour disponible", "Nova atualização disponível", "Nuovo aggiornamento disponibile", "Yeni güncelleme mevcut", "تحديث جديد متوفر", "发现新版本更新", "نئی اپ ڈیٹ دستیاب ہے"),
        "Descargar e instalar" to p("Download & install", "Télécharger et installer", "Baixar e instalar", "Scarica e installa", "İndir ve kur", "تنزيل وتثبيت", "下载并安装", "ڈاؤن لوڈ اور انسٹال کریں"),
        "Ver release en GitHub" to p("View release on GitHub", "Voir la version sur GitHub", "Ver release no GitHub", "Vedi su GitHub", "GitHub'da görüntüle", "عرض الإصدار على GitHub", "在 GitHub 查看版本", "GitHub پر ریلیز دیکھیں"),
        "Permitir instalación" to p("Allow installation", "Autoriser l'installation", "Permitir instalação", "Consenti installazione", "Kuruluma izin ver", "السماح بالتثبيت", "允许安装", "انسٹال کی اجازت دیں"),
        "Instalar ahora" to p("Install now", "Installer maintenant", "Instalar agora", "Installa ora", "Şimdi kur", "تثبيت الآن", "立即安装", "ابھی انسٹال کریں"),
        "Instalar APK descargado" to p("Install downloaded APK", "Installer l'APK téléchargé", "Instalar APK baixado", "Installa APK scaricato", "İndirilen APK'yı kur", "تثبيت APK الذي تم تنزيله", "安装已下载的 APK", "ڈاؤن لوڈ شدہ APK انسٹال کریں"),
        "APK descargado. Activa «Permitir desde esta fuente» para Photon BMP y luego toca «Instalar ahora»." to p(
            "APK downloaded. Enable 'Allow from this source' for Photon BMP, then tap 'Install now'.",
            "APK téléchargé. Activez « Autoriser cette source » pour Photon BMP, puis touchez « Installer maintenant ».",
            "APK baixado. Ative 'Permitir desta fonte' para o Photon BMP e toque em 'Instalar agora'.",
            "APK scaricato. Attiva 'Consenti da questa origine' per Photon BMP, poi tocca 'Installa ora'.",
            "APK indirildi. Photon BMP için 'Bu kaynaktan izin ver' seçeneğini açın, ardından 'Şimdi kur'a dokunun.",
            "تم تنزيل APK. فعّل «السماح من هذا المصدر» لـ Photon BMP ثم اضغط «تثبيت الآن».",
            "APK 已下载。请为 Photon BMP 开启“允许安装来自此来源的应用”，然后点击“立即安装”。", "APK ڈاؤن لوڈ ہو گیا۔ Photon BMP کے لیے «اس ذریعے سے اجازت دیں» فعال کریں، پھر «ابھی انسٹال کریں» پر ٹیپ کریں۔",
        ),

        // === Limpieza 1:1 (Dentado y Choques 8S) ===
        "Limpieza 1:1 · Dentado y Choques 8S" to p("1:1 Cleanup · De-jag & 8S Clashes", "Nettoyage 1:1 · Crénelage & Chocs 8S", "Limpeza 1:1 · Serrilhado e Choques 8S", "Pulizia 1:1 · Seghettatura e Scontri 8S", "1:1 Temizlik · Tırtık ve 8S Çakışma", "تنظيف 1:1 · الحواف المسننة وتصادمات 8S", "1:1 清理 · 去锯齿与 8S 碰撞", "1:1 صفائی · دانتے اور 8S ٹکراؤ"),
        "Limpiar Dentado" to p("Clean Jagged Edges", "Nettoyer le crénelage", "Limpar Serrilhado", "Pulisci seghettatura", "Tırtıkları Temizle", "تنظيف الحواف المسننة", "清理锯齿", "دانتے دار کنارے صاف کریں"),
        "Dentado" to p("De-jag", "Crénelage", "Serrilhado", "Seghettat.", "Tırtık", "التعرج", "去锯齿", "دانتے ختم کریں"),
        "Choques 8S" to p("8S Clashes", "Chocs 8S", "Choques 8S", "Scontri 8S", "8S Çakışma", "تصادمات 8S", "8S 碰撞", "8S ٹکراؤ"),
        "Vista previa de limpieza" to p("Cleanup preview", "Aperçu nettoyage", "Prévia da limpeza", "Anteprima pulizia", "Temizlik önizlemesi", "معاينة التنظيف", "清理预览", "صفائی کا پریویو"),
        "Después" to p("After", "Après", "Depois", "Dopo", "Sonra", "بعد", "处理后", "بعد"),
        "Cambios" to p("Changes", "Changements", "Alterações", "Modifiche", "Değişiklikler", "التغييرات", "更改处", "تبدیلیاں"),
        "Antes" to p("Before", "Avant", "Antes", "Prima", "Önce", "قبل", "处理前", "پہلے"),
        "Zoom cambio" to p("Zoom to change", "Zoomer sur le changement", "Zoom na alteração", "Zoom sulla modifica", "Değişime odaklan", "تكبير التغيير", "缩放更改处", "تبدیلی پر زوم"),
        "Sin cambios con esta configuración" to p("No changes with current settings", "Aucun changement avec ces réglages", "Sem alterações com esta configuração", "Nessuna modifica con queste impostazioni", "Bu ayarlarla değişiklik yok", "لا توجد تغييرات بهذه الإعدادات", "当前设置下无更改", "ان ترتیبات سے کوئی تبدیلی نہیں"),
        "Corregidos" to p("Fixed", "Corrigés", "Corrigidos", "Corretti", "Düzeltildi", "المصحح", "已修复", "درست کیے گئے"),
        "Bordes" to p("Edges", "Bords", "Bordas", "Bordi", "Kenarlar", "الحواف", "边缘", "کنارے"),
        "Choques cerrados" to p("Clashes closed", "Chocs fermés", "Choques fechados", "Scontri chiusi", "Kapatılan çakışmalar", "التصادمات المغلقة", "已关闭碰撞", "ٹکراؤ بند کیے گئے"),
        "Aplicar al BMP" to p("Apply to BMP", "Appliquer au BMP", "Aplicar ao BMP", "Applica al BMP", "BMP'ye uygula", "تطبيق على BMP", "应用到 BMP", "BMP پر لاگو کریں"),
        "Suaviza escalones y dientes en diagonales o curvas a resolución 1:1 sin romper rayas finas." to p(
            "Smooths jagged teeth on diagonals and curves at 1:1 native resolution without breaking thin stripes.",
            "Lisse les dents de scie sur les diagonales et courbes en 1:1 sans casser les rayures fines.",
            "Suaviza degraus e dentes em diagonais ou curvas em 1:1 sem quebrar listras finas.",
            "Leviga i denti su diagonali e curve a risoluzione 1:1 senza spezzare le righe sottili.",
            "İnce çizgileri kırmadan 1:1 çözünürlükte çapraz ve eğri kenar tırtıklarını yumuşatır.",
            "ينعّم التعرجات والأسنان على الخطوط المائلة والمنحنيات بدقة 1:1 دون كسر الخطوط الرفيعة.",
            "以 1:1 原生分辨率平滑斜线与曲线的锯齿，不会断开细条纹。", "1:1 اصل ریزولوشن پر ترچھی لکیروں اور کروز کے دانتے ہموار کرتا ہے، باریک دھاریاں توڑے بغیر۔",
        ),
        "Color a limpiar (dentado)" to p("Color to clean (jagged)", "Couleur à lisser", "Cor a limpar (serrilhado)", "Colore da pulire", "Temizlenecek renk", "اللون المراد تنظيفه", "要清理锯齿的颜色", "جس رنگ کے دانتے صاف کرنے ہیں"),
        "Solo contra color de fondo (opcional)" to p("Only against background color (optional)", "Seulement contre fond (optionnel)", "Somente contra cor de fundo (opcional)", "Solo contro colore di sfondo (opzionale)", "Yalnızca arka plan rengine karşı (isteğe bağlı)", "ضد لون الخلفية فقط (اختياري)", "仅针对背景色（可选）", "صرف پس منظر کے رنگ کے خلاف (اختیاری)"),
        "Todos" to p("All", "Tous", "Todos", "Tutti", "Tümü", "الكل", "全部", "سب"),
        "Cualquiera" to p("Any", "N'importe lequel", "Qualquer", "Qualsiasi", "Herhangi", "أي لون", "任意", "کوئی بھی"),
        "Intensidad de suavizado" to p("Smoothing strength", "Intensité du lissage", "Intensidade da suavização", "Intensità levigatura", "Yumuşatma gücü", "قوة التنعيم", "平滑强度", "ہمواری کی شدت"),
        "Pasadas" to p("Passes", "Passages", "Passadas", "Passaggi", "Geçiş sayısı", "مرات", "次数", "مراحل"),
        "Dirección" to p("Direction", "Direction", "Direção", "Direzione", "Yön", "الاتجاه", "方向", "سمت"),
        "Ambos" to p("Both", "Les deux", "Ambos", "Entrambi", "İkisi", "كلاهما", "双向", "دونوں"),
        "Quitar dientes 1 px" to p("Remove 1px teeth", "Supprimer les dents de 1 px", "Remover dentes 1 px", "Rimuovi denti 1 px", "1 px tırtıkları kaldır", "إزالة أسنان 1 بكسل", "去除 1px 锯齿", "1 px دانتے ہٹائیں"),
        "Proteger rayas finas" to p("Protect thin stripes", "Protéger rayures fines", "Proteger listras finas", "Proteggi righe sottili", "İnce çizgileri koru", "حماية الخطوط الرفيعة", "保护细条纹", "باریک دھاریاں محفوظ رکھیں"),
        "Cierra bloques conectados del color objetivo que chocan con la frontera, deteniéndose al topar con divisores." to p(
            "Closes connected blocks of the target color that clash with the border color, stopping cleanly at divider lines.",
            "Ferme les blocs connectés de la couleur cible touchant la bordure, en s'arrêtant aux séparateurs.",
            "Fecha blocos conectados da cor alvo que colidem com a fronteira, parando nas linhas divisórias.",
            "Chiude i blocchi connessi del colore target che toccano il bordo, fermandosi ai divisori.",
            "Sınır rengiyle çakışan hedef renk bloklarını kapatır, ayırıcı çizgilerde durur.",
            "يغلق الكتل المتصلة من اللون المستهدف عند تصادمها مع الحد، ويتوقف عند الخطوط الفاصلة.",
            "关闭与边界色碰撞的目标色连通块，遇到分隔线自动停止。", "ہدف رنگ کے جڑے ہوئے بلاکس جو سرحدی رنگ سے ٹکراتے ہیں بند کر دیتا ہے، تقسیم لکیروں پر صاف رک جاتا ہے۔",
        ),
        "Color a cerrar (ej. Azul #9)" to p("Color to close (e.g. Blue #9)", "Couleur à fermer (ex. Bleu #9)", "Cor a fechar (ex. Azul #9)", "Colore da chiudere (es. Blu #9)", "Kapatılacak renk (örn. Mavi #9)", "اللون المراد إغلاقه (مثل الأزرق #9)", "要关闭的颜色（如宝蓝 #9）", "بند کرنے کا رنگ (مثلاً نیلا #9)"),
        "Si choca con (ej. Cian #50)" to p("If clashing with (e.g. Cyan #50)", "Si contact avec (ex. Cyan #50)", "Se colidir com (ex. Ciano #50)", "Se tocca (es. Ciano #50)", "Çakıştığı renk (örn. Camgöbeği #50)", "إذا تصادم مع (مثل السماوي #50)", "若碰撞颜色（如青色 #50）", "اگر اس سے ٹکرائے (مثلاً فیروزی #50)"),
        "Cambiar a (ej. Negro #1)" to p("Change to (e.g. Black #1)", "Changer en (ex. Noir #1)", "Alterar para (ex. Preto #1)", "Cambia in (es. Nero #1)", "Dönüştürülecek renk (örn. Siyah #1)", "تغيير إلى (مثل الأسود #1)", "替换为（如黑色 #1）", "اس سے بدلیں (مثلاً کالا #1)"),
        "Tolerancia antes del choque" to p("Gap tolerance before clash", "Tolérance avant contact", "Tolerância antes do choque", "Tolleranza prima dello scontro", "Çakışma öncesi boşluk toleransı", "سماحية الفجوة قبل التصادم", "碰撞前间隙容差", "ٹکراؤ سے پہلے خلا کی گنجائش"),
        "Incluir toque diagonal" to p("Include diagonal contact", "Inclure le contact en diagonale", "Incluir toque diagonal", "Includi contatto diagonale", "Çapraz teması dahil et", "تضمين التلامس القطري", "包含对角接触", "ترچھا رابطہ بھی شامل کریں"),
        "Más" to p("More", "Plus", "Mais", "Altro", "Daha fazla", "المزيد", "更多", "مزید"),
        "Ocultar" to p("Hide", "Masquer", "Ocultar", "Nascondi", "Gizle", "إخفاء", "隐藏", "چھپائیں"),
        "Paleta" to p("Palette", "Palette", "Paleta", "Tavolozza", "Palet", "لوحة الألوان", "调色板", "پیلیٹ"),
        "Rectas H/V" to p("Straight H/V", "Droites H/V", "Retas H/V", "Rette H/V", "Düz Y/D", "خطوط أفقية/عمودية", "水平/垂直拉直", "سیدھی H/V"),
        "Endereza rayas y bordes casi horizontales o verticales (elimina escalones largos de 1–4 px) sin tocar diagonales ni curvas." to p(
            "Straightens nearly horizontal or vertical stripes and edges (fixes long 1–4 px steps) without touching diagonals or curves.",
            "Redresse les lignes presque horizontales ou verticales (corrige les décalages de 1 à 4 px) sans toucher aux diagonales ni aux courbes.",
            "Endireita listras e bordas quase horizontais ou verticais (remove degraus longos de 1–4 px) sem tocar diagonais ou curvas.",
            "Raddrizza righe e bordi quasi orizzontali o verticali (elimina scalini di 1–4 px) senza toccare diagonali o curve.",
            "Çapraz ve eğrilere dokunmadan neredeyse yatay veya dikey çizgileri ve kenarları (1–4 px kaymaları) düzleştirir.",
            "يقوّم الخطوط والحواف شبه الأفقية أو العمودية (يزيل الانحرافات الطويلة 1–4 بكسل) دون المساس بالخطوط المائلة أو المنحنيات.",
            "拉直近似水平或垂直的条纹和边缘（消除 1–4 px 的长台阶偏移），不影响斜线与曲线。", "تقریباً افقی یا عمودی دھاریاں اور کنارے سیدھے کرتا ہے (1–4 px کے لمبے زینے ختم کرتا ہے)، ترچھی لکیروں اور کروز کو چھوئے بغیر۔",
        ),
        "Color a enderezar (H/V)" to p("Color to straighten (H/V)", "Couleur à redresser (H/V)", "Cor a endireitar (H/V)", "Colore da raddrizzare (H/V)", "Düzeltilecek renk (Y/D)", "اللون المراد تقويمه", "要拉直的颜色（水平/垂直）", "سیدھا کرنے کا رنگ (H/V)"),
        "Tolerancia de desvío" to p("Drift tolerance", "Tolérance d'écart", "Tolerância de desvio", "Tolleranza di deviazione", "Sapma toleransı", "سماحية الانحراف", "偏移容差", "انحراف کی گنجائش"),
        "Largo mínimo" to p("Min length", "Long. min.", "Comp. mín.", "Lung. min.", "Min. uzunluk", "أقل طول", "最小长度", "کم از کم لمبائی"),

        // === Pantalla inicial estilo PicsArt y Biblioteca GitHub (SDI / DIS / PAT) ===
        "Biblioteca · SDI / DIS / PAT" to p("Library · SDI / DIS / PAT", "Bibliothèque · SDI / DIS / PAT", "Biblioteca · SDI / DIS / PAT", "Libreria · SDI / DIS / PAT", "Kitaplık · SDI / DIS / PAT", "المكتبة · SDI / DIS / PAT", "模板库 · SDI / DIS / PAT", "لائبریری · SDI / DIS / PAT"),
        "Lienzo" to p("Canvas", "Canevas", "Tela", "Tela", "Tuval", "اللوحة", "画布", "کینوس"),
        "Actualizar biblioteca" to p("Refresh library", "Actualiser la bibliothèque", "Atualizar biblioteca", "Aggiorna libreria", "Kitaplığı yenile", "تحديث المكتبة", "刷新模板库", "لائبریری ریفریش کریں"),
        "Cargando plantillas desde GitHub…" to p("Loading templates from GitHub…", "Chargement depuis GitHub…", "Carregando modelos do GitHub…", "Caricamento modelli da GitHub…", "GitHub'dan şablonlar yükleniyor…", "جارٍ تحميل القوالب من GitHub…", "正在从 GitHub 加载模板…", "GitHub سے ٹیمپلیٹس لوڈ ہو رہے ہیں…"),
        "Empezar nuevo diseño" to p("Start a new design", "Nouveau design", "Iniciar novo desenho", "Inizia nuovo design", "Yeni tasarıma başla", "ابدأ تصميماً جديداً", "开始新设计", "نیا ڈیزائن شروع کریں"),
        "Lienzo limpio" to p("Blank canvas", "Canevas vierge", "Tela em branco", "Tela vuota", "Boş tuval", "لوحة فارغة", "空白画布", "خالی کینوس"),
        "Crear BMP nuevo (1440×4360, etc.)" to p("Create a new BMP (1440×4360, etc.)", "Créer un nouveau BMP (1440×4360, etc.)", "Criar novo BMP (1440×4360, etc.)", "Crea un nuovo BMP (1440×4360, ecc.)", "Yeni BMP oluştur (1440×4360 vb.)", "إنشاء ملف BMP جديد (1440×4360 وغيرها)", "新建 BMP 画布（1440×4360 等）", "نیا BMP بنائیں (1440×4360 وغیرہ)"),
        "Abrir BMP o imagen" to p("Open BMP or image", "Ouvrir BMP ou image", "Abrir BMP ou imagem", "Apri BMP o immagine", "BMP veya görüntü aç", "فتح BMP أو صورة", "打开 BMP 或图片", "BMP یا تصویر کھولیں"),
        "Seleccionar archivo desde el dispositivo" to p("Choose file from device", "Choisir un fichier", "Escolher arquivo do aparelho", "Scegli file dal dispositivo", "Cihazdan dosya seç", "اختر ملفاً من الجهاز", "从设备选择文件", "ڈیوائس سے فائل منتخب کریں"),
        "Galería (Convertir a BMP)" to p("Gallery (Convert to BMP)", "Galerie (Convertir en BMP)", "Galeria (Converter para BMP)", "Galleria (Converti in BMP)", "Galeri (BMP'ye dönüştür)", "المعرض (تحويل إلى BMP)", "相册（转换为 BMP）", "گیلری (BMP میں بدلیں)"),
        "Fotos recientes del teléfono y carpeta SDI/DIS" to p("Recent device photos & SDI/DIS folder", "Photos récentes et dossier SDI/DIS", "Fotos recentes e pasta SDI/DIS", "Foto recenti e cartella SDI/DIS", "Son fotoğraflar ve SDI/DIS klasörü", "صور الجهاز الحديثة ومجلد SDI/DIS", "手机近期照片与 SDI/DIS 文件夹", "فون کی حالیہ تصاویر اور SDI/DIS فولڈر"),
        "Importar logos y patterns a curvas limpias" to p("Trace logos & patterns to clean curves", "Importer logos et motifs en courbes nettes", "Importar logos e padrões como curvas limpas", "Importa loghi e pattern come curve pulite", "Logo ve desenleri temiz eğrilere dönüştür", "تحويل الشعارات والأنماط إلى منحنيات", "将标志和图案矢量化为平滑曲线", "لوگو اور پیٹرنز کو صاف کروز میں بدلیں"),
        "Abrir" to p("Open", "Ouvrir", "Abrir", "Apri", "Aç", "فتح", "打开", "کھولیں"),
        "Abriendo BMP…" to p("Opening BMP…", "Ouverture BMP…", "Abrindo BMP…", "Apertura BMP…", "BMP açılıyor…", "جارٍ فتح BMP…", "正在打开 BMP…", "BMP کھل رہا ہے…"),
        "Foto" to p("Photo", "Photo", "Foto", "Foto", "Foto", "صورة", "照片", "تصویر"),
        "Importar como capa" to p("Import as layer", "Importer en calque", "Importar como camada", "Importa come livello", "Katman olarak aktar", "استيراد كطبقة", "作为图层导入", "لیئر کے طور پر درآمد کریں"),
        "Aún no hay archivos .bmp en" to p("No .bmp files yet in", "Aucun .bmp dans", "Ainda não há .bmp em", "Nessun file .bmp in", "Henüz .bmp dosyası yok:", "لا توجد ملفات .bmp بعد في", "暂无 .bmp 文件：", "ابھی .bmp فائلیں نہیں ہیں:"),
        "Aún no hay plantillas .bmp en SDI, DIS o PAT" to p("No .bmp templates yet in SDI, DIS or PAT", "Aucun modèle .bmp dans SDI, DIS ou PAT", "Ainda não há modelos .bmp em SDI, DIS ou PAT", "Nessun modello .bmp in SDI, DIS o PAT", "SDI, DIS veya PAT içinde henüz .bmp şablonu yok", "لا توجد قوالب .bmp بعد في SDI أو DIS أو PAT", "SDI、DIS 或 PAT 中暂无 .bmp 模板", "SDI، DIS یا PAT میں ابھی .bmp ٹیمپلیٹس نہیں"),
        "Toca + abajo para empezar un lienzo limpio o abrir un archivo del teléfono." to p("Tap + below to start a blank canvas or open a local file.", "Touchez + ci-dessous pour créer un canevas ou ouvrir un fichier.", "Toque em + abaixo para começar uma tela limpa ou abrir um arquivo.", "Tocca + in basso per iniziare una tela vuota o aprire un file.", "Boş tuval başlatmak veya dosya açmak için alttaki + düğmesine dokunun.", "اضغط + بالأسفل لبدء لوحة فارغة أو فتح ملف من الهاتف.", "点击下方 + 号新建空白画布或打开本地文件。", "خالی کینوس شروع کرنے یا فون سے فائل کھولنے کے لیے نیچے + پر ٹیپ کریں۔"),
        "Reintentar" to p("Retry", "Réessayer", "Tentar novamente", "Riprova", "Tekrar dene", "إعادة المحاولة", "重试", "دوبارہ کوشش کریں"),

        // === Nombres técnicos estándar (Photoshop / CorelDRAW / CAD Textil) + Crop + Tema + RLE8 ===
        "Bote de Pintura" to p("Paint Bucket", "Pot de peinture", "Balde de tinta", "Secchiello", "Boya Kovası", "دلو الطلاء", "油漆桶", "پینٹ بکٹ"),
        "Reemplazar Color" to p("Replace Color", "Remplacer couleur", "Substituir cor", "Sostituisci colore", "Renk Değiştir", "استبدال اللون", "替换颜色", "رنگ تبدیل کریں"),
        "Refinar Bordes" to p("Edge Refine", "Affiner les bords", "Refinar bordas", "Rifinisci bordi", "Kenar İyileştir", "تحسين الحواف", "优化边缘", "کنارے صاف کریں"),
        "Refinar Bordes (De-jag)" to p("Edge Refine (De-jag)", "Affiner bords (De-jag)", "Refinar bordas (De-jag)", "Rifinisci bordi (De-jag)", "Kenar İyileştir (De-jag)", "تحسين الحواف (إزالة التعرج)", "优化边缘（去锯齿）", "کنارے صاف کریں (دانتے ختم)"),
        "Refinar Bordes · 1:1 Pro" to p("Edge Refine · 1:1 Pro", "Affiner bords · 1:1 Pro", "Refinar bordas · 1:1 Pro", "Rifinisci bordi · 1:1 Pro", "Kenar İyileştir · 1:1 Pro", "تحسين الحواف · 1:1 Pro", "边缘优化 · 1:1 专业版", "کنارے صاف کریں · 1:1 Pro"),
        "Ortogonales H/V" to p("Orthogonal H/V", "Orthogonales H/V", "Ortogonais H/V", "Ortogonali H/V", "Dik Çizgiler Y/D", "متعامدة أفقية/عمودية", "水平/垂直正交", "سیدھی لکیریں H/V"),
        "Alinear Ortogonales (H/V)" to p("Align Orthogonal (H/V)", "Aligner orthogonales (H/V)", "Alinhar ortogonais (H/V)", "Allinea ortogonali (H/V)", "Dik Çizgileri Hizala (Y/D)", "محاذاة الخطوط المتعامدة", "正交对齐（水平/垂直）", "سیدھی لکیریں سیدھ میں کریں (H/V)"),
        "Colisiones 8S" to p("Collision Fix 8S", "Collisions 8S", "Colisões 8S", "Collisioni 8S", "8S Çakışma", "إصلاح التصادم 8S", "8S 碰撞修复", "8S ٹکراؤ کی اصلاح"),
        "Trazado Vectorial" to p("Image Trace", "Vectorisation", "Traçado vetorial", "Ricalco vettoriale", "Vektör İzleme", "التتبع المتجهي", "图像描摹（矢量）", "ویکٹر ٹریس"),
        "Trazado Vectorial (PowerTRACE)" to p("Image Trace (PowerTRACE)", "Vectorisation (PowerTRACE)", "Traçado vetorial (PowerTRACE)", "Ricalco vettoriale (PowerTRACE)", "Vektör İzleme (PowerTRACE)", "التتبع المتجهي (PowerTRACE)", "图像描摹（PowerTRACE）", "ویکٹر ٹریس (PowerTRACE)"),
        "Recortar" to p("Crop", "Recadrer", "Recortar", "Ritaglia", "Kırp", "قص", "裁剪", "کروپ کریں"),
        "Recortar Lienzo (Crop)" to p("Crop Canvas", "Recadrer le canevas", "Recortar tela (Crop)", "Ritaglia tela (Crop)", "Tuvali Kırp (Crop)", "قص اللوحة (Crop)", "裁剪画布", "کینوس کروپ کریں"),
        "Auto-recortar márgenes" to p("Auto-trim margins", "Recadrage auto", "Recortar margens automaticamente", "Ritaglio auto margini", "Kenarları oto-kırp", "قص الهوامش تلقائياً", "自动裁边", "حاشیے خودکار کاٹیں"),
        "Todo" to p("Reset", "Tout", "Tudo", "Tutto", "Sıfırla", "إعادة تعيين", "重置", "ری سیٹ"),
        "Izquierda (X1)" to p("Left (X1)", "Gauche (X1)", "Esquerda (X1)", "Sinistra (X1)", "Sol (X1)", "يسار (X1)", "左边界 (X1)", "بائیں (X1)"),
        "Arriba (Y1)" to p("Top (Y1)", "Haut (Y1)", "Topo (Y1)", "Sopra (Y1)", "Üst (Y1)", "أعلى (Y1)", "上边界 (Y1)", "اوپر (Y1)"),
        "Derecha (X2)" to p("Right (X2)", "Droite (X2)", "Direita (X2)", "Destra (X2)", "Sağ (X2)", "يمين (X2)", "右边界 (X2)", "دائیں (X2)"),
        "Abajo (Y2)" to p("Bottom (Y2)", "Bas (Y2)", "Base (Y2)", "Basso (Y2)", "Alt (Y2)", "أسفل (Y2)", "下边界 (Y2)", "نیچے (Y2)"),
        "Tema" to p("Theme", "Thème", "Tema", "Tema", "Tema", "المظهر", "主题", "تھیم"),
        "Apariencia y Tema" to p("Appearance & Theme", "Apparence et thème", "Aparência e tema", "Aspetto e tema", "Görünüm ve Tema", "المظهر والسمة", "外观与主题", "تھیم اور پس منظر"),
        "TEMA DEL ESTUDIO" to p("STUDIO THEME", "THÈME DU STUDIO", "TEMA DO ESTÚDIO", "TEMA STUDIO", "STÜDYO TEMASI", "سمة الاستوديو", "工作区主题", "اسٹوڈیو تھیم"),
        "FONDO ALREDEDOR DEL LIENZO" to p("CANVAS BACKDROP", "FOND DU CANEVAS", "FUNDO AO REDOR DA TELA", "SFONDO TELA", "TUVAL ARKA PLANI", "خلفية اللوحة", "画布外背景", "کینوس کے گرد پس منظر"),
        "Photon Clásico (Claro)" to p("Photon Classic (Light)", "Photon Classique (Clair)", "Photon Clássico (Claro)", "Photon Classico (Chiaro)", "Photon Klasik (Açık)", "Photon كلاسيكي (فاتح)", "经典浅色", "Photon کلاسک (ہلکا)"),
        "Oscuro Pro (Photoshop)" to p("Dark Pro (Photoshop)", "Sombre Pro (Photoshop)", "Escuro Pro (Photoshop)", "Scuro Pro (Photoshop)", "Koyu Pro (Photoshop)", "داكن احترافي (Photoshop)", "专业深色 (Photoshop)", "ڈارک پرو (Photoshop)"),
        "Medianoche CAD" to p("Midnight CAD", "Minuit CAD", "Meia-noite CAD", "Mezzanotte CAD", "Gece Yarısı CAD", "منتصف الليل CAD", "午夜深蓝 CAD", "مڈنائٹ CAD"),
        "Gris Neutro (Contraste)" to p("Neutral Gray (Contrast)", "Gris neutre (Contraste)", "Cinza neutro (Contraste)", "Grigio neutro (Contrasto)", "Nötr Gri (Kontrast)", "رمادي محايد (تباين)", "中性灰（高对比）", "غیر جانبدار سرمئی (کنٹراسٹ)"),
        "Del tema" to p("Theme", "Thème", "Do tema", "Tema", "Tema", "السمة", "跟随主题", "تھیم کے مطابق"),
        "Gris suave" to p("Soft Gray", "Gris doux", "Cinza suave", "Grigio tenue", "Açık Gri", "رمادي ناعم", "浅灰", "ہلکا سرمئی"),
        "Gris 50%" to p("50% Gray", "Gris 50%", "Cinza 50%", "Grigio 50%", "%50 Gri", "رمادي 50%", "50% 灰", "50% سرمئی"),
        "Carbón" to p("Charcoal", "Charbon", "Carvão", "Carbone", "Kömür", "فحمي", "炭灰", "کوئلہ سرمئی"),
        "Negro puro" to p("Pure Black", "Noir pur", "Preto puro", "Nero puro", "Saf Siyah", "أسود خالص", "纯黑", "خالص کالا"),
        "Azul pizarra" to p("Slate Blue", "Bleu ardoise", "Azul ardósia", "Blu ardesia", "Arduvaz Mavisi", "أزرق داكن", "深石板蓝", "سلیٹ نیلا"),
        "Cuadrícula de Píxeles" to p("Pixel Grid", "Grille de pixels", "Grade de pixels", "Griglia pixel", "Piksel Izgarası", "شبكة البكسل", "像素网格", "پکسل گرڈ"),
        "Líneas entre cada píxel al hacer zoom (como Paint / Photoshop)" to p("Lines between pixels when zoomed in (like Paint / Photoshop)", "Lignes entre pixels au zoom (Paint / Photoshop)", "Linhas entre pixels ao ampliar (Paint / Photoshop)", "Linee tra pixel allo zoom (Paint / Photoshop)", "Yakınlaştırınca piksel çizgileri (Paint / Photoshop)", "خطوط بين كل بكسل عند التكبير (مثل Paint / Photoshop)", "放大时显示像素网格线（类似 MS Paint / Photoshop）", "زوم پر ہر پکسل کے درمیان لکیریں (Paint / Photoshop کی طرح)"),
        "Cuadrícula de mesa CAD" to p("Drafting table grid", "Grille de fond CAD", "Grade da mesa CAD", "Griglia tavolo CAD", "Çizim masası ızgarası", "شبكة خلفية العمل", "工作台背景网格", "CAD میز گرڈ"),
        "Rejilla sutil sobre el fondo fuera del BMP" to p("Subtle background grid outside the BMP", "Grille discrète autour du BMP", "Grade sutil fora do BMP", "Griglia leggera fuori dal BMP", "BMP dışındaki arka plan ızgarası", "شبكة خفيفة خارج حدود BMP", "画布外的辅助背景网格", "BMP کے باہر پس منظر پر ہلکی گرڈ"),
        "Listo" to p("Done", "Terminé", "Pronto", "Fatto", "Bitti", "تم", "完成", "مکمل"),
        "Guardar BMP estándar (8-bit)" to p("Save standard 8-bit BMP", "Enregistrer BMP 8-bit standard", "Salvar BMP 8-bit padrão", "Salva BMP 8-bit standard", "Standart 8-bit BMP kaydet", "حفظ BMP قياسي (8-bit)", "保存标准 8-bit BMP", "معیاری 8-bit BMP محفوظ کریں"),
        "Guardar BMP comprimido (RLE8 sin pérdida)" to p("Save compressed BMP (Lossless RLE8)", "Enregistrer BMP compressé (RLE8 sans perte)", "Salvar BMP comprimido (RLE8 sem perda)", "Salva BMP compresso (RLE8 senza perdita)", "Sıkıştırılmış BMP kaydet (Kayıpsız RLE8)", "حفظ BMP مضغوط (RLE8 بدون فقدان)", "保存无损压缩 BMP (RLE8)", "کمپریسڈ BMP (RLE8، بغیر نقصان) محفوظ کریں"),
        "Calcetín / Jacquard (Agujas × Pasadas)" to p("Sock / Jacquard (Needles × Courses)", "Chaussette / Jacquard (Aiguilles × Rangs)", "Meia / Jacquard (Agulhas × Carreiras)", "Calza / Jacquard (Aghi × Ranghi)", "Çorap / Jakar (İğne × Sıra)", "جوارب / جاكار (إبر × صفوف)", "袜机 / 提花（针数 × 横列）", "جراب / جیکارڈ (سوئیاں × قطاریں)"),
        "ARCHIVO Y PLANTILLAS" to p("FILE & TEMPLATES", "FICHIER ET MODÈLES", "ARQUIVO E MODELOS", "FILE E MODELLI", "DOSYA VE ŞABLONLAR", "الملف والقوالب", "文件与模板", "فائل اور ٹیمپلیٹس"),
        "EDICIÓN Y LIMPIEZA PRO (1:1)" to p("PRO EDITING & 1:1 CLEANUP", "ÉDITION ET NETTOYAGE 1:1", "EDIÇÃO E LIMPEZA 1:1", "MODIFICA E PULIZIA 1:1", "PROFESYONEL DÜZENLEME 1:1", "التحرير والتنظيف الاحترافي 1:1", "专业编辑与 1:1 清理", "پرو ایڈیٹنگ اور 1:1 صفائی"),
        "VISTA, APARIENCIA E IDIOMA" to p("VIEW, APPEARANCE & LANGUAGE", "AFFICHAGE, THÈME ET LANGUE", "EXIBIÇÃO, TEMA E IDIOMA", "VISTA, ASPETTO E LINGUA", "GÖRÜNÜM, TEMA VE DİL", "العرض والمظهر واللغة", "视图、外观与语言", "منظر، تھیم اور زبان"),
        "Inicio · Plantillas (SDI / DIS / PAT)" to p("Home · Templates (SDI / DIS / PAT)", "Accueil · Modèles (SDI / DIS / PAT)", "Início · Modelos (SDI / DIS / PAT)", "Home · Modelli (SDI / DIS / PAT)", "Ana Sayfa · Şablonlar (SDI / DIS / PAT)", "الرئيسية · القوالب (SDI / DIS / PAT)", "主页 · 模板库 (SDI / DIS / PAT)", "ہوم · ٹیمپلیٹس (SDI / DIS / PAT)"),
        "Nuevo Lienzo (Santoni / Calcetín)" to p("New Canvas (Santoni / Sock)", "Nouveau canevas (Santoni / Chaussette)", "Nova tela (Santoni / Meia)", "Nuova tela (Santoni / Calza)", "Yeni Tuval (Santoni / Çorap)", "لوحة جديدة (Santoni / جوارب)", "新建画布（圣东尼 / 袜机）", "نیا کینوس (Santoni / جراب)"),
        "Importar Capa Encima" to p("Import Overlay Layer", "Importer calque par-dessus", "Importar camada por cima", "Importa livello sopra", "Üst Katman İçe Aktar", "استيراد طبقة علوية", "叠加导入图层", "اوپر لیئر درآمد کریں"),
        "Colores en diseño" to p("Colors in design", "Couleurs du dessin", "Cores no desenho", "Colori nel disegno", "Tasarımdaki renkler", "الألوان في التصميم", "设计颜色数", "ڈیزائن میں رنگ"),
        "Máx. por pasada (fila)" to p("Max per course (row)", "Max par rang", "Máx. por carreira", "Max per rango", "Sıra başına maks.", "الأقصى في كل صف", "每横列最多颜色", "فی قطار زیادہ سے زیادہ"),
        "Toca ℹ️ para ver qué hace cada función" to p("Tap ℹ️ to see what each tool does", "Touchez ℹ️ pour voir le rôle de chaque outil", "Toque em ℹ️ para ver cada função", "Tocca ℹ️ per vedere ogni funzione", "Açıklama için ℹ️ simgesine dokunun", "اضغط ℹ️ لمعرفة وظيفة كل أداة", "点击 ℹ️ 查看每项功能说明", "ہر فنکشن کا کام دیکھنے کے لیے ℹ️ پر ٹیپ کریں"),

        // === Curva, Unión y Confirmación de Trazos ===
        "Confirmar" to p("Confirm", "Confirmer", "Confirmar", "Conferma", "Onayla", "تأكيد", "确认", "تصدیق کریں"),
        "Anular" to p("Undo", "Annuler", "Anular", "Annulla", "İptal", "إلغاء", "取消", "منسوخ کریں"),
        "Confirmar unión" to p("Confirm join", "Confirmer jonction", "Confirmar união", "Conferma unione", "Birleştirmeyi onayla", "تأكيد الوصل", "确认连接", "جوڑ کی تصدیق کریں"),
        "Anular unión" to p("Unpin join", "Annuler jonction", "Anular união", "Annulla unione", "Birleştirmeyi iptal et", "إلغاء الوصل", "取消连接", "جوڑ ختم کریں"),
        "Unión fija" to p("Pinned join", "Jonction fixe", "União fixa", "Unione fissa", "Sabit bağlantı", "وصلة مثبتة", "已固定连接", "جوڑ مقفل"),
        "Unión fija · Anular" to p("Pinned join · Unpin", "Jonction fixe · Annuler", "União fixa · Anular", "Unione fissa · Annulla", "Sabit · İptal et", "مثبت · إلغاء", "已固定 · 取消", "جوڑ مقفل · ختم کریں"),
        "¿Fijar este punto de unión?" to p("Pin this join point?", "Fixer ce point de jonction ?", "Fixar este ponto de união?", "Fissare questo punto di unione?", "Bu bağlantı noktası sabitlensin mi?", "هل تريد تثبيت نقطة الوصل؟", "固定此连接点？", "کیا اس جوڑ کو مقفل کریں؟"),
        "Imagen" to p("Image", "Image", "Imagem", "Immagine", "Görüntü", "صورة", "图像", "تصویر"),
        "Punto unido fijo · Ajusta el centro o el otro extremo (o anula unión)" to p(
            "Joined point pinned · Adjust the curve center or other end (or unpin)",
            "Point joint fixé · Ajustez le centre ou l'autre extrémité (ou annulez la jonction)",
            "Ponto unido fixo · Ajuste o centro ou a outra ponta (ou anule a união)",
            "Punto unito fisso · Regola il centro o l'altro estremo (o annulla l'unione)",
            "Bağlantı noktası sabit · Ortayı veya diğer ucu ayarlayın (veya iptal edin)",
            "نقطة الوصل مثبتة · عدّل المركز أو الطرف الآخر (أو ألغِ الوصل)",
            "连接点已固定 · 调整中点或另一端（或取消连接）", "جوڑ مقفل ہے · درمیانی نقطہ یا دوسرا سرا ایڈجسٹ کریں (یا جوڑ ختم کریں)",
        ),
        "Punto unido fijo · Arrastra los nodos libres o anula la unión" to p(
            "Joined point pinned · Drag the free handles or unpin join",
            "Point joint fixé · Déplacez les poignées libres ou annulez la jonction",
            "Ponto unido fixo · Arraste os nós livres ou anule a união",
            "Punto unito fisso · Trascina i nodi liberi o annulla l'unione",
            "Bağlantı noktası sabit · Serbest noktaları sürükleyin veya iptal edin",
            "نقطة الوصل مثبتة · اسحب النقاط الحرة أو ألغِ الوصل",
            "连接点已固定 · 拖动自由节点或取消连接", "جوڑ مقفل ہے · آزاد نقاط کھینچیں یا جوڑ ختم کریں",
        ),
        "Unión detectada · Confirma o anula la unión" to p(
            "Join detected · Confirm or cancel join",
            "Jonction détectée · Confirmez ou annulez",
            "União detectada · Confirme ou anule",
            "Unione rilevata · Conferma o annulla",
            "Birleşme algılandı · Onaylayın veya iptal edin",
            "تم اكتشاف وصل · أكّد أو ألغِ الوصل",
            "检测到连接点 · 请确认或取消", "جوڑ مل گیا · تصدیق یا منسوخ کریں",
        ),
        "Unión confirmada · Punto fijo, ajusta el resto de la curva" to p(
            "Join confirmed · Point pinned, adjust the rest of the curve",
            "Jonction confirmée · Point fixé, ajustez le reste de la courbe",
            "União confirmada · Ponto fixo, ajuste o resto da curva",
            "Unione confermata · Punto fisso, regola il resto della curva",
            "Birleşme onaylandı · Nokta sabit, eğrinin kalanını ayarlayın",
            "تم تأكيد الوصل · النقطة مثبتة، عدّل بقية المنحنى",
            "连接已确认 · 节点已固定，可继续调整曲线", "جوڑ کی تصدیق ہو گئی · نقطہ مقفل ہے، باقی کرو ایڈجسٹ کریں",
        ),
        "Unión anulada · Punto libre" to p(
            "Join cancelled · Point is free",
            "Jonction annulée · Point libre",
            "União anulada · Ponto livre",
            "Unione annullata · Punto libero",
            "Birleşme iptal edildi · Nokta serbest",
            "تم إلغاء الوصل · النقطة حرة",
            "已取消连接 · 节点已解锁", "جوڑ ختم ہو گیا · نقطہ آزاد ہے",
        ),
        "Trazo confirmado · Dibuja el siguiente" to p(
            "Stroke confirmed · Draw the next one",
            "Tracé confirmé · Dessinez le suivant",
            "Traço confirmado · Desenhe o próximo",
            "Tratto confermato · Disegna il successivo",
            "Çizim onaylandı · Sonrakini çizin",
            "تم تأكيد الرسم · ارسم التالي",
            "线条已确认 · 可绘制下一条", "اسٹروک مکمل · اگلا بنائیں",
        ),

        // === Barra de Selección de Área, Opciones de Color, Contorno y Patterns ===
        "CORTE (transp.)" to p("CUT (transp.)", "COUPER (transp.)", "CORTAR (transp.)", "TAGLIA (trasp.)", "KES (şeffaf)", "قص (شفاف)", "剪切（透明）", "کٹ (شفاف)"),
        "COPIA (mantiene)" to p("COPY (keeps)", "COPIER (garde)", "COPIAR (mantém)", "COPIA (mantiene)", "KOPYALA (korur)", "نسخ (يبقي الأصل)", "复制（保留原图）", "کاپی (اصل محفوظ)"),
        "Espejo H" to p("Flip H", "Miroir H", "Espelho H", "Specchio O", "Yatay Ayna", "قلب أفقي", "水平翻转", "افقی عکس"),
        "Espejo V" to p("Flip V", "Miroir V", "Espelho V", "Specchio V", "Dikey Ayna", "قلب عمودي", "垂直翻转", "عمودی عکس"),
        "Rotar 90°" to p("Rotate 90°", "Pivoter 90°", "Girar 90°", "Ruota 90°", "90° Döndür", "تدوير 90°", "旋转 90°", "90° گھمائیں"),
        "Quitar" to p("Clear", "Retirer", "Limpar", "Rimuovi", "Kaldır", "مسح", "清除", "صاف کریں"),
        "Arrastra en el lienzo o pulsa Área entera" to p("Drag on canvas or tap Full area", "Glissez sur le canevas ou touchez Zone totale", "Arraste na tela ou toque em Área total", "Trascina sulla tela o tocca Area intera", "Tuvalde sürükleyin veya Tüm alan'a dokunun", "اسحب على اللوحة أو اضغط كل المساحة", "在画布上拖动或点击全选区域", "کینوس پر کھینچیں یا پورا ایریا دبائیں"),
        "VISIBLE:" to p("VISIBLE:", "VISIBLE :", "VISÍVEL:", "VISIBILE:", "GÖRÜNÜR:", "مرئي:", "可见：", "مرئی:"),
        "Solo" to p("Only", "Seul", "Só", "Solo", "Sadece", "فقط", "仅", "صرف"),
        "Der" to p("Rgt", "Dr", "Dir", "Dx", "Sağ", "يمين", "右", "دائیں"),
        "Abj" to p("Bot", "Bas", "Inf", "Giù", "Alt", "أسفل", "底", "نیچے"),
        "LUPA" to p("LOUPE", "LOUPE", "LUPA", "LENTE", "BÜYÜTEÇ", "عدسة", "放大镜", "لوپ"),
        "ALINEACIÓN PX" to p("PIXEL ALIGN", "ALIGNEMENT PX", "ALINHAMENTO PX", "ALLINEAMENTO PX", "PİKSEL HİZALA", "محاذاة البكسل", "像素对齐", "پکسل سیدھ"),
        "Aguja" to p("Needle", "Aiguille", "Agulha", "Ago", "İğne", "إبرة", "针", "سوئی"),
        "Pasada" to p("Course", "Rang", "Carreira", "Rango", "Sıra", "صف", "横列", "قطار"),
        "ESTADO: PROTEGIDO" to p("STATUS: PROTECTED", "ÉTAT : PROTÉGÉ", "STATUS: PROTEGIDO", "STATO: PROTETTO", "DURUM: KORUMALI", "الحالة: محمي", "状态：已保护", "حالت: محفوظ"),
        "ESTADO: EDITABLE" to p("STATUS: EDITABLE", "ÉTAT : MODIFIABLE", "STATUS: EDITÁVEL", "STATO: MODIFICABILE", "DURUM: DÜZENLENEBİLİR", "الحالة: قابل للتعديل", "状态：可编辑", "حالت: قابلِ تدوین"),
        "Paleta TOP2" to p("TOP2 Palette", "Palette TOP2", "Paleta TOP2", "Tavolozza TOP2", "TOP2 Paleti", "لوحة TOP2", "TOP2 调色板", "TOP2 پیلیٹ"),
        "Paleta EVO" to p("EVO Palette", "Palette EVO", "Paleta EVO", "Tavolozza EVO", "EVO Paleti", "لوحة EVO", "EVO 调色板", "EVO پیلیٹ"),
        "Quitar protección a este color" to p("Unprotect this color", "Retirer la protection de cette couleur", "Desproteger esta cor", "Sblocca questo colore", "Bu rengin korumasını kaldır", "إلغاء حماية هذا اللون", "取消保护此颜色", "اس رنگ کا تحفظ ختم کریں"),
        "Proteger este color" to p("Protect this color", "Protéger cette couleur", "Proteger esta cor", "Proteggi questo colore", "Bu rengi koru", "حماية هذا اللون", "保护此颜色", "اس رنگ کو محفوظ کریں"),
        "Proteger TODO menos este color" to p("Protect ALL except this color", "Protéger TOUT sauf cette couleur", "Proteger TUDO menos esta cor", "Proteggi TUTTO tranne questo", "Bu hariç TÜMÜNÜ koru", "حماية الكل ما عدا هذا اللون", "保护除此颜色外的所有颜色", "اس رنگ کے سوا سب محفوظ کریں"),
        "Contorno de este color…" to p("Contour this color…", "Contour de cette couleur…", "Contorno desta cor…", "Contorno di questo colore…", "Bu rengin konturu…", "رسم حدود هذا اللون…", "为此颜色描边…", "اس رنگ کا خاکہ بنائیں…"),
        "Usar como Color 2 (secundario / pattern)" to p("Use as Color 2 (secondary / pattern)", "Utiliser en Couleur 2 (motif)", "Usar como Cor 2 (secundária / padrão)", "Usa come Colore 2 (secondario / motivo)", "Renk 2 olarak kullan (desen)", "استخدام كلون ثانٍ (للنمط)", "设为颜色 2（辅助/花型）", "رنگ 2 کے طور پر استعمال کریں (ثانوی / پیٹرن)"),
        "Bloquear / desbloquear objetos de este color" to p("Lock / unlock objects of this color", "Verrouiller / déverrouiller les objets", "Bloquear / desbloquear objetos desta cor", "Blocca / sblocca oggetti di questo colore", "Bu renkteki nesneleri kilitle / aç", "قفل / فتح عناصر هذا اللون", "锁定/解锁此颜色对象", "اس رنگ کے آبجیکٹس مقفل / غیر مقفل کریں"),
        "Dimensiones" to p("Dimensions", "Dimensions", "Dimensões", "Dimensioni", "Boyutlar", "الأبعاد", "尺寸", "سائز"),
        "Guardar imagen en Patterns" to p("Save image to Patterns", "Enregistrer dans Motifs", "Salvar imagem em Padrões", "Salva immagine nei Motivi", "Desenlere kaydet", "حفظ الصورة في الأنماط", "保存图像到花型库", "تصویر پیٹرنز میں محفوظ کریں"),
        "Nombre del pattern" to p("Pattern name", "Nom du motif", "Nome do padrão", "Nome del motivo", "Desen adı", "اسم النمط", "花型名称", "پیٹرن کا نام"),
        "Ancho (2-128)" to p("Width (2-128)", "Largeur (2-128)", "Largura (2-128)", "Larghezza (2-128)", "Genişlik (2-128)", "العرض (2-128)", "宽度 (2-128)", "چوڑائی (2-128)"),
        "Alto (2-128)" to p("Height (2-128)", "Hauteur (2-128)", "Altura (2-128)", "Altezza (2-128)", "Yükseklik (2-128)", "الارتفاع (2-128)", "高度 (2-128)", "اونچائی (2-128)"),
        "Se guardará en el contenedor existente" to p("Will save in existing folder", "Sera enregistré dans le dossier existant", "Será salvo na pasta existente", "Verrà salvato nella cartella esistente", "Mevcut klasöre kaydedilecek", "سيتم الحفظ في المجلد الحالي", "将保存到现有文件夹", "موجودہ فولڈر میں محفوظ ہوگا"),
        "Se creará un contenedor nuevo" to p("Will create new folder", "Un nouveau dossier sera créé", "Será criada uma nova pasta", "Verrà creata una nuova cartella", "Yeni klasör oluşturulacak", "سيتم إنشاء مجلد جديد", "将创建新文件夹", "نیا فولڈر بنے گا"),
        "Guardar en Patterns" to p("Save to Patterns", "Enregistrer dans Motifs", "Salvar em Padrões", "Salva nei Motivi", "Desenlere Kaydet", "حفظ في الأنماط", "保存到花型库", "پیٹرنز میں محفوظ کریں"),
        "Contorno de" to p("Contour of", "Contour de", "Contorno de", "Contorno di", "Konturu:", "حدود:", "描边对象：", "اس کا خاکہ:"),
        "Se pinta su borde con el color de contorno, encima de los colores vecinos que no estén protegidos" to p(
            "Its edge is painted with the contour color, over neighboring colors that are not protected",
            "Son bord est peint avec la couleur de contour, par-dessus les couleurs voisines non protégées",
            "Sua borda é pintada com a cor de contorno, sobre as cores vizinhas que não estejam protegidas",
            "Il suo bordo viene dipinto con il colore di contorno, sopra i colori vicini non protetti",
            "Kenarı, korumalı olmayan komşu renklerin üzerine kontur rengiyle boyanır",
            "يُطلى حده بلون الحد فوق الألوان المجاورة غير المحمية",
            "边缘将用描边颜色覆盖未受保护的相邻颜色", "اس کا کنارہ خاکے کے رنگ سے ان پڑوسی رنگوں پر بنتا ہے جو محفوظ نہیں",
        ),
        "Elige aquí el color con el que se pintará el borde. Debe ser diferente del color objetivo (el que lleva el marco rojo)." to p(
            "Pick here the color the edge will be painted with. It must be different from the target color (the one with the red frame).",
            "Choisissez ici la couleur avec laquelle le bord sera peint. Elle doit être différente de la couleur cible (celle avec le cadre rouge).",
            "Escolha aqui a cor com que a borda será pintada. Deve ser diferente da cor alvo (a que tem a moldura vermelha).",
            "Scegli qui il colore con cui verrà dipinto il bordo. Deve essere diverso dal colore obiettivo (quello con la cornice rossa).",
            "Kenarın boyanacağı rengi buradan seçin. Hedef renkten (kırmızı çerçeveli olan) farklı olmalıdır.",
            "اختر هنا اللون الذي سيُطلى به الحد. يجب أن يكون مختلفاً عن اللون المستهدف (صاحب الإطار الأحمر).",
            "在此选择边缘要涂的颜色。必须与目标颜色（带红框的那个）不同。", "یہاں وہ رنگ منتخب کریں جس سے کنارہ بنے گا۔ یہ ہدف رنگ سے مختلف ہونا چاہیے (جس پر سرخ فریم ہے)۔",
        ),
        "COLORES AFECTADOS" to p("AFFECTED COLORS", "COULEURS AFFECTÉES", "CORES AFETADAS", "COLORI INTERESSATI", "ETKİLENEN RENKLER", "الألوان المتأثرة", "受影响的颜色", "متاثرہ رنگ"),
        "Si un color vecino no debe cambiar, toca «Proteger» junto a su nombre y el contorno lo saltará. Revisa el resultado en la vista previa de arriba (admite zoom)." to p(
            "If a neighboring color must not change, tap 'Protect' next to its name and the contour will skip it. Check the result in the preview above (zoom supported).",
            "Si une couleur voisine ne doit pas changer, touchez « Protéger » à côté de son nom : le contour la sautera. Vérifiez le résultat dans l'aperçu ci-dessus (zoom possible).",
            "Se uma cor vizinha não deve mudar, toque em «Proteger» ao lado do nome dela e o contorno a pulará. Confira o resultado na prévia acima (com zoom).",
            "Se un colore vicino non deve cambiare, tocca «Proteggi» accanto al suo nome e il contorno lo salterà. Controlla il risultato nell'anteprima sopra (con zoom).",
            "Komşu bir rengin değişmemesi gerekiyorsa, adının yanındaki 'Koru'ya dokunun; kontur onu atlar. Sonucu üstteki önizlemede kontrol edin (yakınlaştırma desteklenir).",
            "إذا كان يجب ألا يتغير لون مجاور، اضغط «حماية» بجانب اسمه وسيتخطاه الحد. راجع النتيجة في المعاينة أعلاه (تدعم التكبير).",
            "如果某个相邻颜色不能更改，请点击其名称旁边的“保护”，描边将跳过它。请在上方预览中查看结果（支持缩放）。", "اگر کوئی پڑوسی رنگ نہیں بدلنا چاہیے تو اس کے نام کے ساتھ «محفوظ کریں» دبائیں، خاکہ اسے چھوڑ دے گا۔ نتیجہ اوپر والے پریویو میں دیکھیں (زوم ممکن ہے)۔",
        ),
        "Este color no toca a ningún otro color en el BMP (sin vecinos)." to p(
            "This color does not touch any other color in the BMP (no neighbors).",
            "Cette couleur ne touche aucune autre couleur dans le BMP.",
            "Esta cor não toca nenhuma outra cor no BMP.",
            "Questo colore non tocca nessun altro colore nel BMP.",
            "Bu renk BMP içinde başka hiçbir renge dokunmuyor.",
            "هذا اللون لا يلامس أي لون آخر في ملف BMP.",
            "此颜色在 BMP 中未接触任何其他颜色。", "یہ رنگ BMP میں کسی اور رنگ کو نہیں چھوتا (کوئی پڑوسی نہیں)۔",
        ),
        "Col 1" to p("Col 1", "Coul 1", "Cor 1", "Col 1", "Renk 1", "لون 1", "色 1", "رنگ 1"),
        "Col 2" to p("Col 2", "Coul 2", "Cor 2", "Col 2", "Renk 2", "لون 2", "色 2", "رنگ 2"),
        "Color 1" to p("Color 1", "Couleur 1", "Cor 1", "Colore 1", "Renk 1", "اللون 1", "颜色 1", "رنگ 1"),
        "Color 2" to p("Color 2", "Couleur 2", "Cor 2", "Colore 2", "Renk 2", "اللون 2", "颜色 2", "رنگ 2"),
        "Intercambiar colores" to p("Swap colors", "Échanger les couleurs", "Inverter cores", "Scambia colori", "Renkleri değiştir", "تبديل الألوان", "交换颜色", "رنگ آپس میں بدلیں"),
        "Aplicar todo" to p("Flatten all", "Tout fusionner", "Aplicar tudo", "Applica tutto", "Tümünü uygula", "دمج الكل", "全部合并", "سب ملا دیں (فلیٹن)"),
        "Desbloquear" to p("Unlock", "Déverrouiller", "Desbloquear", "Sblocca", "Kilidi aç", "إلغاء القفل", "解锁", "غیر مقفل کریں"),
        "Color 2 transparente" to p("Transparent Color 2", "Couleur 2 transparente", "Cor 2 transparente", "Colore 2 trasparente", "Renk 2 şeffaf", "اللون 2 شفاف", "颜色 2 透明", "رنگ 2 شفاف"),
        "Usar color guardado" to p("Use saved color", "Utiliser la couleur enregistrée", "Usar cor salva", "Usa colore salvato", "Kayıtlı rengi kullan", "استخدام اللون المحفوظ", "使用已存颜色", "محفوظ رنگ استعمال کریں"),
        "CARPETAS" to p("FOLDERS", "DOSSIERS", "PASTAS", "CARTELLE", "KLASÖRLER", "المجلدات", "文件夹", "فولڈرز"),
        "Nuevo contenedor" to p("New folder", "Nouveau dossier", "Nova pasta", "Nuova cartella", "Yeni klasör", "مجلد جديد", "新建文件夹", "نیا فولڈر"),
        "Ancho" to p("Width", "Largeur", "Largura", "Larghezza", "Genişlik", "العرض", "宽度", "چوڑائی"),
        "Alto" to p("Height", "Hauteur", "Altura", "Altezza", "Yükseklik", "الارتفاع", "高度", "اونچائی"),
        "Nombre (opcional, ej. Jacquard 10×14)" to p("Name (optional, e.g. Jacquard 10×14)", "Nom (optionnel, ex. Jacquard 10×14)", "Nome (opcional, ex. Jacquard 10×14)", "Nome (opzionale, es. Jacquard 10×14)", "Ad (isteğe bağlı, örn. Jakar 10×14)", "الاسم (اختياري، مثل جاكار 10×14)", "名称（可选，如提花 10×14）", "نام (اختیاری، مثلاً Jacquard 10×14)"),
        "Crear carpeta" to p("Create folder", "Créer dossier", "Criar pasta", "Crea cartella", "Klasör oluştur", "إنشاء مجلد", "创建文件夹", "فولڈر بنائیں"),
        "Carpeta" to p("Folder", "Dossier", "Pasta", "Cartella", "Klasör", "مجلد", "文件夹", "فولڈر"),
        "Nueva puntada" to p("New stitch", "Nouveau point", "Novo ponto", "Nuovo punto", "Yeni ilmek", "غرزة جديدة", "新建组织", "نئی سلائی"),
        "Detallada" to p("List", "Liste", "Detalhada", "Dettagliata", "Liste", "قائمة", "列表", "فہرست"),
        "Íconos" to p("Icons", "Icônes", "Ícones", "Icone", "Simgeler", "أيقونات", "图标", "آئیکنز"),
        "Carpeta vacía" to p("Empty folder", "Dossier vide", "Pasta vazia", "Cartella vuota", "Boş klasör", "مجلد فارغ", "空文件夹", "خالی فولڈر"),
        "Toca «Nueva puntada» para diseñar un pattern o mantén presionada 2s una imagen importada para guardarla aquí." to p(
            "Tap 'New stitch' to draw a pattern, or hold an imported image for 2s to save it here.",
            "Touchez « Nouveau point » pour créer un motif, ou maintenez une image importée 2 s pour l'enregistrer ici.",
            "Toque em 'Novo ponto' para criar um padrão ou segure 2s uma imagem importada.",
            "Tocca 'Nuovo punto' per creare un motivo o tieni premuta 2s un'immagine importata.",
            "İlmek çizmek için 'Yeni ilmek'e dokunun veya içe aktarılan bir görseli buraya kaydetmek için 2 sn basılı tutun.",
            "اضغط «غرزة جديدة» لرسم نمط أو اضغط مطولاً ثانيتين على صورة مستوردة لحفظها هنا.",
            "点击“新建组织”绘制花型，或长按导入的图片 2 秒保存到此处。", "پیٹرن بنانے کے لیے «نئی سلائی» دبائیں یا درآمد شدہ تصویر کو یہاں محفوظ کرنے کے لیے 2 سیکنڈ دبا کر رکھیں۔",
        ),
        "PUNTADA" to p("STITCH", "POINT", "PONTO", "PUNTO", "İLMEK", "الغرزة", "组织", "سلائی"),
        "ACCIONES" to p("ACTIONS", "ACTIONS", "AÇÕES", "AZIONI", "İŞLEMLER", "الإجراءات", "操作", "اقدامات"),
        "Usar Color Sólido" to p("Use Solid Color", "Utiliser la couleur unie", "Usar cor sólida", "Usa colore pieno", "Düz Renk Kullan", "استخدام لون مصمت", "使用纯色", "ٹھوس رنگ استعمال کریں"),
        "Editor de Puntada" to p("Stitch Editor", "Éditeur de point", "Editor de ponto", "Editor punto", "İlmek Düzenleyici", "محرر الغرزة", "组织编辑器", "سلائی ایڈیٹر"),
        "Arrastra para trazar un cuadro" to p("Drag to draw a rectangle", "Glissez pour tracer un rectangle", "Arraste para desenhar um retângulo", "Trascina per disegnare un rettangolo", "Dikdörtgen çizmek için sürükleyin", "اسحب لرسم مستطيل", "拖动绘制矩形", "مستطیل بنانے کے لیے کھینچیں"),
        "Toca o desliza para pintar" to p("Tap or drag to paint", "Touchez ou glissez pour peindre", "Toque ou arraste para pintar", "Tocca o trascina per dipingere", "Boyamak için dokunun veya sürükleyin", "اضغط أو اسحب للتلوين", "点击或滑动绘制", "بنائیں کے لیے ٹیپ یا سلائیڈ کریں"),
        "Nombre de la puntada" to p("Stitch name", "Nom du point", "Nome do ponto", "Nome del punto", "İlmek adı", "اسم الغرزة", "组织名称", "سلائی کا نام"),
        "Extender cuadro:" to p("Extend rect:", "Étendre le rectangle :", "Estender:", "Estendi:", "Uzat:", "تمديد:", "延伸矩形：", "مستطیل پھیلائیں:"),
        "Invertir" to p("Invert", "Inverser", "Inverter", "Inverti", "Ters Çevir", "عكس", "反转", "الٹیں"),
        "Limpiar" to p("Clear", "Effacer", "Limpar", "Pulisci", "Temizle", "مسح", "清空", "صاف کریں"),
        "Llenar" to p("Fill", "Remplir", "Preencher", "Riempi", "Doldur", "تعبئة", "填满", "بھریں"),
        "Guardar Puntada" to p("Save Stitch", "Enregistrer point", "Salvar ponto", "Salva punto", "İlmeği Kaydet", "حفظ الغرزة", "保存组织", "سلائی محفوظ کریں"),
        "O ajusta grupos/limpieza abajo y usa «Usar como lienzo» para guardar una copia reconvertida." to p(
            "Or adjust color groups/cleanup below and tap 'Use as canvas' for a converted copy.",
            "Ou ajustez les couleurs/nettoyage ci-dessous puis touchez « Utiliser comme canevas ».",
            "Ou ajuste grupos/limpeza abaixo e toque em 'Usar como tela' para salvar reconvertido.",
            "Oppure regola gruppi/pulizia sotto e tocca 'Usa come tela' per una copia convertita.",
            "Veya aşağıdan renk/temizlik ayarı yapıp 'Tuval olarak kullan'a dokunun.",
            "أو عدّل مجموعات الألوان بالأسفل واضغط «استخدام كلوحة» لحفظ نسخة محوّلة.",
            "或在下方调整颜色分组/清理后点击“设为画布”生成转换副本。", "یا نیچے رنگ گروپس/صفائی ایڈجسٹ کریں اور تبدیل شدہ کاپی محفوظ کرنے کے لیے «کینوس کے طور پر استعمال کریں» دبائیں۔",
        ),
        "Las motas absorben solo píxeles aislados; la textura (canalé, malla, puntillismo) no se toca." to p(
            "Despeckle removes isolated pixels only; knit textures (rib, mesh, dots) stay intact.",
            "Supprime uniquement les pixels isolés ; la texture (côtes, maille) reste intacte.",
            "Remove apenas pixels isolados; a textura (ribana, malha) permanece intacta.",
            "Rimuove solo pixel isolati; la texture (costine, rete) resta intatta.",
            "Yalnızca izole pikselleri temizler; doku (ribana, file, benek) bozulmaz.",
            "يزيل البكسلات المعزولة فقط؛ وتبقى النقوش والنسيج سليمة.",
            "仅清除孤立杂点，保留罗纹、网眼等针织纹理。", "دھبے صرف الگ تھلگ پکسلز ہٹاتے ہیں؛ بنائی کی بناوٹ (رب، جالی، نقطے) نہیں چھوئی جاتی۔",
        ),
        "GRUPOS DE COLOR" to p("COLOR GROUPS", "GROUPES DE COULEURS", "GRUPOS DE CORES", "GRUPPI DI COLORI", "RENK GRUPLARI", "مجموعات الألوان", "颜色分组", "رنگ گروپس"),
        "Marca la casilla de 2 o más grupos parecidos y únelos en uno solo; toca el color Photon para cambiar su índice destino." to p(
            "Check 2+ similar groups to merge them; tap the Photon swatch to change its target index.",
            "Cochez 2+ groupes similaires pour les fusionner ; touchez la couleur Photon pour changer son index.",
            "Marque 2+ grupos parecidos para unir; toque na cor Photon para mudar o índice.",
            "Seleziona 2+ gruppi simili per unirli; tocca il colore Photon per cambiare indice.",
            "Birleştirmek için 2+ benzer grubu seçin; hedef indeksi değiştirmek için Photon rengine dokunun.",
            "حدد مجموعتين أو أكثر لدمجها؛ اضغط لون Photon لتغيير رقمه.",
            "勾选 2 个以上相近分组即可合并；点击 Photon 色块更改目标色号。", "2 یا زیادہ ملتے جلتے گروپس منتخب کر کے ایک میں ضم کریں؛ ہدف انڈیکس بدلنے کے لیے Photon رنگ پر ٹیپ کریں۔",
        ),
        "del área" to p("of area", "de la zone", "da área", "dell'area", "alanın", "من المساحة", "面积", "ایریا کا"),
        "COLORES DETECTADOS" to p("DETECTED COLORS", "COULEURS DÉTECTÉES", "CORES DETECTADAS", "COLORI RILEVATI", "ALGILANAN RENKLER", "الألوان المكتشفة", "检测到的颜色", "ملے ہوئے رنگ"),
        "Toca para cambiar color o hacer transparente" to p("Tap to remap color or make transparent", "Touchez pour changer ou rendre transparent", "Toque para trocar cor ou deixar transparente", "Tocca per cambiare colore o rendere trasparente", "Rengi değiştirmek veya şeffaf yapmak için dokunun", "اضغط لتغيير اللون أو جعله شفافاً", "点击更改颜色或设为透明", "رنگ بدلنے یا شفاف کرنے کے لیے ٹیپ کریں"),
        "Transparente" to p("Transparent", "Transparent", "Transparente", "Trasparente", "Şeffaf", "شفاف", "透明", "شفاف"),
        "doble toque = restablecer" to p("double tap = reset", "double appui = réinitialiser", "toque duplo = redefinir", "doppio tocco = ripristina", "çift dokunuş = sıfırla", "نقر مزدوج = إعادة ضبط", "双击重置", "ڈبل ٹیپ = ری سیٹ"),
        "pellizca para zoom · doble toque = restablecer" to p("pinch to zoom · double tap = reset", "pincez pour zoomer · double appui = réinitialiser", "pinça para zoom · toque duplo = redefinir", "pizzica per zoom · doppio tocco = ripristina", "yakınlaştır · çift dokunuş = sıfırla", "قرّب بالإصبعين · نقر مزدوج = إعادة ضبط", "双指缩放 · 双击重置", "زوم کے لیے چٹکی بھریں · ڈبل ٹیپ = ری سیٹ"),
        "Descargando…" to p("Downloading…", "Téléchargement…", "Baixando…", "Scaricamento…", "İndiriliyor…", "جارٍ التنزيل…", "正在下载…", "ڈاؤن لوڈ ہو رہا ہے…"),

        // === Menú del Estudio (títulos, info ℹ️ y enlace PC) ===
        "Abrir BMP / Imagen" to p("Open BMP / Image", "Ouvrir BMP / Image", "Abrir BMP / Imagem", "Apri BMP / Immagine", "BMP / Görüntü Aç", "فتح BMP / صورة", "打开 BMP / 图片", "BMP / تصویر کھولیں"),
        "Guardar / Exportar BMP (Estándar o RLE8)" to p("Save / Export BMP (Standard or RLE8)", "Enregistrer / Exporter BMP (Standard ou RLE8)", "Salvar / Exportar BMP (Padrão ou RLE8)", "Salva / Esporta BMP (Standard o RLE8)", "BMP Kaydet / Dışa Aktar (Standart / RLE8)", "حفظ / تصدير BMP (قياسي أو RLE8)", "保存/导出 BMP（标准或 RLE8）", "BMP محفوظ / برآمد کریں (معیاری یا RLE8)"),
        "Buscar actualizaciones" to p("Check for updates", "Rechercher des mises à jour", "Buscar atualizações", "Cerca aggiornamenti", "Güncellemeleri kontrol et", "البحث عن تحديثات", "检查更新", "اپ ڈیٹس چیک کریں"),
        "Enviar versión PC (Windows .exe)" to p("Send PC version (Windows .exe)", "Envoyer la version PC (Windows .exe)", "Enviar versão PC (Windows .exe)", "Invia versione PC (Windows .exe)", "PC sürümünü gönder (Windows .exe)", "إرسال نسخة الكمبيوتر (Windows .exe)", "发送电脑版下载链接 (Windows .exe)", "PC ورژن بھیجیں (Windows .exe)"),
        "Descarga Photon BMP para PC (Windows .exe instalable)" to p("Download Photon BMP for PC (installable Windows .exe)", "Télécharger Photon BMP pour PC (Windows .exe installable)", "Baixe o Photon BMP para PC (Windows .exe instalável)", "Scarica Photon BMP per PC (Windows .exe installabile)", "PC için Photon BMP indir (kurulabilir Windows .exe)", "حمّل Photon BMP للكمبيوتر (Windows .exe قابل للتثبيت)", "下载 Photon BMP 电脑版（Windows .exe 可安装版）", "PC کے لیے Photon BMP ڈاؤن لوڈ کریں (قابلِ تنصیب Windows .exe)"),
        "Todas las versiones" to p("All releases", "Toutes les versions", "Todas as versões", "Tutte le versioni", "Tüm sürümler", "جميع الإصدارات", "所有版本", "تمام ورژنز"),
        "Te envía por WhatsApp, correo o portapapeles el enlace directo para descargar Photon BMP en tu computadora Windows." to p(
            "Send yourself the direct link to download Photon BMP for your Windows PC via WhatsApp, email, or clipboard.",
            "Partagez le lien direct de téléchargement de la version Windows PC (.exe) par WhatsApp, e-mail ou presse-papiers.",
            "Envia para você, por WhatsApp, e-mail ou área de transferência, o link direto para baixar o Photon BMP no seu computador Windows.",
            "Invia a te stesso il link diretto per scaricare la versione Windows PC (.exe) via WhatsApp, email o appunti.",
            "Windows PC (.exe) sürümünün doğrudan indirme bağlantısını WhatsApp, e-posta veya panoya gönderin.",
            "أرسل لنفسك الرابط المباشر لتنزيل نسخة Windows PC (.exe) عبر واتساب أو البريد أو الحافظة.",
            "通过 WhatsApp、邮件或剪贴板将 Windows 电脑版 (.exe) 直链发送给自己。", "Photon BMP کو Windows کمپیوٹر پر ڈاؤن لوڈ کرنے کا براہِ راست لنک WhatsApp، ای میل یا کلپ بورڈ سے خود کو بھیجیں۔",
        ),
        "Abre el catálogo visual conectado a GitHub donde se ven tus fotos asociadas a cada BMP." to p(
            "Opens the visual GitHub catalog showing your preview photos linked to each .bmp file.",
            "Ouvre le catalogue visuel GitHub affichant les photos associées à chaque fichier .bmp.",
            "Abre o catálogo visual do GitHub com as fotos associadas a cada arquivo .bmp.",
            "Apre il catalogo visivo GitHub con le foto associate a ogni file .bmp.",
            "Her .bmp dosyasına bağlı önizleme fotoğraflarını gösteren GitHub kataloğunu açar.",
            "يفتح الكتالوج المرئي المرتبط بـ GitHub مع عرض صور المعاينة المرتبطة بكل ملف BMP.",
            "打开连接 GitHub 的可视化模板库，浏览每个 BMP 关联的实拍图。", "GitHub سے جڑا بصری کیٹلاگ کھولتا ہے جہاں ہر BMP سے منسلک آپ کی تصاویر نظر آتی ہیں۔",
        ),
        "Crea un BMP indexado desde cero eligiendo agujas × pasadas (1440×4360, 168×220 calcetín, etc.)." to p(
            "Creates an indexed BMP from scratch choosing needles × courses (1440×4360, 168×220 sock, etc.).",
            "Crée un BMP indexé en choisissant aiguilles × rangs (1440×4360, 168×220 chaussette, etc.).",
            "Cria um BMP indexado do zero escolhendo agulhas × carreiras (1440×4360, 168×220 meia, etc.).",
            "Crea un BMP indicizzato scegliendo aghi × ranghi (1440×4360, 168×220 calza, ecc.).",
            "İğne × sıra seçerek sıfırdan indeksli BMP oluşturur (1440×4360, 168×220 çorap vb.).",
            "ينشئ ملف BMP مفهرس من الصفر باختيار الإبر × الصفوف (1440×4360، جوارب 168×220 وغيرها).",
            "从零创建索引 BMP，可选针数×横列（1440×4360、168×220 袜机等）。", "سوئیاں × قطاریں منتخب کر کے شروع سے انڈیکسڈ BMP بناتا ہے (1440×4360، 168×220 جراب وغیرہ)۔",
        ),
        "Abre cualquier BMP 8-bit sin pérdida (estándar o comprimido RLE8) o convierte PNG/JPG a paleta Photon." to p(
            "Opens any lossless 8-bit BMP (standard or RLE8 compressed) or converts PNG/JPG to Photon palette.",
            "Ouvre tout BMP 8-bit sans perte (standard ou RLE8) ou convertit PNG/JPG vers la palette Photon.",
            "Abre qualquer BMP 8-bit sem perda (padrão ou RLE8) ou converte PNG/JPG para a paleta Photon.",
            "Apre qualsiasi BMP 8-bit (standard o RLE8) o converte PNG/JPG nella tavolozza Photon.",
            "Herhangi bir 8-bit BMP (standart veya RLE8) açar ya da PNG/JPG'yi Photon paletine dönüştürür.",
            "يفتح أي ملف BMP 8-bit بدون فقدان (قياسي أو RLE8) أو يحوّل PNG/JPG إلى لوحة Photon.",
            "打开任意无损 8 位 BMP（标准或 RLE8 压缩），或将 PNG/JPG 转为 Photon 调色板。", "کوئی بھی بغیر نقصان 8-bit BMP (معیاری یا RLE8 کمپریسڈ) کھولتا ہے یا PNG/JPG کو Photon پیلیٹ میں بدلتا ہے۔",
        ),
        "Coloca un logo, dibujo técnico o motivo sobre tu BMP actual con alineación píxel a píxel." to p(
            "Places a logo, technical sketch, or motif over your BMP with pixel-accurate alignment.",
            "Place un logo, croquis technique ou motif sur votre BMP avec alignement au pixel près.",
            "Coloca um logo, desenho técnico ou motivo sobre o BMP com alinhamento pixel a pixel.",
            "Posiziona un logo o disegno tecnico sul BMP con allineamento pixel per pixel.",
            "Mevcut BMP üzerine piksel hassasiyetinde logo, teknik çizim veya motif yerleştirir.",
            "يضع شعاراً أو رسماً فنياً فوق ملف BMP الحالي مع محاذاة دقيقة بالبكسل.",
            "将徽标、工艺图或图案以像素级精度叠加到当前 BMP 上。", "لوگو، تکنیکی ڈرائنگ یا نقش موجودہ BMP پر پکسل در پکسل سیدھ کے ساتھ رکھتا ہے۔",
        ),
        "Explora las fotos recientes del teléfono y tu carpeta SDI/DIS para cuantizarlas a paleta exacta." to p(
            "Browse recent phone photos and your SDI/DIS folder to quantize them to exact Photon indices.",
            "Parcourez vos photos récentes et votre dossier SDI/DIS pour les convertir en palette exacte.",
            "Explore fotos recentes do celular e sua pasta SDI/DIS para converter à paleta exata.",
            "Esplora foto recenti e cartella SDI/DIS per quantizzarle nella tavolozza esatta.",
            "Telefon fotoğraflarınıza ve SDI/DIS klasörüne göz atıp tam palete dönüştürün.",
            "تصفح صور الهاتف الحديثة ومجلد SDI/DIS لتحويلها إلى لوحة ألوان دقيقة.",
            "浏览手机近期照片及 SDI/DIS 文件夹，精确量化为 Photon 调色板。", "فون کی حالیہ تصاویر اور SDI/DIS فولڈر دیکھیں اور انہیں درست Photon پیلیٹ میں بدلیں۔",
        ),
        "Guarda tu archivo en BMP 8-bit clásico, BMP comprimido sin pérdida (RLE8, hasta 85% menos peso), SDI o DIS." to p(
            "Save as classic 8-bit BMP, lossless RLE8 compressed BMP (up to 85% smaller), SDI, or DIS.",
            "Enregistrez en BMP 8-bit classique, BMP RLE8 sans perte (jusqu'à 85% plus léger), SDI ou DIS.",
            "Salve em BMP 8-bit clássico, BMP RLE8 sem perda (até 85% menor), SDI ou DIS.",
            "Salva in BMP 8-bit classico, BMP RLE8 senza perdita (fino all'85% più leggero), SDI o DIS.",
            "Klasik 8-bit BMP, kayıpsız RLE8 BMP (%85'e kadar küçük), SDI veya DIS olarak kaydedin.",
            "احفظ ملفك بصيغة BMP 8-bit كلاسيكي أو مضغوط RLE8 بدون فقدان (أصغر حتى 85%) أو SDI أو DIS.",
            "保存为经典 8 位 BMP、无损 RLE8 压缩 BMP（体积最多减小 85%）、SDI 或 DIS。", "فائل کلاسک 8-bit BMP، بغیر نقصان کمپریسڈ BMP (RLE8، 85% تک ہلکا)، SDI یا DIS میں محفوظ کریں۔",
        ),
        "Recorta visualmente los 4 bordes del BMP o escribe las medidas exactas en píxeles (agujas × pasadas)." to p(
            "Visually drag all 4 edges of the BMP or type exact pixel bounds (needles × courses).",
            "Recadrez visuellement les 4 bords du BMP ou saisissez les dimensions exactes en pixels.",
            "Recorte visualmente as 4 bordas do BMP ou digite as medidas exatas em pixels (agulhas × carreiras).",
            "Ritaglia visivamente i 4 bordi del BMP o inserisci le misure esatte in pixel.",
            "BMP'nin 4 kenarını görsel olarak kırpın veya tam piksel ölçülerini (iğne × sıra) girin.",
            "قصّ حواف ملف BMP الأربع بصرياً أو أدخل الأبعاد الدقيقة بالبكسل (إبر × صفوف).",
            "可视化拖动裁剪 BMP 四边，或直接输入精确像素尺寸（针数×横列）。", "BMP کے 4 کنارے بصری طور پر کھینچ کر کاٹیں یا درست پکسل پیمائش لکھیں (سوئیاں × قطاریں)۔",
        ),
        "Elimina escalones irregulares (dientes de sierra) en diagonales y curvas a 1:1 sin anti-aliasing ni romper líneas finas." to p(
            "Removes jagged steps on diagonals and curves at 1:1 without anti-aliasing or breaking thin lines.",
            "Élimine les crénelages sur diagonales et courbes en 1:1 sans antialiasing ni casser les lignes fines.",
            "Elimina degraus serrilhados em diagonais e curvas em 1:1 sem anti-aliasing nem quebrar listras.",
            "Elimina seghettature su diagonali e curve a 1:1 senza anti-aliasing né rompere linee sottili.",
            "İnce çizgileri bozmadan ve anti-aliasing olmadan 1:1 çapraz ve eğri tırtıklarını giderir.",
            "يزيل التعرجات في الخطوط المائلة والمنحنيات بدقة 1:1 دون تنعيم ضبابي أو كسر الخطوط الرفيعة.",
            "在 1:1 分辨率下去除斜线与曲线锯齿，不产生抗锯齿杂色、不断开细线。", "1:1 پر ترچھی لکیروں اور کروز کے بے ترتیب زینے (دانتے) ختم کرتا ہے، اینٹی ایلیسنگ یا باریک لکیریں توڑے بغیر۔",
        ),
        "Endereza rayas horizontales y verticales con desvíos largos de 1–4 px dejando intactas las diagonales y curvas." to p(
            "Straightens horizontal and vertical stripes with 1–4 px drift while keeping diagonals and curves intact.",
            "Redresse les lignes H/V avec décalage de 1 à 4 px tout en préservant diagonales et courbes.",
            "Endireita listras horizontais e verticais com desvios de 1–4 px mantendo diagonais e curvas.",
            "Raddrizza righe orizzontali e verticali con scarti di 1–4 px lasciando intatte diagonali e curve.",
            "Çapraz ve eğrilere dokunmadan 1–4 px sapmalı yatay/dikey çizgileri düzleştirir.",
            "يقوّم الخطوط الأفقية والعمودية ذات الانحراف 1–4 بكسل مع إبقاء الخطوط المائلة والمنحنيات سليمة.",
            "拉直带有 1–4 px 偏移的水平和垂直条纹，完整保留斜线与曲线。", "1–4 px لمبے انحراف والی افقی اور عمودی دھاریاں سیدھی کرتا ہے، ترچھی لکیریں اور کروز برقرار رکھ کر۔",
        ),
        "Cierra automáticamente bloques conectados de un color cuando chocan con una frontera (8 sistemas Santoni)." to p(
            "Automatically closes connected color blocks when they clash with a border (8-feed Santoni).",
            "Ferme automatiquement les blocs de couleur en contact avec une bordure (8 chutes Santoni).",
            "Fecha automaticamente blocos de cor que colidem com uma fronteira (8 sistemas Santoni).",
            "Chiude automaticamente blocchi di colore a contatto con un bordo (8 cadute Santoni).",
            "Bir sınırla çakışan renk bloklarını otomatik kapatır (8 sistem Santoni).",
            "يغلق كتل اللون المتصلة تلقائياً عند تصادمها مع حد فاصل (8 أنظمة Santoni).",
            "自动闭合与边界色冲突的连通色块（适用于圣东尼 8 路机）。", "جب کوئی رنگ سرحد سے ٹکرائے تو اس کے جڑے بلاکس خودکار بند کر دیتا ہے (Santoni 8 سسٹم)۔",
        ),
        "Convierte logos o ilustraciones a curvas Bézier editables (estilo CorelDRAW / Illustrator Image Trace) y exporta SVG." to p(
            "Converts logos or illustrations to editable Bézier curves (CorelDRAW / Illustrator Image Trace) and exports SVG.",
            "Convertit logos et illustrations en courbes Bézier éditables (CorelDRAW / Illustrator) et exporte SVG.",
            "Converte logos ou ilustrações em curvas Bézier editáveis (CorelDRAW / Illustrator) e exporta SVG.",
            "Converte loghi o illustrazioni in curve Bézier modificabili (CorelDRAW / Illustrator) ed esporta SVG.",
            "Logo veya çizimleri düzenlenebilir Bézier eğrilerine dönüştürür ve SVG dışa aktarır.",
            "يحوّل الشعارات والرسومات إلى منحنيات بيزيه قابلة للتعديل (مثل CorelDRAW) ويصدّر SVG.",
            "将徽标或插图转换为可编辑贝塞尔曲线（CorelDRAW / Illustrator 风格）并导出 SVG。", "لوگو یا تصویروں کو قابلِ تدوین بیزیئر کروز میں بدلتا ہے (CorelDRAW / Illustrator Image Trace انداز) اور SVG برآمد کرتا ہے۔",
        ),
        "Muestra líneas divisorias entre cada píxel (aguja/pasada) al acercar el zoom, igual que MS Paint y Photoshop." to p(
            "Shows crisp grid lines between every pixel (needle/course) when zoomed in, just like MS Paint and Photoshop.",
            "Affiche des lignes entre chaque pixel (aiguille/rang) au zoom, comme dans Paint et Photoshop.",
            "Mostra linhas entre cada pixel (agulha/carreira) ao aproximar o zoom, como no Paint e Photoshop.",
            "Mostra linee tra ogni pixel (ago/rango) allo zoom, come in Paint e Photoshop.",
            "Yakınlaştırıldığında MS Paint ve Photoshop gibi her piksel (iğne/sıra) arasına çizgi çizer.",
            "يعرض خطوطاً فاصلة بين كل بكسل (إبرة/صف) عند التكبير مثل Paint و Photoshop.",
            "放大时在每个像素（针/横列）之间显示网格线，如同 MS Paint 和 Photoshop。", "زوم قریب کرنے پر ہر پکسل (سوئی/قطار) کے درمیان تقسیم لکیریں دکھاتا ہے، MS Paint اور Photoshop کی طرح۔",
        ),
        "Personaliza el tema visual (Claro CAD, Oscuro Photoshop, Gris Neutro) y el color de fondo del lienzo." to p(
            "Customize the app theme (Light CAD, Dark Photoshop, Neutral Gray) and canvas backdrop color.",
            "Personnalisez le thème (Clair CAD, Sombre Photoshop, Gris neutre) et la couleur de fond.",
            "Personalize o tema visual (Claro CAD, Escuro Photoshop, Cinza Neutro) e o fundo da tela.",
            "Personalizza il tema (Chiaro CAD, Scuro Photoshop, Grigio Neutro) e lo sfondo della tela.",
            "Uygulama temasını (Açık CAD, Koyu Photoshop, Nötr Gri) ve tuval arka planını özelleştirin.",
            "خصّص مظهر التطبيق (فاتح CAD، داكن Photoshop، رمادي محايد) ولون خلفية اللوحة.",
            "自定义界面主题（浅色 CAD、深色 Photoshop、中性灰）及画布外背景色。", "بصری تھیم (ہلکا CAD، ڈارک Photoshop، غیر جانبدار سرمئی) اور کینوس کے پس منظر کا رنگ اپنی مرضی سے رکھیں۔",
        ),
        "Cambia al instante entre 9 idiomas (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文)." to p(
            "Switch instantly between 9 languages (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Changez instantanément parmi 9 langues (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Alterne na hora entre 9 idiomas (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "Cambia subito tra 9 lingue (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "9 dil arasında anında geçiş yapın (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "بدّل فوراً بين 9 لغات (Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文).",
            "在 9 种语言之间即时切换（Español, English, اردو Urdu, Français, Português, Italiano, Türkçe, العربية, 中文）。", "9 زبانوں میں فوراً بدلیں (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文)۔",
        ),
        "Comprueba si hay una versión más reciente en GitHub Releases y la descarga e instala directo en el teléfono." to p(
            "Checks GitHub Releases for a newer version and downloads & installs it directly on your phone.",
            "Vérifie GitHub Releases et télécharge/installe directement la mise à jour sur votre téléphone.",
            "Verifica o GitHub Releases e baixa e instala a atualização direto no celular.",
            "Controlla GitHub Releases e scarica/installa l'aggiornamento direttamente sul telefono.",
            "GitHub Releases üzerinden yeni sürümü kontrol edip doğrudan telefonunuza indirip kurar.",
            "يتحقق من وجود إصدار أحدث على GitHub Releases ويقوم بتنزيله وتثبيته مباشرة على الهاتف.",
            "检查 GitHub Releases 新版本，并直接在手机上下载安装。", "GitHub Releases پر نیا ورژن دیکھتا ہے اور سیدھا فون پر ڈاؤن لوڈ و انسٹال کرتا ہے۔",
        ),

        // === Toasts exactos de StudioViewModel / StudioScreen / ConversionDialog ===
        "No se pudo leer el archivo BMP o imagen" to p("Could not read BMP or image file", "Impossible de lire le fichier BMP ou image", "Não foi possível ler o BMP ou imagem", "Impossibile leggere il file BMP o immagine", "BMP veya görüntü dosyası okunamadı", "تعذر قراءة ملف BMP أو الصورة", "无法读取 BMP 或图像文件", "BMP یا تصویر فائل نہیں پڑھی جا سکی"),
        "Error al guardar el archivo BMP" to p("Error saving BMP file", "Erreur lors de l'enregistrement BMP", "Erro ao salvar o arquivo BMP", "Errore nel salvataggio del BMP", "BMP dosyası kaydedilemedi", "خطأ في حفظ ملف BMP", "保存 BMP 文件失败", "BMP فائل محفوظ کرنے میں خرابی"),
        "Comprimiendo BMP 8-bit sin pérdida (RLE8)…" to p("Compressing lossless 8-bit BMP (RLE8)…", "Compression BMP 8-bit sans perte (RLE8)…", "Comprimindo BMP 8-bit sem perda (RLE8)…", "Compressione BMP 8-bit senza perdita (RLE8)…", "Kayıpsız 8-bit BMP (RLE8) sıkıştırılıyor…", "جارٍ ضغط BMP 8-bit بدون فقدان (RLE8)…", "正在无损压缩 8 位 BMP (RLE8)…", "8-bit BMP بغیر نقصان کمپریس ہو رہا ہے (RLE8)…"),
        "Generando BMP 8-bit indexado para Photon…" to p("Generating 8-bit indexed BMP for Photon…", "Génération BMP 8-bit indexé pour Photon…", "Gerando BMP 8-bit indexado para Photon…", "Generazione BMP 8-bit indicizzato per Photon…", "Photon için 8-bit indeksli BMP oluşturuluyor…", "جارٍ إنشاء BMP 8-bit مفهرس لـ Photon…", "正在生成 Photon 8 位索引 BMP…", "Photon کے لیے 8-bit انڈیکسڈ BMP بنایا جا رہا ہے…"),
        "No se pudo descargar la puntada" to p("Could not download stitch", "Impossible de télécharger le point", "Não foi possível baixar o ponto", "Impossibile scaricare il punto", "İlmek indirilemedi", "تعذر تنزيل الغرزة", "无法下载组织文件", "سلائی ڈاؤن لوڈ نہیں ہو سکی"),
        "No hay BMP cargado para recortar" to p("No BMP loaded to crop", "Aucun BMP chargé à recadrer", "Nenhum BMP carregado para cortar", "Nessun BMP caricato da ritagliare", "Kırpılacak BMP yüklü değil", "لا يوجد ملف BMP محمّل للقص", "未加载可裁剪的 BMP", "کاٹنے کے لیے کوئی BMP لوڈ نہیں"),
        "Elige al menos un patrón para convertir" to p("Select at least one pattern to convert", "Choisissez au moins un motif à convertir", "Escolha pelo menos um padrão para converter", "Scegli almeno un motivo da convertire", "Dönüştürmek için en az bir desen seçin", "اختر نمطاً واحداً على الأقل للتحويل", "请至少选择一个花型进行转换", "بدلنے کے لیے کم از کم ایک پیٹرن منتخب کریں"),
        "No hay colores activos en el BMP" to p("No active colors in BMP", "Aucune couleur active dans le BMP", "Nenhuma cor ativa no BMP", "Nessun colore attivo nel BMP", "BMP'de aktif renk yok", "لا توجد ألوان نشطة في BMP", "BMP 中无活动颜色", "BMP میں کوئی فعال رنگ نہیں"),
        "Protección quitada a todos los colores: ya se puede modificar todo" to p("Protection removed from all colors: everything can be edited again", "Protection retirée de toutes les couleurs : tout peut à nouveau être modifié", "Proteção removida de todas as cores: já dá para modificar tudo", "Protezione rimossa da tutti i colori: ora si può modificare tutto", "Tüm renklerin koruması kaldırıldı: artık her şey düzenlenebilir", "أُزيلت الحماية عن جميع الألوان: يمكن الآن تعديل كل شيء", "已取消所有颜色的保护：现在可以修改一切", "تمام رنگوں کا تحفظ ختم ہو گیا: اب سب کچھ بدلا جا سکتا ہے"),
        "No se encontró ningún color ahí" to p("No color found there", "Aucune couleur trouvée ici", "Nenhuma cor encontrada aí", "Nessun colore trovato lì", "Orada renk bulunamadı", "لم يتم العثور على لون هنا", "此处未检测到颜色", "وہاں کوئی رنگ نہیں ملا"),
        "No hay BMP cargado" to p("No BMP loaded", "Aucun BMP chargé", "Nenhum BMP carregado", "Nessun BMP caricato", "Yüklü BMP yok", "لا يوجد ملف BMP محمّل", "未加载 BMP", "کوئی BMP لوڈ نہیں"),
        "El contorno se pinta con OTRO color: elige uno distinto al color objetivo" to p("Contour uses a DIFFERENT color: pick one different from the target color", "Le contour utilise une AUTRE couleur : choisissez-en une différente", "O contorno usa OUTRA cor: escolha uma diferente da cor alvo", "Il contorno si dipinge con un ALTRO colore: scegline uno diverso dal colore obiettivo", "Kontur FARKLI bir renkle boyanır: hedef renkten farklı seçin", "يُطلى الحد بلون مختلف: اختر لوناً غير اللون المستهدف", "描边必须使用其他颜色：请选择与目标色不同的颜色", "خاکہ دوسرے رنگ سے بنتا ہے: ہدف رنگ سے مختلف رنگ منتخب کریں"),
        "Puntada eliminada" to p("Stitch deleted", "Point supprimé", "Ponto excluído", "Punto eliminato", "İlmek silindi", "تم حذف الغرزة", "组织已删除", "سلائی حذف ہو گئی"),
        "Modo color sólido activo" to p("Solid color mode active", "Mode couleur unie actif", "Modo cor sólida ativo", "Modalità colore pieno attiva", "Düz renk modu aktif", "وضع اللون المصمت نشط", "已启用纯色模式", "ٹھوس رنگ موڈ فعال ہے"),
        "No se pudo importar la imagen" to p("Could not import image", "Impossible d'importer l'image", "Não foi possível importar a imagem", "Impossibile importare l'immagine", "Görüntü içe aktarılamadı", "تعذر استيراد الصورة", "无法导入图片", "تصویر درآمد نہیں ہو سکی"),
        "Colores y dimensiones actualizados" to p("Colors and dimensions updated", "Couleurs et dimensions mises à jour", "Cores e dimensões atualizadas", "Colori e dimensioni aggiornati", "Renkler ve boyutlar güncellendi", "تم تحديث الألوان والأبعاد", "颜色与尺寸已更新", "رنگ اور سائز اپ ڈیٹ ہو گئے"),
        "Modo alineación activo · Ajusta X/Y píxel por píxel y confirma" to p("Align mode active · Adjust X/Y pixel by pixel and confirm", "Mode alignement actif · Ajustez X/Y au pixel près et confirmez", "Modo alinhamento ativo · Ajuste X/Y pixel a pixel e confirme", "Allineamento attivo · Regola X/Y pixel per pixel e conferma", "Hizalama modu aktif · X/Y piksel piksel ayarlayıp onaylayın", "وضع المحاذاة نشط · اضبط X/Y بالبكسل ثم أكّد", "对齐模式已开启 · 逐像素微调 X/Y 后确认", "سیدھ موڈ فعال · X/Y پکسل در پکسل ایڈجسٹ کر کے تصدیق کریں"),
        "No se pudo leer la imagen para convertir" to p("Could not read image to convert", "Impossible de lire l'image à convertir", "Não foi possível ler a imagem", "Impossibile leggere l'immagine", "Dönüştürülecek görüntü okunamadı", "تعذر قراءة الصورة للتحويل", "无法读取要转换的图片", "بدلنے کے لیے تصویر نہیں پڑھی جا سکی"),
        "Grupos unidos en un solo color" to p("Groups merged into one color", "Groupes fusionnés en une couleur", "Grupos unidos em uma só cor", "Gruppi uniti in un solo colore", "Gruplar tek renkte birleştirildi", "تم دمج المجموعات في لون واحد", "已合并为单一颜色", "گروپس ایک رنگ میں ضم ہو گئے"),
        "No se pudo abrir la imagen para vectorizar" to p("Could not open image to vectorize", "Impossible d'ouvrir l'image à vectoriser", "Não foi possível abrir a imagem", "Impossibile aprire l'immagine", "Vektörleştirilecek görüntü açılamadı", "تعذر فتح الصورة للتحويل لمتجه", "无法打开要矢量化的图片", "ویکٹرائز کے لیے تصویر نہیں کھل سکی"),
        "No hay lienzo activo para vectorizar" to p("No active canvas to vectorize", "Aucun canevas actif à vectoriser", "Nenhuma tela ativa para vetorizar", "Nessuna tela attiva da vettorizzare", "Vektörleştirilecek aktif tuval yok", "لا توجد لوحة نشطة للتحويل", "没有可矢量化的画布", "ویکٹرائز کے لیے کوئی فعال کینوس نہیں"),
        "Colores fusionados en uno solo" to p("Colors merged into one", "Couleurs fusionnées en une seule", "Cores unidas em uma só", "Colori uniti in uno solo", "Renkler tek renkte birleştirildi", "تم دمج الألوان في لون واحد", "颜色已合并", "رنگ ایک میں ضم ہو گئے"),
        "No se pudo trazar la imagen; prueba con menos colores o una imagen más pequeña" to p("Could not trace image; try fewer colors or a smaller image", "Échec de la vectorisation ; essayez moins de couleurs ou une image plus petite", "Não foi possível vetorizar a imagem; tente menos cores ou uma imagem menor", "Impossibile ricalcare; prova con meno colori", "Görüntü izlenemedi; daha az renk veya daha küçük bir görüntü deneyin", "تعذر التتبع؛ جرّب ألواناً أقل أو صورة أصغر", "无法描摹图像，请减少颜色数或缩小图片", "تصویر ٹریس نہیں ہو سکی؛ کم رنگ یا چھوٹی تصویر آزمائیں"),
        "No se detectaron contornos vectoriales para insertar" to p("No vector paths detected to insert", "Aucun contour vectoriel détecté", "Nenhum contorno vetorial detectado", "Nessun tracciato vettoriale rilevato", "Eklenecek vektör yolu bulunamadı", "لم يتم اكتشاف مسارات متجهية", "未检测到可插入的矢量轮廓", "شامل کرنے کے لیے کوئی ویکٹر خاکہ نہیں ملا"),
        "No se detectaron contornos para aplicar al BMP" to p("No paths detected to apply to BMP", "Aucun contour détecté pour le BMP", "Nenhum contorno para aplicar ao BMP", "Nessun tracciato da applicare al BMP", "BMP'ye uygulanacak yol bulunamadı", "لم يتم اكتشاف مسارات للتطبيق على BMP", "未检测到可应用到 BMP 的轮廓", "BMP پر لاگو کرنے کے لیے کوئی خاکہ نہیں ملا"),
        "No hay curvas vectoriales para exportar a SVG" to p("No vector curves to export to SVG", "Aucune courbe à exporter en SVG", "Nenhuma curva para exportar SVG", "Nessuna curva da esportare in SVG", "SVG'ye aktarılacak vektör eğrisi yok", "لا توجد منحنيات لتصدير SVG", "没有可导出为 SVG 的曲线", "SVG میں برآمد کے لیے کوئی ویکٹر کرو نہیں"),
        "Error al guardar el archivo SVG" to p("Error saving SVG file", "Erreur lors de l'enregistrement SVG", "Erro ao salvar o arquivo SVG", "Errore nel salvataggio SVG", "SVG dosyası kaydedilemedi", "خطأ في حفظ ملف SVG", "保存 SVG 失败", "SVG فائل محفوظ کرنے میں خرابی"),
        "Activa «Permitir desde esta fuente» para completar la instalación" to p("Enable 'Allow from this source' to complete installation", "Activez « Autoriser cette source » pour installer", "Ative 'Permitir desta fonte' para concluir", "Attiva 'Consenti da questa origine' per installare", "Kurulumu tamamlamak için 'Bu kaynaktan izin ver'i açın", "فعّل «السماح من هذا المصدر» لإكمال التثبيت", "请开启“允许来自此来源的应用”以完成安装", "انسٹال مکمل کرنے کے لیے «اس ذریعے سے اجازت دیں» فعال کریں"),
        "Imagen bloqueada — desbloquéala primero" to p("Image locked — unlock it first", "Image verrouillée — déverrouillez-la d'abord", "Imagem bloqueada — desbloqueie primeiro", "Immagine bloccata — sbloccala prima", "Görüntü kilitli — önce kilidi açın", "الصورة مقفلة — افتح قفلها أولاً", "图像已锁定 — 请先解锁", "تصویر مقفل ہے — پہلے غیر مقفل کریں"),
        "No hay capas para aplicar" to p("No layers to flatten", "Aucun calque à appliquer", "Nenhuma camada para aplicar", "Nessun livello da applicare", "Uygulanacak katman yok", "لا توجد طبقات للدمج", "没有可合并的图层", "ملانے کے لیے کوئی لیئر نہیں"),
        "MODO CORTE activo: mover/voltear dejará el área original transparente" to p("CUT MODE active: moving/flipping leaves original area transparent", "MODE COUPER actif : déplacer/retourner laisse l'original transparent", "MODO CORTE ativo: mover/espelhar deixa a área original transparente", "MODALITÀ TAGLIO attiva: spostare/capovolgere lascia l'originale trasparente", "KESME MODU aktif: taşıma/çevirme orijinal alanı şeffaf bırakır", "وضع القص نشط: التحريك أو القلب يترك الأصل شفافاً", "剪切模式已激活：移动或翻转后原区域将变为透明", "کٹ موڈ فعال: حرکت/پلٹنے سے اصل جگہ شفاف رہ جائے گی"),
        "MODO CORTE: dejará el espacio original transparente" to p("CUT MODE: will leave original area transparent", "MODE COUPER : laissera l'espace original transparent", "MODO CORTE: deixará o espaço original transparente", "MODALITÀ TAGLIO: lascerà l'area originale trasparente", "KESME MODU: orijinal alanı şeffaf bırakır", "وضع القص: سيترك المكان الأصلي شفافاً", "剪切模式：原区域将变为透明", "کٹ موڈ: اصل جگہ شفاف رہ جائے گی"),
        "MODO COPIA: conservará el original intacto" to p("COPY MODE: will keep original intact", "MODE COPIER : conservera l'original intact", "MODO CÓPIA: manterá o original intacto", "MODALITÀ COPIA: manterrà l'originale intatto", "KOPYALAMA MODU: orijinali korur", "وضع النسخ: سيحافظ على الأصل سليماً", "复制模式：保留原区域不变", "کاپی موڈ: اصل برقرار رہے گا"),
        "Todos los colores visibles en el área" to p("All colors visible in area", "Toutes les couleurs visibles dans la zone", "Todas as cores visíveis na área", "Tutti i colori visibili nell'area", "Alandaki tüm renkler görünür", "جميع الألوان مرئية في المنطقة", "区域内所有颜色可见", "ایریا میں تمام رنگ مرئی ہیں"),
        "El área seleccionada no tiene píxeles visibles con ese filtro" to p("Selected area has no visible pixels with that filter", "Aucun pixel visible avec ce filtre", "Nenhum pixel visível com esse filtro", "Nessun pixel visibile con quel filtro", "Seçili alanda bu filtreyle görünür piksel yok", "لا توجد بكسلات مرئية بهذا الفلتر", "此筛选条件下选区无可见像素", "اس فلٹر سے منتخب ایریا میں کوئی مرئی پکسل نہیں"),
        "Corte volteado (espejo H)" to p("Cut flipped horizontally", "Découpe retournée horizontalement (miroir H)", "Corte espelhado (H)", "Taglio capovolto (specchio O)", "Kesim yatay çevrildi", "تم قلب القص أفقياً", "剪切内容已水平翻转", "کٹ افقی پلٹا گیا"),
        "Copia creada en espejo H (original intacto)" to p("Horizontal mirror copy created (original intact)", "Copie miroir H créée (original intact)", "Cópia espelhada H criada (original intacto)", "Copia specchio O creata (originale intatto)", "Yatay ayna kopya oluşturuldu (orijinal korundu)", "تم إنشاء نسخة معكوسة أفقياً (الأصل سليم)", "已创建水平镜像副本（原图不变）", "افقی مرر کاپی بن گئی (اصل برقرار)"),
        "Corte volteado (espejo V)" to p("Cut flipped vertically", "Découpe retournée verticalement (miroir V)", "Corte espelhado (V)", "Taglio capovolto (specchio V)", "Kesim dikey çevrildi", "تم قلب القص عمودياً", "剪切内容已垂直翻转", "کٹ عمودی پلٹا گیا"),
        "Copia creada en espejo V (original intacto)" to p("Vertical mirror copy created (original intact)", "Copie miroir V créée (original intact)", "Cópia espelhada V criada (original intacto)", "Copia specchio V creata (originale intatto)", "Dikey ayna kopya oluşturuldu (orijinal korundu)", "تم إنشاء نسخة معكوسة عمودياً (الأصل سليم)", "已创建垂直镜像副本（原图不变）", "عمودی مرر کاپی بن گئی (اصل برقرار)"),
        "Corte girado 90°" to p("Cut rotated 90°", "Découpe pivotée de 90°", "Corte girado 90°", "Taglio ruotato 90°", "Kesim 90° döndürüldü", "تم تدوير القص 90°", "剪切内容已旋转 90°", "کٹ 90° گھوم گیا"),
        "Copia girada 90° (original intacto)" to p("Copy rotated 90° (original intact)", "Copie pivotée de 90° (original intact)", "Cópia girada 90° (original intacto)", "Copia ruotata 90° (originale intatto)", "Kopya 90° döndürüldü (orijinal korundu)", "تم تدوير النسخة 90° (الأصل سليم)", "已创建旋转 90° 副本（原图不变）", "90° گھومی کاپی بن گئی (اصل برقرار)"),
        "Área cortada" to p("Area cut", "Zone coupée", "Área cortada", "Area tagliata", "Alan kesildi", "تم قص المنطقة", "区域已剪切", "ایریا کٹ گیا"),
        "Copia de área creada" to p("Area copy created", "Copie de zone créée", "Cópia de área criada", "Copia area creata", "Alan kopyası oluşturuldu", "تم إنشاء نسخة للمنطقة", "已创建选区副本", "ایریا کی کاپی بن گئی"),
        "Modo espejo desactivado" to p("Mirror mode off", "Mode miroir désactivé", "Modo espelho desativado", "Modalità specchio disattivata", "Ayna modu kapalı", "تم إيقاف وضع المرآة", "已关闭镜像模式", "مرر موڈ بند ہو گیا"),
        "Espejo activo: Cara 360|360" to p("Mirror active: Face 360|360", "Miroir actif : Face 360|360", "Espelho ativo: Face 360|360", "Specchio attivo: Lato 360|360", "Ayna aktif: Yüz 360|360", "المرآة نشطة: وجه 360|360", "镜像已开启：单面 360|360", "مرر فعال: ایک رخ 360|360"),
        "Espejo activo: Cilindro 720|720" to p("Mirror active: Cylinder 720|720", "Miroir actif : Cylindre 720|720", "Espelho ativo: Cilindro 720|720", "Specchio attivo: Cilindro 720|720", "Ayna aktif: Silindir 720|720", "المرآة نشطة: أسطوانة 720|720", "镜像已开启：整筒 720|720", "مرر فعال: سلنڈر 720|720"),
        "Tocaste un trazo — toca dentro del área a rellenar" to p("You tapped a stroke — tap inside the area to fill", "Vous avez touché un trait — touchez l'intérieur de la zone", "Você tocou num traço — toque dentro da área para preencher", "Hai toccato un tratto — tocca dentro l'area da riempire", "Bir çizgiye dokundunuz — doldurulacak alanın içine dokunun", "لمست خطاً — اضغط داخل المنطقة المراد تعبئتها", "您点到了线条 — 请点击要填充区域的内部", "آپ نے اسٹروک چھوا — بھرنے کے لیے ایریا کے اندر ٹیپ کریں"),
        "Todo el color rellenado con pattern" to p("All color filled with pattern", "Toute la couleur remplie avec le motif", "Toda a cor preenchida com padrão", "Tutto il colore riempito con motivo", "Tüm renk desenle dolduruldu", "تمت تعبئة كامل اللون بالنمط", "已用花型填充全部该颜色", "پورا رنگ پیٹرن سے بھر گیا"),
        "Todo el color reemplazado" to p("All color replaced", "Toute la couleur remplacée", "Toda a cor substituída", "Tutto il colore sostituito", "Tüm renk değiştirildi", "تم استبدال كامل اللون", "已替换全部该颜色", "پورا رنگ تبدیل ہو گیا"),
        "Objeto bloqueado — desbloquéalo en TOOLS o manteniendo 2s el color" to p("Object locked — unlock it in TOOLS or long-press the color for 2s", "Objet verrouillé — déverrouillez-le dans OUTILS ou maintenez la couleur 2 s", "Objeto bloqueado — desbloqueie em Ferramentas ou segurando a cor por 2s", "Oggetto bloccato — sblocca in Strumenti o tieni premuto il colore per 2s", "Nesne kilitli — Katmanlar'dan kilidi açın", "العنصر مقفل — افتح القفل من الطبقات", "对象已锁定 — 请在 TOOLS 面板中解锁，或长按颜色 2 秒", "آبجیکٹ مقفل ہے — TOOLS میں غیر مقفل کریں یا رنگ 2 سیکنڈ دبا کر رکھیں"),
        "Objeto bloqueado — toca el candado para desbloquearlo" to p("Object locked — tap the lock icon to unlock", "Objet verrouillé — touchez le cadenas pour déverrouiller", "Objeto bloqueado — toque no cadeado para desbloquear", "Oggetto bloccato — tocca il lucchetto per sbloccare", "Nesne kilitli — kilidi açmak için kilide dokunun", "العنصر مقفل — اضغط القفل لفتحه", "对象已锁定 — 点击锁图标解锁", "آبجیکٹ مقفل ہے — غیر مقفل کرنے کے لیے تالے پر ٹیپ کریں"),
        "Objeto bloqueado (desbloquéalo en panel TOOLS)" to p("Object locked (unlock it in the TOOLS panel)", "Objet verrouillé (déverrouillez-le dans le panneau OUTILS)", "Objeto bloqueado (desbloqueie no painel Ferramentas)", "Oggetto bloccato (sblocca nel pannello Strumenti)", "Nesne kilitli (Katmanlar'dan açın)", "العنصر مقفل (افتحه من الطبقات)", "对象已锁定（请在 TOOLS 面板中解锁）", "آبجیکٹ مقفل ہے (TOOLS پینل میں غیر مقفل کریں)"),
        "Objeto copiado — arrastra para moverlo libremente" to p("Object copied — drag to move freely", "Objet copié — glissez pour déplacer librement", "Objeto copiado — arraste para mover livremente", "Oggetto copiato — trascina per spostarlo", "Nesne kopyalandı — serbestçe taşıyın", "تم نسخ العنصر — اسحب لتحريكه بحرية", "已复制对象 — 拖动自由移动", "آبجیکٹ کاپی ہو گیا — آزادانہ حرکت کے لیے کھینچیں"),
        "Objeto bloqueado — desbloquéalo para rotar" to p("Object locked — unlock to rotate", "Objet verrouillé — déverrouillez pour pivoter", "Objeto bloqueado — desbloqueie para girar", "Oggetto bloccato — sblocca per ruotare", "Nesne kilitli — döndürmek için kilidi açın", "العنصر مقفل — افتح القفل للتدوير", "对象已锁定 — 解锁后才能旋转", "آبجیکٹ مقفل ہے — گھمانے کے لیے غیر مقفل کریں"),
        "Objeto bloqueado — desbloquéalo para voltear" to p("Object locked — unlock to flip", "Objet verrouillé — déverrouillez pour retourner", "Objeto bloqueado — desbloqueie para espelhar", "Oggetto bloccato — sblocca per capovolgere", "Nesne kilitli — çevirmek için kilidi açın", "العنصر مقفل — افتح القفل للقلب", "对象已锁定 — 解锁后才能翻转", "آبجیکٹ مقفل ہے — پلٹنے کے لیے غیر مقفل کریں"),
        "Volteado en espejo horizontal" to p("Flipped horizontally", "Retourné horizontalement", "Espelhado horizontalmente", "Specchiato in orizzontale", "Yatay çevrildi", "تم القلب أفقياً", "已水平翻转", "افقی مرر میں پلٹا گیا"),
        "Volteado en espejo vertical" to p("Flipped vertically", "Retourné verticalement", "Espelhado verticalmente", "Specchiato in verticale", "Dikey çevrildi", "تم القلب عمودياً", "已垂直翻转", "عمودی مرر میں پلٹا گیا"),
        "Rectángulo bloqueado — desbloquéalo primero" to p("Rectangle locked — unlock it first", "Rectangle verrouillé — déverrouillez-le d'abord", "Retângulo bloqueado — desbloqueie primeiro", "Rettangolo bloccato — sblocca prima", "Dikdörtgen kilitli — önce kilidi açın", "المستطيل مقفل — افتحه أولاً", "矩形已锁定 — 请先解锁", "مستطیل مقفل ہے — پہلے غیر مقفل کریں"),
        "Copia en espejo creada" to p("Mirror copy created", "Copie miroir créée", "Cópia espelhada criada", "Copia speculare creata", "Ayna kopyası oluşturuldu", "تم إنشاء نسخة مرآة", "已创建镜像副本", "مرر کاپی بن گئی"),
        "Carpeta base SDI/DIS guardada" to p("SDI/DIS base folder saved", "Dossier de base SDI/DIS enregistré", "Pasta base SDI/DIS salva", "Cartella base SDI/DIS salvata", "SDI/DIS ana klasörü kaydedildi", "تم حفظ المجلد الأساسي SDI/DIS", "SDI/DIS 基础文件夹已保存", "SDI/DIS بیس فولڈر محفوظ ہو گیا"),
        "Machote guardado en SDI" to p("Template saved in SDI", "Modèle enregistré dans SDI", "Molde salvo em SDI", "Modello salvato in SDI", "Şablon SDI'ye kaydedildi", "تم حفظ القالب في SDI", "样板已保存到 SDI", "ٹیمپلیٹ SDI میں محفوظ ہو گیا"),
        "No se pudo guardar en SDI" to p("Could not save in SDI", "Impossible d'enregistrer dans SDI", "Não foi possível salvar em SDI", "Impossibile salvare in SDI", "SDI'ye kaydedilemedi", "تعذر الحفظ في SDI", "无法保存到 SDI", "SDI میں محفوظ نہیں ہو سکا"),
        "Primero elige la carpeta base" to p("Choose base folder first", "Choisissez d'abord le dossier de base", "Escolha a pasta base primeiro", "Scegli prima la cartella base", "Önce ana klasörü seçin", "اختر المجلد الأساسي أولاً", "请先选择基础文件夹", "پہلے بیس فولڈر منتخب کریں"),
        "No se pudo generar el BMP del machote" to p("Could not generate template BMP", "Impossible de générer le BMP du modèle", "Não foi possível gerar o BMP do molde", "Impossibile generare il BMP del modello", "Şablon BMP oluşturulamadı", "تعذر إنشاء BMP القالب", "无法生成样板 BMP", "ٹیمپلیٹ کا BMP نہیں بن سکا"),
        "No se pudo guardar el machote en SDI" to p("Could not save template in SDI", "Impossible d'enregistrer le modèle dans SDI", "Não foi possível salvar o molde em SDI", "Impossibile salvare il modello in SDI", "Şablon SDI'ye kaydedilemedi", "تعذر حفظ القالب في SDI", "无法保存样板到 SDI", "ٹیمپلیٹ SDI میں محفوظ نہیں ہو سکا"),
        "Escribe un nombre para la receta" to p("Enter a recipe name", "Saisissez un nom de recette", "Digite um nome para a receita", "Inserisci un nome per la ricetta", "Reçete için bir ad girin", "أدخل اسماً للوصفة", "请输入配方名称", "ترکیب کا نام لکھیں"),
        "Asigna al menos un patrón antes de guardar la receta" to p("Assign at least one pattern before saving recipe", "Assignez au moins un motif avant d'enregistrer la recette", "Atribua pelo menos um padrão antes de salvar", "Assegna almeno un motivo prima di salvare la ricetta", "Kaydetmeden önce en az bir desen atayın", "عيّن نمطاً واحداً على الأقل قبل حفظ الوصفة", "保存配方前请至少分配一个花型", "ترکیب محفوظ کرنے سے پہلے کم از کم ایک پیٹرن مقرر کریں"),

        // === v25: Menús Flotantes 4 Lados / 4 Esquinas (Abanico), Guía Interactiva y Acerca de ===
        "Menú" to p("Menu", "Menu", "Menu", "Menu", "Menü", "القائمة", "菜单", "مینیو"),
        "Abanico" to p("Fan", "Éventail", "Leque", "Ventaglio", "Yelpaze", "مروحة", "扇形", "پنکھا مینو"),
        "Arrastra a un lado o esquina" to p("Drag to any side or corner", "Glissez vers un bord ou coin", "Arraste para um lado ou canto", "Trascina su un lato o angolo", "Kenara veya köşeye sürükleyin", "اسحب لأي جانب أو زاوية", "拖动到任意边或角", "کسی کنارے یا کونے کی طرف کھینچیں"),
        "No hay capas flotantes aún. Dibuja una figura o importa una imagen encima." to p(
            "No floating layers yet. Draw a shape or import an overlay image.",
            "Aucun calque flottant. Dessinez une forme ou importez une image.",
            "Nenhuma camada flutuante ainda. Desenhe uma forma ou importe uma imagem.",
            "Nessun livello flottante. Disegna una forma o importa un'immagine.",
            "Henüz yüzen katman yok. Bir şekil çizin veya üst görüntü aktarın.",
            "لا توجد طبقات عائمة بعد. ارسم شكلاً أو استورد صورة فوق التصميم.",
            "暂无浮动图层。绘制图形或叠加导入图片后将显示在此处。", "ابھی کوئی فلوٹنگ لیئر نہیں۔ شکل بنائیں یا اوپر تصویر درآمد کریں۔",
        ),
        "Guías Santoni" to p("Santoni Guides", "Guides Santoni", "Guias Santoni", "Guide Santoni", "Santoni Kılavuzları", "أدلة Santoni", "圣东尼辅助线", "Santoni گائیڈز"),
        "Muestra el eje central (50%) y los cuartos (25% / 75%) del cilindro sobre el lienzo." to p(
            "Shows the cylinder center axis (50%) and quarter guides (25% / 75%) on the canvas.",
            "Affiche l'axe central (50%) et les quarts (25% / 75%) du cylindre sur le canevas.",
            "Mostra o eixo central (50%) e os quartos (25% / 75%) do cilindro na tela.",
            "Mostra l'asse centrale (50%) e i quarti (25% / 75%) del cilindro sulla tela.",
            "Tuval üzerinde silindir merkez eksenini (%50) ve çeyrek çizgilerini (%25 / %75) gösterir.",
            "يعرض المحور المركزي (50%) وأرباع الأسطوانة (25% / 75%) على اللوحة.",
            "在画布上显示针筒中心线（50%）和四分线（25% / 75%）。", "کینوس پر سلنڈر کی مرکزی لکیر (50%) اور چوتھائی گائیڈز (25% / 75%) دکھاتا ہے۔",
        ),
        "Espejo" to p("Mirror", "Miroir", "Espelho", "Specchio", "Ayna", "مرآة", "镜像", "مرر"),
        "Dibuja en espejo simultáneo por cara (360|360) o cilindro completo (720|720)." to p(
            "Draw with live symmetry across one face (360|360) or full cylinder (720|720).",
            "Dessinez en symétrie en direct par face (360|360) ou cylindre entier (720|720).",
            "Desenhe em espelho ao vivo por face (360|360) ou cilindro completo (720|720).",
            "Disegna in simmetria dal vivo per lato (360|360) o cilindro intero (720|720).",
            "Tek yüz (360|360) veya tam silindir (720|720) canlı ayna simetrisiyle çizin.",
            "ارسم بتماثل مباشر لوجه واحد (360|360) أو للأسطوانة كاملة (720|720).",
            "支持单面 (360|360) 或整筒 (720|720) 实时对称绘制。", "ایک رخ (360|360) یا مکمل سلنڈر (720|720) پر بیک وقت مرر میں بنائیں۔",
        ),
        "Lupa" to p("Loupe", "Loupe", "Lupa", "Lente", "Büyüteç", "العدسة المكبرة", "放大镜", "لوپ"),
        "Activa la lupa de precisión al dibujar o rellenar para ver exactamente qué píxel estás tocando." to p(
            "Enables the precision magnifier while drawing or filling to see the exact pixel under your finger.",
            "Active la loupe de précision en dessinant pour voir le pixel exact sous votre doigt.",
            "Ativa a lupa de precisão ao desenhar para ver o pixel exato sob o dedo.",
            "Attiva la lente di precisione mentre disegni per vedere il pixel esatto sotto il dito.",
            "Çizerken parmağınızın altındaki tam pikseli görmek için büyüteci etkinleştirir.",
            "يفعّل العدسة الدقيقة أثناء الرسم لرؤية البكسل الدقيق تحت إصبعك.",
            "绘图或填充时启用精准放大镜，清晰查看指尖下的每个像素。", "ڈرائنگ یا بھرائی کے دوران درست لوپ فعال کرتا ہے تاکہ آپ کو ٹھیک نظر آئے کہ کون سا پکسل چھو رہے ہیں۔",
        ),
        "Visita guiada interactiva" to p("Interactive guided tour", "Visite guidée interactive", "Tour guiado interativo", "Tour guidato interattivo", "Etkileşimli rehber tur", "جولة إرشادية تفاعلية", "交互式新手引导", "انٹرایکٹو گائیڈڈ ٹور"),
        "Recorrido paso a paso que señala cada botón y te explica cómo usar los menús flotantes y el modo abanico." to p(
            "Step-by-step walkthrough highlighting each button and explaining the floating docks and corner fan mode.",
            "Parcours pas à pas qui met en lumière chaque bouton, les menus flottants et le mode éventail.",
            "Passo a passo destacando cada botão, os menus flutuantes e o modo leque nos cantos.",
            "Percorso guidato che evidenzia ogni pulsante, i menu flottanti e la modalità ventaglio.",
            "Her düğmeyi vurgulayıp yüzen menüleri ve köşe yelpaze modunu anlatan adım adım rehber.",
            "جولة خطوة بخطوة تضيء كل زر وتشرح القوائم العائمة ووضع المروحة في الزوايا.",
            "分步高亮每个按钮，手把手教你使用浮动菜单和四角扇形模式。", "مرحلہ وار دورہ جو ہر بٹن کی نشاندہی کرتا ہے اور فلوٹنگ مینوز اور پنکھا موڈ کا استعمال سمجھاتا ہے۔",
        ),
        "ACERCA DE" to p("ABOUT", "À PROPOS", "SOBRE", "INFORMAZIONI", "HAKKINDA", "حول التطبيق", "关于", "ایپ کے بارے میں"),
        "Estudio CAD 8-bit exacto para tejido circular Santoni, calcetería y Jacquard. Sin anti-aliasing." to p(
            "Exact 8-bit CAD studio for Santoni seamless knitting, hosiery/socks, and Jacquard. Zero anti-aliasing.",
            "Studio CAD 8-bit exact pour tricotage circulaire Santoni, chaussettes et Jacquard. Sans antialiasing.",
            "Estúdio CAD 8-bit exato para malharia circular Santoni, meias e Jacquard. Zero anti-aliasing.",
            "Studio CAD 8-bit esatto per maglieria circolare Santoni, calze e Jacquard. Zero anti-aliasing.",
            "Santoni dikişsiz örme, çorap ve Jakar için tam 8-bit CAD stüdyosu. Sıfır anti-aliasing.",
            "استوديو CAD دقيق 8-bit لماكينات Santoni والجوارب والجاكار. بدون أي تنعيم ضبابي.",
            "面向圣东尼无缝机、袜机及提花的精准 8 位索引 CAD 工作室，零抗锯齿。", "Santoni سرکلر بنائی، جرابوں اور جیکارڈ کے لیے درست 8-bit CAD اسٹوڈیو۔ اینٹی ایلیسنگ کے بغیر۔",
        ),
        "Correo electrónico" to p("Email", "E-mail", "E-mail", "Email", "E-posta", "البريد الإلكتروني", "电子邮箱", "ای میل"),
        "Solo soporte técnico y diseño textil (no ventas ni spam)" to p(
            "Technical support & textile design only (no sales or spam)",
            "Support technique et design textile uniquement (pas de spam)",
            "Apenas suporte técnico e desenho têxtil (sem vendas ou spam)",
            "Solo supporto tecnico e design tessile (no vendite o spam)",
            "Yalnızca teknik destek ve tekstil tasarımı (reklam/satış yasak)",
            "للدعم الفني وتصميم النسيج فقط (يُمنع البيع والإعلانات)",
            "仅限技术支持与纺织设计交流（谢绝推销与垃圾信息）", "صرف تکنیکی معاونت اور ٹیکسٹائل ڈیزائن (فروخت یا سپام نہیں)",
        ),
        "Omitir guía" to p("Skip tour", "Passer la visite", "Pular guia", "Salta guida", "Turu geç", "تخطي الجولة", "跳过引导", "گائیڈ چھوڑیں"),
        "Siguiente" to p("Next", "Suivant", "Próximo", "Avanti", "İleri", "التالي", "下一步", "اگلا"),
        "¡Empezar!" to p("Start designing!", "Commencer !", "Começar!", "Inizia!", "Başla!", "ابدأ التصميم!", "开始设计！", "شروع کریں!"),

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
            "تمام ایڈوانس ٹولز یہاں آپ کے راستے میں آئے بغیر موجود ہیں: GitHub ٹیمپلیٹس، کینوس کروپ، کنارے صاف کریں (De-jag)، سیدھی لکیریں H/V، 8S ٹکراؤ کی اصلاح، PowerTRACE ویکٹرائز، تھیمز، زبان اور ایپ کے بارے میں۔",
        ),
        "Toca el ícono iluminado arriba a la izquierda" to p("Tap the highlighted icon at top-left", "Touchez l'icône illuminée en haut à gauche", "Toque no ícone iluminado no topo esquerdo", "Tocca l'icona illuminata in alto a sinistra", "Sol üstteki ışıklı simgeye dokunun", "اضغط الأيقونة المضيئة في الأعلى", "点击左上角高亮图标", "اوپر بائیں جانب روشن آئیکن پر ٹیپ کریں"),
        "2/5 · Menú Flotante de Herramientas" to p("2/5 · Floating Tools Menu", "2/5 · Menu Flottant d'Outils", "2/5 · Menu Flutuante de Ferramentas", "2/5 · Menu Flottante Strumenti", "2/5 · Yüzen Araçlar Menüsü", "2/5 · قائمة الأدوات العائمة", "2/5 · 浮动工具菜单", "2/5 · فلوٹنگ ٹولز مینو"),
        "Tus herramientas de dibujo (Curva, Línea, Trazo, Formas, Bote de Pintura, Contorno, Patterns y Capas). Arrástralo a cualquiera de los 4 lados o a las 4 esquinas: ¡en las esquinas se abre en Modo Abanico!" to p(
            "Your drawing tools (Curve, Line, Freehand, Shapes, Paint Bucket, Contour, Patterns & Layers). Drag it to any of the 4 sides or 4 corners — in corners it opens in Radial Fan Mode!",
            "Vos outils de dessin (Courbe, Ligne, Main levée, Formes, Pot de peinture, Contour, Motifs, Calques). Glissez-le sur les 4 bords ou 4 coins : dans les coins il s'ouvre en Mode Éventail !",
            "Suas ferramentas de desenho (Curva, Linha, Traço, Formas, Balde, Contorno, Padrões e Camadas). Arraste para qualquer um dos 4 lados ou 4 cantos — nos cantos abre em Modo Leque!",
            "I tuoi strumenti di disegno (Curva, Linea, Mano libera, Forme, Secchiello, Contorno, Punti, Livelli). Trascinalo sui 4 lati o 4 angoli: negli angoli si apre a Ventaglio!",
            "Çizim araçlarınız (Eğri, Çizgi, Serbest, Şekiller, Boya Kovası, Kontur, Desenler ve Katmanlar). 4 kenara veya 4 köşeye sürükleyin — köşelerde Yelpaze Modunda açılır!",
            "أدوات الرسم (منحنى، خط، رسم حر، أشكال، دلو طلاء، حدود، أنماط وطبقات). اسحبها لأي من الجوانب الأربعة أو الزوايا الأربع — في الزوايا تفتح بوضع المروحة!",
            "核心绘图工具（曲线、直线、手绘、图形、油漆桶、描边、花型与图层）。可拖动吸附到四边或四角——贴在四角时自动展开为扇形菜单！",
            "آپ کے ڈرائنگ ٹولز (کرو، لائن، فری ہینڈ، اشکال، پینٹ بکٹ، خاکہ، پیٹرنز اور لیئرز)۔ اسے چاروں کناروں یا چاروں کونوں میں کھینچیں — کونوں میں یہ پنکھا موڈ میں کھلتا ہے!",
        ),
        "Toca el botón iluminado para probar el abanico" to p("Tap the highlighted button to try Fan Mode", "Touchez le bouton illuminé pour tester l'éventail", "Toque no botão iluminado para testar o leque", "Tocca il pulsante illuminato per provare il ventaglio", "Yelpaze modunu denemek için ışıklı düğmeye dokunun", "اضغط الزر المضيء لتجربة وضع المروحة", "点击高亮按钮体验扇形展开", "پنکھا موڈ آزمانے کے لیے روشن بٹن پر ٹیپ کریں"),
        "3/5 · Menú Flotante de Colores (8-bit)" to p("3/5 · Floating Colors Menu (8-bit)", "3/5 · Menu Flottant de Couleurs (8-bit)", "3/5 · Menu Flutuante de Cores (8-bit)", "3/5 · Menu Flottante Colori (8-bit)", "3/5 · Yüzen Renkler Menüsü (8-bit)", "3/5 · قائمة الألوان العائمة (8-bit)", "3/5 · 浮动调色板 (8-bit)", "3/5 · فلوٹنگ کلر مینو (8-bit)"),
        "Paleta oficial Santoni TOP2 / EVO sin anti-aliasing. Toca un color para pintar o mantén presionado para protegerlo 🛡️. También se pega a los 4 lados y a las 4 esquinas en Modo Abanico." to p(
            "Official Santoni TOP2 / EVO palette with zero anti-aliasing. Tap a color to paint or long-press to protect it 🛡️. Also snaps to all 4 sides & 4 corners in Fan Mode.",
            "Palette officielle Santoni TOP2 / EVO sans antialiasing. Touchez pour peindre ou maintenez pour protéger 🛡️. S'aimante aussi aux 4 bords et 4 coins en Mode Éventail.",
            "Paleta oficial Santoni TOP2 / EVO sem anti-aliasing. Toque para pintar ou segure para proteger 🛡️. Também encaixa nos 4 lados e 4 cantos em Modo Leque.",
            "Tavolozza ufficiale Santoni TOP2 / EVO senza anti-aliasing. Tocca per dipingere o tieni premuto per proteggere 🛡️. Si aggancia anche ai 4 lati e 4 angoli a Ventaglio.",
            "Anti-aliasing olmayan resmi Santoni TOP2 / EVO paleti. Boyamak için dokunun, korumak için basılı tutun 🛡️. 4 kenara ve 4 köşeye (Yelpaze) yapışır.",
            "لوحة Santoni TOP2 / EVO الرسمية بدون تنعيم ضبابي. اضغط للرسم أو اضغط مطولاً للحماية 🛡️. وتلتصق أيضاً بالجوانب الأربعة والزوايا بوضع المروحة.",
            "官方圣东尼 TOP2 / EVO 零抗锯齿调色板。点击选色，长按保护颜色 🛡️。同样支持四边吸附与四角扇形模式。",
            "سرکاری Santoni TOP2 / EVO پیلیٹ، اینٹی ایلیسنگ کے بغیر۔ رنگ کرنے کے لیے رنگ پر ٹیپ کریں یا محفوظ کرنے کے لیے دبا کر رکھیں 🛡️۔ یہ بھی چاروں کناروں اور کونوں میں پنکھا موڈ میں چپک جاتا ہے۔",
        ),
        "Toca la paleta iluminada para continuar" to p("Tap the highlighted palette to continue", "Touchez la palette illuminée pour continuer", "Toque na paleta iluminada para continuar", "Tocca la tavolozza illuminata per continuare", "Devam etmek için ışıklı palete dokunun", "اضغط لوحة الألوان المضيئة للمتابعة", "点击高亮调色板继续", "آگے بڑھنے کے لیے روشن پیلیٹ پر ٹیپ کریں"),
        "4/5 · Zoom y Cuadrícula de Píxeles" to p("4/5 · Zoom & Pixel Grid", "4/5 · Zoom et Grille de pixels", "4/5 · Zoom e Grade de pixels", "4/5 · Zoom e Griglia pixel", "4/5 · Yakınlaştırma ve Piksel Izgarası", "4/5 · التكبير وشبكة البكسل", "4/5 · 缩放与像素网格", "4/5 · زوم اور پکسل گرڈ"),
        "Pellizca la pantalla para acercar y ver cada aguja/pasada con líneas de píxeles (como Paint y Photoshop). Toca el porcentaje de zoom para centrar todo el diseño." to p(
            "Pinch to zoom in and see every needle/course with crisp pixel grid lines (like Paint & Photoshop). Tap the zoom percentage to fit the entire design.",
            "Pincez pour zoomer et voir chaque aiguille/rang avec la grille de pixels (comme Paint et Photoshop). Touchez le pourcentage pour recentrer.",
            "Faça pinça para ampliar e ver cada agulha/carreira com linhas de pixel (como Paint e Photoshop). Toque na porcentagem para centralizar.",
            "Pizzica per zoomare e vedere ogni ago/rango con la griglia pixel (come Paint e Photoshop). Tocca la percentuale per centrare tutto.",
            "Her iğne/sırayı piksel çizgileriyle görmek için parmaklarınızla yakınlaştırın. Tasarımı ortalamak için yüzdeye dokunun.",
            "قرّب بإصبعيك لرؤية كل إبرة وصف بخطوط البكسل الواضحة (مثل Paint و Photoshop). اضغط نسبة التكبير لتوسيط التصميم.",
            "双指缩放查看每个针位与横列的清晰像素网格线（如同 MS Paint 与 Photoshop），点击缩放百分比即可让整个设计居中适应画布。",
            "قریب کرنے کے لیے چٹکی بھریں اور ہر سوئی/قطار کو پکسل گرڈ لکیروں کے ساتھ دیکھیں (Paint اور Photoshop کی طرح)۔ پورا ڈیزائن فٹ کرنے کے لیے زوم فیصد پر ٹیپ کریں۔",
        ),
        "Toca el botón de Zoom iluminado" to p("Tap the highlighted Zoom chip", "Touchez le bouton Zoom illuminé", "Toque no botão de Zoom iluminado", "Tocca il pulsante Zoom illuminato", "Işıklı Yakınlaştırma düğmesine dokunun", "اضغط زر التكبير المضيء", "点击高亮的缩放按钮", "روشن زوم بٹن پر ٹیپ کریں"),
        "5/5 · Guardar BMP / RLE8" to p("5/5 · Save BMP / RLE8", "5/5 · Enregistrer BMP / RLE8", "5/5 · Salvar BMP / RLE8", "5/5 · Salva BMP / RLE8", "5/5 · BMP / RLE8 Kaydet", "5/5 · حفظ BMP / RLE8", "5/5 · 保存 BMP / RLE8", "5/5 · BMP / RLE8 محفوظ کریں"),
        "Exporta tu archivo en BMP 8-bit exacto clásico, BMP comprimido sin pérdida (RLE8, hasta 85% más ligero), SDI o DIS. ¡Listo para diseñar!" to p(
            "Export as classic exact 8-bit BMP, lossless RLE8 compressed BMP (up to 85% smaller), SDI, or DIS. You're ready to design!",
            "Exportez en BMP 8-bit exact, BMP compressé RLE8 sans perte (jusqu'à 85% plus léger), SDI ou DIS. À vous de créer !",
            "Exporte em BMP 8-bit exato clássico, BMP RLE8 sem perda (até 85% menor), SDI ou DIS. Pronto para criar!",
            "Esporta in BMP 8-bit classico, BMP RLE8 senza perdita (fino all'85% più leggero), SDI o DIS. Pronto a creare!",
            "Klasik 8-bit BMP, kayıpsız RLE8 sıkıştırılmış BMP (%85'e kadar hafif), SDI veya DIS olarak kaydedin. Hazırsınız!",
            "صدّر تصميمك بصيغة BMP 8-bit قياسي أو مضغوط RLE8 بدون فقدان (أصغر حتى 85%) أو SDI أو DIS. أنت جاهز للإبداع!",
            "支持导出经典无损 8 位 BMP、无损 RLE8 压缩 BMP（体积最多减小 85%）、SDI 或 DIS。开始创作吧！",
            "اپنی فائل کلاسک درست 8-bit BMP، بغیر نقصان کمپریسڈ BMP (RLE8، 85% تک ہلکا)، SDI یا DIS میں برآمد کریں۔ ڈیزائن کے لیے تیار!",
        ),
        "Toca el botón Guardar o «¡Empezar!»" to p("Tap Save or 'Start designing!'", "Touchez Enregistrer ou « Commencer ! »", "Toque em Salvar ou 'Começar!'", "Tocca Salva o 'Inizia!'", "Kaydet veya 'Başla!' düğmesine dokunun", "اضغط حفظ أو «ابدأ التصميم!»", "点击保存或“开始设计！”", "محفوظ کریں بٹن یا «شروع کریں!» پر ٹیپ کریں"),

        // === v27: Perfección, Capas por Color y Compresión Masiva (RLE8) ===
        "Perfección" to p("Perfection", "Perfection", "Perfeição", "Perfezione", "Mükemmellik", "الإتقان", "一键完美", "پرفیکشن"),
        "Auto + Capas" to p("Auto + Layers", "Auto + Calques", "Auto + Camadas", "Auto + Livelli", "Oto + Katmanlar", "تلقائي + طبقات", "自动+分色层", "آٹو + لیئرز"),
        "Comprimir" to p("Compress", "Compresser", "Comprimir", "Comprimi", "Sıkıştır", "ضغط", "压缩", "کمپریس کریں"),
        "Perfección (Auto + Capas)" to p("Perfection (Auto + Layers)", "Perfection (Auto + Calques)", "Perfeição (Auto + Camadas)", "Perfezione (Auto + Livelli)", "Mükemmellik (Oto + Katmanlar)", "الإتقان (تلقائي + طبقات)", "一键完美（自动+分色层）", "پرفیکشن (آٹو + لیئرز)"),
        "Perfección · Automático y Capas" to p("Perfection · Auto & Color Layers", "Perfection · Auto et Calques", "Perfeição · Auto e Camadas", "Perfezione · Auto e Livelli", "Mükemmellik · Oto ve Katmanlar", "الإتقان · تلقائي وطبقات الألوان", "一键完美 · 自动清理与分色图层", "پرفیکشن · خودکار اور لیئرز"),
        "Ejecuta toda la limpieza en automático y te permite separar el diseño en capas por color con opacidad y cambio de fondo." to p(
            "Runs all cleanup tools automatically and separates your design into color layers with opacity and backdrop controls.",
            "Exécute tout le nettoyage automatiquement et sépare le dessin en calques de couleur avec opacité et fond.",
            "Executa toda a limpeza automaticamente e separa o desenho em camadas por cor com opacidade e fundo.",
            "Esegue tutta la pulizia automaticamente e separa il disegno in livelli colore con opacità e sfondo.",
            "Tüm temizlik araçlarını otomatik çalıştırır ve tasarımı opaklık/arka plan ayarlı renk katmanlarına ayırır.",
            "يشغّل جميع أدوات التنظيف تلقائياً ويفصل التصميم إلى طبقات ألوان مع التحكم بالشفافية والخلفية.",
            "自动执行全部清理工具，并将设计按颜色拆分为独立图层，支持透明度与背景切换。", "تمام صفائی خودکار چلاتا ہے اور ڈیزائن کو رنگ کے حساب سے لیئرز میں الگ کرنے دیتا ہے، شفافیت اور پس منظر تبدیلی کے ساتھ۔",
        ),
        "Compresión Masiva (RLE8)" to p("Batch Compression (RLE8)", "Compression par lot (RLE8)", "Compressão em Lote (RLE8)", "Compressione in blocco (RLE8)", "Toplu Sıkıştırma (RLE8)", "الضغط الجماعي (RLE8)", "批量无损压缩 (RLE8)", "بیچ کمپریشن (RLE8)"),
        "Comprime todos los archivos .bmp de una carpeta a RLE8 sin pérdida dentro de RLE8_Comprimidos sin tocar los originales." to p(
            "Losslessly compresses all .bmp files in a folder to RLE8 inside RLE8_Comprimidos without touching originals.",
            "Compresse sans perte tous les .bmp d'un dossier en RLE8 dans RLE8_Comprimidos sans modifier les originaux.",
            "Comprime sem perda todos os .bmp de uma pasta para RLE8 em RLE8_Comprimidos sem alterar os originais.",
            "Comprime senza perdita tutti i .bmp di una cartella in RLE8 dentro RLE8_Comprimidos senza toccare gli originali.",
            "Bir klasördeki tüm .bmp dosyalarını orijinallere dokunmadan RLE8_Comprimidos içine kayıpsız sıkıştırır.",
            "يضغط جميع ملفات .bmp في مجلد بدون فقدان داخل RLE8_Comprimidos دون المساس بالأصل.",
            "将文件夹内所有 .bmp 无损压缩为 RLE8 并保存至 RLE8_Comprimidos 子目录，绝不覆盖原文件。", "فولڈر کی تمام .bmp فائلیں بغیر نقصان RLE8 میں کمپریس کر کے RLE8_Comprimidos میں رکھتا ہے، اصل فائلوں کو چھوئے بغیر۔",
        ),
        "LIMPIEZA AUTOMATIZADA" to p("AUTOMATED CLEANUP", "NETTOYAGE AUTOMATISÉ", "LIMPEZA AUTOMATIZADA", "PULIZIA AUTOMATICA", "OTOMATİK TEMİZLİK", "التنظيف التلقائي", "自动清理流程", "خودکار صفائی"),
        "Auto Pro" to p("Auto Pro", "Auto Pro", "Auto Pro", "Auto Pro", "Oto Pro", "تلقائي احترافي", "专业自动", "آٹو پرو"),
        "Calcetín" to p("Sock", "Chaussette", "Meia", "Calza", "Çorap", "جوارب", "袜机", "جراب"),
        "Suave" to p("Gentle", "Doux", "Suave", "Delicato", "Hafif", "خفيف", "轻柔", "ہلکا"),
        "Perfeccionar" to p("Run Perfection", "Perfectionner", "Aperfeiçoar", "Perfeziona", "Mükemmelleştir", "تنفيذ الإتقان", "一键完美处理", "پرفیکشن چلائیں"),
        "Restaurar original" to p("Restore original", "Restaurer l'original", "Restaurar original", "Ripristina originale", "Orijinali geri yükle", "استعادة الأصل", "恢复原图", "اصل بحال کریں"),
        "CAPAS POR COLOR" to p("COLOR LAYERS", "CALQUES PAR COULEUR", "CAMADAS POR COR", "LIVELLI COLORE", "RENK KATMANLARI", "طبقات الألوان", "分色图层", "رنگوں کی لیئرز"),
        "Vista global" to p("Global view", "Vue globale", "Visão global", "Vista globale", "Genel görünüm", "العرض الكامل", "全局预览", "مکمل منظر"),
        "Blanco" to p("White", "Blanc", "Branco", "Bianco", "Beyaz", "أبيض", "白色", "سفید"),
        "Gris 50%" to p("50% Gray", "Gris 50%", "Cinza 50%", "Grigio 50%", "%50 Gri", "رمادي 50%", "50% 灰", "50% سرمئی"),
        "Ajedrez" to p("Checker", "Damier", "Xadrez", "Scacchiera", "Damalı", "شطرنجي", "棋盘格", "شطرنجی (چیکر)"),
        "colores" to p("colors", "couleurs", "cores", "colori", "renk", "ألوان", "种颜色", "رنگ"),
        "Ver a pantalla completa" to p("View fullscreen", "Plein écran", "Ver em tela cheia", "Schermo intero", "Tam ekran", "ملء الشاشة", "全屏查看", "مکمل اسکرین دیکھیں"),
        "Elige una carpeta con archivos .bmp. Todos los BMP 8-bit se comprimirán 100% sin pérdida dentro de la subcarpeta RLE8_Comprimidos (sin tocar los originales)." to p(
            "Choose a folder containing .bmp files. All 8-bit BMPs will be losslessly compressed into RLE8_Comprimidos without modifying originals.",
            "Choisissez un dossier de fichiers .bmp. Tous les BMP 8-bit seront compressés sans perte dans RLE8_Comprimidos sans toucher aux originaux.",
            "Escolha uma pasta com arquivos .bmp. Todos os BMP 8-bit serão comprimidos sem perda em RLE8_Comprimidos sem alterar os originais.",
            "Scegli una cartella con file .bmp. Tutti i BMP 8-bit saranno compressi senza perdita in RLE8_Comprimidos senza toccare gli originali.",
            ".bmp dosyaları içeren bir klasör seçin. Tüm 8-bit BMP'ler orijinallere dokunulmadan RLE8_Comprimidos içine kayıpsız sıkıştırılır.",
            "اختر مجلداً يحتوي على ملفات .bmp. سيتم ضغط جميع ملفات 8-bit بدون فقدان داخل RLE8_Comprimidos دون تغيير الأصل.",
            "选择包含 .bmp 文件的文件夹，所有 8 位 BMP 将无损压缩至 RLE8_Comprimidos 子目录（原文件保持不变）。", "ایک فولڈر منتخب کریں جس میں .bmp فائلیں ہوں۔ تمام 8-bit BMP 100% بغیر نقصان ذیلی فولڈر RLE8_Comprimidos میں کمپریس ہوں گے (اصل فائلوں کو چھوئے بغیر)۔",
        ),
        "No se encontraron archivos .bmp en esa carpeta" to p("No .bmp files found in that folder", "Aucun fichier .bmp dans ce dossier", "Nenhum arquivo .bmp encontrado", "Nessun file .bmp trovato", "Bu klasörde .bmp dosyası bulunamadı", "لا توجد ملفات .bmp في هذا المجلد", "该文件夹中未找到 .bmp 文件", "اس فولڈر میں کوئی .bmp فائل نہیں ملی"),
        "No se pudo crear la carpeta RLE8_Comprimidos" to p("Could not create RLE8_Comprimidos folder", "Impossible de créer RLE8_Comprimidos", "Não foi possível criar RLE8_Comprimidos", "Impossibile creare RLE8_Comprimidos", "RLE8_Comprimidos klasörü oluşturulamadı", "تعذر إنشاء مجلد RLE8_Comprimidos", "无法创建 RLE8_Comprimidos 文件夹", "RLE8_Comprimidos فولڈر نہیں بن سکا"),
        "Error al comprimir carpeta" to p("Error compressing folder", "Erreur de compression", "Erro ao comprimir pasta", "Errore nella compressione della cartella", "Klasör sıkıştırma hatası", "خطأ أثناء ضغط المجلد", "压缩文件夹出错", "فولڈر کمپریس کرنے میں خرابی"),
        "comprimidos" to p("compressed", "compressés", "comprimidos", "compressi", "sıkıştırıldı", "تم ضغطها", "已压缩", "کمپریس شدہ"),
        "omitidos" to p("skipped", "ignorés", "ignorados", "saltati", "atlandı", "تم تخطيها", "已跳过", "چھوڑے گئے"),

        // v28 Minimalist Polish, Recientes, Conditional Docs & Tool Help
        "Estudio 8-bit y Vectorial" to p("8-bit & Vector Studio", "Studio 8-bit et Vectoriel", "Estúdio 8-bit e Vetorial", "Studio 8-bit e Vettoriale", "8-bit ve Vektör Stüdyosu", "استوديو 8-bit والمتجهات", "8位与矢量工作室", "8-bit اور ویکٹر اسٹوڈیو"),
        "Recientes" to p("Recent", "Récents", "Recentes", "Recenti", "Son Kullanılanlar", "الأخيرة", "最近打开", "حالیہ"),
        "Explorar plantillas" to p("Explore templates", "Explorer les modèles", "Explorar modelos", "Esplora modelli", "Şablonları keşfet", "استكشاف القوالب", "浏览模板", "ٹیمپلیٹس دیکھیں"),
        "Plantillas" to p("Templates", "Modèles", "Modelos", "Modelli", "Şablonlar", "قوالب", "模板", "ٹیمپلیٹس"),
        "Diseños" to p("Designs", "Dessins", "Desenhos", "Design", "Tasarımlar", "تصاميم", "设计", "ڈیزائنز"),
        "Patrones" to p("Patterns", "Motifs", "Padrões", "Motivi", "Desenler", "أنماط", "图案", "پیٹرنز"),
        "Cargando plantillas…" to p("Loading templates…", "Chargement des modèles…", "Carregando modelos…", "Caricamento modelli…", "Şablonlar yükleniyor…", "جارٍ تحميل القوالب…", "正在加载模板…", "ٹیمپلیٹس لوڈ ہو رہے ہیں…"),
        "Aún no hay plantillas disponibles" to p("No templates available yet", "Aucun modèle disponible", "Nenhum modelo disponível", "Nessun modello disponibile", "Henüz şablon yok", "لا توجد قوالب متاحة بعد", "暂无可用模板", "ابھی کوئی ٹیمپلیٹ دستیاب نہیں"),
        "Actualiza la biblioteca para abrir esta plantilla" to p("Refresh library to open this template", "Actualisez la bibliothèque pour ouvrir ce modèle", "Atualize a biblioteca para abrir este modelo", "Aggiorna la libreria per aprire questo modello", "Bu şablonu açmak için kütüphaneyi yenileyin", "حدّث المكتبة لفتح هذا القالب", "请刷新模板库以打开此模板", "یہ ٹیمپلیٹ کھولنے کے لیے لائبریری ریفریش کریں"),
        "Abrir archivo" to p("Open file", "Ouvrir un fichier", "Abrir arquivo", "Apri file", "Dosya aç", "فتح ملف", "打开文件", "فائل کھولیں"),
        "ARCHIVO" to p("FILE", "FICHIER", "ARQUIVO", "FILE", "DOSYA", "ملف", "文件", "فائل"),
        "VISTA Y APARIENCIA" to p("VIEW & APPEARANCE", "VUE ET APPARENCE", "VISUAL E APARÊNCIA", "VISTA E ASPETTO", "GÖRÜNÜM VE TEMA", "العرض والمظهر", "视图与外观", "منظر اور تھیم"),
        "AYUDA Y ENLACES" to p("HELP & LINKS", "AIDE ET LIENS", "AJUDA E LINKS", "AIUTO E LINK", "YARDIM VE BAĞLANTILAR", "المساعدة والروابط", "帮助与链接", "مدد اور لنکس"),
        "Inicio · Recientes y Plantillas" to p("Home · Recent & Templates", "Accueil · Récents et Modèles", "Início · Recentes e Modelos", "Home · Recenti e Modelli", "Ana Sayfa · Son Kullanılanlar ve Şablonlar", "الرئيسية · الأخيرة والقوالب", "主页 · 最近与模板", "ہوم · حالیہ اور ٹیمپلیٹس"),
        "Nuevo Lienzo" to p("New Canvas", "Nouveau Canevas", "Nova tela", "Nuova Tela", "Yeni Tuval", "لوحة جديدة", "新建画布", "نیا کینوس"),
        "Guías de Simetría" to p("Symmetry Guides", "Guides de symétrie", "Guias de simetria", "Guide di simmetria", "Simetri Kılavuzları", "أدلة التناظر", "对称辅助线", "توازن گائیڈز"),
        "Mitad" to p("Half", "Moitié", "Metade", "Metà", "Yarım", "نصف", "半幅", "نصف"),
        "Completo" to p("Full", "Complet", "Completo", "Completo", "Tam", "كامل", "完整", "مکمل"),
        "Manual de usuario" to p("User Manual", "Manuel d'utilisation", "Manual do usuário", "Manuale utente", "Kullanım Kılavuzu", "دليل المستخدم", "用户手册", "صارف دستی"),
        "Video tutorial" to p("Video Tutorial", "Tutoriel vidéo", "Vídeo tutorial", "Video tutorial", "Video Eğitim", "فيديو تعليمي", "视频教程", "ویڈیو ٹیوٹوریل"),
        "PROTECCIÓN" to p("PROTECTION", "PROTECTION", "PROTEÇÃO", "PROTEZIONE", "KORUMA", "الحماية", "保护", "تحفظ"),
        "ACCIONES" to p("ACTIONS", "ACTIONS", "AÇÕES", "AZIONI", "İŞLEMLER", "إجراءات", "操作", "اقدامات"),
        "Todos los activos" to p("All active", "Toutes actives", "Todas as ativas", "Tutti gli attivi", "Tüm aktifler", "كل النشطة", "全部活动", "تمام فعال"),
        "Solo este libre" to p("Only this free", "Celui-ci seulement (libre)", "Só este livre", "Solo questo libero", "Sadece bu serbest", "هذا فقط حر", "仅保留此色", "صرف یہ آزاد"),
        "Quitar protección" to p("Remove protection", "Retirer la protection", "Remover proteção", "Rimuovi protezione", "Korumayı kaldır", "إزالة الحماية", "取消保护", "تحفظ ختم کریں"),
        "Usar como Color 2 (secundario)" to p("Use as Color 2 (secondary)", "Utiliser comme Couleur 2 (secondaire)", "Usar como Cor 2 (secundária)", "Usa come Colore 2 (secondario)", "Renk 2 olarak kullan", "استخدام كلون 2 (ثانوي)", "设为辅色 (颜色 2)", "رنگ 2 کے طور پر استعمال کریں (ثانوی)"),
        "Bloquear / desbloquear capas de este color" to p("Lock / unlock layers of this color", "Verrouiller / déverrouiller les calques de cette couleur", "Bloquear / desbloquear camadas desta cor", "Blocca / sblocca livelli di questo colore", "Bu renkteki katmanları kilitle / aç", "قفل / فتح طبقات هذا اللون", "锁定/解锁此颜色图层", "اس رنگ کی لیئرز مقفل / غیر مقفل کریں"),
        "Entendido" to p("Got it", "Compris", "Entendi", "Capito", "Anlaşıldı", "فهمت", "知道了", "سمجھ گیا"),
        "Ayuda de herramienta" to p("Tool Help", "Aide outil", "Ajuda da ferramenta", "Guida strumento", "Araç Yardımı", "مساعدة الأداة", "工具说明", "ٹول کی مدد"),
        "Refinar" to p("Refine", "Affiner", "Refinar", "Rifinisci", "İyileştir", "تحسين", "精修", "صفائی کریں"),
        "Seleccionar" to p("Select", "Sélectionner", "Selecionar", "Seleziona", "Seç", "تحديد", "选择", "منتخب کریں"),
        "Mover Lienzo" to p("Pan Canvas", "Déplacer le canevas", "Mover tela", "Sposta tela", "Tuvali kaydır", "تحريك اللوحة", "平移画布", "کینوس حرکت دیں"),
        "Trazo / Lápiz" to p("Freehand / Pencil", "Tracé / Crayon", "Traço / Lápis", "Tratto / Matita", "Serbest / Kalem", "رسم حر / قلم", "手绘 / 画笔", "فری ہینڈ / پنسل"),
        "Línea Recta" to p("Straight Line", "Ligne droite", "Linha reta", "Linea retta", "Düz Çizgi", "خط مستقيم", "直线", "سیدھی لکیر"),
        "Curva Bézier" to p("Bézier Curve", "Courbe Bézier", "Curva Bézier", "Curva Bézier", "Bézier Eğrisi", "منحنى بيزيه", "贝塞尔曲线", "بیزیئر کرو"),
        "Grosor y Relleno" to p("Stroke & Fill", "Épaisseur et remplissage", "Espessura e preenchimento", "Spessore e riempimento", "Kalınlık ve Dolgu", "السُمك والتعبئة", "粗细与填充", "موٹائی اور بھرائی"),
        "Solo soporte técnico (no ventas ni spam)" to p("Technical support only (no sales or spam)", "Support technique uniquement (pas de ventes ni de spam)", "Apenas suporte técnico", "Solo supporto tecnico", "Yalnızca teknik destek", "دعم فني فقط", "仅限技术支持", "صرف تکنیکی معاونت (فروخت یا سپام نہیں)"),
        "Estudio de diseño pixel-exacto 8-bit y trazado vectorial sin anti-aliasing. Ideal para creadores digitales y perfecto para el rubro textil." to p(
            "Pixel-exact 8-bit design & vector tracing studio without anti-aliasing. Built for all digital creators and ideal for textile design.",
            "Studio 8-bit pixel-exact et vectorisation sans anticrénelage. Pour tous les créateurs et idéal pour le textile.",
            "Estúdio 8-bit exato e vetorização sem anti-aliasing. Ideal para criadores digitais e perfeito para o setor têxtil.",
            "Studio 8-bit pixel-esatto e vettorializzazione senza anti-aliasing. Perfetto per tutti i creativi e per il tessile.",
            "Anti-aliasing olmayan, piksel hassasiyetli 8-bit tasarım ve vektör izleme stüdyosu. Tüm tasarımcılar için ideal, tekstil için mükemmel.",
            "استوديو تصميم 8-bit دقيق بالبكسل وتتبع متجهي بدون تنعيم للحواف. مناسب لجميع المصممين ومثالي لتصميم النسيج.",
            "无抗锯齿 8 位像素精确设计与矢量描摹工作室。适合所有创作者，更是纺织设计的理想之选。",
            "پکسل درست 8-bit ڈیزائن اور ویکٹر ٹریسنگ اسٹوڈیو، اینٹی ایلیسنگ کے بغیر۔ تمام ڈیجیٹل تخلیق کاروں کے لیے مثالی اور ٹیکسٹائل ڈیزائن کے لیے بہترین۔",
        ),
        "Solo BMP" to p("BMP Only", "BMP uniquement", "Apenas BMP", "Solo BMP", "Sadece BMP", "BMP فقط", "仅 BMP", "صرف BMP"),
        "PNG / JPG" to p("PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG", "PNG / JPG"),
        "Carpeta" to p("Folder", "Dossier", "Pasta", "Cartella", "Klasör", "مجلد", "文件夹", "فولڈر"),
        "Elegir carpeta" to p("Choose folder", "Choisir un dossier", "Escolher pasta", "Scegli cartella", "Klasör seç", "اختر مجلداً", "选择文件夹", "فولڈر منتخب کریں"),
        "Inicio · Galería y Recientes" to p("Home · Gallery & Recent", "Accueil · Galerie et Récents", "Início · Galeria e Recentes", "Home · Galleria e Recenti", "Ana Sayfa · Galeri ve Son Kullanılanlar", "الرئيسية · المعرض والأخيرة", "主页 · 图库与最近", "ہوم · گیلری اور حالیہ"),
        "Acceso a tu galería" to p("Gallery access", "Accès à votre galerie", "Acesso à sua galeria", "Accesso alla galleria", "Galeri erişimi", "الوصول إلى المعرض", "访问图库", "گیلری تک رسائی"),
        "Permitir acceso al almacenamiento" to p("Allow storage access", "Autoriser le stockage", "Permitir acesso ao armazenamento", "Consenti accesso all'archiviazione", "Depolama izni ver", "السماح بالوصول للتخزين", "允许存储访问", "اسٹوریج تک رسائی کی اجازت دیں"),
        "Abrir ajustes" to p("Open settings", "Ouvrir les paramètres", "Abrir configurações", "Apri impostazioni", "Ayarları aç", "فتح الإعدادات", "打开设置", "ترتیبات کھولیں"),
        "Aún no tienes trabajos recientes" to p("No recent works yet", "Aucun travail récent", "Nenhum trabalho recente", "Nessun lavoro recente", "Henüz son çalışma yok", "لا توجد أعمال أخيرة بعد", "暂无最近作品", "ابھی کوئی حالیہ کام نہیں"),
        "No se encontraron archivos .bmp" to p("No .bmp files found", "Aucun fichier .bmp trouvé", "Nenhum arquivo .bmp encontrado", "Nessun file .bmp trovato", ".bmp dosyası bulunamadı", "لم يتم العثور على ملفات .bmp", "未找到 .bmp 文件", "کوئی .bmp فائل نہیں ملی"),
        "No se encontraron imágenes PNG/JPG" to p("No PNG/JPG images found", "Aucune image PNG/JPG trouvée", "Nenhuma imagem PNG/JPG encontrada", "Nessuna immagine PNG/JPG trovata", "PNG/JPG görsel bulunamadı", "لم يتم العثور على صور PNG/JPG", "未找到 PNG/JPG 图片", "کوئی PNG/JPG تصویر نہیں ملی"),
        "Pantalla activa" to p("Keep screen on", "Garder l'écran allumé", "Tela sempre ligada", "Schermo sempre attivo", "Ekranı açık tut", "إبقاء الشاشة قيد التشغيل", "保持屏幕常亮", "اسکرین روشن رکھیں"),
        "Mantiene encendida la pantalla del celular mientras trabajas en tu diseño." to p(
            "Keeps your phone screen awake while you work on your design.",
            "Garde l'écran allumé pendant que vous travaillez sur votre dessin.",
            "Mantém a tela do celular acesa enquanto você trabalha.",
            "Mantiene lo schermo acceso mentre lavori.",
            "Çalışırken telefon ekranını açık tutar.",
            "يبقي شاشة الهاتف مضاءة أثناء العمل.",
            "在编辑设计时保持手机屏幕常亮。",
            "ڈیزائن پر کام کے دوران فون کی اسکرین روشن رکھتا ہے۔",
        ),
        "Guardar BMP (Pictures/Photon)" to p("Save BMP (Pictures/Photon)", "Enregistrer BMP (Pictures/Photon)", "Salvar BMP (Pictures/Photon)", "Salva BMP (Pictures/Photon)", "BMP Kaydet (Pictures/Photon)", "حفظ BMP (Pictures/Photon)", "保存 BMP (Pictures/Photon)", "BMP محفوظ کریں (Pictures/Photon)"),
        "Guarda tu diseño automáticamente en la carpeta Pictures/Photon sin pedir carpeta cada vez." to p(
            "Automatically saves your design to Pictures/Photon without asking for a folder every time.",
            "Enregistre automatiquement votre dessin dans Pictures/Photon sans demander de dossier à chaque fois.",
            "Salva automaticamente em Pictures/Photon sem pedir pasta toda vez.",
            "Salva automaticamente in Pictures/Photon senza chiedere la cartella.",
            "Her seferinde klasör sormadan Pictures/Photon içine kaydeder.",
            "يحفظ تصميمك تلقائياً في Pictures/Photon دون طلب مجلد كل مرة.",
            "自动保存至 Pictures/Photon，无需每次选择文件夹。",
            "ہر بار فولڈر پوچھے بغیر ڈیزائن خودکار طور پر Pictures/Photon فولڈر میں محفوظ کرتا ہے۔",
        ),
        "Guardado en" to p("Saved to", "Enregistré dans", "Salvo em", "Salvato in", "Kaydedildi", "تم الحفظ في", "已保存至", "یہاں محفوظ ہوا:"),
        "No se pudo guardar en Pictures/Photon" to p("Could not save to Pictures/Photon", "Impossible d'enregistrer dans Pictures/Photon", "Não foi possível salvar em Pictures/Photon", "Impossibile salvare in Pictures/Photon", "Pictures/Photon içine kaydedilemedi", "تعذر الحفظ في Pictures/Photon", "无法保存到 Pictures/Photon", "Pictures/Photon میں محفوظ نہیں ہو سکا"),
        "¿Salir de Photon BMP?" to p("Exit Photon BMP?", "Quitter Photon BMP ?", "Sair do Photon BMP?", "Uscire da Photon BMP?", "Photon BMP'den çıkılsın mı?", "هل تريد الخروج من Photon BMP؟", "退出 Photon BMP？", "Photon BMP سے باہر نکلیں؟"),
        "¿Quieres guardar tu trabajo en Pictures/Photon antes de salir?" to p(
            "Do you want to save your work to Pictures/Photon before exiting?",
            "Voulez-vous enregistrer votre travail dans Pictures/Photon avant de quitter ?",
            "Deseja salvar seu trabalho em Pictures/Photon antes de sair?",
            "Vuoi salvare il lavoro in Pictures/Photon prima di uscire?",
            "Çıkmadan önce çalışmanızı Pictures/Photon içine kaydetmek ister misiniz?",
            "هل تريد حفظ عملك في Pictures/Photon قبل الخروج؟",
            "退出前是否将作品保存到 Pictures/Photon？",
            "باہر نکلنے سے پہلے کام Pictures/Photon میں محفوظ کرنا چاہتے ہیں؟",
        ),
        "Guardar y salir" to p("Save & exit", "Enregistrer et quitter", "Salvar e sair", "Salva ed esci", "Kaydet ve çık", "حفظ وخروج", "保存并退出", "محفوظ کر کے باہر نکلیں"),
        "Salir sin guardar" to p("Exit without saving", "Quitter sans enregistrer", "Sair sem salvar", "Esci senza salvare", "Kaydetmeden çık", "خروج دون حفظ", "不保存退出", "محفوظ کیے بغیر باہر نکلیں"),
        "Seguir editando" to p("Keep editing", "Continuer à éditer", "Continuar editando", "Continua a modificare", "Düzenlemeye devam et", "متابعة التعديل", "继续编辑", "ایڈیٹنگ جاری رکھیں"),
        "ag" to p("ndl", "aig", "ag", "ag.", "iğ", "إبر", "针", "سوئی"),
        "pas" to p("crs", "rgs", "car", "rang.", "sır", "صف", "横列", "قطار"),
        "capas" to p("layers", "calques", "camadas", "livelli", "katman", "طبقات", "图层", "لیئرز"),
        "GRUPO" to p("GROUP", "GROUPE", "GRUPO", "GRUPPO", "GRUP", "مجموعة", "编组", "گروپ"),
        "SELECCIÓN" to p("SELECTION", "SÉLECTION", "SELEÇÃO", "SELEZIONE", "SEÇİM", "تحديد", "选区", "انتخاب"),
        "Refinar Bordes · Contornos Limpios" to p("Refine Edges · Clean Contours", "Affiner les bords · Contours nets", "Refinar bordas · Contornos limpos", "Rifinisci bordi · Contorni puliti", "Kenarları İyileştir · Temiz Konturlar", "تحسين الحواف · حدود نظيفة", "优化边缘 · 清晰轮廓", "کنارے صاف کریں · صاف خاکے"),
        "Abrir BMP / Imagen para limpiar…" to p("Open BMP / Image to refine…", "Ouvrir BMP / image à affiner…", "Abrir BMP / imagem para refinar…", "Apri BMP / immagine da rifinire…", "İyileştirmek için BMP / Görsel aç…", "افتح BMP / صورة للتحسين…", "打开要优化的 BMP / 图片…", "صفائی کے لیے BMP / تصویر کھولیں…"),
        "Refinar lienzo actual" to p("Refine current canvas", "Affiner le canevas actuel", "Refinar tela atual", "Rifinisci tela attuale", "Mevcut tuvali iyileştir", "تحسين اللوحة الحالية", "优化当前画布", "موجودہ کینوس صاف کریں"),
        "Capas detectadas en el área" to p("Layers detected in area", "Calques détectés dans la zone", "Camadas detectadas na área", "Livelli rilevati nell'area", "Alanda katmanlar algılandı", "تم اكتشاف طبقات في المنطقة", "选区内检测到图层", "ایریا میں لیئرز ملیں"),
        "¿Dónde deseas trabajar?" to p("Where do you want to work?", "Où voulez-vous travailler ?", "Onde deseja trabalhar?", "Dove vuoi lavorare?", "Nerede çalışmak istersiniz?", "أين تريد العمل؟", "您想在哪里操作？", "آپ کہاں کام کرنا چاہتے ہیں؟"),
        "Lienzo principal (quemadas)" to p("Main canvas (baked)", "Canevas principal (aplati)", "Tela principal (fundidas)", "Tela principale (unite)", "Ana tuval (birleşik)", "اللوحة الرئيسية (مدمجة)", "主画布（已合并）", "مرکزی کینوس (ضم شدہ)"),
        "Capas por encima" to p("Layers above", "Calques au-dessus", "Camadas acima", "Livelli sopra", "Üst katmanlar", "الطبقات العلوية", "上方图层", "اوپر کی لیئرز"),
        "Lienzo base" to p("Base canvas", "Canevas de base", "Tela base", "Tela base", "Ana tuval", "اللوحة الأساسية", "基础画布", "بیس کینوس"),
        "Agrupar" to p("Group", "Grouper", "Agrupar", "Raggruppa", "Grupla", "تجميع", "编组", "گروپ کریں"),
        "Desagrupar todo" to p("Ungroup all", "Tout dissocier", "Desagrupar tudo", "Sciogli tutto", "Tüm grubu çöz", "فك جميع المجموعات", "全部取消编组", "سب ان گروپ کریں"),
        "Desconectar unión" to p("Disconnect joint", "Déconnecter le joint", "Desconectar união", "Scollega giunzione", "Bağlantıyı ayır", "فصل الوصلة", "断开连接", "جوڑ الگ کریں"),
        "Seleccionar unión a desconectar" to p("Select joint to disconnect", "Choisir le joint à déconnecter", "Selecionar união para desconectar", "Seleziona giunzione da scollegare", "Ayrılacak bağlantıyı seç", "اختر الوصلة لفصلها", "选择要断开的连接", "الگ کرنے کے لیے جوڑ منتخب کریں"),
        "Desconectar" to p("Disconnect", "Déconnecter", "Desconectar", "Scollega", "Ayır", "فصل", "断开", "الگ کریں"),
        "Unión desconectada" to p("Joint disconnected", "Jonction déconnectée", "União desconectada", "Giunzione scollegata", "Bağlantı ayrıldı", "تم فصل الوصلة", "连接已断开", "جوڑ الگ ہو گیا"),
        "Capas desagrupadas" to p("Layers ungrouped", "Calques dissociés", "Camadas desagrupadas", "Livelli sciolti", "Katmanlar ayrıldı", "تم فك تجميع الطبقات", "图层已取消编组", "لیئرز ان گروپ ہو گئیں"),
        "Selección de área" to p("Area selection", "Sélection de zone", "Seleção de área", "Selezione area", "Alan seçimi", "تحديد المنطقة", "区域选区", "ایریا کا انتخاب"),
        "Selección confirmada" to p("Selection confirmed", "Sélection confirmée", "Seleção confirmada", "Selezione confermata", "Seçim onaylandı", "تم تأكيد التحديد", "已确认选区", "انتخاب کی تصدیق ہو گئی"),
        "No hay uniones activas en la selección" to p("No active joints in selection", "Aucun joint actif dans la sélection", "Não há uniões ativas na seleção", "Nessuna giunzione attiva nella selezione", "Seçimde aktif bağlantı yok", "لا توجد وصلات نشطة في التحديد", "选区内无有效连接", "انتخاب میں کوئی فعال جوڑ نہیں"),
        "Selecciona al menos 2 capas o une trazos para agrupar" to p("Select at least 2 layers or join strokes to group", "Sélectionnez au moins 2 calques ou joignez des tracés pour grouper", "Selecione pelo menos 2 camadas ou una traços", "Seleziona almeno 2 livelli o unisci i tratti", "Gruplamak için en az 2 katman seçin veya çizgileri birleştirin", "حدد طبقتين على الأقل أو صل الخطوط للتجميع", "请至少选择 2 个图层或连接线条后再编组", "گروپ کرنے کے لیے کم از کم 2 لیئرز منتخب کریں یا اسٹروکس جوڑیں"),
        "Elige abajo: Lienzo principal o Capas por encima" to p("Choose below: Main canvas or Layers above", "Choisissez ci-dessous : canevas principal ou calques au-dessus", "Escolha abaixo: Tela principal ou Camadas acima", "Scegli sotto: Tela principale o Livelli sopra", "Aşağıdan seçin: Ana tuval veya Üst katmanlar", "اختر بالأسفل: اللوحة أو الطبقات", "请在下方选择：主画布或上方图层", "نیچے منتخب کریں: مرکزی کینوس یا اوپر کی لیئرز"),
        "Abre cualquier BMP 8-bit sin pérdida (estándar o RLE8) o convierte una imagen JPG/PNG a paleta exacta." to p("Open any lossless 8-bit BMP (standard or RLE8), or convert a JPG/PNG image to the exact palette.", "Ouvrez n'importe quel BMP 8 bits sans perte (standard ou RLE8), ou convertissez une image JPG/PNG vers la palette exacte.", "Abra qualquer BMP de 8 bits sem perdas (padrão ou RLE8) ou converta uma imagem JPG/PNG para a paleta exata.", "Apri qualsiasi BMP a 8 bit senza perdite (standard o RLE8), oppure converti un'immagine JPG/PNG nella palette esatta.", "Kayıpsız 8 bit BMP (standart veya RLE8) açın ya da JPG/PNG görselini tam palete dönüştürün.", "افتح أي ملف BMP ‏8 بت بدون فقدان (قياسي أو RLE8)، أو حوّل صورة JPG/PNG إلى لوحة الألوان الدقيقة.", "打开任意无损 8 位 BMP（标准或 RLE8），或将 JPG/PNG 图片转换为精确调色板。", "کوئی بھی بغیر نقصان 8-bit BMP (معیاری یا RLE8) کھولیں، یا JPG/PNG تصویر کو درست پیلٹ میں بدلیں۔"),
        "Abre cualquier archivo BMP o imagen para que aparezca aquí." to p("Open any BMP file or image to show it here.", "Ouvrez un fichier BMP ou une image pour l'afficher ici.", "Abra qualquer arquivo BMP ou imagem para exibi-lo aqui.", "Apri un file BMP o un'immagine per mostrarla qui.", "Burada görünmesi için herhangi bir BMP dosyası veya görsel açın.", "افتح أي ملف BMP أو صورة لعرضه هنا.", "打开任意 BMP 文件或图片即可在此显示。", "یہاں دکھانے کے لیے کوئی بھی BMP فائل یا تصویر کھولیں۔"),
        "Abre el video tutorial oficial paso a paso." to p("Open the official step-by-step video tutorial.", "Ouvrez le tutoriel vidéo officiel, étape par étape.", "Abra o vídeo tutorial oficial, passo a passo.", "Apri il video tutorial ufficiale passo passo.", "Resmi adım adım video eğitimini açın.", "افتح الفيديو التعليمي الرسمي خطوة بخطوة.", "打开官方分步视频教程。", "سرکاری مرحلہ وار ویڈیو ٹیوٹوریل کھولیں۔"),
        "Abre la guía completa oficial de Photon BMP." to p("Open the complete official Photon BMP guide.", "Ouvrez le guide officiel complet de Photon BMP.", "Abra o guia oficial completo do Photon BMP.", "Apri la guida ufficiale completa di Photon BMP.", "Photon BMP resmi kılavuzunun tamamını açın.", "افتح الدليل الرسمي الكامل لبرنامج Photon BMP.", "打开 Photon BMP 官方完整指南。", "Photon BMP کی مکمل سرکاری گائیڈ کھولیں۔"),
        "Cambia entre 9 idiomas en tiempo real (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文)." to p("Switch between 9 languages in real time (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "Basculez entre 9 langues en temps réel (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "Alterne entre 9 idiomas em tempo real (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "Passa tra 9 lingue in tempo reale (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "9 dil arasında gerçek zamanlı geçiş yapın (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "بدّل بين 9 لغات في الوقت الفعلي (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文).", "在 9 种语言之间实时切换（Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文）。", "9 زبانوں کے درمیان فوری تبدیلی کریں (Español, English, اردو, Français, Português, Italiano, Türkçe, العربية, 中文)۔"),
        "Coloca un logo, dibujo o motivo sobre tu diseño actual con alineación píxel a píxel." to p("Place a logo, drawing or motif over your current design with pixel-perfect alignment.", "Placez un logo, un dessin ou un motif sur votre création actuelle, avec un alignement au pixel près.", "Posicione um logotipo, desenho ou motivo sobre o seu desenho atual com alinhamento pixel a pixel.", "Posiziona un logo, un disegno o un motivo sul tuo disegno attuale con allineamento pixel per pixel.", "Geçerli tasarımınızın üzerine piksel piksel hizalamayla logo, çizim veya desen yerleştirin.", "ضع شعاراً أو رسماً أو نقشاً فوق تصميمك الحالي بمحاذاة دقيقة على مستوى البكسل.", "将标志、图画或图案放到当前设计上，并逐像素精确对齐。", "اپنے موجودہ ڈیزائن پر لوگو، ڈرائنگ یا موٹیف پکسل در پکسل درستگی سے رکھیں۔"),
        "Comparte el enlace directo para descargar Photon BMP en Windows." to p("Share the direct link to download Photon BMP on Windows.", "Partagez le lien direct pour télécharger Photon BMP sur Windows.", "Compartilhe o link direto para baixar o Photon BMP no Windows.", "Condividi il link diretto per scaricare Photon BMP su Windows.", "Photon BMP'yi Windows'a indirmek için doğrudan bağlantıyı paylaşın.", "شارك الرابط المباشر لتنزيل Photon BMP على Windows.", "分享在 Windows 上下载 Photon BMP 的直接链接。", "Windows پر Photon BMP ڈاؤن لوڈ کرنے کا براہ راست لنک شیئر کریں۔"),
        "Comprime todos los archivos .bmp de una carpeta a RLE8 sin pérdida sin modificar los originales." to p("Compress every .bmp file in a folder to lossless RLE8 without modifying the originals.", "Compressez tous les fichiers .bmp d'un dossier en RLE8 sans perte, sans modifier les originaux.", "Comprima todos os arquivos .bmp de uma pasta para RLE8 sem perdas, sem alterar os originais.", "Comprimi tutti i file .bmp di una cartella in RLE8 senza perdite, senza modificare gli originali.", "Bir klasördeki tüm .bmp dosyalarını orijinalleri değiştirmeden kayıpsız RLE8'e sıkıştırın.", "اضغط جميع ملفات .bmp في مجلد إلى RLE8 بدون فقدان، دون تعديل الأصلية.", "将文件夹中的所有 .bmp 文件无损压缩为 RLE8，且不修改原文件。", "کسی فولڈر کی تمام .bmp فائلوں کو اصل میں تبدیلی کیے بغیر بغیر نقصان RLE8 میں کمپریس کریں۔"),
        "Comprueba si hay una versión nueva en GitHub Releases y la instala directamente." to p("Check GitHub Releases for a new version and install it directly.", "Vérifie les nouveautés sur GitHub Releases et installe la nouvelle version directement.", "Verifica se há uma nova versão no GitHub Releases e a instala diretamente.", "Controlla su GitHub Releases se c'è una nuova versione e installala direttamente.", "GitHub Releases'ta yeni sürüm var mı kontrol edin ve doğrudan kurun.", "تحقق من وجود إصدار جديد على GitHub Releases وثبّته مباشرة.", "检查 GitHub Releases 上是否有新版本并直接安装。", "GitHub Releases پر نیا ورژن چیک کریں اور براہ راست انسٹال کریں۔"),
        "Crea un BMP 8-bit exacto desde cero eligiendo el ancho y alto en píxeles." to p("Create an exact 8-bit BMP from scratch by choosing width and height in pixels.", "Créez un BMP 8 bits exact à partir de zéro en choisissant la largeur et la hauteur en pixels.", "Crie um BMP de 8 bits exato do zero, escolhendo largura e altura em pixels.", "Crea da zero un BMP a 8 bit esatto scegliendo larghezza e altezza in pixel.", "Genişlik ve yüksekliği piksel olarak seçerek sıfırdan tam 8 bit BMP oluşturun.", "أنشئ ملف BMP ‏8 بت دقيقاً من الصفر باختيار العرض والارتفاع بالبكسل.", "从零创建精确的 8 位 BMP，自行设定宽度和高度（像素）。", "چوڑائی اور اونچائی پکسلز میں منتخب کر کے شروع سے درست 8-bit BMP بنائیں۔"),
        "Crear un diseño nuevo con medidas exactas" to p("Create a new design with exact dimensions", "Créer un nouveau dessin avec des dimensions exactes", "Criar um novo desenho com medidas exatas", "Crea un nuovo disegno con misure esatte", "Tam ölçülerle yeni bir tasarım oluşturun", "أنشئ تصميماً جديداً بأبعاد دقيقة", "按精确尺寸新建设计", "درست پیمائش کے ساتھ نیا ڈیزائن بنائیں"),
        "Dibuja simultáneamente en simetría sobre el eje vertical." to p("Draw simultaneously in symmetry across the vertical axis.", "Dessinez simultanément en symétrie par rapport à l'axe vertical.", "Desenhe simultaneamente em simetria em relação ao eixo vertical.", "Disegna contemporaneamente in simmetria rispetto all'asse verticale.", "Dikey eksene göre simetrik olarak aynı anda çizin.", "ارسم بشكل متماثل في الوقت نفسه حول المحور العمودي.", "沿垂直轴对称同步绘制。", "عمودی محور پر ہم آہنگی کے ساتھ بیک وقت ڈرا کریں۔"),
        "EDITABLE" to p("EDITABLE", "MODIFIABLE", "EDITÁVEL", "MODIFICABILE", "DÜZENLENEBİLİR", "قابل للتحرير", "可编辑", "قابلِ ترمیم"),
        "Elige una carpeta con tus archivos o toca + para crear un lienzo nuevo." to p("Choose a folder with your files, or tap + to create a new canvas.", "Choisissez un dossier contenant vos fichiers, ou touchez + pour créer une nouvelle toile.", "Escolha uma pasta com seus arquivos ou toque em + para criar uma nova tela.", "Scegli una cartella con i tuoi file, oppure tocca + per creare una nuova tela.", "Dosyalarınızın olduğu bir klasör seçin veya yeni tuval oluşturmak için + simgesine dokunun.", "اختر مجلداً يحتوي على ملفاتك، أو اضغط + لإنشاء لوحة جديدة.", "选择包含文件的文件夹，或点按 + 新建画布。", "اپنی فائلوں والا فولڈر منتخب کریں یا نیا کینوس بنانے کے لیے + دبائیں۔"),
        "Importar logos y dibujos a curvas limpias" to p("Import logos and drawings as clean curves", "Importer des logos et des dessins en courbes nettes", "Importar logotipos e desenhos como curvas limpas", "Importa loghi e disegni come curve pulite", "Logoları ve çizimleri temiz eğriler olarak içe aktarın", "استورد الشعارات والرسومات كمنحنيات نظيفة", "将标志和图画导入为干净的曲线", "لوگو اور ڈرائنگ کو صاف کروز کی صورت میں درآمد کریں"),
        "Muestra el eje central (50%) y los cuartos (25% / 75%) sobre el lienzo." to p("Show the center axis (50%) and quarters (25% / 75%) on the canvas.", "Affiche l'axe central (50 %) et les quarts (25 % / 75 %) sur la toile.", "Mostra o eixo central (50%) e os quartos (25% / 75%) na tela.", "Mostra l'asse centrale (50%) e i quarti (25% / 75%) sulla tela.", "Tuvalde merkez eksenini (%50) ve çeyrekleri (%25 / %75) gösterin.", "اعرض المحور المركزي (50٪) والأرباع (25٪ / 75٪) على اللوحة.", "在画布上显示中心轴 (50%) 和四分位 (25% / 75%)。", "کینوس پر مرکزی محور (50%) اور چوتھائی حصے (25% / 75%) دکھائیں۔"),
        "Muestra líneas divisorias entre cada píxel al hacer zoom, igual que MS Paint y Photoshop." to p("Show divider lines between each pixel when zooming, just like MS Paint and Photoshop.", "Affiche les lignes de séparation entre chaque pixel lors du zoom, comme MS Paint et Photoshop.", "Mostra linhas divisórias entre cada pixel ao ampliar, como no MS Paint e no Photoshop.", "Mostra le linee divisorie tra ogni pixel durante lo zoom, come MS Paint e Photoshop.", "Yakınlaştırırken her piksel arasında ayırıcı çizgiler gösterin; MS Paint ve Photoshop'taki gibi.", "اعرض الخطوط الفاصلة بين كل بكسل عند التكبير، تماماً مثل MS Paint وPhotoshop.", "缩放时显示每个像素之间的分隔线，与 MS Paint 和 Photoshop 相同。", "زوم کرتے وقت ہر پکسل کے درمیان فاصل لکیریں دکھائیں، بالکل MS Paint اور Photoshop کی طرح۔"),
        "Máx. por fila" to p("Max. per row", "Max. par rangée", "Máx. por carreira", "Max. per rango", "Satır başına maks.", "الحد الأقصى لكل صف", "每行最大值", "فی صف زیادہ سے زیادہ"),
        "No se pudo abrir este archivo reciente" to p("This recent file could not be opened", "Impossible d'ouvrir ce fichier récent", "Não foi possível abrir este arquivo recente", "Impossibile aprire questo file recente", "Bu son dosya açılamadı", "تعذر فتح هذا الملف الأخير", "无法打开此最近文件", "یہ حالیہ فائل نہیں کھل سکی"),
        "PROTEGIDO" to p("PROTECTED", "PROTÉGÉ", "PROTEGIDO", "PROTETTO", "KORUMALI", "محمي", "已保护", "محفوظ"),
        "Permite leer tus imágenes y archivos BMP para mostrarlos aquí con filtros." to p("Allow access to your images and BMP files to display them here with filters.", "Autorisez la lecture de vos images et fichiers BMP pour les afficher ici avec des filtres.", "Permita a leitura das suas imagens e arquivos BMP para exibi-los aqui com filtros.", "Consenti la lettura delle tue immagini e dei file BMP per mostrarli qui con i filtri.", "Görsellerinizi ve BMP dosyalarınızı burada filtrelerle göstermek için okuma izni verin.", "اسمح بقراءة صورك وملفات BMP لعرضها هنا مع المرشحات.", "允许读取您的图片和 BMP 文件，以便在此处使用筛选显示。", "اپنی تصاویر اور BMP فائلیں یہاں فلٹرز کے ساتھ دکھانے کے لیے پڑھنے کی اجازت دیں۔"),
        "Personaliza el tema visual de toda la aplicación y el fondo del lienzo." to p("Customize the app's visual theme and the canvas background.", "Personnalisez le thème visuel de l'application et le fond de la toile.", "Personalize o tema visual de todo o aplicativo e o fundo da tela.", "Personalizza il tema visivo di tutta l'app e lo sfondo della tela.", "Uygulamanın görsel temasını ve tuval arka planını özelleştirin.", "خصّص المظهر المرئي للتطبيق بالكامل وخلفية اللوحة.", "自定义整个应用的视觉主题和画布背景。", "پوری ایپ کی ظاہری تھیم اور کینوس کا پس منظر حسبِ پسند بنائیں۔"),
        "Recorrido paso a paso que te enseña los menús flotantes, el abanico giratorio y los gestos de pulsación larga." to p("A step-by-step tour that teaches you the floating menus, the rotating fan and long-press gestures.", "Une visite pas à pas qui vous apprend les menus flottants, l'éventail rotatif et les gestes d'appui long.", "Um passeio passo a passo que ensina os menus flutuantes, o leque giratório e os gestos de toque longo.", "Un percorso passo passo che ti insegna i menu fluttuanti, il ventaglio rotante e i gesti di pressione lunga.", "Kayar menüleri, döner yelpazeyi ve uzun basma hareketlerini öğreten adım adım tur.", "جولة خطوة بخطوة تُعلّمك القوائم العائمة والمروحة الدوّارة وإيماءات الضغط المطوّل.", "分步导览，教你使用浮动菜单、旋转扇形菜单和长按手势。", "مرحلہ وار دورہ جو آپ کو فلوٹنگ مینو، گھومتے ہوئے فین مینو اور دیر تک دبانے کے اشارے سکھاتا ہے۔"),
        "Seleccionar BMP o imagen desde el dispositivo" to p("Select a BMP or image from the device", "Sélectionner un BMP ou une image depuis l'appareil", "Selecionar BMP ou imagem do dispositivo", "Seleziona un BMP o un'immagine dal dispositivo", "Cihazdan BMP veya görsel seçin", "اختر ملف BMP أو صورة من الجهاز", "从设备中选择 BMP 或图片", "آلے سے BMP یا تصویر منتخب کریں"),
        "Vuelve a la pantalla principal con tu galería local, filtros por tipo y últimos trabajos." to p("Return to the home screen with your local gallery, type filters and latest works.", "Revenez à l'écran principal avec votre galerie locale, les filtres par type et vos derniers travaux.", "Volte à tela principal com sua galeria local, filtros por tipo e trabalhos recentes.", "Torna alla schermata principale con la tua galleria locale, i filtri per tipo e gli ultimi lavori.", "Yerel galeriniz, tür filtreleri ve son çalışmalarınızla ana ekrana dönün.", "عُد إلى الشاشة الرئيسية مع معرضك المحلي ومرشحات النوع وأحدث أعمالك.", "返回主屏幕，查看本地图库、类型筛选和最新作品。", "اپنی مقامی گیلری، قسم کے فلٹرز اور تازہ ترین کاموں کے ساتھ مرکزی اسکرین پر واپس جائیں۔"),
        "Un color protegido no lo tocan el contorno, el relleno ni las limpiezas (Refinar Bordes, Perfección). Quita la protección para volver a editarlo." to p("A protected color is not touched by contour, fill or the cleanup tools (Edge Refine, Perfection). Remove the protection to edit it again.", "Une couleur protégée n'est touchée ni par le contour, ni par le remplissage, ni par les nettoyages (Affiner les bords, Perfection). Retirez la protection pour la modifier à nouveau.", "Uma cor protegida não é tocada pelo contorno, pelo preenchimento nem pelas limpezas (Refinar Bordas, Perfeição). Remova a proteção para voltar a editá-la.", "Un colore protetto non viene toccato da contorno, riempimento né dalle pulizie (Affina bordi, Perfezione). Rimuovi la protezione per modificarlo di nuovo.", "Korumalı bir renge kontur, dolgu ve temizleme araçları (Kenar Düzeltme, Mükemmellik) dokunmaz. Tekrar düzenlemek için korumayı kaldırın.", "اللون المحمي لا يمسّه الحد ولا التعبئة ولا أدوات التنظيف (تحسين الحواف، الإتقان). أزل الحماية لتعديله من جديد.", "受保护的颜色不会被描边、填充和清理工具（边缘优化、完美处理）触及。取消保护后即可再次编辑。", "محفوظ رنگ کو خاکہ، بھرائی اور صفائی کے اوزار (کنارے صاف کریں، پرفیکشن) نہیں چھوتے۔ دوبارہ بدلنے کے لیے تحفظ ختم کریں۔"),
        "Para proteger un solo color: mantén presionado 2 segundos cualquier color de la paleta y toca «Proteger este color». Los colores protegidos no los modifican el contorno, el relleno ni las limpiezas." to p("To protect a single color: press and hold any palette color for 2 seconds and tap 'Protect this color'. Protected colors are not modified by contour, fill or cleanup tools.", "Pour protéger une seule couleur : maintenez n'importe quelle couleur de la palette pendant 2 secondes et touchez « Protéger cette couleur ». Les couleurs protégées ne sont modifiées ni par le contour, ni par le remplissage, ni par les nettoyages.", "Para proteger uma só cor: segure qualquer cor da paleta por 2 segundos e toque em «Proteger esta cor». As cores protegidas não são modificadas pelo contorno, pelo preenchimento nem pelas limpezas.", "Per proteggere un solo colore: tieni premuto 2 secondi un colore della tavolozza e tocca «Proteggi questo colore». I colori protetti non vengono modificati da contorno, riempimento né pulizie.", "Tek bir rengi korumak için: paletteki herhangi bir renge 2 saniye basılı tutun ve 'Bu rengi koru'ya dokunun. Korumalı renkleri kontur, dolgu ve temizleme araçları değiştirmez.", "لحماية لون واحد فقط: اضغط مطولاً ثانيتين على أي لون في اللوحة ثم اضغط «حماية هذا اللون». الألوان المحمية لا تعدّلها أدوات الحد والتعبئة والتنظيف.", "只保护一种颜色：长按调色板中的任意颜色 2 秒，然后点击“保护此颜色”。受保护的颜色不会被描边、填充和清理工具修改。", "ایک ہی رنگ محفوظ کرنے کے لیے: پیلیٹ کے کسی رنگ کو 2 سیکنڈ دبائے رکھیں اور «اس رنگ کو محفوظ کریں» دبائیں۔ محفوظ رنگوں کو خاکہ، بھرائی اور صفائی کے اوزار نہیں بدلتے۔"),
        "Arrastra los bordes o las esquinas del recuadro, o ajusta los valores numéricos de abajo, y al final toca «Recortar»." to p("Drag the edges or corners of the frame, or adjust the numeric values below, and finally tap 'Crop'.", "Faites glisser les bords ou les coins du cadre, ou ajustez les valeurs numériques ci-dessous, puis touchez « Recadrer ».", "Arraste as bordas ou os cantos do quadro, ou ajuste os valores numéricos abaixo, e no final toque em «Recortar».", "Trascina i bordi o gli angoli del riquadro, oppure regola i valori numerici sotto, e alla fine tocca «Ritaglia».", "Çerçevenin kenarlarını veya köşelerini sürükleyin ya da aşağıdaki sayısal değerleri ayarlayın ve son olarak 'Kırp'a dokunun.", "اسحب حواف الإطار أو زواياه، أو عدّل القيم الرقمية بالأسفل، وفي النهاية اضغط «قص».", "拖动边框的边缘或角落，或调整下方的数值，最后点击“裁剪”。", "فریم کے کنارے یا کونے گھسیٹیں، یا نیچے دی گئی قدریں بدلیں، اور آخر میں «کروپ کریں» دبائیں۔"),
        "Selección de Área" to p("Area Selection", "Sélection de zone", "Seleção de área", "Selezione area", "Alan Seçimi", "تحديد المنطقة", "区域选择", "ایریا منتخب کریں"),
        "Elipse / Círculo" to p("Ellipse / Circle", "Ellipse / Cercle", "Elipse / Círculo", "Ellisse / Cerchio", "Elips / Daire", "إهليجي / دائرة", "椭圆/圆形", "بیضوی / دائرہ"),
        "Recortar Lienzo" to p("Crop Canvas", "Recadrer la toile", "Recortar a tela", "Ritaglia tela", "Tuvali Kırp", "قص اللوحة", "裁剪画布", "کینوس کروپ کریں"),
        "Toca cualquier figura o capa para moverla, redimensionarla, girarla, duplicarla o confirmarla sobre el lienzo. Con las flechas ±1 puedes ajustar píxel a píxel." to p("Tap any shape or layer to move, resize, rotate, duplicate or confirm it on the canvas. With the ±1 arrows you can adjust pixel by pixel.", "Touchez n'importe quelle forme ou calque pour le déplacer, le redimensionner, le faire pivoter, le dupliquer ou le valider sur la toile. Les flèches ±1 ajustent pixel par pixel.", "Toque em qualquer figura ou camada para mover, redimensionar, girar, duplicar ou confirmar sobre a tela. Com as setas ±1 você ajusta pixel a pixel.", "Tocca qualsiasi forma o livello per spostarlo, ridimensionarlo, ruotarlo, duplicarlo o confermarlo sulla tela. Con le frecce ±1 regoli pixel per pixel.", "Bir şekli veya katmanı taşımak, yeniden boyutlandırmak, döndürmek, çoğaltmak veya tuvalde onaylamak için dokunun. ±1 oklarıyla piksel piksel ayarlayabilirsiniz.", "المس أي شكل أو طبقة لنقلها أو تغيير حجمها أو تدويرها أو مضاعفتها أو تثبيتها على اللوحة. وبأسهم ±1 يمكنك الضبط بكسلًا ببكسل.", "点击任意图形或图层即可移动、缩放、旋转、复制或将其确认到画布上。用 ±1 箭头可逐像素调整。", "کسی بھی شکل یا لیئر کو چھو کر اسے حرکت دیں، سائز بدلیں، گھمائیں، نقل بنائیں یا کینوس پر طے کریں۔ ±1 تیروں سے پکسل بہ پکسل ایڈجسٹ کر سکتے ہیں۔"),
        "Dibuja un rectángulo sobre una zona exacta para copiarla, recortarla o rellenarla. Incluye guías verdes y flechas de precisión para no fallar con el dedo." to p("Draw a rectangle over an exact area to copy, cut or fill it. It includes green guides and precision arrows so your finger does not miss.", "Dessinez un rectangle sur une zone précise pour la copier, la découper ou la remplir. Guides verts et flèches de précision inclus pour ne pas rater avec le doigt.", "Desenhe um retângulo sobre uma zona exata para copiar, recortar ou preencher. Inclui guias verdes e setas de precisão para não errar com o dedo.", "Disegna un rettangolo su una zona esatta per copiarla, ritagliarla o riempirla. Include guide verdi e frecce di precisione per non sbagliare con il dito.", "Tam bir alanı kopyalamak, kesmek veya doldurmak için üzerine dikdörtgen çizin. Parmakla kaçırmamanız için yeşil kılavuzlar ve hassas oklar içerir.", "ارسم مستطيلاً فوق منطقة محددة لنسخها أو قصها أو تعبئتها. يتضمن أدلة خضراء وأسهم دقة حتى لا يخطئ إصبعك.", "在确切区域上绘制矩形以复制、裁剪或填充它。包含绿色参考线和精确箭头，避免手指点错。", "کسی مخصوص حصے پر مستطیل بنائیں تاکہ اسے کاپی، کاٹ یا بھرا جا سکے۔ انگلی سے غلطی نہ ہو اس کے لیے سبز گائیڈز اور درست تیر شامل ہیں۔"),
        "Desplaza la vista sin dibujar accidentalmente. También puedes mover y hacer zoom hasta 80× con dos dedos en cualquier herramienta." to p("Pans the view without drawing by accident. You can also move and zoom up to 80× with two fingers in any tool.", "Déplace la vue sans dessiner par accident. Vous pouvez aussi déplacer et zoomer jusqu'à 80× avec deux doigts dans n'importe quel outil.", "Desloca a vista sem desenhar sem querer. Você também pode mover e dar zoom até 80× com dois dedos em qualquer ferramenta.", "Sposta la vista senza disegnare per sbaglio. Puoi anche spostare e zoomare fino a 80× con due dita in qualsiasi strumento.", "Yanlışlıkla çizmeden görünümü kaydırır. Ayrıca herhangi bir araçta iki parmakla taşıyabilir ve 80×'e kadar yakınlaştırabilirsiniz.", "يحرّك العرض دون الرسم بالخطأ. يمكنك أيضًا التحريك والتكبير حتى 80× بإصبعين في أي أداة.", "平移视图而不会误画。在任何工具中也可以用双指移动并放大至 80 倍。", "غلطی سے ڈرا کیے بغیر منظر گھمائیں۔ کسی بھی ٹول میں دو انگلیوں سے حرکت اور 80 گنا تک زوم بھی کر سکتے ہیں۔"),
        "Dibuja a mano alzada con precisión exacta de 8 bits (cero anti-aliasing). Ajusta el grosor desde el icono de ajustes." to p("Draws freehand with exact 8-bit precision (zero anti-aliasing). Adjust the thickness from the settings icon.", "Dessine à main levée avec une précision exacte de 8 bits (zéro anti-crénelage). Réglez l'épaisseur depuis l'icône de réglages.", "Desenha à mão livre com precisão exata de 8 bits (zero anti-aliasing). Ajuste a espessura no ícone de ajustes.", "Disegna a mano libera con precisione esatta a 8 bit (zero anti-aliasing). Regola lo spessore dall'icona delle impostazioni.", "Tam 8-bit hassasiyetle (sıfır anti-aliasing) serbest çizim yapar. Kalınlığı ayarlar simgesinden ayarlayın.", "يرسم بحرية اليد بدقة 8 بت تامة (بدون تنعيم حواف). عدّل السُمك من أيقونة الإعدادات.", "以精确的 8 位精度手绘（零抗锯齿）。在设置图标中调整粗细。", "8-بٹ مکمل درستگی کے ساتھ فری ہینڈ بنائیں (کوئی اینٹی ایلائیسنگ نہیں)۔ موٹائی سیٹنگز آئیکن سے بدلیں۔"),
        "Traza líneas limpias de un punto a otro. Activa «Snap 15°» en grosor para bloquear ángulos horizontales, verticales o diagonales perfectas." to p("Traces clean lines from one point to another. Enable 'Snap 15°' in thickness to lock perfect horizontal, vertical or diagonal angles.", "Trace des lignes nettes d'un point à l'autre. Activez « Accrochage 15° » dans l'épaisseur pour verrouiller des angles horizontaux, vertaux ou diagonaux parfaits.", "Traça linhas limpas de um ponto a outro. Ative «Snap 15°» na espessura para travar ângulos horizontais, verticais ou diagonais perfeitos.", "Traccia linee pulite da un punto all'altro. Attiva «Snap 15°» nello spessore per bloccare angoli orizzontali, verticali o diagonali perfetti.", "Bir noktadan diğerine temiz çizgiler çizer. Mükemmel yatay, dikey veya çapraz açıları kilitlemek için kalınlıkta '15° Yapış'ı açın.", "يرسم خطوطًا نظيفة من نقطة إلى أخرى. فعّل «الالتقاط 15°» في السُمك لتثبيت زوايا أفقية أو عمودية أو قطرية مثالية.", "从一点到另一点绘制干净的直线。在粗细中启用“吸附 15°”可锁定完美的水平、垂直或对角角度。", "ایک نقطے سے دوسرے تک صاف لائنیں بنائیں۔ مکمل افقی، عمودی یا ترچھی زاویے مقفل کرنے کے لیے موٹائی میں «15° اسنیپ» آن کریں۔"),
        "Dibuja curvas suaves ajustando sus nodos de control antes de confirmar. Ideal para contornos orgánicos, siluetas y logotipos." to p("Draws smooth curves by adjusting their control nodes before confirming. Ideal for organic contours, silhouettes and logos.", "Dessine des courbes douces en ajustant leurs nœuds de contrôle avant de valider. Idéal pour contours organiques, silhouettes et logos.", "Desenha curvas suaves ajustando seus nós de controle antes de confirmar. Ideal para contornos orgânicos, silhuetas e logotipos.", "Disegna curve morbide regolando i nodi di controllo prima di confermare. Ideale per contorni organici, sagome e loghi.", "Onaylamadan önce kontrol düğümlerini ayarlayarak yumuşak eğriler çizer. Organik konturlar, siluetler ve logolar için idealdir.", "يرسم منحنيات ناعمة بضبط عُقد التحكم قبل التأكيد. مثالي للحدود العضوية والصور الظلية والشعارات.", "在确认前调整控制节点，绘制平滑曲线。非常适合有机轮廓、剪影和标志。", "تصدیق سے پہلے کنٹرول نوڈز ایڈجسٹ کر کے ہموار کرو بنائیں۔ قدرتی خاکوں، سلوٹ اور لوگو کے لیے بہترین۔"),
        "Rellena una región cerrada con el color activo o con un patrón. Usa doble confirmación para revisar el resultado antes de aplicarlo." to p("Fills a closed region with the active color or a pattern. It uses double confirmation to review the result before applying it.", "Remplit une région fermée avec la couleur active ou un motif. Double confirmation pour vérifier le résultat avant de l'appliquer.", "Preenche uma região fechada com a cor ativa ou um padrão. Usa confirmação dupla para revisar o resultado antes de aplicar.", "Riempie una regione chiusa con il colore attivo o un motivo. Usa la doppia conferma per controllare il risultato prima di applicarlo.", "Kapalı bir bölgeyi aktif renkle veya bir desenle doldurur. Uygulamadan önce sonucu gözden geçirmek için çift onay kullanır.", "يملأ منطقة مغلقة باللون النشط أو بنمط. يستخدم تأكيدًا مزدوجًا لمراجعة النتيجة قبل التطبيق.", "用当前颜色或花型填充封闭区域。应用前会二次确认以便检查结果。", "بند حصے کو فعال رنگ یا پیٹرن سے بھریں۔ لگانے سے پہلے نتیجہ دیکھنے کے لیے دوہری تصدیق استعمال ہوتی ہے۔"),
        "Cambia todos los píxeles de un mismo color en todo el diseño (o en la zona elegida) por el color activo, respetando los colores protegidos." to p("Changes every pixel of one color in the whole design (or in the chosen area) to the active color, respecting protected colors.", "Remplace tous les pixels d'une même couleur dans tout le dessin (ou dans la zone choisie) par la couleur active, en respectant les couleurs protégées.", "Troca todos os pixels de uma mesma cor em todo o desenho (ou na zona escolhida) pela cor ativa, respeitando as cores protegidas.", "Cambia tutti i pixel di uno stesso colore in tutto il disegno (o nella zona scelta) con il colore attivo, rispettando i colori protetti.", "Tasarımın tamamındaki (veya seçilen alandaki) aynı renkteki tüm pikselleri, korumalı renklere dokunmadan aktif renkle değiştirir.", "يغيّر كل بكسلات لون واحد في التصميم كله (أو في المنطقة المختارة) إلى اللون النشط، مع احترام الألوان المحمية.", "将整个设计（或所选区域）中同一颜色的所有像素换成当前颜色，并避开受保护的颜色。", "پورے ڈیزائن (یا منتخب حصے) میں ایک ہی رنگ کے تمام پکسلز کو فعال رنگ سے بدلیں، محفوظ رنگوں کو چھوئے بغیر۔"),
        "Copia el color exacto de cualquier píxel del lienzo y lo convierte automáticamente en tu color activo." to p("Copies the exact color of any pixel on the canvas and automatically makes it your active color.", "Copie la couleur exacte de n'importe quel pixel de la toile et en fait automatiquement votre couleur active.", "Copia a cor exata de qualquer pixel da tela e a torna automaticamente sua cor ativa.", "Copia il colore esatto di qualsiasi pixel della tela e lo rende automaticamente il tuo colore attivo.", "Tuvaldeki herhangi bir pikselin tam rengini kopyalar ve otomatik olarak aktif renginiz yapar.", "ينسخ اللون الدقيق لأي بكسل على اللوحة ويجعله تلقائيًا لونك النشط.", "复制画布上任意像素的确切颜色，并自动将其设为当前颜色。", "کینوس کے کسی بھی پکسل کا اصل رنگ کاپی کر کے خودکار طور پر آپ کا فعال رنگ بنا دیں۔"),
        "Pinta un borde alrededor de un color usando otro color. Pasos: 1) mantén presionado el color 2 segundos y toca «Contorno de este color…», 2) elige el color del borde y el grosor (1–3 px), 3) en «Colores afectados» toca «Proteger» en los vecinos que no deben cambiar, y 4) revisa la vista previa y toca «Aplicar contorno». Los colores protegidos nunca se tocan." to p("Paints an edge around a color using another color. Steps: 1) press and hold the color for 2 seconds and tap 'Contour this color…', 2) pick the edge color and thickness (1–3 px), 3) in 'Affected colors' tap 'Protect' on neighbors that must not change, and 4) check the preview and tap 'Apply contour'. Protected colors are never touched.", "Peint un bord autour d'une couleur avec une autre couleur. Étapes : 1) maintenez la couleur 2 secondes et touchez « Contour de cette couleur… », 2) choisissez la couleur du bord et l'épaisseur (1–3 px), 3) dans « Couleurs affectées » touchez « Protéger » sur les voisins à ne pas changer, et 4) vérifiez l'aperçu et touchez « Appliquer le contour ». Les couleurs protégées ne sont jamais touchées.", "Pinta uma borda ao redor de uma cor usando outra cor. Passos: 1) segure a cor por 2 segundos e toque em «Contorno desta cor…», 2) escolha a cor da borda e a espessura (1–3 px), 3) em «Cores afetadas» toque em «Proteger» nos vizinhos que não devem mudar, e 4) confira a prévia e toque em «Aplicar contorno». As cores protegidas nunca são tocadas.", "Dipinge un bordo intorno a un colore usando un altro colore. Passaggi: 1) tieni premuto il colore 2 secondi e tocca «Contorno di questo colore…», 2) scegli il colore del bordo e lo spessore (1–3 px), 3) in «Colori interessati» tocca «Proteggi» sui vicini che non devono cambiare, e 4) controlla l'anteprima e tocca «Applica contorno». I colori protetti non vengono mai toccati.", "Bir rengin etrafına başka bir renkle kenar çizer. Adımlar: 1) renge 2 saniye basılı tutun ve 'Bu rengin konturu…' seçeneğine dokunun, 2) kenar rengini ve kalınlığı (1–3 px) seçin, 3) 'Etkilenen renkler' bölümünde değişmemesi gereken komşularda 'Koru'ya dokunun ve 4) önizlemeyi kontrol edip 'Konturu uygula'ya dokunun. Korumalı renklere asla dokunulmaz.", "يرسم حدًا حول لون باستخدام لون آخر. الخطوات: 1) اضغط مطولاً على اللون ثانيتين واضغط «حدود هذا اللون…»، 2) اختر لون الحد وسُمكه (1–3 بكسل)، 3) في «الألوان المتأثرة» اضغط «حماية» على الجيران الذين يجب ألا يتغيروا، و4) راجع المعاينة واضغط «تطبيق الحد». الألوان المحمية لا تُمسّ أبدًا.", "用另一种颜色在一个颜色周围绘制边缘。步骤：1）长按该颜色 2 秒并点击“为此颜色描边…”，2）选择边缘颜色和粗细（1–3 像素），3）在“受影响的颜色”中点击不能更改的相邻颜色旁的“保护”，4）检查预览并点击“应用描边”。受保护的颜色永远不会被触及。", "ایک رنگ کے گرد دوسرے رنگ سے کنارہ بنائیں۔ مراحل: 1) رنگ کو 2 سیکنڈ دبائے رکھیں اور «اس رنگ کا خاکہ بنائیں…» دبائیں، 2) کنارے کا رنگ اور موٹائی (1–3 پکسل) منتخب کریں، 3) «متاثرہ رنگ» میں ان پڑوسیوں پر «محفوظ کریں» دبائیں جو نہیں بدلنے چاہئیں، اور 4) پریویو دیکھ کر «خاکہ لگائیں» دبائیں۔ محفوظ رنگوں کو کبھی نہیں چھوا جاتا۔"),
        "Crea rectángulos editables con borde o rellenos. Al usarlo aparecen opciones rápidas para extender a todo lo alto, ancho o ambos." to p("Creates editable rectangles with border or fill. When used, quick options appear to extend to full height, width or both.", "Crée des rectangles modifiables avec bord ou remplissage. À l'usage, des options rapides apparaissent pour étendre à toute la hauteur, la largeur ou les deux.", "Cria retângulos editáveis com borda ou preenchimento. Ao usar, aparecem opções rápidas para estender a toda a altura, largura ou ambos.", "Crea rettangoli modificabili con bordo o riempimento. Quando lo usi compaiono opzioni rapide per estendere a tutta l'altezza, larghezza o entrambi.", "Kenarlıklı veya dolgulu düzenlenebilir dikdörtgenler oluşturur. Kullandığınızda tam yüksekliğe, genişliğe veya ikisine birden uzatma seçenekleri çıkar.", "ينشئ مستطيلات قابلة للتحرير بحد أو تعبئة. عند الاستخدام تظهر خيارات سريعة للتمديد إلى كامل الارتفاع أو العرض أو كليهما.", "创建带边框或填充的可编辑矩形。使用时会出现快速选项，可扩展到全高、全宽或两者。", "کنارے یا بھرائی والے قابلِ تدوین مستطیل بنائیں۔ استعمال پر پورے قد، چوڑائی یا دونوں تک پھیلانے کے فوری اختیارات آتے ہیں۔"),
        "Dibuja óvalos y círculos exactos como capa editable antes de fijarlos al lienzo. Incluye guías verdes de alineación." to p("Draws exact ovals and circles as an editable layer before fixing them to the canvas. Includes green alignment guides.", "Dessine des ovales et cercles exacts comme calque modifiable avant de les fixer sur la toile. Guides verts d'alignement inclus.", "Desenha ovais e círculos exatos como camada editável antes de fixá-los na tela. Inclui guias verdes de alinhamento.", "Disegna ovali e cerchi esatti come livello modificabile prima di fissarli sulla tela. Include guide verdi di allineamento.", "Tuvale sabitlemeden önce düzenlenebilir katman olarak tam oval ve daireler çizer. Yeşil hizalama kılavuzları içerir.", "يرسم أشكالاً بيضوية ودوائر دقيقة كطبقة قابلة للتحرير قبل تثبيتها على اللوحة. يتضمن أدلة محاذاة خضراء.", "先以可编辑图层的形式绘制精确的椭圆和圆形，再将其固定到画布上。包含绿色对齐参考线。", "کینوس پر طے کرنے سے پہلے قابلِ تدوین لیئر کے طور پر درست بیضوی اور دائرے بنائیں۔ سبز سیدھ گائیڈز شامل ہیں۔"),
        "Crea triángulos escalables y rotables con borde exacto o relleno, respetando siempre tu paleta de 8 bits." to p("Creates scalable, rotatable triangles with exact border or fill, always respecting your 8-bit palette.", "Crée des triangles redimensionnables et rotatifs avec bord exact ou remplissage, en respectant toujours votre palette 8 bits.", "Cria triângulos escaláveis e giráveis com borda exata ou preenchimento, respeitando sempre sua paleta de 8 bits.", "Crea triangoli scalabili e ruotabili con bordo esatto o riempimento, rispettando sempre la tua tavolozza a 8 bit.", "8-bit paletinize her zaman uyan, tam kenarlıklı veya dolgulu, ölçeklenebilir ve döndürülebilir üçgenler oluşturur.", "ينشئ مثلثات قابلة للتحجيم والتدوير بحد دقيق أو تعبئة، مع احترام لوحة 8 بت دائمًا.", "创建可缩放、可旋转的三角形，边框精确或填充，并始终遵循您的 8 位调色板。", "درست کنارے یا بھرائی والے، سائز بدلنے اور گھمانے کے قابل مثلث بنائیں، ہمیشہ آپ کی 8-بٹ پیلیٹ کے مطابق۔"),
        "Explora, edita o crea texturas repetibles (checkers, tramas, puntadas y motivos) para rellenar figuras y áreas." to p("Browse, edit or create repeatable textures (checkers, weaves, stitches and motifs) to fill shapes and areas.", "Explorez, modifiez ou créez des textures répétables (damiers, trames, mailles et motifs) pour remplir formes et zones.", "Explore, edite ou crie texturas repetíveis (xadrez, tramas, pontos e motivos) para preencher figuras e áreas.", "Esplora, modifica o crea texture ripetibili (scacchi, trame, punti e motivi) per riempire forme e aree.", "Şekilleri ve alanları doldurmak için tekrarlanabilir dokulara (damalar, dokumalar, ilmekler ve desenler) göz atın, düzenleyin veya oluşturun.", "تصفّح أو عدّل أو أنشئ خامات قابلة للتكرار (مربعات، نسيج، غرز وزخارف) لتعبئة الأشكال والمناطق.", "浏览、编辑或创建可重复的纹理（棋盘格、编织、针法和图案），用于填充图形和区域。", "شکلیں اور حصے بھرنے کے لیے دہرائی جانے والی بناوٹیں (چیکر، بنائی، سلائیاں اور نقش) دیکھیں، بدلیں یا بنائیں۔"),
        "Administra las figuras e imágenes flotantes antes de fusionarlas al lienzo: oculta, bloquea, reordena o elimina cada capa." to p("Manages floating shapes and images before merging them into the canvas: hide, lock, reorder or delete each layer.", "Gérez les formes et images flottantes avant de les fusionner sur la toile : masquez, verrouillez, réordonnez ou supprimez chaque calque.", "Gerencia as figuras e imagens flutuantes antes de fundi-las na tela: oculte, bloqueie, reordene ou exclua cada camada.", "Gestisce forme e immagini fluttuanti prima di fonderle sulla tela: nascondi, blocca, riordina o elimina ogni livello.", "Tuvale birleştirmeden önce kayan şekilleri ve görselleri yönetin: her katmanı gizleyin, kilitleyin, yeniden sıralayın veya silin.", "يدير الأشكال والصور العائمة قبل دمجها في اللوحة: أخفِ أو اقفل أو أعد ترتيب أو احذف كل طبقة.", "在将浮动图形和图像合并到画布之前进行管理：隐藏、锁定、重新排序或删除每个图层。", "کینوس میں ملانے سے پہلے تیرتی شکلوں اور تصاویر کو سنبھالیں: ہر لیئر کو چھپائیں، مقفل کریں، ترتیب بدلیں یا حذف کریں۔"),
        "Cambia el grosor en píxeles de las herramientas, alterna entre «Solo borde» y «Relleno: Sí», y activa el bloqueo de ángulos (Snap 15°)." to p("Changes tool thickness in pixels, switches between 'Border only' and 'Fill: Yes', and enables angle locking (Snap 15°).", "Change l'épaisseur des outils en pixels, alterne entre « Bord seul » et « Remplissage : Oui », et active le verrouillage d'angles (Accrochage 15°).", "Muda a espessura das ferramentas em pixels, alterna entre «Só borda» e «Preenchimento: Sim», e ativa o travamento de ângulos (Snap 15°).", "Cambia lo spessore degli strumenti in pixel, alterna tra «Solo bordo» e «Riempimento: Sì», e attiva il blocco degli angoli (Snap 15°).", "Araç kalınlığını piksel olarak değiştirir, 'Yalnızca kenar' ile 'Dolgu: Evet' arasında geçiş yapar ve açı kilidini (15° Yapış) açar.", "يغيّر سُمك الأدوات بالبكسل، ويبدّل بين «الحد فقط» و«التعبئة: نعم»، ويفعّل قفل الزوايا (الالتقاط 15°).", "以像素为单位更改工具粗细，在“仅边框”和“填充：是”之间切换，并启用角度锁定（吸附 15°）。", "ٹولز کی موٹائی پکسل میں بدلیں، «صرف کنارہ» اور «بھرائی: جی ہاں» کے درمیان سوئچ کریں، اور زاویہ لاک (15° اسنیپ) آن کریں۔"),
        "Aplica limpieza automática (De-jag, ortogonales y colisiones) y separa el diseño en capas independientes por color con opacidad y cambio de fondo. Los colores protegidos no se modifican." to p("Applies automatic cleanup (De-jag, orthogonals and collisions) and separates the design into independent layers per color with opacity and background change. Protected colors are not modified.", "Applique un nettoyage automatique (De-jag, orthogonales et collisions) et sépare le dessin en calques indépendants par couleur avec opacité et changement de fond. Les couleurs protégées ne sont pas modifiées.", "Aplica limpeza automática (De-jag, ortogonais e colisões) e separa o desenho em camadas independentes por cor com opacidade e troca de fundo. As cores protegidas não são modificadas.", "Applica la pulizia automatica (De-jag, ortogonali e collisioni) e separa il disegno in livelli indipendenti per colore con opacità e cambio di sfondo. I colori protetti non vengono modificati.", "Otomatik temizlik (De-jag, dikey/yatay ve çarpışmalar) uygular ve tasarımı opaklık ve arka plan değişimiyle renge göre bağımsız katmanlara ayırır. Korumalı renkler değiştirilmez.", "يطبّق تنظيفًا تلقائيًا (إزالة التعرج، الخطوط المتعامدة والتصادمات) ويفصل التصميم إلى طبقات مستقلة حسب اللون مع العتامة وتغيير الخلفية. الألوان المحمية لا تُعدَّل.", "应用自动清理（去锯齿、正交和碰撞），并按颜色将设计分离为独立图层，可调整不透明度和背景。受保护的颜色不会被修改。", "خودکار صفائی (ڈی-جیگ، سیدھی لکیریں اور ٹکراؤ) لگائیں اور ڈیزائن کو رنگ کے حساب سے الگ لیئرز میں تقسیم کریں، دھندلاپن اور پس منظر تبدیلی کے ساتھ۔ محفوظ رنگ نہیں بدلتے۔"),
        "Convierte imágenes o el lienzo actual en curvas Bézier limpias estilo CorelDRAW y permite exportar SVG o aplicarlas sin anti-aliasing." to p("Converts images or the current canvas into clean CorelDRAW-style Bézier curves and lets you export SVG or apply them without anti-aliasing.", "Convertit des images ou la toile actuelle en courbes Bézier nettes style CorelDRAW et permet d'exporter en SVG ou de les appliquer sans anti-crénelage.", "Converte imagens ou a tela atual em curvas Bézier limpas estilo CorelDRAW e permite exportar SVG ou aplicá-las sem anti-aliasing.", "Converte immagini o la tela attuale in curve Bézier pulite stile CorelDRAW e permette di esportare SVG o applicarle senza anti-aliasing.", "Görselleri veya mevcut tuvali temiz CorelDRAW tarzı Bézier eğrilerine dönüştürür ve SVG dışa aktarmanıza veya anti-aliasing olmadan uygulamanıza izin verir.", "يحوّل الصور أو اللوحة الحالية إلى منحنيات بيزيه نظيفة بأسلوب CorelDRAW ويسمح بتصدير SVG أو تطبيقها بدون تنعيم حواف.", "将图像或当前画布转换为干净的 CorelDRAW 风格贝塞尔曲线，并可导出 SVG 或在无抗锯齿的情况下应用。", "تصاویر یا موجودہ کینوس کو صاف CorelDRAW طرز کے بیزیئر کرو میں بدلیں اور SVG برآمد کریں یا بغیر اینٹی ایلائیسنگ لگائیں۔"),
        "Ajusta visualmente los 4 bordes del lienzo o escribe las medidas exactas en píxeles para recortar tu diseño sin perder nitidez." to p("Visually adjust the 4 canvas edges or type the exact measures in pixels to crop your design without losing sharpness.", "Ajustez visuellement les 4 bords de la toile ou saisissez les mesures exactes en pixels pour recadrer votre dessin sans perdre en netteté.", "Ajuste visualmente as 4 bordas da tela ou digite as medidas exatas em pixels para recortar seu desenho sem perder nitidez.", "Regola visivamente i 4 bordi della tela o scrivi le misure esatte in pixel per ritagliare il tuo disegno senza perdere nitidezza.", "Tuvalin 4 kenarını görsel olarak ayarlayın veya netliği kaybetmeden tasarımınızı kırpmak için tam piksel ölçülerini yazın.", "عدّل حواف اللوحة الأربع بصريًا أو اكتب المقاسات الدقيقة بالبكسل لقص تصميمك دون فقدان الحدة.", "直观地调整画布的 4 条边，或输入精确的像素尺寸，在不损失清晰度的情况下裁剪设计。", "کینوس کے 4 کنارے دیکھ کر ایڈجسٹ کریں یا ڈیزائن کو وضاحت کھوئے بغیر کاٹنے کے لیے درست پکسل پیمائش لکھیں۔"),
        "Elimina escalones irregulares en diagonales y curvas manteniendo intactas las líneas finas y la paleta exacta de 8 bits." to p("Removes irregular steps in diagonals and curves while keeping thin lines intact and the exact 8-bit palette.", "Élimine les marches irrégulières dans les diagonales et les courbes en gardant intactes les lignes fines et la palette exacte de 8 bits.", "Elimina degraus irregulares em diagonais e curvas mantendo intactas as linhas finas e a paleta exata de 8 bits.", "Elimina i gradini irregolari in diagonali e curve mantenendo intatte le linee sottili e l'esatta tavolozza a 8 bit.", "İnce çizgileri ve tam 8-bit paleti koruyarak köşegen ve eğrilerdeki düzensiz basamakları giderir.", "يزيل الدرجات غير المنتظمة في الأقطار والمنحنيات مع الحفاظ على الخطوط الرفيعة ولوحة 8 بت الدقيقة.", "消除对角线和曲线中的不规则阶梯，同时保持细线和精确的 8 位调色板完好。", "ترچھی لکیروں اور کرو میں بے ترتیب سیڑھیاں ختم کریں، باریک لکیریں اور درست 8-بٹ پیلیٹ برقرار رکھتے ہوئے۔"),
        "Mantén presionado cualquier botón de herramienta para ver su explicación rápida y demostración animada si está disponible." to p("Press and hold any tool button to see its quick explanation and animated demo if available.", "Maintenez n'importe quel bouton d'outil pour voir son explication rapide et sa démo animée si disponible.", "Segure qualquer botão de ferramenta para ver sua explicação rápida e a demonstração animada, se disponível.", "Tieni premuto qualsiasi pulsante strumento per vedere la sua spiegazione rapida e la demo animata se disponibile.", "Hızlı açıklamasını ve varsa animasyonlu demosunu görmek için herhangi bir araç düğmesini basılı tutun.", "اضغط مطولاً على أي زر أداة لرؤية شرحه السريع والعرض المتحرك إن توفر.", "长按任意工具按钮即可查看其快速说明和动画演示（如有）。", "کسی بھی ٹول بٹن کو دبائے رکھیں تاکہ اس کی فوری وضاحت اور متحرک ڈیمو (اگر موجود ہو) دیکھ سکیں۔"),
        "2/5 · Herramientas (y ayuda al mantener presionado)" to p("2/5 · Tools (and help on long press)", "2/5 · Outils (et aide par appui long)", "2/5 · Ferramentas (e ajuda ao segurar)", "2/5 · Strumenti (e aiuto con pressione lunga)", "2/5 · Araçlar (ve uzun basınca yardım)", "2/5 · الأدوات (والمساعدة بالضغط المطوّل)", "2/5 · 工具（长按查看帮助）", "2/5 · اوزار (اور دیر تک دبانے پر مدد)"),
        "3/5 · Colores limpios (mantén presionado)" to p("3/5 · Clean colors (press and hold)", "3/5 · Couleurs nettes (appui long)", "3/5 · Cores limpas (segure)", "3/5 · Colori puliti (tieni premuto)", "3/5 · Temiz renkler (basılı tutun)", "3/5 · ألوان نظيفة (اضغط مطولاً)", "3/5 · 干净的颜色（长按）", "3/5 · صاف رنگ (دبائے رکھیں)"),
        "4/5 · Zoom 80× y Cuadrícula de Píxeles" to p("4/5 · 80× Zoom and Pixel Grid", "4/5 · Zoom 80× et grille de pixels", "4/5 · Zoom 80× e grade de pixels", "4/5 · Zoom 80× e griglia pixel", "4/5 · 80× Yakınlaştırma ve Piksel Izgarası", "4/5 · التكبير 80× وشبكة البكسل", "4/5 · 80 倍缩放和像素网格", "4/5 · 80 گنا زوم اور پکسل گرڈ"),
        "5/5 · Guardar / Exportar" to p("5/5 · Save / Export", "5/5 · Enregistrer / Exporter", "5/5 · Salvar / Exportar", "5/5 · Salva / Esporta", "5/5 · Kaydet / Dışa Aktar", "5/5 · حفظ / تصدير", "5/5 · 保存/导出", "5/5 · محفوظ کریں / برآمد کریں"),
        "Aquí encuentras Inicio y Recientes, Nuevo lienzo, Abrir, Guardar, Compresión masiva, Temas, Idioma, Manual/Tutorial (cuando están activos) y Acerca de." to p("Here you find Home and Recents, New canvas, Open, Save, Batch compression, Themes, Language, Manual/Tutorial (when active) and About.", "Ici vous trouvez Accueil et Récents, Nouvelle toile, Ouvrir, Enregistrer, Compression par lots, Thèmes, Langue, Manuel/Tutoriel (quand ils sont actifs) et À propos.", "Aqui você encontra Início e Recentes, Nova tela, Abrir, Salvar, Compressão em massa, Temas, Idioma, Manual/Tutorial (quando ativos) e Sobre.", "Qui trovi Home e Recenti, Nuova tela, Apri, Salva, Compressione massiva, Temi, Lingua, Manuale/Tutorial (quando attivi) e Informazioni.", "Burada Ana Sayfa ve Son Kullanılanlar, Yeni tuval, Aç, Kaydet, Toplu sıkıştırma, Temalar, Dil, Kılavuz/Eğitim (aktif olduğunda) ve Hakkında bulunur.", "هنا تجد الرئيسية والأخيرة، لوحة جديدة، فتح، حفظ، الضغط الجماعي، السمات، اللغة، الدليل/الشرح (عند تفعيلها) وحول.", "在这里可以找到主页和最近、新建画布、打开、保存、批量压缩、主题、语言、手册/教程（启用时）和关于。", "یہاں آپ کو ہوم اور حالیہ، نیا کینوس، کھولیں، محفوظ کریں، بیچ کمپریشن، تھیمز، زبان، مینوئل/ٹیوٹوریل (جب فعال ہوں) اور ایپ کے بارے میں ملے گا۔"),
        "Incluye dibujo, formas, Refinar Bordes, Vectorizar, Recortar y Capas. Arrástralo a cualquier lado o esquina: en esquina se abre en Modo Abanico y cada anillo gira de forma independiente con el dedo. Mantén presionada cualquier herramienta para ver su explicación y demo." to p("It includes drawing, shapes, Edge Refine, Vectorize, Crop and Layers. Drag it to any side or corner: in a corner it opens in Fan Mode and each ring rotates independently with your finger. Press and hold any tool to see its explanation and demo.", "Il inclut dessin, formes, Affiner les bords, Vectoriser, Recadrer et Calques. Faites-le glisser vers n'importe quel côté ou coin : dans un coin il s'ouvre en Mode Éventail et chaque anneau tourne indépendamment avec le doigt. Maintenez n'importe quel outil pour voir son explication et sa démo.", "Inclui desenho, formas, Refinar Bordas, Vetorizar, Recortar e Camadas. Arraste-o para qualquer lado ou canto: no canto ele abre em Modo Leque e cada anel gira de forma independente com o dedo. Segure qualquer ferramenta para ver sua explicação e demonstração.", "Include disegno, forme, Affina bordi, Vettorializza, Ritaglia e Livelli. Trascinalo su qualsiasi lato o angolo: in un angolo si apre in Modalità Ventaglio e ogni anello ruota in modo indipendente con il dito. Tieni premuto qualsiasi strumento per vedere spiegazione e demo.", "Çizim, şekiller, Kenar Düzeltme, Vektörleştir, Kırp ve Katmanları içerir. Herhangi bir kenara veya köşeye sürükleyin: köşede Yelpaze Modunda açılır ve her halka parmağınızla bağımsız döner. Açıklamasını ve demosunu görmek için herhangi bir aracı basılı tutun.", "يتضمن الرسم والأشكال وتحسين الحواف والتحويل المتجهي والقص والطبقات. اسحبه إلى أي جانب أو زاوية: في الزاوية يفتح في وضع المروحة ويدور كل حلقة بشكل مستقل بإصبعك. اضغط مطولاً على أي أداة لرؤية شرحها وعرضها.", "包括绘图、形状、边缘优化、矢量化、裁剪和图层。将其拖到任意边或角落：在角落会以扇形模式打开，每个圆环可随手指独立旋转。长按任何工具可查看其说明和演示。", "اس میں ڈرائنگ، شکلیں، کنارے صاف کریں، ویکٹرائز، کروپ اور لیئرز شامل ہیں۔ اسے کسی بھی طرف یا کونے میں گھسیٹیں: کونے میں یہ فین موڈ میں کھلتا ہے اور ہر حلقہ انگلی سے الگ گھومتا ہے۔ کسی بھی ٹول کو دبائے رکھیں تاکہ اس کی وضاحت اور ڈیمو دیکھ سکیں۔"),
        "Toca un color para pintar. Mantén presionado cualquier color para abrir su menú con número de índice (IDX), selector TOP2/EVO, protección y bloqueo de capas. También se pega a los 4 lados y 4 esquinas con 3 anillos giratorios independientes." to p("Tap a color to paint. Press and hold any color to open its menu with index number (IDX), TOP2/EVO selector, protection and layer locking. It also docks to the 4 sides and 4 corners with 3 independent rotating rings.", "Touchez une couleur pour peindre. Maintenez n'importe quelle couleur pour ouvrir son menu avec numéro d'index (IDX), sélecteur TOP2/EVO, protection et verrouillage de calques. Elle se fixe aussi aux 4 côtés et 4 coins avec 3 anneaux rotatifs indépendants.", "Toque em uma cor para pintar. Segure qualquer cor para abrir seu menu com número de índice (IDX), seletor TOP2/EVO, proteção e bloqueio de camadas. Também se encaixa nos 4 lados e 4 cantos com 3 anéis giratórios independentes.", "Tocca un colore per dipingere. Tieni premuto qualsiasi colore per aprire il suo menu con numero di indice (IDX), selettore TOP2/EVO, protezione e blocco livelli. Si aggancia anche ai 4 lati e 4 angoli con 3 anelli rotanti indipendenti.", "Boyamak için bir renge dokunun. Dizin numarası (IDX), TOP2/EVO seçimi, koruma ve katman kilidi içeren menüsünü açmak için herhangi bir rengi basılı tutun. Ayrıca 3 bağımsız döner halkayla 4 kenara ve 4 köşeye yapışır.", "المس لونًا للرسم. اضغط مطولاً على أي لون لفتح قائمته برقم الفهرس (IDX) ومحدد TOP2/EVO والحماية وقفل الطبقات. كما يلتصق بالجوانب الأربعة والزوايا الأربع مع 3 حلقات دوّارة مستقلة.", "点击一种颜色进行绘制。长按任意颜色可打开其菜单，包含索引号（IDX）、TOP2/EVO 选择器、保护和图层锁定。它还可以吸附到 4 条边和 4 个角落，带有 3 个独立旋转的圆环。", "رنگ بھرنے کے لیے کسی رنگ کو چھوئیں۔ کسی رنگ کو دبائے رکھیں تاکہ اس کا مینو کھلے جس میں انڈیکس نمبر (IDX)، TOP2/EVO سلیکٹر، تحفظ اور لیئر لاک شامل ہے۔ یہ 3 الگ گھومتے حلقوں کے ساتھ 4 اطراف اور 4 کونوں پر بھی چپکتا ہے۔"),
        "Pellizca la pantalla para acercar hasta 80× y ver cada píxel con líneas guía. Toca el porcentaje de zoom para encajar todo el diseño." to p("Pinch the screen to zoom up to 80× and see every pixel with guide lines. Tap the zoom percentage to fit the whole design.", "Pincez l'écran pour zoomer jusqu'à 80× et voir chaque pixel avec des lignes guides. Touchez le pourcentage de zoom pour cadrer tout le dessin.", "Belisque a tela para dar zoom até 80× e ver cada pixel com linhas guia. Toque na porcentagem de zoom para encaixar todo o desenho.", "Pizzica lo schermo per zoomare fino a 80× e vedere ogni pixel con linee guida. Tocca la percentuale di zoom per adattare tutto il disegno.", "Her pikseli kılavuz çizgileriyle görmek için ekranı kıstırarak 80×'e kadar yakınlaştırın. Tasarımın tamamını sığdırmak için zoom yüzdesine dokunun.", "اقرص الشاشة للتكبير حتى 80× ورؤية كل بكسل مع خطوط إرشادية. المس نسبة التكبير لملاءمة التصميم كله.", "双指捏合屏幕可放大至 80 倍，并通过参考线查看每个像素。点击缩放百分比可让整个设计适应屏幕。", "ہر پکسل کو گائیڈ لائنز کے ساتھ دیکھنے کے لیے اسکرین کو چٹکی سے 80 گنا تک زوم کریں۔ پورا ڈیزائن فٹ کرنے کے لیے زوم فیصد کو چھوئیں۔"),
        "Guarda tu trabajo en BMP 8-bit exacto o comprimido sin pérdida (RLE8, hasta 85% más ligero). ¡Listo para crear!" to p("Save your work in exact 8-bit BMP or lossless compressed (RLE8, up to 85% lighter). Ready to create!", "Enregistrez votre travail en BMP 8 bits exact ou compressé sans perte (RLE8, jusqu'à 85 % plus léger). Prêt à créer !", "Salve seu trabalho em BMP 8-bit exato ou comprimido sem perda (RLE8, até 85% mais leve). Pronto para criar!", "Salva il tuo lavoro in BMP 8 bit esatto o compresso senza perdita (RLE8, fino all'85% più leggero). Pronto per creare!", "Çalışmanızı tam 8-bit BMP veya kayıpsız sıkıştırılmış (RLE8, %85'e kadar daha hafif) olarak kaydedin. Yaratmaya hazır!", "احفظ عملك بصيغة BMP 8 بت دقيقة أو مضغوطة بدون فقدان (RLE8، أخف حتى 85٪). جاهز للإبداع!", "将作品保存为精确的 8 位 BMP 或无损压缩格式（RLE8，轻至多 85%）。准备好创作吧！", "اپنا کام درست 8-بٹ BMP یا بغیر نقصان کمپریسڈ (RLE8، 85٪ تک ہلکا) میں محفوظ کریں۔ بنانے کے لیے تیار!"),
        "Toca el botón iluminado para probarlo" to p("Tap the highlighted button to try it", "Touchez le bouton illuminé pour l'essayer", "Toque no botão iluminado para testar", "Tocca il pulsante illuminato per provarlo", "Denemek için vurgulanan düğmeye dokunun", "المس الزر المضيء لتجربته", "点击高亮的按钮试一试", "آزمانے کے لیے روشن بٹن کو چھوئیں"),
    )

    private val colorNames: Map<String, Pack> = linkedMapOf(
        "Negro" to p("Black", "Noir", "Preto", "Nero", "Siyah", "أسود", "黑色", "کالا"),
        "Blanco" to p("White", "Blanc", "Branco", "Bianco", "Beyaz", "أبيض", "白色", "سفید"),
        "Gris claro" to p("Light Gray", "Gris clair", "Cinza claro", "Grigio chiaro", "Açık Gri", "رمادي فاتح", "浅灰", "ہلکا سرمئی"),
        "Verde bosque" to p("Forest Green", "Vert forêt", "Verde floresta", "Verde bosco", "Orman Yeşili", "أخضر غابي", "森林绿", "جنگلی سبز"),
        "Verde bandera" to p("Flag Green", "Vert drapeau", "Verde bandeira", "Verde bandiera", "Bayrak Yeşili", "أخضر زاهٍ", "正绿", "پرچم سبز"),
        "Verde neón" to p("Neon Green", "Vert néon", "Verde neon", "Verde neon", "Neon Yeşil", "أخضر نيون", "荧光绿", "نیون سبز"),
        "Verde oliva" to p("Olive Green", "Vert olive", "Verde oliva", "Verde oliva", "Zeytin Yeşili", "أخضر زيتوني", "橄榄绿", "زیتونی سبز"),
        "Rojo" to p("Red", "Rouge", "Vermelho", "Rosso", "Kırmızı", "أحمر", "红色", "سرخ"),
        "Vino oscuro" to p("Dark Wine", "Bordeaux foncé", "Vinho escuro", "Bordeaux scuro", "Koyu Bordo", "عنابي داكن", "深酒红", "گہرا شرابی"),
        "Salmón corte" to p("Cut-line Salmon", "Saumon découpe", "Salmão corte", "Salmone taglio", "Kesim Somonu", "سلموني", "鲑鱼粉", "کٹ سالمن"),
        "Magenta" to p("Magenta", "Magenta", "Magenta", "Magenta", "Macenta", "ماجنتا", "品红", "میجنٹا"),
        "Amarillo limón" to p("Lemon Yellow", "Jaune citron", "Amarelo limão", "Giallo limone", "Limon Sarısı", "أصفر ليموني", "柠檬黄", "لیموں پیلا"),
        "Ámbar" to p("Amber", "Ambre", "Âmbar", "Ambra", "Kehribar", "كهرماني", "琥珀黄", "عنبری"),
        "Naranja vivo" to p("Bright Orange", "Orange vif", "Laranja vivo", "Arancio vivo", "Parlak Turuncu", "برتقالي ساطع", "亮橙", "چمکدار نارنجی"),
        "Café quemado" to p("Burnt Brown", "Marron brûlé", "Marrom queimado", "Marrone bruciato", "Yanık Kahve", "بني محروق", "焦棕", "جلا بھورا"),
        "Ocre / Mostaza" to p("Ochre / Mustard", "Ocre / Moutarde", "Ocre / Mostarda", "Ocra / Senape", "Okra / Hardal", "مغرة / خردلي", "赭黄/芥末黄", "گیروا / سرسوں"),
        "Azul rey" to p("Royal Blue", "Bleu roi", "Azul royal", "Blu reale", "Kral Mavisi", "أزرق ملكي", "宝蓝", "شاہی نیلا"),
        "Celeste / Cian" to p("Sky / Cyan", "Bleu ciel / Cyan", "Ciano / Celeste", "Celeste / Ciano", "Açık Mavi / Camgöbeği", "سماوي", "天蓝/青色", "آسمانی / فیروزی"),
        "Turquesa" to p("Turquoise", "Turquoise", "Turquesa", "Turchese", "Turkuaz", "فيروزي", "绿松石", "فیروزی"),
        "Morado puño" to p("Cuff Purple", "Violet bord-côte", "Roxo punho", "Viola polsino", "Manşet Moru", "أرجواني للكفة", "袖口紫", "کف جامنی"),
        "Lavanda" to p("Lavender", "Lavande", "Lavanda", "Lavanda", "Lavanta", "خزامي", "薰衣草紫", "لیونڈر"),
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
            return p("Unprotect ($n)", "Retirer la protection ($n)", "Desproteger ($n)", "Sblocca ($n)", "Korumayı kaldır ($n)", "إلغاء الحماية ($n)", "取消保护 ($n)", "تحفظ ہٹائیں ($n)").forLang(lang)
        }
        Regex("^Desproteger todos los colores \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Unprotect all colors ($n)", "Retirer toute la protection ($n)", "Desproteger todas as cores ($n)", "Sblocca tutti i colori ($n)", "Tüm renklerin korumasını kaldır ($n)", "إلغاء حماية جميع الألوان ($n)", "取消保护所有颜色 ($n)", "تمام رنگوں کا تحفظ ہٹائیں ($n)").forLang(lang)
        }
        // "Desproteger todos (N)" — forma corta usada en la UI
        Regex("^Desproteger todos \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Unprotect all ($n)", "Retirer toute la protection ($n)", "Desproteger todos ($n)", "Sblocca tutti ($n)", "Tümünün korumasını kaldır ($n)", "إلغاء حماية الكل ($n)", "取消全部保护 ($n)", "تمام کا تحفظ ہٹائیں ($n)").forLang(lang)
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
            val rest = text.removePrefix("Color protegido: ").substringBefore(" — ")
            return p("Color protected: $rest — contour, fill and cleanups will skip it", "Couleur protégée : $rest — le contour, le remplissage et les nettoyages la sauteront", "Cor protegida: $rest — o contorno, o preenchimento e as limpezas a pularão", "Colore protetto: $rest — contorno, riempimento e pulizie lo salteranno", "Renk korundu: $rest — kontur, dolgu ve temizlemeler onu atlar", "تمت حماية اللون: $rest — الحد والتعبئة والتنظيفات ستتخطاه", "已保护颜色：$rest — 描边、填充和清理将跳过它", "رنگ محفوظ ہو گیا: $rest — خاکہ، بھرائی اور صفائیاں اسے چھوڑ دیں گی").forLang(lang)
        }
        if (text.startsWith("Protección quitada: ")) {
            val rest = text.removePrefix("Protección quitada: ").substringBefore(" — ")
            return p("Protection removed: $rest — it can be edited again", "Protection retirée : $rest — elle peut à nouveau être modifiée", "Proteção removida: $rest — já pode ser modificada", "Protezione rimossa: $rest — ora si può modificare", "Koruma kaldırıldı: $rest — artık düzenlenebilir", "تمت إزالة الحماية: $rest — يمكن تعديله من جديد", "已取消保护：$rest — 现在可以修改", "تحفظ ہٹا دیا گیا: $rest — اب اسے بدلا جا سکتا ہے").forLang(lang)
        }
        if (text.startsWith("Todo protegido excepto ")) {
            val rest = text.removePrefix("Todo protegido excepto ").substringBefore(": solo ese color")
            return p("All protected except $rest: only that color can be edited", "Tout protégé sauf $rest : seule cette couleur peut être modifiée", "Tudo protegido exceto $rest: só essa cor pode ser modificada", "Tutto protetto eccetto $rest: solo quel colore si può modificare", "$rest hariç tümü korundu: yalnızca o renk düzenlenebilir", "الكل محمي ما عدا $rest: هذا اللون فقط يمكن تعديله", "除 $rest 外全部已保护：只有该颜色可以修改", "$rest کے علاوہ سب محفوظ: صرف یہی رنگ بدلا جا سکتا ہے").forLang(lang)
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
        // "Protegidos los N colores activos del BMP: ..." (toast v34, con explicación)
        Regex("^Protegidos los (\\d+) colores activos del BMP:.*$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("All $n active BMP colors protected: contour, fill and cleanups will skip them", "Les $n couleurs actives du BMP sont protégées : le contour, le remplissage et les nettoyages les sauteront", "Protegidas as $n cores ativas do BMP: o contorno, o preenchimento e as limpezas as pularão", "Protetti i $n colori attivi del BMP: contorno, riempimento e pulizie li salteranno", "$n aktif BMP renginin tümü korundu: kontur, dolgu ve temizlemeler onları atlar", "تمت حماية ألوان BMP النشطة الـ$n كلها: الحد والتعبئة والتنظيفات ستتخطاها", "已保护 BMP 的全部 $n 种活动颜色：描边、填充和清理将跳过它们", "BMP کے تمام $n فعال رنگ محفوظ ہو گئے: خاکہ، بھرائی اور صفائیاں انہیں چھوڑ دیں گی").forLang(lang)
        }
        // "Protegidos (N)" — etiqueta de la barra tablet
        Regex("^Protegidos \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return p("Protected ($n)", "Protégées ($n)", "Protegidas ($n)", "Protetti ($n)", "Korumalı ($n)", "محمية ($n)", "已保护 ($n)", "محفوظ ($n)").forLang(lang)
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
