package io.github.mashirojkb.pickupcode.ui.components

import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.CainiaoBlueEnd
import io.github.mashirojkb.pickupcode.ui.theme.CainiaoBlueStart
import io.github.mashirojkb.pickupcode.ui.theme.DouyinRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.DouyinRedStart
import io.github.mashirojkb.pickupcode.ui.theme.JdRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.JdRedStart
import io.github.mashirojkb.pickupcode.ui.theme.PinduoduoRedEnd
import io.github.mashirojkb.pickupcode.ui.theme.PinduoduoRedStart
import io.github.mashirojkb.pickupcode.ui.theme.TaobaoOrangeEnd
import io.github.mashirojkb.pickupcode.ui.theme.TaobaoOrangeStart
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

enum class IdentityCodeType(
    val title: String,
    val subtitle: String,
    val badgeLabel: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val isIdentityCodeEntry: Boolean = false
) {
    CAINIAO_APP(
        title = "菜鸟APP",
        subtitle = "打开菜鸟客户端",
        badgeLabel = "快捷打开",
        primaryColor = CainiaoBlueStart,
        secondaryColor = CainiaoBlueEnd,
        isIdentityCodeEntry = false
    ),
    CAINIAO(
        title = "菜鸟身份码",
        subtitle = "直达菜鸟驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = CainiaoBlueStart,
        secondaryColor = CainiaoBlueEnd,
        isIdentityCodeEntry = true
    ),
    TAOBAO(
        title = "淘宝身份码",
        subtitle = "直达淘宝驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = TaobaoOrangeStart,
        secondaryColor = TaobaoOrangeEnd,
        isIdentityCodeEntry = true
    ),
    TAOBAO_ORDER(
        title = "淘宝待收货",
        subtitle = "直达淘宝待收货订单",
        badgeLabel = "查件直达",
        primaryColor = TaobaoOrangeStart,
        secondaryColor = TaobaoOrangeEnd,
        isIdentityCodeEntry = false
    ),
    PINDUODUO_ID_CODE(
        title = "拼多多身份码",
        subtitle = "直达拼多多驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = PinduoduoRedStart,
        secondaryColor = PinduoduoRedEnd,
        isIdentityCodeEntry = true
    ),
    PINDUODUO(
        title = "拼多多待取件",
        subtitle = "直达拼多多驿站待取件",
        badgeLabel = "待取包裹",
        primaryColor = PinduoduoRedStart,
        secondaryColor = PinduoduoRedEnd,
        isIdentityCodeEntry = false
    ),
    PINDUODUO_ORDER(
        title = "拼多多待收货",
        subtitle = "直达拼多多待收货订单",
        badgeLabel = "查件直达",
        primaryColor = PinduoduoRedStart,
        secondaryColor = PinduoduoRedEnd,
        isIdentityCodeEntry = false
    ),
    JD(
        title = "京东身份码",
        subtitle = "直达京东驿站身份码",
        badgeLabel = "扫码出库",
        primaryColor = JdRedStart,
        secondaryColor = JdRedEnd,
        isIdentityCodeEntry = true
    ),
    JD_ORDER(
        title = "京东订单",
        subtitle = "直达京东我的订单",
        badgeLabel = "查件直达",
        primaryColor = JdRedStart,
        secondaryColor = JdRedEnd,
        isIdentityCodeEntry = false
    ),
    DOUYIN(
        title = "抖音订单",
        subtitle = "直达抖音商城订单",
        badgeLabel = "查件直达",
        primaryColor = DouyinRedStart,
        secondaryColor = DouyinRedEnd,
        isIdentityCodeEntry = false
    ),
    MEITUAN(
        title = "美团订单",
        subtitle = "直达美团订单中心",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFFC300),
        secondaryColor = Color(0xFFFFD84D),
        isIdentityCodeEntry = false
    ),
    TAOBAO_SHANGOU(
        title = "淘宝闪购订单",
        subtitle = "直达淘宝闪购订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFF6E02),
        secondaryColor = Color(0xFFFF4A00),
        isIdentityCodeEntry = false
    ),
    XIAOHONGSHU(
        title = "小红书订单",
        subtitle = "直达小红书商城订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFF2442),
        secondaryColor = Color(0xFFFF5C72),
        isIdentityCodeEntry = false
    ),
    KUAISHOU(
        title = "快手小店",
        subtitle = "直达快手小店我的订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFF4906),
        secondaryColor = Color(0xFFFF7A33),
        isIdentityCodeEntry = false
    ),
    ALIBABA_1688(
        title = "阿里巴巴待收货",
        subtitle = "直达阿里巴巴待收货订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFF5000),
        secondaryColor = Color(0xFFFF7A29),
        isIdentityCodeEntry = false
    ),
    VIPSHOP(
        title = "唯品会订单",
        subtitle = "直达唯品会我的订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFF10180),
        secondaryColor = Color(0xFFFF4D9E),
        isIdentityCodeEntry = false
    ),
    DEWU(
        title = "得物订单",
        subtitle = "直达得物买家订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFF00C7C7),
        secondaryColor = Color(0xFF1AE0E0),
        isIdentityCodeEntry = false
    ),
    BILIBILI(
        title = "B站会员购",
        subtitle = "直达哔哩哔哩会员购订单",
        badgeLabel = "查件直达",
        primaryColor = Color(0xFFFB7299),
        secondaryColor = Color(0xFFFF94B2),
        isIdentityCodeEntry = false
    )
}

