package io.github.mashirojkb.pickupcode.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import io.github.mashirojkb.pickupcode.R
import java.time.LocalDate
import kotlin.random.Random

enum class AppIconCategory(val title: String) {
    GRAPHIC_INDUSTRIAL("平面与工业"),
    GEOMETRIC_OP("几何与错视"),
    POP_STREET("波普与涂鸦"),
    COLOR_SURREAL("色域与超现实"),
    ARCHITECTURE("建筑与空间"),
    EASTERN_CLASSIC("东方与经典");

    fun styles(): List<AppIconStyle> = AppIconStyle.entries.filter { it.category == this && !it.deprecated }
}

/**
 * 永久无语义槽位元数据：
 * Manifest 组件名固定为 .LauncherDefault + .IconSlot01~.IconSlot62，
 * 后续图标重命名、重绘或弃用均仅改此处映射，永不改动 Manifest 组件名。
 */
data class AppIconSlotMeta(
    val slotId: String,
    val style: AppIconStyle,
    val aliasClassName: String,
    val displayName: String,
    val subtitle: String,
    @get:DrawableRes val previewRes: Int,
    val category: AppIconCategory,
    val deprecated: Boolean = false
)

enum class AppIconStyle(
    val slotId: String,
    val aliasClassName: String,
    val displayName: String,
    val subtitle: String,
    @get:DrawableRes val foregroundDrawableRes: Int,
    val category: AppIconCategory,
    val deprecated: Boolean = false
) {
    // 1. 平面与工业（15 款，原研哉默认首位）
    HARA(
        slotId = "default",
        aliasClassName = "io.github.mashirojkb.pickupcode.LauncherDefault",
        displayName = "原研哉",
        subtitle = "原生牛皮纸箱",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hara,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    RAMS(
        slotId = "slot_01",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot01",
        displayName = "迪特·拉姆斯",
        subtitle = "博朗 ET66 工业极简",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rams,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    RAND(
        slotId = "slot_02",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot02",
        displayName = "保罗·兰德",
        subtitle = "IBM 负空间条纹",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rand,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    TANAKA(
        slotId = "slot_03",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot03",
        displayName = "田中一光",
        subtitle = "日本舞踊几何平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_tanaka,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    FUKUDA(
        slotId = "slot_04",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot04",
        displayName = "福田繁雄",
        subtitle = "正负形反转错觉",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_fukuda,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    SATO(
        slotId = "slot_05",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot05",
        displayName = "佐藤可士和",
        subtitle = "红白极简模数格",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_sato,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    BASS(
        slotId = "slot_06",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot06",
        displayName = "索尔·巴斯",
        subtitle = "迷魂记锐利剪纸",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bass,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    VIGNELLI(
        slotId = "slot_07",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot07",
        displayName = "马西莫·维涅里",
        subtitle = "纽约地铁彩线网格",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vignelli,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    BROCKMANN(
        slotId = "slot_08",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot08",
        displayName = "米勒-布罗克曼",
        subtitle = "瑞士网格等比阵列",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_brockmann,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    AICHER(
        slotId = "slot_09",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot09",
        displayName = "奥托·艾舍",
        subtitle = "慕尼黑奥运模数线",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_aicher,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    SOTTSASS(
        slotId = "slot_10",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot10",
        displayName = "埃托雷·索特萨斯",
        subtitle = "孟菲斯撞色与颗粒",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_sottsass,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    KARE(
        slotId = "slot_11",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot11",
        displayName = "苏珊·凯尔",
        subtitle = "初代 Mac 1-bit 像素",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kare,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    GLASER(
        slotId = "slot_12",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot12",
        displayName = "米尔顿·格拉泽",
        subtitle = "彩虹波浪黑剪影",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_glaser,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    HARPER(
        slotId = "slot_13",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot13",
        displayName = "查理·哈珀",
        subtitle = "复古硬边几何自然",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_harper,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),
    CROUWEL(
        slotId = "slot_14",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot14",
        displayName = "维姆·克劳威尔",
        subtitle = "新字母表网格切槽",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_crouwel,
        category = AppIconCategory.GRAPHIC_INDUSTRIAL
    ),

    // 2. 几何与错视（16 款，蒙德里安首位）
    MONDRIAN(
        slotId = "slot_15",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot15",
        displayName = "蒙德里安",
        subtitle = "经典三原色构图",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_mondrian,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    ALBERS(
        slotId = "slot_16",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot16",
        displayName = "约瑟夫·阿尔伯斯",
        subtitle = "向正方形致敬嵌套",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_albers,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    MALEVICH(
        slotId = "slot_17",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot17",
        displayName = "马列维奇",
        subtitle = "至上主义悬浮色块",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_malevich,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KANDINSKY(
        slotId = "slot_18",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot18",
        displayName = "瓦西里·康定斯基",
        subtitle = "构图八号点线交响",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kandinsky,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    LISSITZKY(
        slotId = "slot_19",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot19",
        displayName = "埃尔·利西茨基",
        subtitle = "红楔子构成主义",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lissitzky,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    LEWITT(
        slotId = "slot_20",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot20",
        displayName = "索尔·勒维特",
        subtitle = "不完整开放立方体",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lewitt,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    ESCHER(
        slotId = "slot_21",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot21",
        displayName = "M. C. 埃舍尔",
        subtitle = "彭罗斯不可能立方",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_escher,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    VASARELY(
        slotId = "slot_22",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot22",
        displayName = "维克多·瓦萨雷里",
        subtitle = "Vega-Nor 光学鼓包",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vasarely,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    RILEY(
        slotId = "slot_23",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot23",
        displayName = "布里奇特·莱利",
        subtitle = "黑白压缩棋盘错视",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_riley,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    STELLA(
        slotId = "slot_24",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot24",
        displayName = "弗兰克·斯特拉",
        subtitle = "量角器荧光彩虹弧",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_stella,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KELLY(
        slotId = "slot_25",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot25",
        displayName = "埃尔斯沃斯·凯利",
        subtitle = "红蓝绿无边纯平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kelly,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    BUREN(
        slotId = "slot_26",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot26",
        displayName = "丹尼尔·布伦",
        subtitle = "等宽黑白竖条纹",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_buren,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    KLEE(
        slotId = "slot_27",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot27",
        displayName = "保罗·克利",
        subtitle = "塞内西奥低饱拼布",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klee,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    BAYER(
        slotId = "slot_28",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot28",
        displayName = "赫伯特·拜耶",
        subtitle = "包豪斯原色几何块",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bayer,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    DELAUNAY(
        slotId = "slot_29",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot29",
        displayName = "索尼娅·德劳内",
        subtitle = "电棱镜同心彩弧",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_delaunay,
        category = AppIconCategory.GEOMETRIC_OP
    ),
    NOLAND(
        slotId = "slot_30",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot30",
        displayName = "肯尼斯·诺兰",
        subtitle = "靶心与 V 形色带",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_noland,
        category = AppIconCategory.GEOMETRIC_OP
    ),

    // 3. 波普与涂鸦（10 款）
    WARHOL(
        slotId = "slot_31",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot31",
        displayName = "安迪·沃霍尔",
        subtitle = "布里洛商业盒子",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_warhol,
        category = AppIconCategory.POP_STREET
    ),
    LICHTENSTEIN(
        slotId = "slot_32",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot32",
        displayName = "罗伊·利希滕斯坦",
        subtitle = "本戴网点漫画冲击",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_lichtenstein,
        category = AppIconCategory.POP_STREET
    ),
    HARING(
        slotId = "slot_33",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot33",
        displayName = "基思·哈林",
        subtitle = "放射短线荧光波普",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_haring,
        category = AppIconCategory.POP_STREET
    ),
    BASQUIAT(
        slotId = "slot_34",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot34",
        displayName = "巴斯奎特",
        subtitle = "涂鸦叠色三尖皇冠",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_basquiat,
        category = AppIconCategory.POP_STREET
    ),
    KUSAMA(
        slotId = "slot_35",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot35",
        displayName = "草间弥生",
        subtitle = "明黄透视黑波点",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_kusama,
        category = AppIconCategory.POP_STREET
    ),
    MURAKAMI(
        slotId = "slot_36",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot36",
        displayName = "村上隆",
        subtitle = "超扁平彩虹太阳花",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_murakami,
        category = AppIconCategory.POP_STREET
    ),
    OPIE(
        slotId = "slot_37",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot37",
        displayName = "朱利安·奥培",
        subtitle = "粗黑轮廓高明平涂",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_opie,
        category = AppIconCategory.POP_STREET
    ),
    FAIREY(
        slotId = "slot_38",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot38",
        displayName = "谢泼德·费尔雷",
        subtitle = "Hope 四色硬边套印",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_fairey,
        category = AppIconCategory.POP_STREET
    ),
    BANKSY(
        slotId = "slot_39",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot39",
        displayName = "班克西",
        subtitle = "黑白模版与红气球",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_banksy,
        category = AppIconCategory.POP_STREET
    ),
    HOCKNEY(
        slotId = "slot_40",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot40",
        displayName = "大卫·霍克尼",
        subtitle = "加州泳池白色水花",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hockney,
        category = AppIconCategory.POP_STREET
    ),

    // 4. 色域与超现实（12 款）
    MATISSE(
        slotId = "slot_41",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot41",
        displayName = "亨利·马蒂斯",
        subtitle = "蜗牛剪纸螺旋拼贴",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_matisse,
        category = AppIconCategory.COLOR_SURREAL
    ),
    ROTHKO(
        slotId = "slot_42",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot42",
        displayName = "马克·罗斯科",
        subtitle = "橙红黄羽化色域",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_rothko,
        category = AppIconCategory.COLOR_SURREAL
    ),
    KLEIN(
        slotId = "slot_43",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot43",
        displayName = "伊夫·克莱因",
        subtitle = "纯正国际克莱因蓝",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klein,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MORANDI(
        slotId = "slot_44",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot44",
        displayName = "乔治·莫兰迪",
        subtitle = "灰绿燕麦低饱静物",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_morandi,
        category = AppIconCategory.COLOR_SURREAL
    ),
    PICASSO(
        slotId = "slot_45",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot45",
        displayName = "巴勃罗·毕加索",
        subtitle = "三乐师立体主义拼贴",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_picasso,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MAGRITTE(
        slotId = "slot_46",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot46",
        displayName = "勒内·马格里特",
        subtitle = "蓝天白云与青苹果",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_magritte,
        category = AppIconCategory.COLOR_SURREAL
    ),
    HOPPER(
        slotId = "slot_47",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot47",
        displayName = "爱德华·霍普",
        subtitle = "夜鹰冷暗暖光切角",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hopper,
        category = AppIconCategory.COLOR_SURREAL
    ),
    MIRO(
        slotId = "slot_48",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot48",
        displayName = "胡安·米罗",
        subtitle = "极简蓝底诗意点线",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_miro,
        category = AppIconCategory.COLOR_SURREAL
    ),
    DALI(
        slotId = "slot_49",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot49",
        displayName = "萨尔瓦多·达利",
        subtitle = "软化熔融垂坠箱体",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_dali,
        category = AppIconCategory.COLOR_SURREAL
    ),
    CHRISTO(
        slotId = "slot_50",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot50",
        displayName = "克里斯托夫妇",
        subtitle = "银蓝包裹红十字绳",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_christo,
        category = AppIconCategory.COLOR_SURREAL
    ),
    TURRELL(
        slotId = "slot_51",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot51",
        displayName = "詹姆斯·特瑞尔",
        subtitle = "天空空间发光天窗",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_turrell,
        category = AppIconCategory.COLOR_SURREAL
    ),
    KOONS(
        slotId = "slot_52",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot52",
        displayName = "杰夫·昆斯",
        subtitle = "气球狗电镀镜面",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_koons,
        category = AppIconCategory.COLOR_SURREAL
    ),

    // 5. 建筑与空间（5 款）
    BOFILL(
        slotId = "slot_53",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot53",
        displayName = "里卡多·波菲",
        subtitle = "红墙纪念碑谷阶梯",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_bofill,
        category = AppIconCategory.ARCHITECTURE
    ),
    BARRAGAN(
        slotId = "slot_54",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot54",
        displayName = "路易斯·巴拉甘",
        subtitle = "吉拉迪洋红暖黄影",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_barragan,
        category = AppIconCategory.ARCHITECTURE
    ),
    ANDO(
        slotId = "slot_55",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot55",
        displayName = "安藤忠雄",
        subtitle = "清水混凝土光十字",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_ando,
        category = AppIconCategory.ARCHITECTURE
    ),
    CORBUSIER(
        slotId = "slot_56",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot56",
        displayName = "勒·柯布西耶",
        subtitle = "萨伏伊白盒长条窗",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_corbusier,
        category = AppIconCategory.ARCHITECTURE
    ),
    HUNDERTWASSER(
        slotId = "slot_57",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot57",
        displayName = "百水先生",
        subtitle = "波浪彩块金色圆顶",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hundertwasser,
        category = AppIconCategory.ARCHITECTURE
    ),

    // 6. 东方与经典（5 款）
    HOKUSAI(
        slotId = "slot_58",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot58",
        displayName = "葛饰北斋",
        subtitle = "神奈川普鲁士蓝浪",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_hokusai,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    WUGUANZHONG(
        slotId = "slot_59",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot59",
        displayName = "吴冠中",
        subtitle = "双燕留白水墨朱印",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_wuguanzhong,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    KLIMT(
        slotId = "slot_60",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot60",
        displayName = "古斯塔夫·克里姆特",
        subtitle = "黑金几何马赛克",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_klimt,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    MUCHA(
        slotId = "slot_61",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot61",
        displayName = "阿尔丰斯·穆夏",
        subtitle = "新艺术粉彩金光环",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_mucha,
        category = AppIconCategory.EASTERN_CLASSIC
    ),
    VANGOGH(
        slotId = "slot_62",
        aliasClassName = "io.github.mashirojkb.pickupcode.IconSlot62",
        displayName = "文森特·梵高",
        subtitle = "星月夜钴蓝漩涡",
        foregroundDrawableRes = R.drawable.ic_launcher_foreground_vangogh,
        category = AppIconCategory.EASTERN_CLASSIC
    );

    val isDefault: Boolean
        get() = this == HARA

    fun toSlotMeta(): AppIconSlotMeta = AppIconSlotMeta(
        slotId = slotId,
        style = this,
        aliasClassName = aliasClassName,
        displayName = displayName,
        subtitle = subtitle,
        previewRes = foregroundDrawableRes,
        category = category,
        deprecated = deprecated
    )
}

internal fun filterAppIcons(
    selectedCategory: AppIconCategory?,
    query: String,
    language: AppLanguage = AppLanguage.ZH_CN
): List<AppIconStyle> {
    val keyword = query.trim()
    return AppIconStyle.entries.filter { style ->
        if (style.deprecated) return@filter false
        val matchesCategory = selectedCategory == null || style.category == selectedCategory
        val matchesQuery = keyword.isEmpty() ||
            style.displayName.contains(keyword, ignoreCase = true) ||
            style.subtitle.contains(keyword, ignoreCase = true) ||
            style.category.title.contains(keyword, ignoreCase = true) ||
            style.name.contains(keyword, ignoreCase = true) ||
            (language != AppLanguage.ZH_CN && (
                AppLocalizer.translate(style.displayName, language).contains(keyword, ignoreCase = true) ||
                    AppLocalizer.translate(style.subtitle, language).contains(keyword, ignoreCase = true) ||
                    AppLocalizer.translate(style.category.title, language).contains(keyword, ignoreCase = true)
                ))
        matchesCategory && matchesQuery
    }
}

internal fun groupAppIconsByCategory(
    icons: List<AppIconStyle>
): List<Pair<AppIconCategory, List<AppIconStyle>>> {
    if (icons.isEmpty()) return emptyList()
    val grouped = icons.groupBy { it.category }
    return AppIconCategory.entries.mapNotNull { category ->
        val items = grouped[category]
        if (items.isNullOrEmpty()) null else category to items
    }
}

internal fun shouldRotateDailyAppIcon(
    enabled: Boolean,
    lastRotateDate: String,
    todayDate: String
): Boolean {
    if (!enabled) return false
    val today = todayDate.trim()
    if (today.isEmpty()) return false
    return lastRotateDate.trim() != today
}

internal fun pickNextRandomAppIconStyle(
    current: AppIconStyle,
    random: Random = Random.Default
): AppIconStyle {
    val candidates = AppIconStyle.entries.filter { it != current && !it.deprecated }
    if (candidates.isEmpty()) return current
    return candidates[random.nextInt(candidates.size)]
}

/**
 * 构建 63 款图标的无重复洗牌袋（Shuffle Bag）：
 * - 对所有有效图标做 Fisher-Yates 洗牌；
 * - 做一次相邻同流派错开调整，避免连续两天出现同流派图标；
 * - 保证队首不等于 [avoidFirst]，防止跨轮边界首尾相撞。
 */
internal fun buildDailyIconShuffleDeck(
    avoidFirst: AppIconStyle? = null,
    excludeStyle: AppIconStyle? = null,
    random: Random = Random.Default
): List<AppIconStyle> {
    val deck = AppIconStyle.entries
        .filter { !it.deprecated && it != excludeStyle }
        .toMutableList()
    if (deck.size <= 1) return deck

    // Fisher-Yates 洗牌
    for (i in deck.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        val tmp = deck[i]
        deck[i] = deck[j]
        deck[j] = tmp
    }

    // 跨轮首张避开当前正在用的图标（且优先不同流派）
    if (avoidFirst != null && deck.size > 1) {
        val badFirst = deck[0] == avoidFirst || deck[0].category == avoidFirst.category
        if (badFirst) {
            val swapIdx = (1..deck.lastIndex).firstOrNull {
                deck[it] != avoidFirst && deck[it].category != avoidFirst.category
            } ?: (1..deck.lastIndex).firstOrNull { deck[it] != avoidFirst }
            if (swapIdx != null) {
                val tmp = deck[0]
                deck[0] = deck[swapIdx]
                deck[swapIdx] = tmp
            }
        }
    }

    // 轻量相邻同流派错开，保持 100% 全排列无遗漏
    for (i in 1 until deck.size) {
        if (deck[i].category == deck[i - 1].category) {
            val swapIdx = (i + 1 until deck.size).firstOrNull { deck[it].category != deck[i - 1].category }
            if (swapIdx != null) {
                val tmp = deck[i]
                deck[i] = deck[swapIdx]
                deck[swapIdx] = tmp
            }
        }
    }
    return deck
}

/**
 * 从持久化洗牌袋抽取下一款每日轮换图标：
 * - 首轮初始化（队列为空）将当前正在使用的图标视为本轮第 1 天，洗其余 62 款，保证首轮 63 天全覆盖；
 * - 抽走本轮最后 1 款后，立即用全部 63 款预洗下一轮完整牌堆（且新轮首张避开刚抽出的末张并尽量错开流派），
 *   确保后续每一个 63 天周期都完整覆盖全部 63 款且跨轮相邻绝不重复；
 * - 读取已有队列时只去重/去弃用而不剔除 current，若队首意外与 current 撞车则与后续款交换位置；
 * - 返回 (今日目标图标, 写回持久化的剩余 slotId 队列)。
 */
internal fun drawNextDailyIconFromShuffleBag(
    current: AppIconStyle,
    savedQueueSlotIds: List<String>,
    random: Random = Random.Default
): Pair<AppIconStyle, List<String>> {
    val activeAll = AppIconStyle.entries.filter { !it.deprecated }
    if (activeAll.size <= 1) return current to emptyList()

    val remaining = ArrayList<AppIconStyle>(savedQueueSlotIds.size)
    val seen = HashSet<AppIconStyle>(savedQueueSlotIds.size)
    for (slotId in savedQueueSlotIds) {
        val style = AppIconManager.metaBySlotId(slotId)?.style ?: continue
        if (!style.deprecated && seen.add(style)) {
            remaining.add(style)
        }
    }

    if (remaining.isEmpty()) {
        // 首次建袋：将当前正在用的图标算作首轮第 1 天，其余 62 款洗入本轮剩余队列
        remaining.addAll(
            buildDailyIconShuffleDeck(
                avoidFirst = current,
                excludeStyle = current,
                random = random
            )
        )
    } else if (remaining[0] == current) {
        // 若队首因外部手动切换等原因与 current 撞车，与后面首个非 current（优先不同流派）换位而非丢弃
        val swapIdx = (1..remaining.lastIndex).firstOrNull {
            remaining[it] != current && remaining[it].category != current.category
        } ?: (1..remaining.lastIndex).firstOrNull { remaining[it] != current }
        if (swapIdx != null) {
            val tmp = remaining[0]
            remaining[0] = remaining[swapIdx]
            remaining[swapIdx] = tmp
        } else {
            // 队列中仅剩与 current 相同的唯一项：直接开启完整 63 款新一轮
            remaining.clear()
            remaining.addAll(
                buildDailyIconShuffleDeck(
                    avoidFirst = current,
                    excludeStyle = null,
                    random = random
                )
            )
        }
    }

    if (remaining.isEmpty()) return current to emptyList()
    val nextStyle = remaining.removeAt(0)

    // 本轮抽空后立即预洗下一轮完整的 63 款牌堆（首张避开刚抽出的 nextStyle），保证每轮恒满 63 款且跨轮不撞车
    val nextPersistedQueue = if (remaining.isEmpty()) {
        buildDailyIconShuffleDeck(
            avoidFirst = nextStyle,
            excludeStyle = null,
            random = random
        )
    } else {
        remaining
    }
    return nextStyle to nextPersistedQueue.map { it.slotId }
}

internal fun resolveAppIconStyleFromStates(states: Map<AppIconStyle, Int>): AppIconStyle {
    AppIconStyle.entries.firstOrNull { style ->
        !style.deprecated && states[style] == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }?.let { return it }

    // 首次安装时各组件状态为 COMPONENT_ENABLED_STATE_DEFAULT，由 Manifest 默认启用 .LauncherDefault (HARA)
    val defaultState = states[AppIconStyle.HARA]
    if (defaultState != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
        return AppIconStyle.HARA
    }
    return AppIconStyle.entries.firstOrNull { style ->
        !style.deprecated && states[style] != PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    } ?: AppIconStyle.HARA
}

/**
 * 严格遵循「先启用目标 alias，再禁用其余 alias」顺序，避免国产 ROM 桌面瞬间失去 Launcher 入口。
 */
internal fun buildIconAliasSwitchPlan(target: AppIconStyle): List<Pair<AppIconStyle, Int>> {
    val plan = ArrayList<Pair<AppIconStyle, Int>>(AppIconStyle.entries.size)
    plan.add(target to PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
    AppIconStyle.entries.forEach { style ->
        if (style != target) {
            plan.add(style to PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }
    return plan
}

/**
 * 计算桌面入口槽位的自愈修复计划（返回按执行顺序排列的 slotId -> desiredComponentState）。
 * - 健康态（恰好 1 个有效未弃用槽位处于启用状态，且无已启用弃用槽位）返回空列表，避免无意义写入。
 * - 异常态（全禁用 / 仅启用已弃用槽位）优先启用 defaultSlotId，再禁用其余已启用/弃用槽位。
 * - 重复启用态（多个有效槽位同时启用）保留首个有效槽位，禁用多余已启用槽位。
 */
internal data class LauncherIconRepairResult(
    val retainedSlotId: String,
    val actions: List<Pair<String, Int>>
)

internal fun computeLauncherIconRepairResult(
    states: Map<String, Int>,
    deprecatedSlotIds: Set<String> = emptySet(),
    defaultSlotId: String = AppIconManager.DEFAULT_SLOT_ID
): LauncherIconRepairResult {
    fun isEffectivelyEnabled(slotId: String, state: Int): Boolean {
        return state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            (slotId == defaultSlotId && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
    }

    val effectivelyEnabledSlots = states.entries
        .filter { (slotId, state) -> isEffectivelyEnabled(slotId, state) }
        .map { it.key }
    val activeValidSlots = effectivelyEnabledSlots.filter { it !in deprecatedSlotIds }
    val activeDeprecatedSlots = effectivelyEnabledSlots.filter { it in deprecatedSlotIds }

    if (activeValidSlots.size == 1 && activeDeprecatedSlots.isEmpty()) {
        return LauncherIconRepairResult(
            retainedSlotId = activeValidSlots.first(),
            actions = emptyList()
        )
    }

    val targetSlotId = if (activeValidSlots.isEmpty()) {
        defaultSlotId
    } else {
        activeValidSlots.firstOrNull { it != defaultSlotId } ?: activeValidSlots.first()
    }

    val actions = mutableListOf<Pair<String, Int>>()
    val targetCurrentState = states[targetSlotId] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
    if (targetCurrentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
        actions.add(targetSlotId to PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
    }
    effectivelyEnabledSlots.forEach { slotId ->
        if (slotId != targetSlotId) {
            actions.add(slotId to PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        }
    }
    return LauncherIconRepairResult(
        retainedSlotId = targetSlotId,
        actions = actions
    )
}

internal fun computeLauncherIconRepairPlan(
    states: Map<String, Int>,
    deprecatedSlotIds: Set<String> = emptySet(),
    defaultSlotId: String = AppIconManager.DEFAULT_SLOT_ID
): List<Pair<String, Int>> = computeLauncherIconRepairResult(
    states = states,
    deprecatedSlotIds = deprecatedSlotIds,
    defaultSlotId = defaultSlotId
).actions

object AppIconManager {

    const val DEFAULT_SLOT_ID: String = "default"

    /**
     * 待后台安全执行的图标切换请求（Phase 6：严禁在前台/冷启动期间调用 setComponentEnabledSetting 防闪退）
     */
    data class PendingIconSwitchRequest(
        val target: AppIconStyle,
        val dailyRotateDateKey: String? = null,
        val updatedShuffleQueueSlotIds: List<String>? = null
    )

    private val pendingLock = Any()

    @Volatile
    private var pendingSwitchRequest: PendingIconSwitchRequest? = null

    fun schedulePendingIconSwitch(
        target: AppIconStyle,
        dailyRotateDateKey: String? = null,
        updatedShuffleQueueSlotIds: List<String>? = null
    ) {
        val effectiveTarget = if (target.deprecated) AppIconStyle.HARA else target
        synchronized(pendingLock) {
            pendingSwitchRequest = PendingIconSwitchRequest(
                target = effectiveTarget,
                dailyRotateDateKey = dailyRotateDateKey,
                updatedShuffleQueueSlotIds = updatedShuffleQueueSlotIds
            )
        }
    }

    fun getPendingIconSwitch(): PendingIconSwitchRequest? = pendingSwitchRequest

    fun clearPendingIconSwitch() {
        synchronized(pendingLock) {
            pendingSwitchRequest = null
        }
    }

    /**
     * 仅在应用确认处于后台（isAppInForeground == false）时消费并执行待切换图标请求。
     * 返回 true 表示实际消费并执行了切换（或目标已生效并完成日期回调）；前台调用恒返回 false。
     */
    fun consumeAndApplyPendingIfBackground(
        context: Context,
        isAppInForeground: Boolean,
        onApplied: (PendingIconSwitchRequest, Boolean) -> Unit = { _, _ -> }
    ): Boolean {
        if (isAppInForeground) return false
        val request = synchronized(pendingLock) {
            val cur = pendingSwitchRequest ?: return false
            pendingSwitchRequest = null
            cur
        }
        val switched = runCatching {
            switchAppIcon(context.applicationContext, request.target)
        }.getOrDefault(false)
        onApplied(request, switched)
        return true
    }

    val slotRegistry: Map<String, AppIconSlotMeta> = AppIconStyle.entries.associate { style ->
        style.slotId to style.toSlotMeta()
    }

    fun metaBySlotId(slotId: String): AppIconSlotMeta? = slotRegistry[slotId]

    /**
     * 兼容 3.8.x 枚举名（如 "MONDRIAN"）与 4.x 槽位 ID（如 "slot_15"、"default"）。
     */
    fun resolveStyleByBackupKey(key: String?): AppIconStyle? {
        val raw = key?.trim().orEmpty()
        if (raw.isEmpty()) return null
        slotRegistry[raw]?.takeIf { !it.deprecated }?.let { return it.style }
        return runCatching { AppIconStyle.valueOf(raw) }
            .getOrNull()
            ?.takeIf { !it.deprecated }
    }

    fun currentLocalDateKey(): String = LocalDate.now().toString()

    @DrawableRes
    fun resolveNotificationSmallIconRes(style: AppIconStyle): Int = when (style.category) {
        AppIconCategory.GRAPHIC_INDUSTRIAL -> R.drawable.ic_stat_pickup_box
        AppIconCategory.GEOMETRIC_OP -> R.drawable.ic_stat_pickup_geometric
        AppIconCategory.POP_STREET -> R.drawable.ic_stat_pickup_pop
        AppIconCategory.COLOR_SURREAL -> R.drawable.ic_stat_pickup_surreal
        AppIconCategory.ARCHITECTURE -> R.drawable.ic_stat_pickup_arch
        AppIconCategory.EASTERN_CLASSIC -> R.drawable.ic_stat_pickup_eastern
    }

    @Volatile
    private var cachedActiveStyle: AppIconStyle? = null

    fun getCachedActiveIconStyle(): AppIconStyle = cachedActiveStyle ?: AppIconStyle.HARA

    fun getActiveIconStyle(context: Context): AppIconStyle {
        val pm = context.applicationContext.packageManager
        val pkg = context.applicationContext.packageName
        val states = AppIconStyle.entries.associateWith { style ->
            runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        return resolveAppIconStyleFromStates(states).also { cachedActiveStyle = it }
    }

    /**
     * 核心自愈执行器（便于 JVM 单测直接验证多槽位修复后的 cachedActiveStyle 一致性）。
     */
    internal fun applyLauncherIconRepairWithStates(
        statesBySlotId: Map<String, Int>,
        deprecatedIds: Set<String> = emptySet(),
        applyComponentState: (slotId: String, desiredState: Int) -> Unit
    ): Boolean {
        val repairResult = computeLauncherIconRepairResult(
            states = statesBySlotId,
            deprecatedSlotIds = deprecatedIds,
            defaultSlotId = DEFAULT_SLOT_ID
        )
        if (repairResult.actions.isEmpty()) {
            val activeStates = AppIconStyle.entries.associateWith { style ->
                statesBySlotId[style.slotId] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
            cachedActiveStyle = resolveAppIconStyleFromStates(activeStates)
            return false
        }

        repairResult.actions.forEach { (slotId, desiredState) ->
            applyComponentState(slotId, desiredState)
        }
        // 按修复计划实际保留的目标槽位同步更新内存缓存，避免多槽位修复后错写为 HARA
        cachedActiveStyle = metaBySlotId(repairResult.retainedSlotId)?.style ?: AppIconStyle.HARA
        return true
    }

    /**
     * 运行时与覆盖升级自愈兜底：
     * 遍历 .LauncherDefault 与全部 IconSlot，若检测到无有效启用入口、启用了已弃用槽位或多个有效槽位同时启用，
     * 按计划修复并同步刷新 cachedActiveStyle。
     * @return true 表示执行了自愈修复；false 表示当前图标入口已健康。
     */
    fun ensureValidLauncherIconEnabled(
        context: Context,
        extraDeprecatedSlotIds: Set<String> = emptySet()
    ): Boolean {
        val pm = context.packageManager
        val pkg = context.packageName
        val statesBySlotId = LinkedHashMap<String, Int>(slotRegistry.size)
        val deprecatedIds = HashSet<String>(extraDeprecatedSlotIds)
        slotRegistry.forEach { (slotId, meta) ->
            if (meta.deprecated) deprecatedIds.add(slotId)
            statesBySlotId[slotId] = runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, meta.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }

        return applyLauncherIconRepairWithStates(
            statesBySlotId = statesBySlotId,
            deprecatedIds = deprecatedIds
        ) { slotId, desiredState ->
            val meta = slotRegistry[slotId] ?: return@applyLauncherIconRepairWithStates
            runCatching {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, meta.aliasClassName),
                    desiredState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }

    /**
     * 切换桌面图标。若目标风格已是当前生效态则幂等返回 false；实际切换返回 true。
     * 针对 63 个 alias 做了最小化 IPC 优化：仅对需要变更状态的 alias 调用 setComponentEnabledSetting，
     * 同时严格维持「先启用目标，再禁用其他已启用项」的安全顺序。
     */
    fun switchAppIcon(context: Context, target: AppIconStyle): Boolean {
        val effectiveTarget = if (target.deprecated) AppIconStyle.HARA else target
        val pm = context.packageManager
        val pkg = context.packageName
        val states = AppIconStyle.entries.associateWith { style ->
            runCatching {
                pm.getComponentEnabledSetting(ComponentName(pkg, style.aliasClassName))
            }.getOrDefault(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
        }
        val current = resolveAppIconStyleFromStates(states)
        val targetState = states[effectiveTarget] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        val hasOtherEnabled = AppIconStyle.entries.any { style ->
            style != effectiveTarget && (
                states[style] == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (style == AppIconStyle.HARA && states[style] == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
                )
        }
        if (current == effectiveTarget && !hasOtherEnabled &&
            (targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (effectiveTarget == AppIconStyle.HARA && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT))
        ) {
            cachedActiveStyle = effectiveTarget
            return false
        }

        buildIconAliasSwitchPlan(effectiveTarget).forEach { (style, desiredState) ->
            val currentState = states[style] ?: PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            val needsUpdate = if (desiredState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                currentState != PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                // 其余 alias 在 Manifest 中默认 enabled="false"，仅当其为 ENABLED（或默认启用的 HARA 为 DEFAULT）时才需显式禁用
                currentState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                    (style == AppIconStyle.HARA && currentState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            }
            if (needsUpdate) {
                runCatching {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, style.aliasClassName),
                        desiredState,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
        }
        cachedActiveStyle = effectiveTarget
        return true
    }
}
