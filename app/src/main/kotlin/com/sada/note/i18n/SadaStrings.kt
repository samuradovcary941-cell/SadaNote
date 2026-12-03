package com.sada.note.i18n

// Generated table: every text in four languages. Russian and Turkmen come from the web app.

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.sada.note.data.Link
import com.sada.note.data.Status
import com.megatransition.core.i18n.AppLanguage

// Backed by a map: a 260-argument constructor call in a static initializer makes R8 emit
// invalid bytecode (VerifyError at startup), so the tables are built from mapOf() instead.
@Immutable
@Suppress("UNCHECKED_CAST")
class SadaStrings(private val m: Map<String, Any>) {
    val tagline: String get() = m.getValue("tagline") as String
    val tapToSkip: String get() = m.getValue("tapToSkip") as String
    val tabAccounts: String get() = m.getValue("tabAccounts") as String
    val tabReport: String get() = m.getValue("tabReport") as String
    val tabBackup: String get() = m.getValue("tabBackup") as String
    val tabSettings: String get() = m.getValue("tabSettings") as String
    val stock: String get() = m.getValue("stock") as String
    val soldN: String get() = m.getValue("soldN") as String
    val profit: String get() = m.getValue("profit") as String
    val all: String get() = m.getValue("all") as String
    val stWait: String get() = m.getValue("stWait") as String
    val stList: String get() = m.getValue("stList") as String
    val stSold: String get() = m.getValue("stSold") as String
    val chipWait: String get() = m.getValue("chipWait") as String
    val chipList: String get() = m.getValue("chipList") as String
    val chipSold: String get() = m.getValue("chipSold") as String
    val buy: String get() = m.getValue("buy") as String
    val sell: String get() = m.getValue("sell") as String
    val acc: String get() = m.getValue("acc") as String
    val empty: String get() = m.getValue("empty") as String
    val noneInFilter: String get() = m.getValue("noneInFilter") as String
    val addAccount: String get() = m.getValue("addAccount") as String
    val readyN: String get() = m.getValue("readyN") as String
    val ready: String get() = m.getValue("ready") as String
    val wLeft: String get() = m.getValue("wLeft") as String
    val qList: String get() = m.getValue("qList") as String
    val qSold: String get() = m.getValue("qSold") as String
    val qShort: String get() = m.getValue("qShort") as String
    val qLong: String get() = m.getValue("qLong") as String
    val stDone: String get() = m.getValue("stDone") as String
    val undo: String get() = m.getValue("undo") as String
    val newAccount: String get() = m.getValue("newAccount") as String
    val tab1: String get() = m.getValue("tab1") as String
    val tab2: String get() = m.getValue("tab2") as String
    val tab3: String get() = m.getValue("tab3") as String
    val links: String get() = m.getValue("links") as String
    val nPhone: String get() = m.getValue("nPhone") as String
    val nMail: String get() = m.getValue("nMail") as String
    val nSocial: String get() = m.getValue("nSocial") as String
    val mailLogin: String get() = m.getValue("mailLogin") as String
    val mailPass: String get() = m.getValue("mailPass") as String
    val phoneNum: String get() = m.getValue("phoneNum") as String
    val status: String get() = m.getValue("status") as String
    val waitDef: String get() = m.getValue("waitDef") as String
    val wHint: String get() = m.getValue("wHint") as String
    val photo: String get() = m.getValue("photo") as String
    val pick: String get() = m.getValue("pick") as String
    val removePhoto: String get() = m.getValue("removePhoto") as String
    val photoFail: String get() = m.getValue("photoFail") as String
    val copy: String get() = m.getValue("copy") as String
    val copied: String get() = m.getValue("copied") as String
    val show: String get() = m.getValue("show") as String
    val hide: String get() = m.getValue("hide") as String
    val del: String get() = m.getValue("del") as String
    val save: String get() = m.getValue("save") as String
    val delQ: String get() = m.getValue("delQ") as String
    val discardQ: String get() = m.getValue("discardQ") as String
    val discard: String get() = m.getValue("discard") as String
    val lotTitle: String get() = m.getValue("lotTitle") as String
    val lotType: String get() = m.getValue("lotType") as String
    val lotLvl: String get() = m.getValue("lotLvl") as String
    val lotRank: String get() = m.getValue("lotRank") as String
    val lotMyth: String get() = m.getValue("lotMyth") as String
    val lotWpn: String get() = m.getValue("lotWpn") as String
    val lotKc: String get() = m.getValue("lotKc") as String
    val lotCar: String get() = m.getValue("lotCar") as String
    val notSet: String get() = m.getValue("notSet") as String
    val dotLbl: String get() = m.getValue("dotLbl") as String
    val short: String get() = m.getValue("short") as String
    val long: String get() = m.getValue("long") as String
    val addProp: String get() = m.getValue("addProp") as String
    val shPh: String get() = m.getValue("shPh") as String
    val lPh: String get() = m.getValue("lPh") as String
    val sty: String get() = m.getValue("sty") as String
    val nW: String get() = m.getValue("nW") as String
    val nC: String get() = m.getValue("nC") as String
    val nL: String get() = m.getValue("nL") as String
    val trGo: String get() = m.getValue("trGo") as String
    val trBusy: String get() = m.getValue("trBusy") as String
    val trFail: String get() = m.getValue("trFail") as String
    val trHint: String get() = m.getValue("trHint") as String
    val enShort: String get() = m.getValue("enShort") as String
    val enLong: String get() = m.getValue("enLong") as String
    val botTitle: String get() = m.getValue("botTitle") as String
    val botHint: String get() = m.getValue("botHint") as String
    val botAuto: String get() = m.getValue("botAuto") as String
    val botAct: String get() = m.getValue("botAct") as String
    val botPick: String get() = m.getValue("botPick") as String
    val botSend: String get() = m.getValue("botSend") as String
    val botJson: String get() = m.getValue("botJson") as String
    val botNone: String get() = m.getValue("botNone") as String
    val botSel: String get() = m.getValue("botSel") as String
    val botMax: String get() = m.getValue("botMax") as String
    val botFill: String get() = m.getValue("botFill") as String
    val botCopied: String get() = m.getValue("botCopied") as String
    val cost: String get() = m.getValue("cost") as String
    val price: String get() = m.getValue("price") as String
    val dBuy: String get() = m.getValue("dBuy") as String
    val dSold: String get() = m.getValue("dSold") as String
    val rpTitle: String get() = m.getValue("rpTitle") as String
    val rpEmpty: String get() = m.getValue("rpEmpty") as String
    val rpNote: String get() = m.getValue("rpNote") as String
    val noDate: String get() = m.getValue("noDate") as String
    val rev: String get() = m.getValue("rev") as String
    val fee: String get() = m.getValue("fee") as String
    val tot: String get() = m.getValue("tot") as String
    val bkTitle: String get() = m.getValue("bkTitle") as String
    val bkHint: String get() = m.getValue("bkHint") as String
    val bkExport: String get() = m.getValue("bkExport") as String
    val bkImport: String get() = m.getValue("bkImport") as String
    val bkLast: String get() = m.getValue("bkLast") as String
    val bkNever: String get() = m.getValue("bkNever") as String
    val bkOverdue: String get() = m.getValue("bkOverdue") as String
    val bkPw: String get() = m.getValue("bkPw") as String
    val bkPwLabel: String get() = m.getValue("bkPwLabel") as String
    val bkPw2: String get() = m.getValue("bkPw2") as String
    val bkShort: String get() = m.getValue("bkShort") as String
    val bkMism: String get() = m.getValue("bkMism") as String
    val bkAsk: String get() = m.getValue("bkAsk") as String
    val bkBad: String get() = m.getValue("bkBad") as String
    val bkQ: String get() = m.getValue("bkQ") as String
    val bkOk: String get() = m.getValue("bkOk") as String
    val bkShareTitle: String get() = m.getValue("bkShareTitle") as String
    val bkAccounts: String get() = m.getValue("bkAccounts") as String
    val bkEmpty: String get() = m.getValue("bkEmpty") as String
    val calcTitle: String get() = m.getValue("calcTitle") as String
    val rateLbl: String get() = m.getValue("rateLbl") as String
    val feeLbl: String get() = m.getValue("feeLbl") as String
    val feeHint: String get() = m.getValue("feeHint") as String
    val waitHint: String get() = m.getValue("waitHint") as String
    val descTitle: String get() = m.getValue("descTitle") as String
    val dictBtn: String get() = m.getValue("dictBtn") as String
    val dictHint: String get() = m.getValue("dictHint") as String
    val dictEmpty: String get() = m.getValue("dictEmpty") as String
    val protect: String get() = m.getValue("protect") as String
    val protectHint: String get() = m.getValue("protectHint") as String
    val pinOn: String get() = m.getValue("pinOn") as String
    val pinOff: String get() = m.getValue("pinOff") as String
    val newPin: String get() = m.getValue("newPin") as String
    val chgPin: String get() = m.getValue("chgPin") as String
    val offPin: String get() = m.getValue("offPin") as String
    val bio: String get() = m.getValue("bio") as String
    val bioHint: String get() = m.getValue("bioHint") as String
    val offQ: String get() = m.getValue("offQ") as String
    val enterPin: String get() = m.getValue("enterPin") as String
    val makePin: String get() = m.getValue("makePin") as String
    val repPin: String get() = m.getValue("repPin") as String
    val mism: String get() = m.getValue("mism") as String
    val wrong: String get() = m.getValue("wrong") as String
    val saved: String get() = m.getValue("saved") as String
    val bioBtn: String get() = m.getValue("bioBtn") as String
    val cancel: String get() = m.getValue("cancel") as String
    val ok: String get() = m.getValue("ok") as String
    val yes: String get() = m.getValue("yes") as String
    val noBio: String get() = m.getValue("noBio") as String
    val bioFail: String get() = m.getValue("bioFail") as String
    val bioReason: String get() = m.getValue("bioReason") as String
    val appearance: String get() = m.getValue("appearance") as String
    val appearanceHint: String get() = m.getValue("appearanceHint") as String
    val settingsSubtitle: String get() = m.getValue("settingsSubtitle") as String
    val funpayHint: String get() = m.getValue("funpayHint") as String
    val noBrowser: String get() = m.getValue("noBrowser") as String
    val noShare: String get() = m.getValue("noShare") as String
    val ntTitle: String get() = m.getValue("ntTitle") as String
    val ntBody: String get() = m.getValue("ntBody") as String
    val tabFunpay: String get() = m.getValue("tabFunpay") as String
    val fpConnectTitle: String get() = m.getValue("fpConnectTitle") as String
    val fpConnectHint: String get() = m.getValue("fpConnectHint") as String
    val fpLogin: String get() = m.getValue("fpLogin") as String
    val fpLoggingIn: String get() = m.getValue("fpLoggingIn") as String
    val fpConnected: String get() = m.getValue("fpConnected") as String
    val fpLogout: String get() = m.getValue("fpLogout") as String
    val fpLogoutQ: String get() = m.getValue("fpLogoutQ") as String
    val fpOpenSite: String get() = m.getValue("fpOpenSite") as String
    val fpBgTitle: String get() = m.getValue("fpBgTitle") as String
    val fpBgHint: String get() = m.getValue("fpBgHint") as String
    val fpAutoRaise: String get() = m.getValue("fpAutoRaise") as String
    val fpAutoRaiseHint: String get() = m.getValue("fpAutoRaiseHint") as String
    val fpBattery: String get() = m.getValue("fpBattery") as String
    val fpBatteryHint: String get() = m.getValue("fpBatteryHint") as String
    val fpRaiseTitle: String get() = m.getValue("fpRaiseTitle") as String
    val fpRaise: String get() = m.getValue("fpRaise") as String
    val fpForce: String get() = m.getValue("fpForce") as String
    val fpRaising: String get() = m.getValue("fpRaising") as String
    val fpRaised: String get() = m.getValue("fpRaised") as String
    val fpWait: String get() = m.getValue("fpWait") as String
    val fpNoLots: String get() = m.getValue("fpNoLots") as String
    val chNeedLogin: String get() = m.getValue("chNeedLogin") as String
    val chGoConnect: String get() = m.getValue("chGoConnect") as String
    val fpChats: String get() = m.getValue("fpChats") as String
    val fpNoChats: String get() = m.getValue("fpNoChats") as String
    val fpReply: String get() = m.getValue("fpReply") as String
    val fpSend: String get() = m.getValue("fpSend") as String
    val fpSent: String get() = m.getValue("fpSent") as String
    val fpToTg: String get() = m.getValue("fpToTg") as String
    val fpTgSent: String get() = m.getValue("fpTgSent") as String
    val fpTgTitle: String get() = m.getValue("fpTgTitle") as String
    val fpTgHint: String get() = m.getValue("fpTgHint") as String
    val fpTgToken: String get() = m.getValue("fpTgToken") as String
    val fpTgChat: String get() = m.getValue("fpTgChat") as String
    val fpTgSaved: String get() = m.getValue("fpTgSaved") as String
    val fpTgOn: String get() = m.getValue("fpTgOn") as String
    val fpPublishTitle: String get() = m.getValue("fpPublishTitle") as String
    val fpPublishHint: String get() = m.getValue("fpPublishHint") as String
    val fpSection: String get() = m.getValue("fpSection") as String
    val fpSectionLoad: String get() = m.getValue("fpSectionLoad") as String
    val fpPriceOnFp: String get() = m.getValue("fpPriceOnFp") as String
    val fpCheck: String get() = m.getValue("fpCheck") as String
    val fpPublish: String get() = m.getValue("fpPublish") as String
    val fpChecking: String get() = m.getValue("fpChecking") as String
    val fpPublishing: String get() = m.getValue("fpPublishing") as String
    val fpCheckOk: String get() = m.getValue("fpCheckOk") as String
    val fpMissing: String get() = m.getValue("fpMissing") as String
    val fpNotInForm: String get() = m.getValue("fpNotInForm") as String
    val fpPriceQ: String get() = m.getValue("fpPriceQ") as String
    val fpNoSections: String get() = m.getValue("fpNoSections") as String
    val fpSectionId: String get() = m.getValue("fpSectionId") as String
    val fpPublished: String get() = m.getValue("fpPublished") as String
    val fpOpenLot: String get() = m.getValue("fpOpenLot") as String
    val fpCurrencyQ: String get() = m.getValue("fpCurrencyQ") as String
    val fpNeedLogin: String get() = m.getValue("fpNeedLogin") as String
    val fpImagesMax: String get() = m.getValue("fpImagesMax") as String
    val fpAutoDelivery: String get() = m.getValue("fpAutoDelivery") as String
    val fpActive: String get() = m.getValue("fpActive") as String
    val fpStatusOff: String get() = m.getValue("fpStatusOff") as String
    val fpPictures: String get() = m.getValue("fpPictures") as String
    val fpBackupRow: String get() = m.getValue("fpBackupRow") as String
    val chLink: String get() = m.getValue("chLink") as String
    val fpOnline: String get() = m.getValue("fpOnline") as String
    val fpOnlineHint: String get() = m.getValue("fpOnlineHint") as String
    val fSearch: String get() = m.getValue("fSearch") as String
    val fPhoneYes: String get() = m.getValue("fPhoneYes") as String
    val fPhoneNo: String get() = m.getValue("fPhoneNo") as String
    val fSortNew: String get() = m.getValue("fSortNew") as String
    val fSortOld: String get() = m.getValue("fSortOld") as String
    val fPriceDown: String get() = m.getValue("fPriceDown") as String
    val fPriceUp: String get() = m.getValue("fPriceUp") as String
    val fpHoldDel: String get() = m.getValue("fpHoldDel") as String
    val trEdit: String get() = m.getValue("trEdit") as String
    val fpAccList: String get() = m.getValue("fpAccList") as String
    val fpAddAcc: String get() = m.getValue("fpAddAcc") as String
    val fpCurrent: String get() = m.getValue("fpCurrent") as String
    val glNoTarget: String get() = m.getValue("glNoTarget") as String
    val glFound: String get() = m.getValue("glFound") as String
    val glTitle: String get() = m.getValue("glTitle") as String
    val glHint: String get() = m.getValue("glHint") as String
    val glAccount: String get() = m.getValue("glAccount") as String
    val glSection: String get() = m.getValue("glSection") as String
    val glLoadSections: String get() = m.getValue("glLoadSections") as String
    val glNoSections: String get() = m.getValue("glNoSections") as String
    val glSearch: String get() = m.getValue("glSearch") as String
    val glPrice: String get() = m.getValue("glPrice") as String
    val glCreate: String get() = m.getValue("glCreate") as String
    val glCreateQ: String get() = m.getValue("glCreateQ") as String
    val glCreateHint: String get() = m.getValue("glCreateHint") as String
    val glPickSection: String get() = m.getValue("glPickSection") as String
    val lcNoAccounts: String get() = m.getValue("lcNoAccounts") as String
    val lcSource: String get() = m.getValue("lcSource") as String
    val lcTargets: String get() = m.getValue("lcTargets") as String
    val lcSearch: String get() = m.getValue("lcSearch") as String
    val lcRefresh: String get() = m.getValue("lcRefresh") as String
    val lcDelete: String get() = m.getValue("lcDelete") as String
    val lcDeleteQ: String get() = m.getValue("lcDeleteQ") as String
    val lcDeleteWarn: String get() = m.getValue("lcDeleteWarn") as String
    val lcDeleting: String get() = m.getValue("lcDeleting") as String
    val lcNoTargets: String get() = m.getValue("lcNoTargets") as String
    val cpTab: String get() = m.getValue("cpTab") as String
    val cpTitle: String get() = m.getValue("cpTitle") as String
    val cpHint: String get() = m.getValue("cpHint") as String
    val cpMain: String get() = m.getValue("cpMain") as String
    val cpTwink: String get() = m.getValue("cpTwink") as String
    val cpRoleHint: String get() = m.getValue("cpRoleHint") as String
    val cpOpen: String get() = m.getValue("cpOpen") as String
    val cpNeedTwo: String get() = m.getValue("cpNeedTwo") as String
    val cpFrom: String get() = m.getValue("cpFrom") as String
    val cpTo: String get() = m.getValue("cpTo") as String
    val cpLoad: String get() = m.getValue("cpLoad") as String
    val cpLoading: String get() = m.getValue("cpLoading") as String
    val cpNoLots: String get() = m.getValue("cpNoLots") as String
    val cpAll: String get() = m.getValue("cpAll") as String
    val cpNone: String get() = m.getValue("cpNone") as String
    val cpGoodsShow: String get() = m.getValue("cpGoodsShow") as String
    val cpGoodsNone: String get() = m.getValue("cpGoodsNone") as String
    val cpGoodsCount: String get() = m.getValue("cpGoodsCount") as String
    val cpCopy: String get() = m.getValue("cpCopy") as String
    val cpCopyQ: String get() = m.getValue("cpCopyQ") as String
    val cpCopyHint: String get() = m.getValue("cpCopyHint") as String
    val cpPickTwink: String get() = m.getValue("cpPickTwink") as String
    val cpPickLot: String get() = m.getValue("cpPickLot") as String
    val cpCopying: String get() = m.getValue("cpCopying") as String
    val cpFinished: String get() = m.getValue("cpFinished") as String
    val cpSelectedN: String get() = m.getValue("cpSelectedN") as String
    val chProduct: String get() = m.getValue("chProduct") as String
    val chViewing: String get() = m.getValue("chViewing") as String
    val chOrderN: String get() = m.getValue("chOrderN") as String
    val chNoProduct: String get() = m.getValue("chNoProduct") as String
    val chSuggest: String get() = m.getValue("chSuggest") as String
    val chCreds: String get() = m.getValue("chCreds") as String
    val chUnlink: String get() = m.getValue("chUnlink") as String
    val chChange: String get() = m.getValue("chChange") as String
    val chEmpty: String get() = m.getValue("chEmpty") as String
    val chMessage: String get() = m.getValue("chMessage") as String
    val chTemplates: String get() = m.getValue("chTemplates") as String
    val chNoAccounts: String get() = m.getValue("chNoAccounts") as String
    val chLinked: String get() = m.getValue("chLinked") as String
    val rtReady: String get() = m.getValue("rtReady") as String
    val rtNext: String get() = m.getValue("rtNext") as String
    val dvLock: String get() = m.getValue("dvLock") as String
    val dvLockHint: String get() = m.getValue("dvLockHint") as String
    val dvNoSecure: String get() = m.getValue("dvNoSecure") as String
    val dvUnlock: String get() = m.getValue("dvUnlock") as String
    val dvReason: String get() = m.getValue("dvReason") as String
    /** Month names, January first. */
    val months: List<String> get() = m.getValue("months") as List<String>