object TaobaoDeepLinkLauncher {
    const val CAINIAO_APP_PACKAGE = "com.cainiao.wireless"
    const val TAOBAO_PACKAGE = "com.taobao.taobao"
    const val PINDUODUO_PACKAGE = "com.xunmeng.pinduoduo"
    const val JD_PACKAGE = "com.jingdong.app.mall"
    const val DOUYIN_PACKAGE = "com.ss.android.ugc.aweme"
    const val DOUYIN_LITE_PACKAGE = "com.ss.android.ugc.aweme.lite"
    const val XIAOHONGSHU_PACKAGE = "com.xingin.xhs"
    const val DEWU_PACKAGE = "com.shizhuang.duapp"
    const val VIPSHOP_PACKAGE = "com.achievo.vipshop"
    const val BILIBILI_PACKAGE = "tv.danmaku.bili"
    const val KUAISHOU_PACKAGE = "com.smile.gifmaker"
    const val KUAISHOU_NEBULA_PACKAGE = "com.kuaishou.nebula"
    const val MEITUAN_PACKAGE = "com.sankuai.meituan"
    const val ALIBABA_1688_PACKAGE = "com.alibaba.wireless"
    const val TAOBAO_SHANGOU_PACKAGE = "me.ele"

    // 菜鸟身份码 DeepLink（优先菜鸟原生出库身份码，未装菜鸟时降级淘宝）
    const val CAINIAO_NATIVE_ID_CODE_DEEPLINK = "cainiao://router/station_code"
    const val CAINIAO_NATIVE_ID_CODE_FALLBACK_DEEPLINK = "cainiao://desktop/station_code"
    const val CAINIAO_IDENTITY_DEEPLINK =
        "tbopen://m.taobao.com/tbopen/index.html?h5Url=https://market.m.taobao.com/app/cn-yz/multi-activity/authCode.html"

    // 淘宝身份码 DeepLink
    const val TAOBAO_IDENTITY_DEEPLINK =
        "taobao://m.taobao.com/tbopen/index.html?h5Url=https://pages-fast.m.taobao.com/wow/z/uniapp/1011717/last-mile-fe/end-collect-platform/identity-code"

    // 淘宝待收货订单 DeepLink
    const val TAOBAO_ORDER_DEEPLINK =
        "taobao://m.taobao.com/awp/mtb/olist.htm?staCode=4"
    const val TAOBAO_ORDER_LIST_FALLBACK_DEEPLINK =
        "taobao://m.taobao.com/awp/mtb/olist.htm"

