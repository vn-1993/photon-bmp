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
    ) {
        fun forLang(lang: AppLanguage): String = when (lang) {
            AppLanguage.EN -> en
            AppLanguage.FR -> fr
            AppLanguage.PT -> pt
            AppLanguage.IT -> it
            AppLanguage.TR -> tr
            AppLanguage.AR -> ar
            AppLanguage.ZH -> zh
            AppLanguage.ES, AppLanguage.SYSTEM -> en
        }
    }

    private fun p(en: String, fr: String, pt: String, it: String, tr: String, ar: String, zh: String) =
        Pack(en, fr, pt, it, tr, ar, zh)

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
        exact[esText]?.let { return it.forLang(lang) }
        colorNames[esText]?.let { return it.forLang(lang) }
        return translateDynamic(esText, lang)
    }

    fun translateColorName(esName: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ES || lang == AppLanguage.SYSTEM) return esName
        return colorNames[esName]?.forLang(lang) ?: esName
    }

    /**
     * Traduce mensajes dinámicos comunes (contadores, toasts del ViewModel y etiquetas con números).
     */
    fun translateDynamic(text: String, lang: AppLanguage): String {
        if (lang == AppLanguage.ES || lang == AppLanguage.SYSTEM) return text
        exact[text]?.let { return it.forLang(lang) }

        // "N capas activas"
        Regex("^(\\d+) capas activas$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return when (lang) {
                AppLanguage.EN -> "$n active layers"
                AppLanguage.FR -> "$n calques actifs"
                AppLanguage.PT -> "$n camadas ativas"
                AppLanguage.IT -> "$n livelli attivi"
                AppLanguage.TR -> "$n aktif katman"
                AppLanguage.AR -> "$n طبقات نشطة"
                AppLanguage.ZH -> "$n 个活动图层"
                else -> text
            }
        }
        // "Carpetas (N)"
        Regex("^Carpetas \\((\\d+)\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return when (lang) {
                AppLanguage.EN -> "Folders ($n)"
                AppLanguage.FR -> "Dossiers ($n)"
                AppLanguage.PT -> "Pastas ($n)"
                AppLanguage.IT -> "Cartelle ($n)"
                AppLanguage.TR -> "Klasörler ($n)"
                AppLanguage.AR -> "المجلدات ($n)"
                AppLanguage.ZH -> "文件夹 ($n)"
                else -> text
            }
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
            return when (lang) {
                AppLanguage.EN -> "Merge $n"
                AppLanguage.FR -> "Fusionner $n"
                AppLanguage.PT -> "Unir $n"
                AppLanguage.IT -> "Unisci $n"
                AppLanguage.TR -> "$n Birleştir"
                AppLanguage.AR -> "دمج $n"
                AppLanguage.ZH -> "合并 $n"
                else -> text
            }
        }
        // "Unir N grupos"
        Regex("^Unir (\\d+) grupos$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return when (lang) {
                AppLanguage.EN -> "Merge $n groups"
                AppLanguage.FR -> "Fusionner $n groupes"
                AppLanguage.PT -> "Unir $n grupos"
                AppLanguage.IT -> "Unisci $n gruppi"
                AppLanguage.TR -> "$n grubu birleştir"
                AppLanguage.AR -> "دمج $n مجموعات"
                AppLanguage.ZH -> "合并 $n 组"
                else -> text
            }
        }
        // "Aplicar contorno (N px)"
        Regex("^Aplicar contorno \\((\\d+) px\\)$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return when (lang) {
                AppLanguage.EN -> "Apply contour ($n px)"
                AppLanguage.FR -> "Appliquer le contour ($n px)"
                AppLanguage.PT -> "Aplicar contorno ($n px)"
                AppLanguage.IT -> "Applica contorno ($n px)"
                AppLanguage.TR -> "Konturu uygula ($n px)"
                AppLanguage.AR -> "تطبيق الحد ($n بكسل)"
                AppLanguage.ZH -> "应用描边 ($n px)"
                else -> text
            }
        }
        // "Se tocarían N píxeles"
        Regex("^Se tocarían (\\d+) píxeles$").matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return when (lang) {
                AppLanguage.EN -> "$n pixels affected"
                AppLanguage.FR -> "$n pixels touchés"
                AppLanguage.PT -> "$n pixels afetados"
                AppLanguage.IT -> "$n pixel interessati"
                AppLanguage.TR -> "$n piksel etkilenecek"
                AppLanguage.AR -> "سيتأثر $n بكسل"
                AppLanguage.ZH -> "将影响 $n 像素"
                else -> text
            }
        }
        // Toasts comunes
        if (text.startsWith("Buscando actualizaciones en GitHub")) {
            return when (lang) {
                AppLanguage.EN -> "Checking GitHub for updates…"
                AppLanguage.FR -> "Recherche de mises à jour sur GitHub…"
                AppLanguage.PT -> "Buscando atualizações no GitHub…"
                AppLanguage.IT -> "Controllo aggiornamenti su GitHub…"
                AppLanguage.TR -> "GitHub güncellemeleri kontrol ediliyor…"
                AppLanguage.AR -> "جارٍ البحث عن تحديثات على GitHub…"
                AppLanguage.ZH -> "正在检查 GitHub 更新…"
                else -> text
            }
        }
        if (text.startsWith("Photon BMP está al día")) {
            val ver = text.substringAfter("(").substringBefore(")")
            return when (lang) {
                AppLanguage.EN -> "Photon BMP is up to date ($ver)"
                AppLanguage.FR -> "Photon BMP est à jour ($ver)"
                AppLanguage.PT -> "Photon BMP está atualizado ($ver)"
                AppLanguage.IT -> "Photon BMP è aggiornato ($ver)"
                AppLanguage.TR -> "Photon BMP güncel ($ver)"
                AppLanguage.AR -> "Photon BMP محدّث ($ver)"
                AppLanguage.ZH -> "Photon BMP 已是最新版本 ($ver)"
                else -> text
            }
        }
        if (text.startsWith("Idioma cambiado a ")) {
            val name = text.removePrefix("Idioma cambiado a ")
            return when (lang) {
                AppLanguage.EN -> "Language set to $name"
                AppLanguage.FR -> "Langue définie sur $name"
                AppLanguage.PT -> "Idioma alterado para $name"
                AppLanguage.IT -> "Lingua impostata su $name"
                AppLanguage.TR -> "Dil ayarlandı: $name"
                AppLanguage.AR -> "تم تغيير اللغة إلى $name"
                AppLanguage.ZH -> "语言已切换为 $name"
                else -> text
            }
        }
        if (text.startsWith("Listo · Herramientas abajo")) {
            return when (lang) {
                AppLanguage.EN -> "Ready · Tools at bottom and fixed palette on the right"
                AppLanguage.FR -> "Prêt · Outils en bas et palette fixe à droite"
                AppLanguage.PT -> "Pronto · Ferramentas abaixo e paleta fixa à direita"
                AppLanguage.IT -> "Pronto · Strumenti in basso e tavolozza fissa a destra"
                AppLanguage.TR -> "Hazır · Araçlar altta, sabit palet sağda"
                AppLanguage.AR -> "جاهز · الأدوات بالأسفل ولوحة الألوان ثابتة على اليمين"
                AppLanguage.ZH -> "就绪 · 底部为工具栏，右侧为固定调色板"
                else -> text
            }
        }
        if (text.startsWith("SVG exportado")) {
            return when (lang) {
                AppLanguage.EN -> "SVG exported — ready for CorelDRAW"
                AppLanguage.FR -> "SVG exporté — prêt pour CorelDRAW"
                AppLanguage.PT -> "SVG exportado — pronto para CorelDRAW"
                AppLanguage.IT -> "SVG esportato — pronto per CorelDRAW"
                AppLanguage.TR -> "SVG dışa aktarıldı — CorelDRAW için hazır"
                AppLanguage.AR -> "تم تصدير SVG — جاهز لـ CorelDRAW"
                AppLanguage.ZH -> "SVG 已导出 — 可直接用 CorelDRAW 打开"
                else -> text
            }
        }
        if (text.startsWith("Capa aplicada al BMP base")) {
            return when (lang) {
                AppLanguage.EN -> "Layer applied to base BMP"
                AppLanguage.FR -> "Calque appliqué au BMP de base"
                AppLanguage.PT -> "Camada aplicada ao BMP base"
                AppLanguage.IT -> "Livello applicato al BMP base"
                AppLanguage.TR -> "Katman taban BMP'ye uygulandı"
                AppLanguage.AR -> "تم دمج الطبقة في BMP الأساسي"
                AppLanguage.ZH -> "图层已合并到基础 BMP"
                else -> text
            }
        }
        if (text.startsWith("Todas las capas aplicadas al BMP")) {
            return when (lang) {
                AppLanguage.EN -> "All layers applied to base BMP"
                AppLanguage.FR -> "Tous les calques appliqués au BMP"
                AppLanguage.PT -> "Todas as camadas aplicadas ao BMP"
                AppLanguage.IT -> "Tutti i livelli applicati al BMP"
                AppLanguage.TR -> "Tüm katmanlar BMP'ye uygulandı"
                AppLanguage.AR -> "تم دمج جميع الطبقات في BMP"
                AppLanguage.ZH -> "所有图层已合并到 BMP"
                else -> text
            }
        }

        return text
    }
}