    fun status(s: Status): String = when (s) {
        Status.Wait -> stWait
        Status.Listed -> stList
        Status.Sold -> stSold
    }

    /** Short status names for the filter chips. */
    fun chip(s: Status): String = when (s) {
        Status.Wait -> chipWait
        Status.Listed -> chipList
        Status.Sold -> chipSold
    }

    fun link(l: Link): String = when (l) {
        Link.Phone -> nPhone
        Link.Mail -> nMail
        Link.Social -> nSocial
    }
}

val LocalSadaStrings = compositionLocalOf { sadaStrings(AppLanguage.Russian) }

fun sadaStrings(language: AppLanguage): SadaStrings = when (language) {
    AppLanguage.Russian -> Russian
    AppLanguage.Turkmen -> Turkmen
    AppLanguage.Turkish -> Turkish
    AppLanguage.English, AppLanguage.Arabic, AppLanguage.Chinese -> English
}

private val Russian = SadaStrings(
    mapOf<String, Any>(
        "tagline" to "Учёт аккаунтов PUBG",
        "tapToSkip" to "Нажми, чтобы пропустить",
        "tabAccounts" to "Аккаунты",
        "tabReport" to "Отчёт",
        "tabBackup" to "Копия",
        "tabSettings" to "Настройки",
        "stock" to "В запасе",
        "soldN" to "Продано",
        "profit" to "Прибыль",
        "all" to "Все",
        "stWait" to "Ожидает выставления",
        "stList" to "Выставлен на FunPay",
        "stSold" to "Продан на FunPay",
        "chipWait" to "Ожидает",
        "chipList" to "Выставлен",
        "chipSold" to "Продан",
        "buy" to "Закупка",
        "sell" to "Продажа",
        "acc" to "Аккаунт",
        "empty" to "Здесь пока пусто. Нажми «+», чтобы добавить аккаунт.",
        "noneInFilter" to "Нет аккаунтов с этим статусом.",
        "addAccount" to "Добавить аккаунт",
        "readyN" to "Готовы к выставлению: ",
        "ready" to "Готов к выставлению",
        "wLeft" to "ост. {n} дн.",
        "qList" to "Выставить",
        "qSold" to "Продан",
        "qShort" to "Кратко",
        "qLong" to "Подробно",
        "stDone" to "Статус изменён",
        "undo" to "Отменить",
        "newAccount" to "Новый аккаунт",
        "tab1" to "Основное",
        "tab2" to "Описание",
        "tab3" to "Дополнительно",
        "links" to "Привязки",
        "nPhone" to "Номер",
        "nMail" to "Почта",
        "nSocial" to "Соцсети",
        "mailLogin" to "Почта (логин)",
        "mailPass" to "Пароль от почты",
        "phoneNum" to "Номер телефона",
        "status" to "Статус",
        "waitDef" to "Срок ожидания, дней",
        "wHint" to "Можно выставлять с {d}",
        "photo" to "Аватарка или фон",
        "pick" to "Выбрать фото",
        "removePhoto" to "Убрать фото",
        "photoFail" to "Не удалось открыть фото",
        "copy" to "Копировать",
        "copied" to "Скопировано",
        "show" to "Показать",
        "hide" to "Скрыть",
        "del" to "Удалить",
        "save" to "Сохранить",
        "delQ" to "Удалить этот аккаунт?",
        "discardQ" to "Выйти без сохранения?",
        "discard" to "Не сохранять",
        "lotTitle" to "Параметры лота FunPay",
        "lotType" to "Тип предложения",
        "lotLvl" to "Уровень",
        "lotRank" to "Ранг",
        "lotMyth" to "Мифик скины",
        "lotWpn" to "Прокачиваемые оружия",
        "lotKc" to "Килл чаты",
        "lotCar" to "Спорт кары",
        "notSet" to "Не выбрано",
        "dotLbl" to "Цвет кружков",
        "short" to "Краткое описание",
        "long" to "Подробное описание",
        "addProp" to "Добавить свойство",
        "shPh" to "Например: Олд Аккаунт",
        "lPh" to "Например: Уровень Коллекции",
        "sty" to "Жирный шрифт для PUBG MOBILE",
        "nW" to "Прокачиваемый Оружий",
        "nC" to "Уровень Коллекции",
        "nL" to "Уровень Персонажа",
        "trGo" to "Перевести на английский",
        "trBusy" to "Перевожу…",
        "trFail" to "Не удалось перевести. Проверь интернет и попробуй ещё раз.",
        "trHint" to "Без перевода: ",
        "enShort" to "Краткое описание (EN)",
        "enLong" to "Подробное описание (EN)",
        "botTitle" to "Отправить боту",
        "botHint" to "Отправится JSON-файл (цена, параметры, описания, почта и пароль) и до 10 картинок. В чате выбери бота.",
        "botAuto" to "Автовыдача",
        "botAct" to "Сразу активный",
        "botPick" to "Картинки (до 10)",
        "botSend" to "Отправить боту",
        "botJson" to "Скопировать JSON",
        "botNone" to "Картинки не выбраны",
        "botSel" to "Выбрано картинок: ",
        "botMax" to "Взято первые 10 картинок",
        "botFill" to "Заполни цену, а также почту и пароль",
        "botCopied" to "JSON скопирован",
        "cost" to "Закупка, TMT",
        "price" to "Ожидаемая цена, \$",
        "dBuy" to "Дата покупки",
        "dSold" to "Дата продажи",
        "rpTitle" to "Прибыль по месяцам",
        "rpEmpty" to "Пока нет проданных аккаунтов.",
        "rpNote" to "Прибыль считается после закупки и комиссии вывода: {f} % + {x} \$ за каждую продажу.",
        "noDate" to "Без даты",
        "rev" to "Выручка",
        "fee" to "Комиссия",
        "tot" to "Всего",
        "bkTitle" to "Резервная копия",
        "bkHint" to "Сохрани файл в Google Drive или в «Избранное» Telegram, чтобы данные не пропали, если телефон потеряется. Файл защищён паролем.",
        "bkExport" to "Сохранить копию",
        "bkImport" to "Восстановить из файла",
        "bkLast" to "Последняя копия: ",
        "bkNever" to "ещё не создавалась",
        "bkOverdue" to "Копии не было больше недели. Сохрани новую.",
        "bkPw" to "Придумай пароль для копии (минимум 4 символа). Запомни его: без пароля файл не открыть.",
        "bkPwLabel" to "Пароль",
        "bkPw2" to "Повтори пароль",
        "bkShort" to "Минимум 4 символа",
        "bkMism" to "Пароли не совпали",
        "bkAsk" to "Введи пароль от копии",
        "bkBad" to "Неверный пароль или файл повреждён",
        "bkQ" to "Заменить текущие данные аккаунтами из копии ({n} шт.)?",
        "bkOk" to "Данные восстановлены",
        "bkShareTitle" to "Сохранить копию",
        "bkAccounts" to "Аккаунтов в приложении",
        "bkEmpty" to "Нет аккаунтов: сохранять нечего.",
        "calcTitle" to "Расчёты",
        "rateLbl" to "Курс доллара",
        "feeLbl" to "Комиссия вывода",
        "feeHint" to "Удерживается с каждой продажи",
        "waitHint" to "Сколько дней привязки привыкают до выставления",
        "descTitle" to "Описания",
        "dictBtn" to "Словарь переводов",
        "dictHint" to "Переводы фраз для английских описаний",
        "dictEmpty" to "Пока пусто. Переводы появятся, когда добавишь их в описании на английском.",
        "protect" to "Защита входа",
        "protectHint" to "PIN спрашивается при каждом входе в приложение.",
        "pinOn" to "PIN включён",
        "pinOff" to "PIN не установлен",
        "newPin" to "Установить PIN",
        "chgPin" to "Сменить PIN",
        "offPin" to "Отключить PIN",
        "bio" to "Вход по отпечатку",
        "bioHint" to "Вместо PIN можно приложить палец",
        "offQ" to "Отключить защиту PIN?",
        "enterPin" to "Введи PIN",
        "makePin" to "Придумай PIN из 4 цифр",
        "repPin" to "Повтори PIN",
        "mism" to "PIN не совпал. Введи новый",
        "wrong" to "Неверный PIN",
        "saved" to "PIN сохранён",
        "bioBtn" to "Войти по отпечатку",
        "cancel" to "Отмена",
        "ok" to "OK",
        "yes" to "Да",
        "noBio" to "Отпечаток недоступен на этом телефоне.",
        "bioFail" to "Не удалось подтвердить отпечаток",
        "bioReason" to "Вход в приложение",
        "appearance" to "Оформление и язык",
        "appearanceHint" to "Тема, язык, цвет",
        "settingsSubtitle" to "Тема, язык и цвет",
        "funpayHint" to "Открыть FunPay",
        "noBrowser" to "Не найден браузер",
        "noShare" to "Не найдено приложение для отправки",
        "ntTitle" to "Пора выставлять аккаунт",
        "ntBody" to "привязки привыкли, можно выставлять на FunPay",
        "tabFunpay" to "FunPay",
        "fpConnectTitle" to "Подключи FunPay",
        "fpConnectHint" to "Нужен golden_key — это cookie с сайта funpay.com в браузере, где ты вошёл в аккаунт. Ключ хранится зашифрованным только на этом телефоне.",
        "fpLogin" to "Войти",
        "fpLoggingIn" to "Вход…",
        "fpConnected" to "Подключено",
        "fpLogout" to "Выйти",
        "fpLogoutQ" to "Выйти из FunPay? Ключ будет удалён с телефона, фоновая работа остановится.",
        "fpOpenSite" to "Открыть сайт",
        "fpBgTitle" to "Работа в фоне",
        "fpBgHint" to "Проверяет чаты каждые 45 с и присылает уведомление о новом сообщении",
        "fpAutoRaise" to "Автоподнятие",
        "fpAutoRaiseHint" to "Поднимает лоты, как только FunPay разрешит",
        "fpBattery" to "Не давать Android останавливать",
        "fpBatteryHint" to "Отключи оптимизацию батареи для Sada Note",
        "fpRaiseTitle" to "Поднятие лотов",
        "fpRaise" to "Поднять",
        "fpForce" to "Принудительно",
        "fpRaising" to "Поднимаю…",
        "fpRaised" to "Поднято: ",
        "fpWait" to "{name}: ждать {m} мин",
        "fpNoLots" to "Нет лотов для поднятия",
        "chNeedLogin" to "Подключи FunPay во вкладке «FunPay», и здесь появятся твои чаты.",
        "chGoConnect" to "Подключить FunPay",
        "fpChats" to "Чаты",
        "fpNoChats" to "Чатов нет",
        "fpReply" to "Ответ…",
        "fpSend" to "Отправить",
        "fpSent" to "Отправлено",
        "fpToTg" to "В Telegram",
        "fpTgSent" to "Отправлено в Telegram",
        "fpTgTitle" to "Telegram-бот",
        "fpTgHint" to "Чтобы пересылать сообщения из чатов себе в Telegram: токен своего бота от @BotFather и свой chat_id.",
        "fpTgToken" to "Токен бота",
        "fpTgChat" to "chat_id",
        "fpTgSaved" to "Бот сохранён",
        "fpTgOn" to "Бот настроен",
        "fpPublishTitle" to "Выставить на FunPay",
        "fpPublishHint" to "Лот создаётся из этого аккаунта: краткое и подробное описание (RU и EN, если есть перевод), цена, параметры лота и картинки (до 8). При автовыдаче почта и пароль уйдут покупателю после оплаты.",
        "fpSection" to "Раздел FunPay",
        "fpSectionLoad" to "Мои разделы",
        "fpPriceOnFp" to "Цена на FunPay",
        "fpCheck" to "Проверить поля",
        "fpPublish" to "Опубликовать",
        "fpChecking" to "Проверяю форму…",
        "fpPublishing" to "Публикую…",
        "fpCheckOk" to "Проверка пройдена: обязательные поля заполнены",
        "fpMissing" to "Заполни поля ниже: ",
        "fpNotInForm" to "Нет в форме раздела: ",
        "fpPriceQ" to "Цена {p} будет в валюте твоего аккаунта FunPay. Опубликовать?",
        "fpNoSections" to "Разделы не найдены — введи id раздела вручную",
        "fpSectionId" to "id раздела (node)",
        "fpPublished" to "Лот опубликован, статус — «Выставлен».",
        "fpOpenLot" to "Открыть лот",
        "fpCurrencyQ" to "На FunPay цены в «{c}». Опубликовать за {p} {c}?",
        "fpNeedLogin" to "Сначала подключи FunPay во вкладке «FunPay»",
        "fpImagesMax" to "На FunPay уйдут первые 8 картинок",
        "fpAutoDelivery" to "Автовыдача почты и пароля",
        "fpActive" to "Лот сразу активен",
        "fpStatusOff" to "Выключено",
        "fpPictures" to "Картинки (до 10)",
        "fpBackupRow" to "Сохранение и восстановление данных",
        "chLink" to "Привязать аккаунт",
        "fpOnline" to "Всегда онлайн",
        "fpOnlineHint" to "Пока включена работа в фоне, ваши профили на FunPay показываются онлайн",
        "fSearch" to "Поиск: почта, UID, номер…",
        "fPhoneYes" to "С номером",
        "fPhoneNo" to "Без номера",
        "fSortNew" to "Сначала новые",
        "fSortOld" to "Сначала старые",
        "fPriceDown" to "Цена ↓",
        "fPriceUp" to "Цена ↑",
        "fpHoldDel" to "Удерживайте аккаунт, чтобы удалить его",
        "trEdit" to "Перевод — можно исправить вручную",
        "fpAccList" to "Аккаунты FunPay",
        "fpAddAcc" to "Добавить аккаунт",
        "fpCurrent" to "Выбран сейчас",
        "cpTab" to "Лоты",
        "lcNoAccounts" to "Добавьте аккаунт FunPay на вкладке FunPay",
        "lcSource" to "Аккаунт с лотами",
        "lcTargets" to "Копировать на",
        "lcSearch" to "Поиск по лотам и играм",
        "lcRefresh" to "Обновить",
        "lcDelete" to "Удалить",
        "lcDeleteQ" to "Удалить лотов: {n}?",
        "lcDeleteWarn" to "Лоты будут удалены с аккаунта {a}. Отменить это нельзя.",
        "lcDeleting" to "Удаление…",
        "lcNoTargets" to "Нет других аккаунтов для копирования",
        "glTitle" to "Бонус-гайды",
        "glFound" to "Подходящих гайдов для этого аккаунта: {n} из {m} (остальным нет раздела, они скрыты)",
        "glNoTarget" to "раздел не выбран",
        "glHint" to "Каждый гайд сам ставится в раздел «Обучение/Гайды» своей игры; если игры нет в аккаунте, идёт в раздел по умолчанию",
        "glAccount" to "Аккаунт",
        "glSection" to "Раздел по умолчанию (для гайдов без найденной игры)",
        "glLoadSections" to "Загрузить разделы аккаунта",
        "glNoSections" to "Разделов нет: нужен хотя бы один лот в нужной игре",
        "glSearch" to "Поиск гайда",
        "glPrice" to "Цена",
        "glCreate" to "Создать лоты",
        "glCreateQ" to "Создать лотов: {n}?",
        "glCreateHint" to "Короткое и подробное описание с пометкой «Бонус за отзыв», ссылка в сообщении после оплаты. Уже существующие лоты пропускаются.",
        "glPickSection" to "Выберите раздел для лотов",
        "cpTitle" to "Управление лотами",
        "cpHint" to "Выбирайте игры целиком или отдельные лоты: копируйте их на другие аккаунты или удаляйте",
        "cpMain" to "Основной",
        "cpTwink" to "Твинк",
        "cpRoleHint" to "Нажмите на статус, чтобы сделать аккаунт основным",
        "cpOpen" to "Открыть",
        "cpNeedTwo" to "Добавьте ещё один аккаунт FunPay — он станет твинком",
        "cpFrom" to "Откуда (основной)",
        "cpTo" to "Куда (твинки)",
        "cpLoad" to "Загрузить лоты основного",
        "cpLoading" to "Загрузка…",
        "cpNoLots" to "На основном аккаунте лотов не найдено",
        "cpAll" to "Выбрать все",
        "cpNone" to "Снять выбор",
        "cpGoodsShow" to "Выбрать товары",
        "cpGoodsNone" to "У лота нет автовыдачи — копируется целиком",
        "cpGoodsCount" to "Товаров: {n} из {m}",
        "cpCopy" to "Скопировать",
        "cpCopyQ" to "Скопировать лотов: {n} на аккаунтов: {m}?",
        "cpCopyHint" to "Цена и тексты копируются как в основном лоте. Если такой лот уже есть на твинке, он пропускается.",
        "cpPickTwink" to "Выберите хотя бы один твинк",
        "cpPickLot" to "Выберите хотя бы один лот",
        "cpCopying" to "Копирование…",
        "cpFinished" to "Готово",
        "cpSelectedN" to "Выбрано: {n}",
        "chProduct" to "О каком товаре пишет",
        "chViewing" to "Сейчас смотрит",
        "chOrderN" to "Заказ",
        "chNoProduct" to "Пока не видно: покупатель не открывал лот и не оформлял заказ",
        "chSuggest" to "Привязать",
        "chCreds" to "Данные для входа",
        "chUnlink" to "Отвязать",
        "chChange" to "Сменить",
        "chEmpty" to "Сообщений пока нет",
        "chMessage" to "Сообщение",
        "chTemplates" to "Быстрые ответы",
        "chNoAccounts" to "Сначала добавь аккаунт во вкладке «Аккаунты»",
        "chLinked" to "Аккаунт этого покупателя",
        "rtReady" to "готово",
        "rtNext" to "До следующего поднятия",
        "dvLock" to "Блокировка экрана телефона",
        "dvLockHint" to "Вход по отпечатку, PIN или графическому ключу телефона вместо PIN приложения",
        "dvNoSecure" to "На телефоне не настроена блокировка экрана",
        "dvUnlock" to "Разблокировать",
        "dvReason" to "Подтвердите вход",
        "months" to listOf("Январь", "Февраль", "Март", "Апрель", "Май", "Июнь", "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"),
    ),
)