    // 拼多多身份码、待取件 & 待收货订单 DeepLink
    const val PINDUODUO_ID_CODE_DEEPLINK =
        "pinduoduo://com.xunmeng.pinduoduo/mdkd/package?tab=ID_CODE"
    const val PINDUODUO_IDENTITY_DEEPLINK =
        "pinduoduo://com.xunmeng.pinduoduo/mdkd/package"
    const val PINDUODUO_ORDER_DEEPLINK =
        "pinduoduo://com.xunmeng.pinduoduo/orders.html?type=3"
    const val PINDUODUO_ORDER_FALLBACK_DEEPLINK =
        "pinduoduo://com.xunmeng.pinduoduo/orders.html"

    // 京东身份码 & 订单 DeepLink
    const val JD_IDENTITY_DEEPLINK =
        "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D"
    const val JD_ORDER_DEEPLINK =
        "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22orderlist%22%7D"

    // 抖音商城我的订单 DeepLink（兼容正版与极速版）
    const val DOUYIN_ORDER_DEEPLINK = "snssdk1128://ecom_order_list"
    const val DOUYIN_LITE_ORDER_DEEPLINK = "snssdk2329://ecom_order_list"

    // 主流平台订单 DeepLink（结合实测多级降级兜底）
    const val XIAOHONGSHU_ORDER_DEEPLINK = "xhsdiscover://rn/lancer-order/order/list"
    const val XIAOHONGSHU_ORDER_FALLBACK_1_DEEPLINK = "xhsdiscover://rn/eva-seraph/order-list"
    const val XIAOHONGSHU_ORDER_FALLBACK_2_DEEPLINK = "xhsdiscover://rn/order/list"
    const val DEWU_ORDER_DEEPLINK = "dewuapp://m.dewu.com/router/order/buyer/orderList?tabId=0"
    const val DEWU_ORDER_LEGACY_DEEPLINK = "dewu://app/buyerOrderList"
    const val VIPSHOP_ORDER_DEEPLINK = "vipshop://showOrderList"
    const val BILIBILI_MALL_ORDER_DEEPLINK = "bilibili://mall/order/list"
    const val BILIBILI_MALL_HOME_DEEPLINK = "bilibili://mall"
    const val KUAISHOU_ORDER_DEEPLINK =
        "kwai://webview?url=https%3A%2F%2Fapp.kwaixiaodian.com%2Fpage%2Fkwaishop-trade-order-list-app%3FlayoutType%3D4%26hyId%3DkwaishopOrder"
    const val KUAISHOU_ORDER_LEGACY_DEEPLINK = "kwai://merchant/order/list"
    const val KUAISHOU_NEBULA_ORDER_DEEPLINK =
        "ksnebula://webview?url=https%3A%2F%2Fapp.kwaixiaodian.com%2Fpage%2Fkwaishop-trade-order-list-app%3FlayoutType%3D4%26hyId%3DkwaishopOrder"
    const val MEITUAN_ORDER_DEEPLINK = "imeituan://www.meituan.com/orderTab"
    const val MEITUAN_ORDER_SLASH_DEEPLINK = "imeituan://www.meituan.com/orderTab/"
    const val MEITUAN_ORDER_LEGACY_DEEPLINK = "imeituan://www.meituan.com/ordercenterlist"
    // 阿里巴巴（1688）待收货与订单列表 DeepLink（官方 shortcuts + BuyerOrderListActivity 实测验证）
    const val ALIBABA_1688_ORDER_DEEPLINK =
        "wireless1688://ma.m.1688.com/fromwap?tonative=https%3A%2F%2Ftrade2.m.1688.com%2Fpage%2FbuyerOrderList.html%3Fstatus%3Dwaitbuyerreceive"
    const val ALIBABA_1688_ORDER_FALLBACK_DEEPLINK =
        "wireless1688://ma.m.1688.com/fromwap?tonative=https%3A%2F%2Ftrade2.m.1688.com%2Fpage%2FbuyerOrderList.html"
    // 淘宝闪购（原饿了么）全部订单 DeepLink
    const val TAOBAO_SHANGOU_ORDER_DEEPLINK = "eleme://orderlist?tabIndex=0&needGoback=true"
    const val TAOBAO_SHANGOU_ORDER_FALLBACK_1_DEEPLINK = "eleme://orderlist?tabIndex=0"
    const val TAOBAO_SHANGOU_ORDER_FALLBACK_2_DEEPLINK = "eleme://orderlist"