private val Turkmen = SadaStrings(
    mapOf<String, Any>(
        "tagline" to "PUBG hasaplarynyň hasaby",
        "tapToSkip" to "Geçmek üçin bas",
        "tabAccounts" to "Hasaplar",
        "tabReport" to "Hasabat",
        "tabBackup" to "Nusga",
        "tabSettings" to "Sazlamalar",
        "stock" to "Ammarda",
        "soldN" to "Satyldy",
        "profit" to "Peýda",
        "all" to "Hemmesi",
        "stWait" to "Goýulmagy garaşylýar",
        "stList" to "FunPay-da goýuldy",
        "stSold" to "FunPay-da satyldy",
        "chipWait" to "Garaşylýar",
        "chipList" to "Goýuldy",
        "chipSold" to "Satyldy",
        "buy" to "Satyn alyş",
        "sell" to "Satuw",
        "acc" to "Hasap",
        "empty" to "Heniz boş. Hasap goşmak üçin «+» düwmesine bas.",
        "noneInFilter" to "Bu ýagdaýda hasap ýok.",
        "addAccount" to "Hasap goş",
        "readyN" to "Goýmaga taýyn: ",
        "ready" to "Goýmaga taýyn",
        "wLeft" to "{n} gün galdy",
        "qList" to "Goý",
        "qSold" to "Satyldy",
        "qShort" to "Gysga",
        "qLong" to "Doly",
        "stDone" to "Ýagdaý üýtgedi",
        "undo" to "Yzyna al",
        "newAccount" to "Täze hasap",
        "tab1" to "Esasy",
        "tab2" to "Düşündiriş",
        "tab3" to "Goşmaça",
        "links" to "Baglanyşyklar",
        "nPhone" to "Nomer",
        "nMail" to "Poçta",
        "nSocial" to "Sosial ulgamlar",
        "mailLogin" to "Poçta (login)",
        "mailPass" to "Poçtanyň paroly",
        "phoneNum" to "Telefon belgisi",
        "status" to "Ýagdaýy",
        "waitDef" to "Garaşmak möhleti, gün",
        "wHint" to "{d} senesinden goýup bolýar",
        "photo" to "Surat ýa-da fon",
        "pick" to "Surat saýla",
        "removePhoto" to "Suraty aýyr",
        "photoFail" to "Suraty açyp bolmady",
        "copy" to "Göçür",
        "copied" to "Göçürildi",
        "show" to "Görkez",
        "hide" to "Gizle",
        "del" to "Poz",
        "save" to "Ýatda sakla",
        "delQ" to "Bu hasap pozulsynmy?",
        "discardQ" to "Ýatda saklamazdan çykmalymy?",
        "discard" to "Saklama",
        "lotTitle" to "FunPay lot parametrleri",
        "lotType" to "Teklip görnüşi",
        "lotLvl" to "Derejesi",
        "lotRank" to "Rank",
        "lotMyth" to "Mifik skinler",
        "lotWpn" to "Kämilleşdirilýän ýaraglar",
        "lotKc" to "Kill çatlar",
        "lotCar" to "Sport awtoulaglar",
        "notSet" to "Saýlanmadyk",
        "dotLbl" to "Tegelekleriň reňki",
        "short" to "Gysga düşündiriş",
        "long" to "Doly düşündiriş",
        "addProp" to "Aýratynlyk goş",
        "shPh" to "Mysal üçin: Köne hasap",
        "lPh" to "Mysal üçin: Kolleksiýa derejesi",
        "sty" to "PUBG MOBILE üçin galyň ýazuw",
        "nW" to "Kämilleşdirilýän ýaraglar",
        "nC" to "Kolleksiýa derejesi",
        "nL" to "Gahryman derejesi",
        "trGo" to "Iňlis diline terjime et",
        "trBusy" to "Terjime edilýär…",
        "trFail" to "Terjime etmek başartmady. Interneti barla we täzeden synanyş.",
        "trHint" to "Terjimesiz: ",
        "enShort" to "Gysga düşündiriş (EN)",
        "enLong" to "Doly düşündiriş (EN)",
        "botTitle" to "Bota ugrat",
        "botHint" to "JSON faýly (baha, parametrler, düşündirişler, poçta we parol) we 10-a çenli surat ugradylar. Çatda boty saýla.",
        "botAuto" to "Awtomatiki bermek",
        "botAct" to "Derrew işjeň",
        "botPick" to "Suratlar (10-a çenli)",
        "botSend" to "Bota ugrat",
        "botJson" to "JSON-y göçür",
        "botNone" to "Surat saýlanmady",
        "botSel" to "Saýlanan suratlar: ",
        "botMax" to "Ilkinji 10 surat alyndy",
        "botFill" to "Bahany, poçtany we paroly dolduryň",
        "botCopied" to "JSON göçürildi",
        "cost" to "Satyn alyş, TMT",
        "price" to "Garaşylýan baha, \$",
        "dBuy" to "Satyn alnan sene",
        "dSold" to "Satylan sene",
        "rpTitle" to "Aýlar boýunça peýda",
        "rpEmpty" to "Heniz satylan hasap ýok.",
        "rpNote" to "Peýda satyn alyşdan we çykarma komissiýasyndan ({f} % + {x} \$ her satuw üçin) soň hasaplanýar.",
        "noDate" to "Senesiz",
        "rev" to "Girdeji",
        "fee" to "Komissiýa",
        "tot" to "Jemi",
        "bkTitle" to "Ätiýaçlyk nusga",
        "bkHint" to "Faýly Google Drive ýa-da Telegram-yň «Saved Messages» bölüminde sakla, telefon ýitse-de maglumatlar ýitmez. Faýl parol bilen goralýar.",
        "bkExport" to "Nusgany sakla",
        "bkImport" to "Faýldan dikelt",
        "bkLast" to "Soňky nusga: ",
        "bkNever" to "entek döredilmedi",
        "bkOverdue" to "Bir hepdeden bäri nusga ýok. Täzesini sakla.",
        "bkPw" to "Nusga üçin parol oýlap tap (iň az 4 belgi). Ýatda sakla: parolsyz faýl açylmaýar.",
        "bkPwLabel" to "Parol",
        "bkPw2" to "Paroly gaýtala",
        "bkShort" to "Iň az 4 belgi",
        "bkMism" to "Parollar gabat gelmedi",
        "bkAsk" to "Nusganyň parolyny giriz",
        "bkBad" to "Parol nädogry ýa-da faýl zaýalanan",
        "bkQ" to "Häzirki maglumatlary nusgadaky hasaplar bilen ({n}) çalyşmalymy?",
        "bkOk" to "Maglumatlar dikeldildi",
        "bkShareTitle" to "Nusgany sakla",
        "bkAccounts" to "Programmadaky hasaplar",
        "bkEmpty" to "Hasap ýok: saklamaga zat ýok.",
        "calcTitle" to "Hasaplamalar",
        "rateLbl" to "Dollar kursy",
        "feeLbl" to "Çykarma komissiýasy",
        "feeHint" to "Her satuwdan tutulýar",
        "waitHint" to "Goýmazdan öň baglanyşyklaryň näçe gün öwrenişýändigi",
        "descTitle" to "Düşündirişler",
        "dictBtn" to "Terjime sözlügi",
        "dictHint" to "Iňlisçe düşündirişler üçin sözlemleriň terjimesi",
        "dictEmpty" to "Heniz boş. Terjimeler iňlisçe düşündirişde goşulanda peýda bolar.",
        "protect" to "Girişi goramak",
        "protectHint" to "Her giriş wagtynda PIN soralýar.",
        "pinOn" to "PIN açyk",
        "pinOff" to "PIN goýulmadyk",
        "newPin" to "PIN goý",
        "chgPin" to "PIN-i üýtget",
        "offPin" to "PIN-i öçür",
        "bio" to "Barmak yzy bilen giriş",
        "bioHint" to "PIN-iň ýerine barmagyňy goý",
        "offQ" to "PIN goragy öçürilsinmi?",
        "enterPin" to "PIN giriz",
        "makePin" to "4 sanly PIN oýlap tap",
        "repPin" to "PIN-i gaýtala",
        "mism" to "PIN gabat gelmedi. Täzeden giriz",
        "wrong" to "Nädogry PIN",
        "saved" to "PIN ýatda saklandy",
        "bioBtn" to "Barmak yzy bilen girmek",
        "cancel" to "Ýatyr",
        "ok" to "OK",
        "yes" to "Hawa",
        "noBio" to "Bu telefonda barmak yzy elýeterli däl.",
        "bioFail" to "Barmak yzy tassyklanmady",
        "bioReason" to "Programma girmek",
        "appearance" to "Görnüş we dil",
        "appearanceHint" to "Tema, dil, reňk",
        "settingsSubtitle" to "Tema, dil we reňk",
        "funpayHint" to "FunPay-y aç",
        "noBrowser" to "Brauzer tapylmady",
        "noShare" to "Ugratmak üçin programma tapylmady",
        "ntTitle" to "Hasaby goýmagyň wagty geldi",
        "ntBody" to "baglanyşyklar öwrenişdi, FunPay-da goýup bolýar",
        "tabFunpay" to "FunPay",
        "fpConnectTitle" to "FunPay-y birikdir",
        "fpConnectHint" to "golden_key gerek — bu, hasabyňa giren brauzeriňdäki funpay.com saýtynyň cookie-si. Açar diňe şu telefonda şifrlenen görnüşde saklanýar.",
        "fpLogin" to "Gir",
        "fpLoggingIn" to "Girilýär…",
        "fpConnected" to "Birikdirildi",
        "fpLogout" to "Çyk",
        "fpLogoutQ" to "FunPay-dan çykmalymy? Açar telefondan pozular, fon işi duruzylar.",
        "fpOpenSite" to "Saýty aç",
        "fpBgTitle" to "Fonda işlemek",
        "fpBgHint" to "Her 45 sekuntda çatlary barlaýar we täze hat barada habar berýär",
        "fpAutoRaise" to "Awtomatik galdyrmak",
        "fpAutoRaiseHint" to "FunPay rugsat beren badyna lotlary galdyrýar",
        "fpBattery" to "Android-e duruzmaga ýol berme",
        "fpBatteryHint" to "Sada Note üçin batareýa optimizasiýasyny öçür",
        "fpRaiseTitle" to "Lotlary galdyrmak",
        "fpRaise" to "Galdyr",
        "fpForce" to "Mejbury",
        "fpRaising" to "Galdyrylýar…",
        "fpRaised" to "Galdyryldy: ",
        "fpWait" to "{name}: {m} min garaşmaly",
        "fpNoLots" to "Galdyrmaga lot ýok",
        "chNeedLogin" to "«FunPay» bölüminde FunPay-y birikdir, şonda çatlaryň şu ýerde peýda bolar.",
        "chGoConnect" to "FunPay-y birikdir",
        "fpChats" to "Çatlar",
        "fpNoChats" to "Çat ýok",
        "fpReply" to "Jogap…",
        "fpSend" to "Ugrat",
        "fpSent" to "Ugradyldy",
        "fpToTg" to "Telegram-a",
        "fpTgSent" to "Telegram-a ugradyldy",
        "fpTgTitle" to "Telegram boty",
        "fpTgHint" to "Çatlardaky hatlary özüňe Telegram-a ugratmak üçin: @BotFather-dan alnan botuň tokeni we öz chat_id-iň.",
        "fpTgToken" to "Botuň tokeni",
        "fpTgChat" to "chat_id",
        "fpTgSaved" to "Bot ýatda saklandy",
        "fpTgOn" to "Bot sazlandy",
        "fpPublishTitle" to "FunPay-da goý",
        "fpPublishHint" to "Lot şu hasapdan döredilýär: gysga we doly düşündiriş (terjimesi bar bolsa RU we EN), baha, lot parametrleri we suratlar (8-e çenli). Awtomatiki bermekde poçta we parol tölegden soň alyja gider.",
        "fpSection" to "FunPay bölümi",
        "fpSectionLoad" to "Meniň bölümlerim",
        "fpPriceOnFp" to "FunPay-daky baha",
        "fpCheck" to "Meýdançalary barla",
        "fpPublish" to "Çap et",
        "fpChecking" to "Forma barlanýar…",
        "fpPublishing" to "Çap edilýär…",
        "fpCheckOk" to "Barlag geçdi: hökmany meýdançalar dolduryldy",
        "fpMissing" to "Aşakdaky meýdançalary doldur: ",
        "fpNotInForm" to "Bölümiň formasynda ýok: ",
        "fpPriceQ" to "{p} baha FunPay hasabyňyň walýutasynda bolar. Çap etmelimi?",
        "fpNoSections" to "Bölüm tapylmady — bölümiň id-sini el bilen giriz",
        "fpSectionId" to "Bölümiň id-si (node)",
        "fpPublished" to "Lot çap edildi, ýagdaýy — «Goýuldy».",
        "fpOpenLot" to "Loty aç",
        "fpCurrencyQ" to "FunPay-da bahalar «{c}»-de. {p} {c} bahadan çap etmelimi?",
        "fpNeedLogin" to "Ilki bilen «FunPay» bölüminde FunPay-y birikdir",
        "fpImagesMax" to "FunPay-a ilkinji 8 surat gider",
        "fpAutoDelivery" to "Poçtany we paroly awtomatiki bermek",
        "fpActive" to "Lot derrew işjeň",
        "fpStatusOff" to "Öçük",
        "fpPictures" to "Suratlar (10-a çenli)",
        "fpBackupRow" to "Maglumatlary saklamak we dikeltmek",
        "chLink" to "Hasaby baglamak",
        "fpOnline" to "Hemişe onlaýn",
        "fpOnlineHint" to "Fon işi açyk wagty FunPay-daky profilleriňiz onlaýn görünýär",
        "fSearch" to "Gözleg: poçta, UID, nomer…",
        "fPhoneYes" to "Nomerli",
        "fPhoneNo" to "Nomersiz",
        "fSortNew" to "Täzeler ilki",
        "fSortOld" to "Köneler ilki",
        "fPriceDown" to "Bahasy ↓",
        "fPriceUp" to "Bahasy ↑",
        "fpHoldDel" to "Pozmak üçin hasaby basyp saklaň",
        "trEdit" to "Terjime — özüň düzedip bilersiň",
        "fpAccList" to "FunPay hasaplary",
        "fpAddAcc" to "Hasap goş",
        "fpCurrent" to "Häzir saýlanan",
        "cpTab" to "Lotlar",
        "lcNoAccounts" to "FunPay goýumynda FunPay hasabyny goşuň",
        "lcSource" to "Lotly hasap",
        "lcTargets" to "Göçürmeli ýeri",
        "lcSearch" to "Lot we oýun boýunça gözleg",
        "lcRefresh" to "Täzele",
        "lcDelete" to "Poz",
        "lcDeleteQ" to "{n} lot pozulsynmy?",
        "lcDeleteWarn" to "Lotlar {a} hasabyndan pozular. Muny yzyna gaýtaryp bolmaz.",
        "lcDeleting" to "Pozulýar…",
        "lcNoTargets" to "Göçürmek üçin başga hasap ýok",
        "glTitle" to "Bonus gollanmalar",
        "glFound" to "Bu hasap üçin gollanmalar: {n} / {m} (galanlary üçin bölüm ýok, gizlenendir)",
        "glNoTarget" to "bölüm saýlanmady",
        "glHint" to "Her gollanma öz oýnunyň «Öwretmek» bölümine goýulýar; tapylmasa, ýaly bölüme",
        "glAccount" to "Hasap",
        "glSection" to "Ýaly bölüm (oýny tapylmadyk gollanmalar üçin)",
        "glLoadSections" to "Hasabyň bölümlerini ýükle",
        "glNoSections" to "Bölüm ýok: iň bolmanda bir lot gerek",
        "glSearch" to "Gollanma gözle",
        "glPrice" to "Baha",
        "glCreate" to "Lot döret",
        "glCreateQ" to "{n} lot döredilsinmi?",
        "glCreateHint" to "Gysga we giňişleýin düşündiriş, baglanyşyk tölegden soňky habarda. Bar bolan lotlar ötülýär.",
        "glPickSection" to "Lotlar üçin bölüm saýlaň",
        "cpTitle" to "Lotlary dolandyrmak",
        "cpHint" to "Oýunlary doly ýa-da aýry lotlary saýlaň: başga hasaplara göçüriň ýa-da pozuň",
        "cpMain" to "Esasy",
        "cpTwink" to "Twink",
        "cpRoleHint" to "Esasy etmek üçin ýagdaýa basyň",
        "cpOpen" to "Aç",
        "cpNeedTwo" to "Başga bir FunPay hasaby goşuň — ol twink bolar",
        "cpFrom" to "Nireden (esasy)",
        "cpTo" to "Nirä (twinkler)",
        "cpLoad" to "Esasy hasabyň lotlaryny ýükle",
        "cpLoading" to "Ýüklenýär…",
        "cpNoLots" to "Esasy hasapda lot tapylmady",
        "cpAll" to "Hemmesini saýla",
        "cpNone" to "Saýlawy aýyr",
        "cpGoodsShow" to "Harytlary saýla",
        "cpGoodsNone" to "Lotda awto-berme ýok — doly göçürilýär",
        "cpGoodsCount" to "Harytlar: {n} / {m}",
        "cpCopy" to "Göçür",
        "cpCopyQ" to "{n} lot {m} hasaba göçürilsinmi?",
        "cpCopyHint" to "Baha we tekstler esasy lotdaky ýaly göçürilýär. Twinkde şeýle lot bar bolsa, ötülýär.",
        "cpPickTwink" to "Iň bolmanda bir twink saýlaň",
        "cpPickLot" to "Iň bolmanda bir lot saýlaň",
        "cpCopying" to "Göçürilýär…",
        "cpFinished" to "Taýýar",
        "cpSelectedN" to "Saýlandy: {n}",
        "chProduct" to "Haýsy haryt barada ýazýar",
        "chViewing" to "Häzir görýär",
        "chOrderN" to "Sargyt",
        "chNoProduct" to "Heniz görünmeýär: alyjy lot açmady we sargyt etmedi",
        "chSuggest" to "Baglamak",
        "chCreds" to "Giriş maglumatlary",
        "chUnlink" to "Baglanyşygy aýyr",
        "chChange" to "Üýtget",
        "chEmpty" to "Heniz hat ýok",
        "chMessage" to "Hat",
        "chTemplates" to "Çalt jogaplar",
        "chNoAccounts" to "Ilki bilen «Hasaplar» bölüminde hasap goş",
        "chLinked" to "Bu alyjynyň hasaby",
        "rtReady" to "taýyn",
        "rtNext" to "Indiki galdyrmaga çenli",
        "dvLock" to "Telefonyň ekran gulpy",
        "dvLockHint" to "Programmanyň PIN-iniň ýerine telefonyň barmak yzy, PIN ýa-da grafiki açary bilen giriş",
        "dvNoSecure" to "Telefonda ekran gulpy sazlanmadyk",
        "dvUnlock" to "Gulpy aç",
        "dvReason" to "Girişi tassykla",
        "months" to listOf("Ýanwar", "Fewral", "Mart", "Aprel", "Maý", "Iýun", "Iýul", "Awgust", "Sentýabr", "Oktýabr", "Noýabr", "Dekabr"),
    ),
)

private val Turkish = SadaStrings(
    mapOf<String, Any>(
        "tagline" to "PUBG hesap defteri",
        "tapToSkip" to "Geçmek için dokun",
        "tabAccounts" to "Hesaplar",
        "tabReport" to "Rapor",
        "tabBackup" to "Yedek",
        "tabSettings" to "Ayarlar",
        "stock" to "Stokta",
        "soldN" to "Satıldı",
        "profit" to "Kâr",
        "all" to "Tümü",
        "stWait" to "Listelenmeyi bekliyor",
        "stList" to "FunPay'de listelendi",
        "stSold" to "FunPay'de satıldı",
        "chipWait" to "Bekliyor",
        "chipList" to "Listede",
        "chipSold" to "Satıldı",
        "buy" to "Alış",
        "sell" to "Satış",
        "acc" to "Hesap",
        "empty" to "Burası henüz boş. Hesap eklemek için «+» düğmesine bas.",
        "noneInFilter" to "Bu durumda hesap yok.",
        "addAccount" to "Hesap ekle",
        "readyN" to "Listelemeye hazır: ",
        "ready" to "Listelemeye hazır",
        "wLeft" to "{n} gün kaldı",
        "qList" to "Listele",
        "qSold" to "Satıldı",
        "qShort" to "Kısa",
        "qLong" to "Ayrıntılı",
        "stDone" to "Durum değişti",
        "undo" to "Geri al",
        "newAccount" to "Yeni hesap",
        "tab1" to "Temel",
        "tab2" to "Açıklama",
        "tab3" to "Ek",
        "links" to "Bağlantılar",
        "nPhone" to "Numara",
        "nMail" to "E-posta",
        "nSocial" to "Sosyal ağlar",
        "mailLogin" to "E-posta (giriş)",
        "mailPass" to "E-posta şifresi",
        "phoneNum" to "Telefon numarası",
        "status" to "Durum",
        "waitDef" to "Bekleme süresi, gün",
        "wHint" to "{d} tarihinden itibaren listelenebilir",
        "photo" to "Avatar veya arka plan",
        "pick" to "Fotoğraf seç",
        "removePhoto" to "Fotoğrafı kaldır",
        "photoFail" to "Fotoğraf açılamadı",
        "copy" to "Kopyala",
        "copied" to "Kopyalandı",
        "show" to "Göster",
        "hide" to "Gizle",
        "del" to "Sil",
        "save" to "Kaydet",
        "delQ" to "Bu hesap silinsin mi?",
        "discardQ" to "Kaydetmeden çıkılsın mı?",
        "discard" to "Kaydetme",
        "lotTitle" to "FunPay ilan parametreleri",
        "lotType" to "Teklif türü",
        "lotLvl" to "Seviye",
        "lotRank" to "Rütbe",
        "lotMyth" to "Mitik kostümler",
        "lotWpn" to "Geliştirilebilir silahlar",
        "lotKc" to "Kill chat'ler",
        "lotCar" to "Spor arabalar",
        "notSet" to "Seçilmedi",
        "dotLbl" to "Nokta rengi",
        "short" to "Kısa açıklama",
        "long" to "Ayrıntılı açıklama",
        "addProp" to "Özellik ekle",
        "shPh" to "Örneğin: Eski hesap",
        "lPh" to "Örneğin: Koleksiyon seviyesi",
        "sty" to "PUBG MOBILE için kalın yazı",
        "nW" to "Geliştirilebilir silahlar",
        "nC" to "Koleksiyon seviyesi",
        "nL" to "Karakter seviyesi",
        "trGo" to "İngilizceye çevir",
        "trBusy" to "Çevriliyor…",
        "trFail" to "Çevrilemedi. İnterneti kontrol edip tekrar dene.",
        "trHint" to "Çevrilmemiş: ",
        "enShort" to "Kısa açıklama (EN)",
        "enLong" to "Ayrıntılı açıklama (EN)",
        "botTitle" to "Bota gönder",
        "botHint" to "JSON dosyası (fiyat, parametreler, açıklamalar, e-posta ve şifre) ve en fazla 10 resim gönderilir. Sohbette botu seç.",
        "botAuto" to "Otomatik teslim",
        "botAct" to "Hemen aktif",
        "botPick" to "Resimler (en fazla 10)",
        "botSend" to "Bota gönder",
        "botJson" to "JSON'u kopyala",
        "botNone" to "Resim seçilmedi",
        "botSel" to "Seçilen resimler: ",
        "botMax" to "İlk 10 resim alındı",
        "botFill" to "Fiyatı, e-postayı ve şifreyi doldur",
        "botCopied" to "JSON kopyalandı",
        "cost" to "Alış, TMT",
        "price" to "Beklenen fiyat, \$",
        "dBuy" to "Alış tarihi",
        "dSold" to "Satış tarihi",
        "rpTitle" to "Aylara göre kâr",
        "rpEmpty" to "Henüz satılan hesap yok.",
        "rpNote" to "Kâr, alış ve çekim komisyonundan sonra hesaplanır: her satış için {f} % + {x} \$.",
        "noDate" to "Tarihsiz",
        "rev" to "Ciro",
        "fee" to "Komisyon",
        "tot" to "Toplam",
        "bkTitle" to "Yedek kopya",
        "bkHint" to "Telefon kaybolsa bile veriler kaybolmasın diye dosyayı Google Drive'a veya Telegram'ın «Kayıtlı Mesajlar» bölümüne kaydet. Dosya şifreyle korunur.",
        "bkExport" to "Yedeği kaydet",
        "bkImport" to "Dosyadan geri yükle",
        "bkLast" to "Son yedek: ",
        "bkNever" to "henüz oluşturulmadı",
        "bkOverdue" to "Bir haftadan uzun süredir yedek yok. Yenisini kaydet.",
        "bkPw" to "Yedek için bir şifre belirle (en az 4 karakter). Unutma: şifresiz dosya açılmaz.",
        "bkPwLabel" to "Şifre",
        "bkPw2" to "Şifreyi tekrarla",
        "bkShort" to "En az 4 karakter",
        "bkMism" to "Şifreler eşleşmedi",
        "bkAsk" to "Yedeğin şifresini gir",
        "bkBad" to "Şifre yanlış veya dosya bozuk",
        "bkQ" to "Mevcut veriler yedekteki hesaplarla ({n} adet) değiştirilsin mi?",
        "bkOk" to "Veriler geri yüklendi",
        "bkShareTitle" to "Yedeği kaydet",
        "bkAccounts" to "Uygulamadaki hesaplar",
        "bkEmpty" to "Hesap yok: kaydedilecek bir şey yok.",
        "calcTitle" to "Hesaplamalar",
        "rateLbl" to "Dolar kuru",
        "feeLbl" to "Çekim komisyonu",
        "feeHint" to "Her satıştan kesilir",
        "waitHint" to "Bağlantıların listelemeden önce kaç gün oturduğu",
        "descTitle" to "Açıklamalar",
        "dictBtn" to "Çeviri sözlüğü",
        "dictHint" to "İngilizce açıklamalar için ifade çevirileri",
        "dictEmpty" to "Henüz boş. İngilizce açıklamada çevirdiğinde burada görünür.",
        "protect" to "Giriş koruması",
        "protectHint" to "Uygulamaya her girişte PIN sorulur.",
        "pinOn" to "PIN açık",
        "pinOff" to "PIN ayarlanmadı",
        "newPin" to "PIN belirle",
        "chgPin" to "PIN'i değiştir",
        "offPin" to "PIN'i kapat",
        "bio" to "Parmak iziyle giriş",
        "bioHint" to "PIN yerine parmağını kullan",
        "offQ" to "PIN koruması kapatılsın mı?",
        "enterPin" to "PIN'i gir",
        "makePin" to "4 haneli bir PIN belirle",
        "repPin" to "PIN'i tekrarla",
        "mism" to "PIN eşleşmedi. Yenisini gir",
        "wrong" to "Yanlış PIN",
        "saved" to "PIN kaydedildi",
        "bioBtn" to "Parmak iziyle gir",
        "cancel" to "İptal",
        "ok" to "Tamam",
        "yes" to "Evet",
        "noBio" to "Bu telefonda parmak izi kullanılamıyor.",
        "bioFail" to "Parmak izi doğrulanamadı",
        "bioReason" to "Uygulamaya giriş",
        "appearance" to "Görünüm ve dil",
        "appearanceHint" to "Tema, dil, renk",
        "settingsSubtitle" to "Tema, dil ve renk",
        "funpayHint" to "FunPay'i aç",
        "noBrowser" to "Tarayıcı bulunamadı",
        "noShare" to "Gönderecek uygulama bulunamadı",
        "ntTitle" to "Hesabı listeleme zamanı",
        "ntBody" to "bağlantılar oturdu, FunPay'de listelenebilir",
        "tabFunpay" to "FunPay",
        "fpConnectTitle" to "FunPay'i bağla",
        "fpConnectHint" to "golden_key gerekiyor — hesabına giriş yaptığın tarayıcıdaki funpay.com çerezi. Anahtar yalnızca bu telefonda şifreli saklanır.",
        "fpLogin" to "Giriş yap",
        "fpLoggingIn" to "Giriş yapılıyor…",
        "fpConnected" to "Bağlı",
        "fpLogout" to "Çıkış yap",
        "fpLogoutQ" to "FunPay'den çıkılsın mı? Anahtar telefondan silinir, arka plan çalışması durur.",
        "fpOpenSite" to "Siteyi aç",
        "fpBgTitle" to "Arka planda çalışma",
        "fpBgHint" to "Sohbetleri her 45 sn'de kontrol eder ve yeni mesajda bildirim gönderir",
        "fpAutoRaise" to "Otomatik yükseltme",
        "fpAutoRaiseHint" to "FunPay izin verir vermez ilanları yükseltir",
        "fpBattery" to "Android'in durdurmasına izin verme",
        "fpBatteryHint" to "Sada Note için pil optimizasyonunu kapat",
        "fpRaiseTitle" to "İlan yükseltme",
        "fpRaise" to "Yükselt",
        "fpForce" to "Zorla",
        "fpRaising" to "Yükseltiliyor…",
        "fpRaised" to "Yükseltildi: ",
        "fpWait" to "{name}: {m} dk beklemeli",
        "fpNoLots" to "Yükseltilecek ilan yok",
        "chNeedLogin" to "«FunPay» sekmesinden FunPay'i bağla, sohbetlerin burada görünür.",
        "chGoConnect" to "FunPay'i bağla",
        "fpChats" to "Sohbetler",
        "fpNoChats" to "Sohbet yok",
        "fpReply" to "Yanıt…",
        "fpSend" to "Gönder",
        "fpSent" to "Gönderildi",
        "fpToTg" to "Telegram'a",
        "fpTgSent" to "Telegram'a gönderildi",
        "fpTgTitle" to "Telegram botu",
        "fpTgHint" to "Sohbet mesajlarını kendine Telegram'dan iletmek için: @BotFather'dan aldığın bot jetonu ve kendi chat_id'n.",
        "fpTgToken" to "Bot jetonu",
        "fpTgChat" to "chat_id",
        "fpTgSaved" to "Bot kaydedildi",
        "fpTgOn" to "Bot ayarlandı",
        "fpPublishTitle" to "FunPay'de listele",
        "fpPublishHint" to "İlan bu hesaptan oluşturulur: kısa ve ayrıntılı açıklama (çeviri varsa RU ve EN), fiyat, ilan parametreleri ve resimler (en fazla 8). Otomatik teslimde e-posta ve şifre ödemeden sonra alıcıya gider.",
        "fpSection" to "FunPay bölümü",
        "fpSectionLoad" to "Bölümlerim",
        "fpPriceOnFp" to "FunPay fiyatı",
        "fpCheck" to "Alanları kontrol et",
        "fpPublish" to "Yayınla",
        "fpChecking" to "Form kontrol ediliyor…",
        "fpPublishing" to "Yayınlanıyor…",
        "fpCheckOk" to "Kontrol tamam: zorunlu alanlar dolu",
        "fpMissing" to "Aşağıdaki alanları doldur: ",
        "fpNotInForm" to "Bölüm formunda yok: ",
        "fpPriceQ" to "{p} fiyatı FunPay hesabının para biriminde olacak. Yayınlansın mı?",
        "fpNoSections" to "Bölüm bulunamadı — bölüm id'sini elle gir",
        "fpSectionId" to "Bölüm id'si (node)",
        "fpPublished" to "İlan yayınlandı, durum — «Listede».",
        "fpOpenLot" to "İlanı aç",
        "fpCurrencyQ" to "FunPay'de fiyatlar «{c}» cinsinden. {p} {c} fiyatla yayınlansın mı?",
        "fpNeedLogin" to "Önce «FunPay» sekmesinden FunPay'i bağla",
        "fpImagesMax" to "FunPay'e ilk 8 resim gider",
        "fpAutoDelivery" to "E-posta ve şifreyi otomatik teslim",
        "fpActive" to "İlan hemen aktif",
        "fpStatusOff" to "Kapalı",
        "fpPictures" to "Resimler (en fazla 10)",
        "fpBackupRow" to "Verileri kaydetme ve geri yükleme",
        "chLink" to "Hesap bağla",
        "fpOnline" to "Her zaman çevrimiçi",
        "fpOnlineHint" to "Arka plan çalışırken FunPay profilleriniz çevrimiçi görünür",
        "fSearch" to "Ara: e-posta, UID, numara…",
        "fPhoneYes" to "Numaralı",
        "fPhoneNo" to "Numarasız",
        "fSortNew" to "Yeniler önce",
        "fSortOld" to "Eskiler önce",
        "fPriceDown" to "Fiyat ↓",
        "fPriceUp" to "Fiyat ↑",
        "fpHoldDel" to "Silmek için hesaba basılı tutun",
        "trEdit" to "Çeviri — elle düzeltebilirsin",
        "fpAccList" to "FunPay hesapları",
        "fpAddAcc" to "Hesap ekle",
        "fpCurrent" to "Şu an seçili",
        "cpTab" to "Lotlar",
        "lcNoAccounts" to "FunPay sekmesinde bir FunPay hesabı ekleyin",
        "lcSource" to "Lotların hesabı",
        "lcTargets" to "Kopyalanacak hesaplar",
        "lcSearch" to "Lot ve oyun ara",
        "lcRefresh" to "Yenile",
        "lcDelete" to "Sil",
        "lcDeleteQ" to "{n} lot silinsin mi?",
        "lcDeleteWarn" to "Lotlar {a} hesabından silinecek. Bu geri alınamaz.",
        "lcDeleting" to "Siliniyor…",
        "lcNoTargets" to "Kopyalamak için başka hesap yok",
        "glTitle" to "Bonus rehberler",
        "glFound" to "Bu hesap için uygun rehber: {n} / {m} (diğerleri için bölüm yok, gizlendi)",
        "glNoTarget" to "bölüm seçilmedi",
        "glHint" to "Her rehber kendi oyununun «Eğitim/Rehber» bölümüne konur; bulunamazsa varsayılan bölüme",
        "glAccount" to "Hesap",
        "glSection" to "Varsayılan bölüm (oyunu bulunamayan rehberler için)",
        "glLoadSections" to "Hesabın bölümlerini yükle",
        "glNoSections" to "Bölüm yok: en az bir lot gerekli",
        "glSearch" to "Rehber ara",
        "glPrice" to "Fiyat",
        "glCreate" to "Lot oluştur",
        "glCreateQ" to "{n} lot oluşturulsun mu?",
        "glCreateHint" to "Kısa ve ayrıntılı açıklama, bağlantı ödeme sonrası mesajda. Var olan lotlar atlanır.",
        "glPickSection" to "Lotlar için bölüm seçin",
        "cpTitle" to "Lot yönetimi",
        "cpHint" to "Oyunları bütün veya tek tek lotları seçin: diğer hesaplara kopyalayın veya silin",
        "cpMain" to "Ana",
        "cpTwink" to "Twink",
        "cpRoleHint" to "Ana hesap yapmak için duruma dokunun",
        "cpOpen" to "Aç",
        "cpNeedTwo" to "Bir FunPay hesabı daha ekleyin — o twink olur",
        "cpFrom" to "Nereden (ana)",
        "cpTo" to "Nereye (twinkler)",
        "cpLoad" to "Ana hesabın lotlarını yükle",
        "cpLoading" to "Yükleniyor…",
        "cpNoLots" to "Ana hesapta lot bulunamadı",
        "cpAll" to "Tümünü seç",
        "cpNone" to "Seçimi kaldır",
        "cpGoodsShow" to "Ürünleri seç",
        "cpGoodsNone" to "Lotta otomatik teslimat yok — olduğu gibi kopyalanır",
        "cpGoodsCount" to "Ürün: {n} / {m}",
        "cpCopy" to "Kopyala",
        "cpCopyQ" to "{n} lot {m} hesaba kopyalansın mı?",
        "cpCopyHint" to "Fiyat ve metinler ana lottaki gibi kopyalanır. Twinkte aynı lot varsa atlanır.",
        "cpPickTwink" to "En az bir twink seçin",
        "cpPickLot" to "En az bir lot seçin",
        "cpCopying" to "Kopyalanıyor…",
        "cpFinished" to "Tamamlandı",
        "cpSelectedN" to "Seçildi: {n}",
        "chProduct" to "Hangi ürün hakkında yazıyor",
        "chViewing" to "Şu an bakıyor",
        "chOrderN" to "Sipariş",
        "chNoProduct" to "Henüz görünmüyor: alıcı ilan açmadı ve sipariş vermedi",
        "chSuggest" to "Bağla",
        "chCreds" to "Giriş bilgileri",
        "chUnlink" to "Bağlantıyı kaldır",
        "chChange" to "Değiştir",
        "chEmpty" to "Henüz mesaj yok",
        "chMessage" to "Mesaj",
        "chTemplates" to "Hızlı yanıtlar",
        "chNoAccounts" to "Önce «Hesaplar» sekmesinden hesap ekle",
        "chLinked" to "Bu alıcının hesabı",
        "rtReady" to "hazır",
        "rtNext" to "Sonraki yükseltmeye kadar",
        "dvLock" to "Telefonun ekran kilidi",
        "dvLockHint" to "Uygulama PIN'i yerine telefonun parmak izi, PIN'i veya deseniyle giriş",
        "dvNoSecure" to "Telefonda ekran kilidi ayarlı değil",
        "dvUnlock" to "Kilidi aç",
        "dvReason" to "Girişi onayla",
        "months" to listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"),
    ),
)