    const val DEEPLINK_INTENT_FLAGS: Int =
        Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP

    fun buildDeepLinkIntent(
        uriString: String,
        targetPackage: String?
    ): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
        addCategory(Intent.CATEGORY_DEFAULT)
        if (!targetPackage.isNullOrBlank()) {
            setPackage(targetPackage)
        }
        addFlags(DEEPLINK_INTENT_FLAGS)
    }

    /**
     * 供单元测试与小组件核验的显式多级降级路由计划
     */
    internal fun resolveDeepLinkCandidates(type: IdentityCodeType): List<Pair<String, String?>> = when (type) {
        IdentityCodeType.CAINIAO_APP -> emptyList()
        IdentityCodeType.CAINIAO -> listOf(
            CAINIAO_NATIVE_ID_CODE_DEEPLINK to CAINIAO_APP_PACKAGE,
            CAINIAO_NATIVE_ID_CODE_FALLBACK_DEEPLINK to CAINIAO_APP_PACKAGE,
            CAINIAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE,
            TAOBAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE
        )
        IdentityCodeType.TAOBAO -> listOf(
            TAOBAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE,
            CAINIAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE
        )
        IdentityCodeType.TAOBAO_ORDER -> listOf(
            TAOBAO_ORDER_DEEPLINK to TAOBAO_PACKAGE,
            TAOBAO_ORDER_LIST_FALLBACK_DEEPLINK to TAOBAO_PACKAGE
        )
        IdentityCodeType.PINDUODUO_ID_CODE -> listOf(
            PINDUODUO_ID_CODE_DEEPLINK to PINDUODUO_PACKAGE,
            PINDUODUO_ID_CODE_DEEPLINK to null
        )
        IdentityCodeType.PINDUODUO -> listOf(
            PINDUODUO_IDENTITY_DEEPLINK to PINDUODUO_PACKAGE,
            PINDUODUO_IDENTITY_DEEPLINK to null
        )
        IdentityCodeType.PINDUODUO_ORDER -> listOf(
            PINDUODUO_ORDER_DEEPLINK to PINDUODUO_PACKAGE,
            PINDUODUO_ORDER_FALLBACK_DEEPLINK to PINDUODUO_PACKAGE,
            PINDUODUO_ORDER_DEEPLINK to null
        )
        IdentityCodeType.JD -> listOf(
            JD_IDENTITY_DEEPLINK to JD_PACKAGE,
            JD_IDENTITY_DEEPLINK to null
        )
        IdentityCodeType.JD_ORDER -> listOf(
            JD_ORDER_DEEPLINK to JD_PACKAGE,
            JD_ORDER_DEEPLINK to null
        )
        IdentityCodeType.DOUYIN -> listOf(
            DOUYIN_ORDER_DEEPLINK to DOUYIN_PACKAGE,
            DOUYIN_LITE_ORDER_DEEPLINK to DOUYIN_LITE_PACKAGE,
            DOUYIN_ORDER_DEEPLINK to DOUYIN_LITE_PACKAGE,
            DOUYIN_ORDER_DEEPLINK to null
        )
        IdentityCodeType.XIAOHONGSHU -> listOf(
            XIAOHONGSHU_ORDER_DEEPLINK to XIAOHONGSHU_PACKAGE,
            XIAOHONGSHU_ORDER_FALLBACK_1_DEEPLINK to XIAOHONGSHU_PACKAGE,
            XIAOHONGSHU_ORDER_FALLBACK_2_DEEPLINK to XIAOHONGSHU_PACKAGE,
            "xhsdiscover://home" to XIAOHONGSHU_PACKAGE
        )
        IdentityCodeType.DEWU -> listOf(
            DEWU_ORDER_DEEPLINK to DEWU_PACKAGE,
            DEWU_ORDER_LEGACY_DEEPLINK to DEWU_PACKAGE,
            "dewu://" to DEWU_PACKAGE
        )
        IdentityCodeType.VIPSHOP -> listOf(
            VIPSHOP_ORDER_DEEPLINK to VIPSHOP_PACKAGE,
            "vipshop://" to VIPSHOP_PACKAGE
        )
        IdentityCodeType.BILIBILI -> listOf(
            BILIBILI_MALL_ORDER_DEEPLINK to BILIBILI_PACKAGE,
            BILIBILI_MALL_HOME_DEEPLINK to BILIBILI_PACKAGE
        )
        IdentityCodeType.KUAISHOU -> listOf(
            KUAISHOU_ORDER_DEEPLINK to KUAISHOU_PACKAGE,
            KUAISHOU_ORDER_LEGACY_DEEPLINK to KUAISHOU_PACKAGE,
            "kwai://merchanthome" to KUAISHOU_PACKAGE,
            "kwai://" to KUAISHOU_PACKAGE,
            KUAISHOU_NEBULA_ORDER_DEEPLINK to KUAISHOU_NEBULA_PACKAGE,
            "ksnebula://merchanthome" to KUAISHOU_NEBULA_PACKAGE,
            "ksnebula://" to KUAISHOU_NEBULA_PACKAGE
        )
        IdentityCodeType.MEITUAN -> listOf(
            MEITUAN_ORDER_DEEPLINK to MEITUAN_PACKAGE,
            MEITUAN_ORDER_SLASH_DEEPLINK to MEITUAN_PACKAGE,
            MEITUAN_ORDER_LEGACY_DEEPLINK to MEITUAN_PACKAGE,
            MEITUAN_ORDER_DEEPLINK to null
        )
        IdentityCodeType.ALIBABA_1688 -> listOf(
            ALIBABA_1688_ORDER_DEEPLINK to ALIBABA_1688_PACKAGE,
            ALIBABA_1688_ORDER_FALLBACK_DEEPLINK to ALIBABA_1688_PACKAGE,
            ALIBABA_1688_ORDER_DEEPLINK to null
        )
        IdentityCodeType.TAOBAO_SHANGOU -> listOf(
            TAOBAO_SHANGOU_ORDER_DEEPLINK to TAOBAO_SHANGOU_PACKAGE,
            TAOBAO_SHANGOU_ORDER_FALLBACK_1_DEEPLINK to TAOBAO_SHANGOU_PACKAGE,
            TAOBAO_SHANGOU_ORDER_FALLBACK_2_DEEPLINK to TAOBAO_SHANGOU_PACKAGE,
            TAOBAO_SHANGOU_ORDER_DEEPLINK to null
        )
    }

    /**
     * 统一三级降级路由：DeepLink 限定包名 → 拉起宿主 App → 网页兜底
     */
    private fun launchThreeTier(
        context: Context,
        deepLinks: List<Pair<String, String?>>,
        hostPackages: List<String>,
        webFallbackUrl: String?,
        missingMessage: String,
        onFeedbackMessage: (String) -> Unit
    ) {
        for ((uri, pkg) in deepLinks) {
            if (tryStartAppUri(context, uri, pkg)) return
        }
        for (pkg in hostPackages) {
            if (tryStartAppPackage(context, pkg)) return
        }
        if (!webFallbackUrl.isNullOrBlank() && tryStartAppUri(context, webFallbackUrl, null)) {
            return
        }
        onFeedbackMessage(missingMessage)
    }

    fun launchIdentityCode(
        context: Context,
        type: IdentityCodeType,
        onFeedbackMessage: (String) -> Unit
    ) {
        when (type) {
            IdentityCodeType.CAINIAO_APP -> launchThreeTier(
                context = context,
                deepLinks = emptyList(),
                hostPackages = listOf(CAINIAO_APP_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到菜鸟客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.CAINIAO -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.CAINIAO),
                hostPackages = listOf(CAINIAO_APP_PACKAGE, TAOBAO_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到淘宝或菜鸟客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.TAOBAO -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    TAOBAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE,
                    CAINIAO_IDENTITY_DEEPLINK to TAOBAO_PACKAGE
                ),
                hostPackages = listOf(TAOBAO_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到淘宝客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.TAOBAO_ORDER -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    TAOBAO_ORDER_DEEPLINK to TAOBAO_PACKAGE,
                    TAOBAO_ORDER_LIST_FALLBACK_DEEPLINK to TAOBAO_PACKAGE
                ),
                hostPackages = listOf(TAOBAO_PACKAGE),
                webFallbackUrl = "https://h5.m.taobao.com/mlapp/olist.html?tabCode=waitConfirm",
                missingMessage = "未检测到淘宝客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.PINDUODUO_ID_CODE -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    PINDUODUO_ID_CODE_DEEPLINK to PINDUODUO_PACKAGE,
                    PINDUODUO_ID_CODE_DEEPLINK to null
                ),
                hostPackages = listOf(PINDUODUO_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到拼多多客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.PINDUODUO -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    PINDUODUO_IDENTITY_DEEPLINK to PINDUODUO_PACKAGE,
                    PINDUODUO_IDENTITY_DEEPLINK to null
                ),
                hostPackages = listOf(PINDUODUO_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到拼多多客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.PINDUODUO_ORDER -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.PINDUODUO_ORDER),
                hostPackages = listOf(PINDUODUO_PACKAGE),
                webFallbackUrl = "https://mobile.yangkeduo.com/orders.html?type=3",
                missingMessage = "未检测到拼多多客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.JD -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    JD_IDENTITY_DEEPLINK to JD_PACKAGE,
                    JD_IDENTITY_DEEPLINK to null
                ),
                hostPackages = listOf(JD_PACKAGE),
                webFallbackUrl = null,
                missingMessage = "未检测到京东客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.JD_ORDER -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    JD_ORDER_DEEPLINK to JD_PACKAGE,
                    JD_ORDER_DEEPLINK to null
                ),
                hostPackages = listOf(JD_PACKAGE),
                webFallbackUrl = "https://home.m.jd.com/myJd/newhome.action",
                missingMessage = "未检测到京东客户端，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.DOUYIN -> launchThreeTier(
                context = context,
                deepLinks = listOf(
                    DOUYIN_ORDER_DEEPLINK to DOUYIN_PACKAGE,
                    DOUYIN_LITE_ORDER_DEEPLINK to DOUYIN_LITE_PACKAGE,
                    DOUYIN_ORDER_DEEPLINK to DOUYIN_LITE_PACKAGE,
                    DOUYIN_ORDER_DEEPLINK to null
                ),
                hostPackages = listOf(DOUYIN_PACKAGE, DOUYIN_LITE_PACKAGE),
                webFallbackUrl = "https://www.douyin.com",
                missingMessage = "未检测到抖音或抖音极速版，请先安装后再试",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.XIAOHONGSHU -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.XIAOHONGSHU),
                hostPackages = listOf(XIAOHONGSHU_PACKAGE),
                webFallbackUrl = "https://www.xiaohongshu.com",
                missingMessage = "未检测到小红书客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.DEWU -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.DEWU),
                hostPackages = listOf(DEWU_PACKAGE),
                webFallbackUrl = "https://m.dewu.com",
                missingMessage = "未检测到得物客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.VIPSHOP -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.VIPSHOP),
                hostPackages = listOf(VIPSHOP_PACKAGE),
                webFallbackUrl = "https://m.vip.com",
                missingMessage = "未检测到唯品会客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.BILIBILI -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.BILIBILI),
                hostPackages = listOf(BILIBILI_PACKAGE),
                webFallbackUrl = "https://mall.bilibili.com/neul-next/index.html?page=order_list",
                missingMessage = "未检测到哔哩哔哩客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.KUAISHOU -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.KUAISHOU),
                hostPackages = listOf(KUAISHOU_PACKAGE, KUAISHOU_NEBULA_PACKAGE),
                webFallbackUrl = "https://app.kwaixiaodian.com/page/kwaishop-trade-order-list-app?layoutType=4&hyId=kwaishopOrder",
                missingMessage = "未检测到快手或快手极速版",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.MEITUAN -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.MEITUAN),
                hostPackages = listOf(MEITUAN_PACKAGE),
                webFallbackUrl = "https://i.meituan.com/orderTab",
                missingMessage = "未检测到美团客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.ALIBABA_1688 -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.ALIBABA_1688),
                hostPackages = listOf(ALIBABA_1688_PACKAGE),
                webFallbackUrl = "https://trade2.m.1688.com/page/buyerOrderList.html?status=waitbuyerreceive",
                missingMessage = "未检测到阿里巴巴客户端",
                onFeedbackMessage = onFeedbackMessage
            )

            IdentityCodeType.TAOBAO_SHANGOU -> launchThreeTier(
                context = context,
                deepLinks = resolveDeepLinkCandidates(IdentityCodeType.TAOBAO_SHANGOU),
                hostPackages = listOf(TAOBAO_SHANGOU_PACKAGE),
                webFallbackUrl = "https://h5.ele.me/order/",
                missingMessage = "未检测到淘宝闪购（饿了么）客户端",
                onFeedbackMessage = onFeedbackMessage
            )
        }
    }

    private fun tryStartAppPackage(
        context: Context,
        packageName: String
    ): Boolean {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun tryStartAppUri(
        context: Context,
        uriString: String,
        targetPackage: String?
    ): Boolean {
        return try {
            val intent = buildDeepLinkIntent(
                uriString = uriString,
                targetPackage = targetPackage
            )
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * 首页顶部身份码/取件码入口容器：
 * - 当仅开启 1 个开关时，展示完整单栏液态玻璃 Banner
 * - 当同时开启 2～5 个开关时，平滑切换为标题为「身份码/取件码」的对称无框图标模式（均匀排布原生 Apple 连续圆角应用图标）
 */
@Composable
fun IdentityCodeBannersSection(
    enabledTypes: List<IdentityCodeType>,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (enabledTypes.isEmpty()) return

    val singleBannerType = if (enabledTypes.size == 1) enabledTypes.first() else null

    AnimatedContent(
        targetState = singleBannerType,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)) using
                SizeTransform(clip = false) { _, _ ->
                    spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                }
        },
        label = "identity_banner_mode_transition",
        modifier = modifier
    ) { singleType ->
        if (singleType != null) {
            IdentityCodeBanner(
                type = singleType,
                useOriginalBrandIcons = useOriginalBrandIcons,
                onFeedbackMessage = onFeedbackMessage
            )
        } else {
            CompactIdentityCodeBar(
                enabledTypes = enabledTypes,
                useOriginalBrandIcons = useOriginalBrandIcons,
                onFeedbackMessage = onFeedbackMessage
            )
        }
    }
}

/**
 * 多个身份码/取件码对称图标模式：
 * 仅保留外层液态玻璃卡片与统一层级标题「身份码/取件码」，去除图标外层小框，
 * 2～7 枚统一 Apple 连续圆角应用图标等距对称排布，兼顾美观与舒适点按。
 */
@Composable
fun CompactIdentityCodeBar(
    enabledTypes: List<IdentityCodeType>,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latestFeedback by rememberUpdatedState(onFeedbackMessage)
    val rows = remember(enabledTypes) {
        when {
            enabledTypes.size <= 6 -> listOf(enabledTypes)
            enabledTypes.size <= 10 -> {
                val split = (enabledTypes.size + 1) / 2
                listOf(enabledTypes.take(split), enabledTypes.drop(split))
            }
            else -> enabledTypes.chunked(5)
        }
    }
    val maxRowSize = remember(rows) { rows.maxOfOrNull { it.size } ?: 1 }
    val targetIconSize = when {
        maxRowSize >= 6 -> 42.dp
        maxRowSize == 5 -> 46.dp
        maxRowSize == 4 -> 50.dp
        else -> 54.dp
    }
    val targetHorizontalPad = when {
        maxRowSize >= 6 -> 1.dp
        maxRowSize == 5 -> 2.dp
        maxRowSize == 4 -> 4.dp
        else -> 8.dp
    }
    // 严禁对 padding/size 使用欠阻尼弹簧（dampingRatio < 1f 会过冲成负数触发 IllegalArgumentException 闪退）
    val iconSize by animateDpAsState(
        targetValue = targetIconSize,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        label = "compact_identity_icon_size"
    )
    val iconHorizontalPad by animateDpAsState(
        targetValue = targetHorizontalPad,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        label = "compact_identity_icon_pad"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .animateContentSize(
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    rowItems.forEach { type ->
                        key(type) {
                            var isPressed by remember { mutableStateOf(false) }
                            val scale by animateFloatAsState(
                                targetValue = if (isPressed) 0.90f else 1f,
                                animationSpec = CONTROL_SETTLE_SPRING,
                                label = "compact_icon_scale"
                            )

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .pointerInput(type) {
                                        detectTapGestures(
                                            onPress = {
                                                isPressed = true
                                                tryAwaitRelease()
                                                isPressed = false
                                            },
                                            onTap = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                TaobaoDeepLinkLauncher.launchIdentityCode(
                                                    context = context,
                                                    type = type,
                                                    onFeedbackMessage = latestFeedback
                                                )
                                            }
                                        )
                                    }
                                    .padding(horizontal = iconHorizontalPad.coerceAtLeast(0.dp), vertical = 2.dp)
                            ) {
                                AppBrandIcon(
                                    type = type,
                                    size = iconSize.coerceAtLeast(24.dp),
                                    useOriginalBrandIcons = useOriginalBrandIcons
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 单个身份码液态玻璃快捷 Banner（使用对应菜鸟/淘宝/拼多多/京东应用图标）
 */
@Composable
fun IdentityCodeBanner(
    type: IdentityCodeType,
    useOriginalBrandIcons: Boolean = false,
    onFeedbackMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val latestFeedback by rememberUpdatedState(onFeedbackMessage)
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = CONTROL_SETTLE_SPRING,
        label = "banner_press_scale"
    )

    val brandGradient = remember(type) {
        Brush.linearGradient(colors = listOf(type.primaryColor, type.secondaryColor))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .pointerInput(type) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        TaobaoDeepLinkLauncher.launchIdentityCode(
                            context = context,
                            type = type,
                            onFeedbackMessage = latestFeedback
                        )
                    }
                )
            }
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppBrandIcon(
                    type = type,
                    size = 46.dp,
                    useOriginalBrandIcons = useOriginalBrandIcons
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = type.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(AppleCorners.PillShape)
                                .background(type.primaryColor.copy(alpha = 0.16f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = type.badgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = type.primaryColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = type.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(brush = brandGradient, shape = AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(pressedScale = 0.94f, highlightAlpha = 0.16f) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        TaobaoDeepLinkLauncher.launchIdentityCode(
                            context = context,
                            type = type,
                            onFeedbackMessage = latestFeedback
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "打开",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    ),
                    color = Color.White,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = AppIcons.ArrowForwardIos,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}