private val English = SadaStrings(
    mapOf<String, Any>(
        "tagline" to "PUBG account ledger",
        "tapToSkip" to "Tap to skip",
        "tabAccounts" to "Accounts",
        "tabReport" to "Report",
        "tabBackup" to "Backup",
        "tabSettings" to "Settings",
        "stock" to "In stock",
        "soldN" to "Sold",
        "profit" to "Profit",
        "all" to "All",
        "stWait" to "Waiting to list",
        "stList" to "Listed on FunPay",
        "stSold" to "Sold on FunPay",
        "chipWait" to "Waiting",
        "chipList" to "Listed",
        "chipSold" to "Sold",
        "buy" to "Bought",
        "sell" to "Sale",
        "acc" to "Account",
        "empty" to "Nothing here yet. Tap «+» to add an account.",
        "noneInFilter" to "No accounts with this status.",
        "addAccount" to "Add account",
        "readyN" to "Ready to list: ",
        "ready" to "Ready to list",
        "wLeft" to "{n} d left",
        "qList" to "List",
        "qSold" to "Sold",
        "qShort" to "Short",
        "qLong" to "Long",
        "stDone" to "Status changed",
        "undo" to "Undo",
        "newAccount" to "New account",
        "tab1" to "Main",
        "tab2" to "Description",
        "tab3" to "Extra",
        "links" to "Linked to",
        "nPhone" to "Phone",
        "nMail" to "Email",
        "nSocial" to "Socials",
        "mailLogin" to "Email (login)",
        "mailPass" to "Email password",
        "phoneNum" to "Phone number",
        "status" to "Status",
        "waitDef" to "Waiting period, days",
        "wHint" to "Can be listed from {d}",
        "photo" to "Avatar or background",
        "pick" to "Choose photo",
        "removePhoto" to "Remove photo",
        "photoFail" to "Couldn't open the photo",
        "copy" to "Copy",
        "copied" to "Copied",
        "show" to "Show",
        "hide" to "Hide",
        "del" to "Delete",
        "save" to "Save",
        "delQ" to "Delete this account?",
        "discardQ" to "Leave without saving?",
        "discard" to "Discard",
        "lotTitle" to "FunPay lot parameters",
        "lotType" to "Offer type",
        "lotLvl" to "Level",
        "lotRank" to "Rank",
        "lotMyth" to "Mythic skins",
        "lotWpn" to "Upgradable weapons",
        "lotKc" to "Kill chats",
        "lotCar" to "Sports cars",
        "notSet" to "Not set",
        "dotLbl" to "Bullet color",
        "short" to "Short description",
        "long" to "Long description",
        "addProp" to "Add a property",
        "shPh" to "E.g.: Old account",
        "lPh" to "E.g.: Collection level",
        "sty" to "Bold PUBG MOBILE",
        "nW" to "Upgradable weapons",
        "nC" to "Collection level",
        "nL" to "Character level",
        "trGo" to "Translate to English",
        "trBusy" to "Translating…",
        "trFail" to "Couldn't translate. Check the internet and try again.",
        "trHint" to "Untranslated: ",
        "enShort" to "Short description (EN)",
        "enLong" to "Long description (EN)",
        "botTitle" to "Send to the bot",
        "botHint" to "A JSON file (price, parameters, descriptions, email and password) and up to 10 pictures are sent. Pick the bot in the chat.",
        "botAuto" to "Auto delivery",
        "botAct" to "Active right away",
        "botPick" to "Pictures (up to 10)",
        "botSend" to "Send to the bot",
        "botJson" to "Copy JSON",
        "botNone" to "No pictures chosen",
        "botSel" to "Pictures chosen: ",
        "botMax" to "The first 10 pictures were taken",
        "botFill" to "Fill in the price, email and password",
        "botCopied" to "JSON copied",
        "cost" to "Bought for, TMT",
        "price" to "Expected price, \$",
        "dBuy" to "Purchase date",
        "dSold" to "Sale date",
        "rpTitle" to "Profit by month",
        "rpEmpty" to "No sold accounts yet.",
        "rpNote" to "Profit is counted after the purchase and the withdrawal fee: {f} % + {x} \$ per sale.",
        "noDate" to "No date",
        "rev" to "Revenue",
        "fee" to "Fee",
        "tot" to "Total",
        "bkTitle" to "Backup",
        "bkHint" to "Save the file to Google Drive or Telegram «Saved Messages» so nothing is lost if the phone is. The file is password-protected.",
        "bkExport" to "Save backup",
        "bkImport" to "Restore from file",
        "bkLast" to "Last backup: ",
        "bkNever" to "never",
        "bkOverdue" to "No backup for over a week. Save a new one.",
        "bkPw" to "Choose a password for the backup (at least 4 characters). Remember it: the file can't be opened without it.",
        "bkPwLabel" to "Password",
        "bkPw2" to "Repeat password",
        "bkShort" to "At least 4 characters",
        "bkMism" to "Passwords don't match",
        "bkAsk" to "Enter the backup password",
        "bkBad" to "Wrong password or damaged file",
        "bkQ" to "Replace current data with the {n} accounts from the backup?",
        "bkOk" to "Data restored",
        "bkShareTitle" to "Save backup",
        "bkAccounts" to "Accounts in the app",
        "bkEmpty" to "No accounts yet: nothing to back up.",
        "calcTitle" to "Calculations",
        "rateLbl" to "Dollar rate",
        "feeLbl" to "Withdrawal fee",
        "feeHint" to "Taken from every sale",
        "waitHint" to "How many days the bindings settle before listing",
        "descTitle" to "Descriptions",
        "dictBtn" to "Translation dictionary",
        "dictHint" to "Phrase translations for English descriptions",
        "dictEmpty" to "Empty for now. Translations appear when you translate a description to English.",
        "protect" to "Sign-in protection",
        "protectHint" to "The PIN is asked every time you open the app.",
        "pinOn" to "PIN is on",
        "pinOff" to "No PIN set",
        "newPin" to "Set PIN",
        "chgPin" to "Change PIN",
        "offPin" to "Turn off PIN",
        "bio" to "Fingerprint sign-in",
        "bioHint" to "Use your finger instead of the PIN",
        "offQ" to "Turn off PIN protection?",
        "enterPin" to "Enter PIN",
        "makePin" to "Choose a 4-digit PIN",
        "repPin" to "Repeat the PIN",
        "mism" to "PINs didn't match. Enter a new one",
        "wrong" to "Wrong PIN",
        "saved" to "PIN saved",
        "bioBtn" to "Use fingerprint",
        "cancel" to "Cancel",
        "ok" to "OK",
        "yes" to "Yes",
        "noBio" to "Fingerprint isn't available on this phone.",
        "bioFail" to "Fingerprint not confirmed",
        "bioReason" to "Sign in to the app",
        "appearance" to "Appearance & language",
        "appearanceHint" to "Theme, language, color",
        "settingsSubtitle" to "Theme, language and color",
        "funpayHint" to "Open FunPay",
        "noBrowser" to "No browser found",
        "noShare" to "No app to share with",
        "ntTitle" to "Time to list the account",
        "ntBody" to "the bindings have settled, it can be listed on FunPay",
        "tabFunpay" to "FunPay",
        "fpConnectTitle" to "Connect FunPay",
        "fpConnectHint" to "You need the golden_key — the funpay.com cookie from a browser where you are signed in. The key is stored encrypted on this phone only.",
        "fpLogin" to "Sign in",
        "fpLoggingIn" to "Signing in…",
        "fpConnected" to "Connected",
        "fpLogout" to "Sign out",
        "fpLogoutQ" to "Sign out of FunPay? The key is deleted from the phone and background work stops.",
        "fpOpenSite" to "Open site",
        "fpBgTitle" to "Background work",
        "fpBgHint" to "Checks chats every 45 s and notifies you about new messages",
        "fpAutoRaise" to "Auto-raise",
        "fpAutoRaiseHint" to "Raises lots as soon as FunPay allows",
        "fpBattery" to "Keep Android from stopping it",
        "fpBatteryHint" to "Turn off battery optimization for Sada Note",
        "fpRaiseTitle" to "Raising lots",
        "fpRaise" to "Raise",
        "fpForce" to "Force",
        "fpRaising" to "Raising…",
        "fpRaised" to "Raised: ",
        "fpWait" to "{name}: wait {m} min",
        "fpNoLots" to "No lots to raise",
        "chNeedLogin" to "Connect FunPay in the FunPay tab and your chats appear here.",
        "chGoConnect" to "Connect FunPay",
        "fpChats" to "Chats",
        "fpNoChats" to "No chats",
        "fpReply" to "Reply…",
        "fpSend" to "Send",
        "fpSent" to "Sent",
        "fpToTg" to "To Telegram",
        "fpTgSent" to "Sent to Telegram",
        "fpTgTitle" to "Telegram bot",
        "fpTgHint" to "To forward chat messages to yourself in Telegram: your bot token from @BotFather and your chat_id.",
        "fpTgToken" to "Bot token",
        "fpTgChat" to "chat_id",
        "fpTgSaved" to "Bot saved",
        "fpTgOn" to "Bot is set up",
        "fpPublishTitle" to "List on FunPay",
        "fpPublishHint" to "The lot is built from this account: short and long description (RU and EN if translated), price, lot parameters and pictures (up to 8). With auto delivery the email and password go to the buyer after payment.",
        "fpSection" to "FunPay section",
        "fpSectionLoad" to "My sections",
        "fpPriceOnFp" to "Price on FunPay",
        "fpCheck" to "Check fields",
        "fpPublish" to "Publish",
        "fpChecking" to "Checking the form…",
        "fpPublishing" to "Publishing…",
        "fpCheckOk" to "Check passed: required fields are filled",
        "fpMissing" to "Fill in the fields below: ",
        "fpNotInForm" to "Not in this section's form: ",
        "fpPriceQ" to "The price {p} will be in your FunPay account's currency. Publish?",
        "fpNoSections" to "No sections found — enter the section id by hand",
        "fpSectionId" to "Section id (node)",
        "fpPublished" to "Lot published, status is now Listed.",
        "fpOpenLot" to "Open lot",
        "fpCurrencyQ" to "FunPay prices are in «{c}». Publish for {p} {c}?",
        "fpNeedLogin" to "First connect FunPay in the FunPay tab",
        "fpImagesMax" to "The first 8 pictures go to FunPay",
        "fpAutoDelivery" to "Auto-deliver email and password",
        "fpActive" to "Lot active right away",
        "fpStatusOff" to "Off",
        "fpPictures" to "Pictures (up to 10)",
        "fpBackupRow" to "Save and restore your data",
        "chLink" to "Link an account",
        "fpOnline" to "Always online",
        "fpOnlineHint" to "While background work is on, your FunPay profiles show as online",
        "fSearch" to "Search: email, UID, number…",
        "fPhoneYes" to "With number",
        "fPhoneNo" to "No number",
        "fSortNew" to "Newest first",
        "fSortOld" to "Oldest first",
        "fPriceDown" to "Price ↓",
        "fPriceUp" to "Price ↑",
        "fpHoldDel" to "Hold an account to remove it",
        "trEdit" to "Translation — tap to correct it",
        "fpAccList" to "FunPay accounts",
        "fpAddAcc" to "Add account",
        "fpCurrent" to "Selected now",
        "cpTab" to "Lots",
        "lcNoAccounts" to "Add a FunPay account on the FunPay tab",
        "lcSource" to "Account with the lots",
        "lcTargets" to "Copy to",
        "lcSearch" to "Search lots and games",
        "lcRefresh" to "Refresh",
        "lcDelete" to "Delete",
        "lcDeleteQ" to "Delete {n} lot(s)?",
        "lcDeleteWarn" to "The lots will be deleted from {a}. This cannot be undone.",
        "lcDeleting" to "Deleting…",
        "lcNoTargets" to "No other account to copy to",
        "glTitle" to "Bonus guides",
        "glFound" to "Guides that fit this account: {n} of {m} (the rest have no section and are hidden)",
        "glNoTarget" to "no section",
        "glHint" to "Each guide goes to the Tutorial/Guide section of its own game; if the game is missing, to the default section",
        "glAccount" to "Account",
        "glSection" to "Default section (for guides whose game is not found)",
        "glLoadSections" to "Load the account's sections",
        "glNoSections" to "No sections: the account needs at least one lot in that game",
        "glSearch" to "Search guides",
        "glPrice" to "Price",
        "glCreate" to "Create lots",
        "glCreateQ" to "Create {n} lot(s)?",
        "glCreateHint" to "Short and detailed description with the review bonus mark, link in the after-payment message. Existing lots are skipped.",
        "glPickSection" to "Pick a section for the lots",
        "cpTitle" to "Manage lots",
        "cpHint" to "Pick whole games or single lots: copy them to other accounts or delete them",
        "cpMain" to "Main",
        "cpTwink" to "Twink",
        "cpRoleHint" to "Tap a status to make that account the main one",
        "cpOpen" to "Open",
        "cpNeedTwo" to "Add one more FunPay account — it will be a twink",
        "cpFrom" to "From (main)",
        "cpTo" to "To (twinks)",
        "cpLoad" to "Load the main account's lots",
        "cpLoading" to "Loading…",
        "cpNoLots" to "No lots found on the main account",
        "cpAll" to "Select all",
        "cpNone" to "Clear",
        "cpGoodsShow" to "Choose items",
        "cpGoodsNone" to "No auto delivery on this lot — it is copied as it is",
        "cpGoodsCount" to "Items: {n} of {m}",
        "cpCopy" to "Copy",
        "cpCopyQ" to "Copy {n} lot(s) to {m} account(s)?",
        "cpCopyHint" to "Price and texts are copied as in the main lot. A lot the twink already has is skipped.",
        "cpPickTwink" to "Pick at least one twink",
        "cpPickLot" to "Pick at least one lot",
        "cpCopying" to "Copying…",
        "cpFinished" to "Done",
        "cpSelectedN" to "Selected: {n}",
        "chProduct" to "Which product they mean",
        "chViewing" to "Viewing now",
        "chOrderN" to "Order",
        "chNoProduct" to "Not visible yet: the buyer has not opened a lot or placed an order",
        "chSuggest" to "Link",
        "chCreds" to "Login details",
        "chUnlink" to "Unlink",
        "chChange" to "Change",
        "chEmpty" to "No messages yet",
        "chMessage" to "Message",
        "chTemplates" to "Quick replies",
        "chNoAccounts" to "Add an account in the Accounts tab first",
        "chLinked" to "This buyer's account",
        "rtReady" to "ready",
        "rtNext" to "Until the next raise",
        "dvLock" to "Phone screen lock",
        "dvLockHint" to "Unlock with the phone's fingerprint, PIN or pattern instead of the app PIN",
        "dvNoSecure" to "No screen lock is set up on this phone",
        "dvUnlock" to "Unlock",
        "dvReason" to "Confirm sign-in",
        "months" to listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"),
    ),
)
