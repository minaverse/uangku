package tech.minaverse.uangku

import androidx.compose.runtime.compositionLocalOf
import java.util.Locale

/** Every user-visible string. Parameterized entries are lambdas. */
/**
 * Plain class + apply{} initialization on purpose: a 280-parameter
 * constructor exceeds ART verifier argument-register limits
 * (VerifyError on launch), so fields are assigned one by one.
 */
class AppStrings {
    lateinit var language: AppLanguage
    lateinit var locale: Locale
    lateinit var cancel: String
    lateinit var save: String
    lateinit var delete: String
    lateinit var close: String
    lateinit var back: String
    lateinit var yesDelete: String
    lateinit var income: String
    lateinit var expense: String
    lateinit var transfer: String
    lateinit var budget: String
    lateinit var profile: String
    lateinit var home: String
    lateinit var transactions: String
    lateinit var category: String
    lateinit var wallet: String
    lateinit var descriptionOptional: String
    lateinit var others: String
    lateinit var today: String
    lateinit var yesterday: String
    lateinit var addTransaction: String
    lateinit var select: String
    lateinit var show: String
    lateinit var hide: String
    lateinit var edit: String
    lateinit var add: String
    lateinit var greetingMorning: String
    lateinit var greetingAfternoon: String
    lateinit var greetingEvening: String
    lateinit var greetingNight: String
    lateinit var totalBalance: String
    lateinit var showBalance: String
    lateinit var hideBalanceCd: String
    lateinit var cashflowHidden: String
    lateinit var netThisMonth: (String) -> String
    lateinit var netNegativeThisMonth: (String) -> String
    lateinit var myWallets: String
    lateinit var addPlus: String
    lateinit var noWallets: String
    lateinit var addFirstWallet: String
    lateinit var addWalletPlus: String
    lateinit var balance: String
    lateinit var spendingOf: (String) -> String
    lateinit var noSpendingThisMonth: String
    lateinit var firstNoteHere: String
    lateinit var recordExpense: String
    lateinit var totalOut: String
    lateinit var reportCardTitle: String
    lateinit var reportCardSubtitle: String
    lateinit var latestTransactions: String
    lateinit var seeAll: String
    lateinit var noTransactions: String
    lateinit var startRecording: String
    lateinit var recordTransactionPlus: String
    lateinit var addWallet: String
    lateinit var editWallet: String
    lateinit var walletName: String
    lateinit var initialBalanceNotIncome: String
    lateinit var deleteWallet: String
    lateinit var deleteWalletConfirm: String
    lateinit var walletHasTransactions: String
    lateinit var walletNameEmpty: String
    lateinit var budgetLimitOf: (String) -> String
    lateinit var monthlyBudget: String
    lateinit var setPlus: String
    lateinit var change: String
    lateinit var noMonthlyBudget: String
    lateinit var setMonthlyBudgetHint: String
    lateinit var setBudget: String
    lateinit var used: String
    lateinit var usedLabel: String
    lateinit var budgetLimit: String
    lateinit var overBudget: String
    lateinit var remainingBudget: String
    lateinit var budgetByCategory: String
    lateinit var noCategoryBudget: String
    lateinit var categoryBudgetExample: String
    lateinit var addCategoryBudgetPlus: String
    lateinit var spentOfLimit: (String, String) -> String
    lateinit var overBudgetBy: (String) -> String
    lateinit var almostOutRemaining: (String) -> String
    lateinit var remainingThisMonth: (String) -> String
    lateinit var chooseCategory: String
    lateinit var allCategoriesHaveBudget: String
    lateinit var budgetForCategory: (String) -> String
    lateinit var limitPerMonth: String
    lateinit var clearBudgetHint: String
    lateinit var overBudgetWarning: (String) -> String
    lateinit var almostBudgetWarning: (String) -> String
    lateinit var safeBudgetInfo: (String) -> String
    lateinit var transactionsShown: (Int) -> String
    lateinit var searchTransactions: String
    lateinit var filterType: String
    lateinit var filterDate: String
    lateinit var all: String
    lateinit var newest: String
    lateinit var oldest: String
    lateinit var allMonths: String
    lateinit var allCategories: String
    lateinit var noTransactionsFound: String
    lateinit var adjustFilterHint: String
    lateinit var csvHeader: String
    lateinit var transactionNumber: (Int) -> String
    lateinit var addTransactionPlus: String
    lateinit var saveAmount: (String) -> String
    lateinit var completeAllTransactions: String
    lateinit var editTransaction: String
    lateinit var transactionNotFound: String
    lateinit var maybeDeleted: String
    lateinit var deleteTransaction: String
    lateinit var deleteTransactionConfirm: String
    lateinit var saveChanges: String
    lateinit var completeTransaction: String
    lateinit var expenseAmount: String
    lateinit var incomeAmount: String
    lateinit var amount: String
    lateinit var calculator: String
    lateinit var searchCategory: String
    lateinit var noMatchingCategory: String
    lateinit var newCategoryPlus: String
    lateinit var newCategoryShort: String
    lateinit var recurringMonthly: String
    lateinit var recurringMonthlyHint: String
    lateinit var newIncomeCategory: String
    lateinit var newExpenseCategory: String
    lateinit var categoryName: String
    lateinit var categoryNameEmpty: String
    lateinit var calculatorExample: String
    lateinit var invalidCalculation: String
    lateinit var use: String
    lateinit var editTransfer: String
    lateinit var needTwoWallets: String
    lateinit var addAnotherWalletHint: String
    lateinit var fromWallet: String
    lateinit var toWallet: String
    lateinit var transferNote: String
    lateinit var deleteTransferConfirm: String
    lateinit var saveTransfer: String
    lateinit var fillAmountFirst: String
    lateinit var chooseWallets: String
    lateinit var walletsMustDiffer: String
    lateinit var transferTo: (String) -> String
    lateinit var profileTitle: String
    lateinit var dataStoredLocally: String
    lateinit var walletsLabel: String
    lateinit var recurringLabel: String
    lateinit var reportMenuSubtitle: String
    lateinit var manageCategories: String
    lateinit var categoriesSummary: (Int, Int) -> String
    lateinit var userNameSection: String
    lateinit var nameLabel: String
    lateinit var nameSaved: String
    lateinit var recurringTransactions: String
    lateinit var recurringSectionHint: String
    lateinit var noRecurring: String
    lateinit var noRecurringHint: String
    lateinit var displayGroup: String
    lateinit var walletGroup: String
    lateinit var helpGroup: String
    lateinit var privacySecurity: String
    lateinit var hideBalanceSetting: String
    lateinit var hideBalanceSettingHint: String
    lateinit var pinLock: String
    lateinit var pinLockHint: String
    lateinit var pinActive: String
    lateinit var changePin: String
    lateinit var backupData: String
    lateinit var backupSubtitle: String
    lateinit var backupDescription: String
    lateinit var export: String
    lateinit var import: String
    lateinit var aboutUangKu: String
    lateinit var aboutDescription: String
    lateinit var deleteAllData: String
    lateinit var backupSaved: String
    lateinit var backupSaveFailed: String
    lateinit var emptyFile: String
    lateinit var backupRestored: String
    lateinit var backupRestoreFailed: (String) -> String
    lateinit var dataUnchanged: String
    lateinit var pinLockDisabled: String
    lateinit var pinChanged: String
    lateinit var pinLockEnabled: String
    lateinit var deleteAllDataConfirmTitle: String
    lateinit var deleteAllDataConfirmBody: String
    lateinit var yesDeleteAll: String
    lateinit var hiddenCategoryNote: String
    lateinit var expenseCategoryPlus: String
    lateinit var incomeCategoryPlus: String
    lateinit var recurringRowSubtitle: (Int, String) -> String
    lateinit var everyDayOfMonth: (Int) -> String
    lateinit var perMonth: String
    lateinit var addRecurring: String
    lateinit var recurringAddNote: String
    lateinit var recurringAdded: String
    lateinit var editRecurring: String
    lateinit var amountPerMonth: String
    lateinit var dayOfMonthLabel: String
    lateinit var recurringEditNote: String
    lateinit var stopRecurring: String
    lateinit var stopRecurringConfirm: String
    lateinit var recurringStopped: String
    lateinit var yesStop: String
    lateinit var chooseCategoryFirst: String
    lateinit var chooseWalletFirst: String
    lateinit var dayRangeError: String
    lateinit var recurringUpdated: String
    lateinit var disablePinLock: String
    lateinit var createPin: String
    lateinit var currentPin: String
    lateinit var newPin: String
    lateinit var repeatNewPin: String
    lateinit var currentPinWrong: String
    lateinit var pinMustBe4: String
    lateinit var pinMismatch: String
    lateinit var languageSetting: String
    lateinit var languageSettingHint: String
    lateinit var appearanceSetting: String
    lateinit var appearanceSettingHint: String
    lateinit var themeLight: String
    lateinit var themeDark: String
    lateinit var themeSystem: String
    lateinit var themeLightHint: String
    lateinit var themeDarkHint: String
    lateinit var themeSystemHint: String
    lateinit var balanceCardTheme: String
    lateinit var balanceCardThemeHint: String
    lateinit var glassEffect: String
    lateinit var glassEffectHint: String
    lateinit var balanceThemeIndigo: String
    lateinit var balanceThemeOcean: String
    lateinit var balanceThemeEmerald: String
    lateinit var balanceThemeSunset: String
    lateinit var balanceThemeRose: String
    lateinit var balanceThemeMidnight: String
    lateinit var balanceThemeForest: String
    lateinit var balanceThemeBeach: String
    lateinit var balanceThemeSakura: String
    lateinit var balanceThemeNinja: String
    lateinit var balanceThemeCar: String
    lateinit var balanceThemeRobot: String
    lateinit var balanceThemeCustom: String
    lateinit var customWallpaperPick: String
    lateinit var customWallpaperChange: String
    lateinit var customWallpaperRemove: String
    lateinit var customWallpaperHint: String
    lateinit var cropWallpaperTitle: String
    lateinit var cropWallpaperHint: String
    lateinit var cropWallpaperZoom: String
    lateinit var cropWallpaperFailed: String
    lateinit var reportTitle: String
    lateinit var totalAssets: String
    lateinit var assetComposition: String
    lateinit var assetSubtitle: String
    lateinit var assetExcludedForeign: String
    lateinit var walletCount: (Int) -> String
    lateinit var walletsWord: (Int) -> String
    lateinit var exportCsv: String
    lateinit var billsTitle: String
    lateinit var billsHint: String
    lateinit var billsProfileSubtitle: (Int) -> String
    lateinit var addBill: String
    lateinit var editBill: String
    lateinit var billName: String
    lateinit var billAmount: String
    lateinit var billDueDay: String
    lateinit var billDueToday: String
    lateinit var billDueTomorrow: String
    lateinit var billDueInDays: (Int) -> String
    lateinit var billOverdueDays: (Int) -> String
    lateinit var billPaidThisMonth: String
    lateinit var billPayAndRecord: String
    lateinit var billRemindLater: String
    lateinit var billSnoozed: String
    lateinit var billPaidMessage: (String) -> String
    lateinit var billSaved: String
    lateinit var billDeleted: String
    lateinit var billNameEmpty: String
    lateinit var deleteBill: String
    lateinit var deleteBillConfirm: String
    lateinit var noBills: String
    lateinit var noBillsHint: String
    lateinit var billNearest: String
    lateinit var exportPdf: String
    lateinit var sharePdf: String
    lateinit var savePdf: String
    lateinit var exportReportTitle: String
    lateinit var exportSheetSubtitle: (String) -> String
    lateinit var sharePdfDesc: String
    lateinit var savePdfDesc: String
    lateinit var exportCsvDesc: String
    lateinit var pdfReportTitle: String
    lateinit var pdfGenerated: (String) -> String
    lateinit var pdfBalanceCol: String
    lateinit var pdfShareCol: String
    lateinit var pdfTxList: String
    lateinit var pdfDateCol: String
    lateinit var pdfDescCol: String
    lateinit var pdfAmountCol: String
    lateinit var pdfFooter: String
    lateinit var pdfNoTransactions: String
    lateinit var pdfPage: (Int) -> String
    lateinit var exportFailed: String
    lateinit var previousPeriod: String
    lateinit var nextPeriod: String
    lateinit var periodMonth: String
    lateinit var periodQuarter: String
    lateinit var periodYear: String
    lateinit var quarterLabel: (Int, Int) -> String
    lateinit var lastMonth: String
    lateinit var lastQuarter: String
    lateinit var lastYear: String
    lateinit var newThisPeriod: String
    lateinit var noDataYet: String
    lateinit var changeUp: (Int, String) -> String
    lateinit var changeDown: (Int, String) -> String
    lateinit var changeSame: (String) -> String
    lateinit var monthShort: List<String>
    lateinit var difference: String
    lateinit var cashflowPositive: String
    lateinit var cashflowNegative: String
    lateinit var cashflowBalanced: String
    lateinit var savingRate: String
    lateinit var ofIncome: String
    lateinit var noIncomeYet: String
    lateinit var cashflow6Months: String
    lateinit var topSpending: String
    lateinit var showLess: String
    lateinit var noSpending: String
    lateinit var noSpendingHint: String
    lateinit var insightTitle: String
    lateinit var insightEmpty: String
    lateinit var insightOverIncome: (String) -> String
    lateinit var insightSavingGood: (Int) -> String
    lateinit var insightSavingLow: (Int) -> String
    lateinit var insightSavingNegative: (Int) -> String
    lateinit var insightNoIncome: String
    lateinit var insightTopCategory: (String, String, Int) -> String
    lateinit var insightTopUp: (String, Int, Int, String) -> String
    lateinit var insightTopDown: (String, Int, Int, String) -> String
    lateinit var insightTopSame: (String, Int, String) -> String
    lateinit var insightExpenseUp: (Int, String) -> String
    lateinit var insightExpenseDown: (Int, String) -> String
    lateinit var csvReportTitle: String
    lateinit var csvPeriod: String
    lateinit var csvIncome: String
    lateinit var csvExpense: String
    lateinit var csvDifference: String
    lateinit var csvSavingRate: String
    lateinit var csvCategoryHeader: String
    lateinit var welcomeTitle: String
    lateinit var welcomeSubtitle: String
    lateinit var fullOffline: String
    lateinit var noLogin: String
    lateinit var dataOnThisPhone: String
    lateinit var getToKnow: String
    lateinit var getToKnowSubtitle: String
    lateinit var yourName: String
    lateinit var firstWalletName: String
    lateinit var walletIcon: String
    lateinit var initialBalanceOptional: String
    lateinit var startNow: String
    lateinit var fillNameFirst: String
    lateinit var dataStoredOnlyHere: String
    lateinit var defaultWalletName: String
    lateinit var helloName: (String) -> String
    lateinit var uangkuLocked: String
    lateinit var enterPin: String
    lateinit var wrongPin: String

    /** Display name for a Total Saldo card gradient theme. */
    fun balanceCardThemeName(theme: BalanceCardTheme): String = when (theme) {
        BalanceCardTheme.INDIGO -> balanceThemeIndigo
        BalanceCardTheme.OCEAN -> balanceThemeOcean
        BalanceCardTheme.EMERALD -> balanceThemeEmerald
        BalanceCardTheme.SUNSET -> balanceThemeSunset
        BalanceCardTheme.ROSE -> balanceThemeRose
        BalanceCardTheme.MIDNIGHT -> balanceThemeMidnight
        BalanceCardTheme.FOREST -> balanceThemeForest
        BalanceCardTheme.BEACH -> balanceThemeBeach
        BalanceCardTheme.SAKURA -> balanceThemeSakura
        BalanceCardTheme.NINJA -> balanceThemeNinja
        BalanceCardTheme.CAR -> balanceThemeCar
        BalanceCardTheme.ROBOT -> balanceThemeRobot
        BalanceCardTheme.CUSTOM -> balanceThemeCustom
    }

    /** Display name for a category; default categories translate, custom stay as-is. */
    lateinit var editName: String
    lateinit var editProfile: String
    lateinit var chooseAvatar: String
    lateinit var avatarInitial: String
    lateinit var avatarPhoto: String
    lateinit var cropAvatarTitle: String
    lateinit var cropAvatarHint: String
    lateinit var chooseWallet: String
    lateinit var goalsTitle: String
    lateinit var goalsSubtitle: String
    lateinit var addGoal: String
    lateinit var editGoal: String
    lateinit var goalName: String
    lateinit var targetAmount: String
    lateinit var deadlineOptional: String
    lateinit var pickDate: String
    lateinit var noDeadline: String
    lateinit var savedOf: (String, String) -> String
    lateinit var remainingToGoal: (String) -> String
    lateinit var goalReached: String
    lateinit var deposit: String
    lateinit var withdraw: String
    lateinit var depositAmount: String
    lateinit var noGoals: String
    lateinit var noGoalsHint: String
    lateinit var createFirstGoal: String
    lateinit var etaReached: String
    lateinit var etaMonths: (Int) -> String
    lateinit var deleteGoal: String
    lateinit var deleteGoalConfirm: String
    lateinit var goalHistory: String
    lateinit var goalNameEmpty: String
    lateinit var withdrawExceedsSaved: String
    lateinit var challengesTitle: String
    lateinit var addChallenge: String
    lateinit var challengeName: String
    lateinit var challengeLimit: String
    lateinit var weekly: String
    lateinit var monthly: String
    lateinit var repeatChallenge: String
    lateinit var daysLeft: (Int) -> String
    lateinit var challengeOver: String
    lateinit var noChallenges: String
    lateinit var noChallengesHint: String
    lateinit var selectCategories: String
    lateinit var stopChallenge: String
    lateinit var scanReceipt: String
    lateinit var scanCamera: String
    lateinit var scanGallery: String
    lateinit var scanning: String
    lateinit var scanFailed: String
    lateinit var cameraPermissionDenied: String
    lateinit var galleryPermissionDenied: String
    lateinit var scanHint: String
    lateinit var useThisAmount: String
    lateinit var plusSheetTitle: String
    lateinit var plusSheetSubtitle: String
    lateinit var plusManualTitle: String
    lateinit var plusManualSubtitle: String
    lateinit var plusScanSubtitle: String
    lateinit var plusScanBadge: String
    lateinit var plusTransferSubtitle: String
    lateinit var reminderTitle: String
    lateinit var reminderSubtitle: String
    lateinit var reminderTime: String
    lateinit var reminderPermissionNeeded: String
    lateinit var supportTitle: String
    lateinit var supportSubtitle: String
    lateinit var githubLabel: String
    lateinit var websiteLabel: String
    lateinit var checkUpdate: String
    lateinit var checkingUpdate: String
    lateinit var upToDate: String
    lateinit var updateAvailable: (String) -> String
    lateinit var downloadVersion: (String) -> String
    lateinit var updateCheckFailed: String
    lateinit var includeCanary: String
    lateinit var includeCanaryHint: String
    lateinit var currencyRatesTitle: String
    lateinit var ratesLastUpdated: (String) -> String
    lateinit var ratesNeverUpdated: String
    lateinit var updateRatesOnline: String
    lateinit var updatingRates: String
    lateinit var ratesUpdateFailed: String
    lateinit var ratesUpdated: String
    lateinit var rateSource: (String) -> String
    lateinit var ratesPrivacyNote: String
    lateinit var fetchingRate: String
    lateinit var rateFetchFailed: String
    lateinit var manageWallets: String
    lateinit var manageWalletsSubtitle: String
    lateinit var reviewTransactions: String
    lateinit var reviewSubtitle: String
    lateinit var waitingReview: (Int) -> String
    lateinit var importStatement: String
    lateinit var imageWord: String
    lateinit var noneYet: String
    lateinit var activeMonthly: (Int) -> String
    lateinit var biometricUnlock: String
    lateinit var biometricNone: String
    lateinit var biometricHint: String
    lateinit var biometricEnrollFirst: String
    lateinit var exportImport: String
    lateinit var currencyLabel: String
    lateinit var rateLabel: (String) -> String
    lateinit var rateAutoFilledHint: String
    lateinit var unlockUangKu: String
    lateinit var biometricPromptSubtitle: String
    lateinit var usePin: String
    lateinit var billChannelName: String
    lateinit var billChannelDesc: String
    lateinit var billDueTodayNotif: String
    lateinit var billDueTomorrowNotif: String
    lateinit var billNotifTitle: (String, String) -> String
    lateinit var reminderNotifTitle: String
    lateinit var reminderNotifBody: String
    lateinit var reminderChannelName: String
    lateinit var reminderChannelDesc: String
    lateinit var thisMonth: String
    lateinit var detectedNotSaved: (Int) -> String
    lateinit var autoDetectTitle: String
    lateinit var autoDetectHint: String
    lateinit var notifAccessNotGranted: String
    lateinit var openNotifAccess: String
    lateinit var notifAccessOff: String
    lateinit var listenerConnectedLastSeen: (String, String) -> String
    lateinit var listenerConnectedNone: String
    lateinit var listenerNotConnected: String
    lateinit var listenerDetailHint: String
    lateinit var rescanNotifications: String
    lateinit var noReviewTx: String
    lateinit var noReviewHint: String
    lateinit var saveToWallet: String
    lateinit var createWalletFirst: String
    lateinit var savedMsg: String
    lateinit var ignore: String
    lateinit var saveAll: String
    lateinit var allSavedMsg: String
    lateinit var noTxInFile: String
    lateinit var linesRead: (Int) -> String
    lateinit var importStatementHint: String
    lateinit var readingFile: String
    lateinit var pickStatementFile: String
    lateinit var importToWalletFound: (Int) -> String
    lateinit var duplicateWord: String
    lateinit var importCountTx: (Int) -> String
    lateinit var currencyNameUsd: String
    lateinit var currencyNameSgd: String
    lateinit var currencyNameMyr: String
    lateinit var currencyNameJpy: String
    lateinit var currencyNameAud: String
    lateinit var currencyNameGbp: String
    lateinit var rateWord: String
    lateinit var rateNotSet: String
    lateinit var totalAcrossWallets: String
    lateinit var foreignConvertHint: String
    fun categoryName(name: String): String {
        if (language == AppLanguage.ID) return name
        val index = when (name) {
            "Makan & Minum" -> 0
            "Transport" -> 1
            "Hiburan" -> 2
            "Belanja" -> 3
            "Tagihan" -> 4
            "Kesehatan" -> 5
            "Pendidikan" -> 6
            "Gaji" -> 7
            "Freelance" -> 8
            "Investasi" -> 9
            "Hadiah" -> 10
            "Lainnya" -> 11
            else -> return name
        }
        return when (language) {
            AppLanguage.EN -> listOf(
                "Food & Dining", "Transport", "Entertainment", "Shopping",
                "Bills", "Health", "Education", "Salary",
                "Freelance", "Investment", "Gift", "Others",
            )[index]
            AppLanguage.JA -> listOf(
                "食費", "交通費", "娯楽", "買い物",
                "請求・支払い", "健康", "教育", "給料",
                "フリーランス", "投資", "贈り物", "その他",
            )[index]
            AppLanguage.ZH -> listOf(
                "餐饮", "交通", "娱乐", "购物",
                "账单", "健康", "教育", "工资",
                "自由职业", "投资", "礼物", "其他",
            )[index]
            AppLanguage.AR -> listOf(
                "طعام وشراب", "مواصلات", "ترفيه", "تسوق",
                "فواتير", "صحة", "تعليم", "راتب",
                "عمل حر", "استثمار", "هدية", "أخرى",
            )[index]
            AppLanguage.PT -> listOf(
                "Alimentação", "Transporte", "Lazer", "Compras",
                "Contas", "Saúde", "Educação", "Salário",
                "Freelance", "Investimento", "Presente", "Outros",
            )[index]
            AppLanguage.ES -> listOf(
                "Comida y bebida", "Transporte", "Entretenimiento", "Compras",
                "Facturas", "Salud", "Educación", "Salario",
                "Freelance", "Inversión", "Regalo", "Otros",
            )[index]
            AppLanguage.JV -> listOf(
                "Mangan & Ngombe", "Transportasi", "Hiburan", "Blanja",
                "Tagihan", "Kesehatan", "Pendidikan", "Gaji",
                "Freelance", "Investasi", "Hadiah", "Liyane",
            )[index]
            AppLanguage.ID -> name
        }
    }
}

val IdStrings = AppStrings().apply {
    language = AppLanguage.ID
    locale = Locale("id", "ID")
    cancel = "Batal"
    save = "Simpan"
    delete = "Hapus"
    close = "Tutup"
    back = "Kembali"
    yesDelete = "Ya, hapus"
    income = "Pemasukan"
    expense = "Pengeluaran"
    transfer = "Pindah Saldo"
    budget = "Budget"
    profile = "Profil"
    home = "Home"
    transactions = "Transaksi"
    category = "Kategori"
    wallet = "Dompet"
    descriptionOptional = "Deskripsi (opsional)"
    others = "Lainnya"
    today = "Hari ini"
    yesterday = "Kemarin"
    addTransaction = "Tambah Transaksi"
    select = "Pilih"
    show = "Tampilkan"
    hide = "Sembunyikan"
    edit = "Ubah"
    add = "Tambah"
    greetingMorning = "Selamat pagi"
    greetingAfternoon = "Selamat siang"
    greetingEvening = "Selamat sore"
    greetingNight = "Selamat malam"
    totalBalance = "Total Saldo"
    showBalance = "Tampilkan saldo"
    hideBalanceCd = "Sembunyikan saldo"
    cashflowHidden = "Arus kas bulan ini tersembunyi"
    netThisMonth = { "$it bulan ini" }
    netNegativeThisMonth = { "$it bulan ini" }
    myWallets = "Dompet Saya"
    addPlus = "Tambah"
    noWallets = "Belum ada dompet"
    addFirstWallet = "Tambahkan dompet pertamamu ya."
    addWalletPlus = "Tambah Dompet"
    balance = "Saldo"
    spendingOf = { "Pengeluaran $it" }
    noSpendingThisMonth = "Belum ada pengeluaran bulan ini"
    firstNoteHere = "Catatan pertamamu akan muncul di sini."
    recordExpense = "Catat Pengeluaran"
    totalOut = "Total Keluar"
    reportCardTitle = "Laporan Keuangan"
    reportCardSubtitle = "Arus kas, saving rate, dan insight bulan ini."
    latestTransactions = "Transaksi Terakhir"
    seeAll = "Lihat Semua"
    noTransactions = "Belum ada transaksi"
    startRecording = "Yuk mulai catat keuanganmu."
    recordTransactionPlus = "Catat Transaksi"
    addWallet = "Tambah Dompet"
    editWallet = "Edit Dompet"
    walletName = "Nama dompet"
    initialBalanceNotIncome = "Saldo awal (tidak dihitung pemasukan)"
    deleteWallet = "Hapus dompet"
    deleteWalletConfirm = "Hapus dompet ini? Dompet yang sudah punya transaksi tidak bisa dihapus, " +
        "dan transaksi berulang dari dompet ini ikut terhapus."
    walletHasTransactions = "Dompet ini sudah punya transaksi, jadi tidak bisa dihapus."
    walletNameEmpty = "Nama dompet tidak boleh kosong."
    budgetLimitOf = { "Batas pengeluaran $it" }
    monthlyBudget = "Budget Bulanan"
    setPlus = "Atur"
    change = "Ubah"
    noMonthlyBudget = "Belum ada budget bulanan"
    setMonthlyBudgetHint = "Atur batas pengeluaran bulan ini biar lebih terkendali."
    setBudget = "Atur Budget"
    used = "terpakai"
    usedLabel = "Terpakai"
    budgetLimit = "Batas budget"
    overBudget = "Melebihi budget"
    remainingBudget = "Sisa budget"
    budgetByCategory = "Budget per Kategori"
    noCategoryBudget = "Belum ada budget kategori"
    categoryBudgetExample = "Misalnya batasi Makan & Minum per bulan."
    addCategoryBudgetPlus = "Tambah Budget Kategori"
    spentOfLimit = { spent, limit -> "$spent dari $limit" }
    overBudgetBy = { "Melebihi budget $it" }
    almostOutRemaining = { "Hampir habis, sisa $it" }
    remainingThisMonth = { "Sisa $it lagi bulan ini" }
    chooseCategory = "Pilih Kategori"
    allCategoriesHaveBudget = "Semua kategori pengeluaran sudah punya budget."
    budgetForCategory = { "Budget $it" }
    limitPerMonth = "Batas per bulan"
    clearBudgetHint = "Kosongkan atau isi 0 lalu simpan untuk menghapus budget ini."
    overBudgetWarning = { "Sudah melewati budget sebesar $it." }
    almostBudgetWarning = { "Hampir mencapai budget, sisa $it." }
    safeBudgetInfo = { "Masih aman, sisa $it untuk bulan ini." }
    transactionsShown = { "$it transaksi ditampilkan" }
    searchTransactions = "Cari transaksi"
    filterType = "Tipe"
    filterDate = "Tanggal"
    all = "Semua"
    newest = "Terbaru"
    oldest = "Terlama"
    allMonths = "Semua Bulan"
    allCategories = "Semua Kategori"
    noTransactionsFound = "Tidak ada transaksi"
    adjustFilterHint = "Coba ubah filter, atau catat transaksi baru lewat tombol +."
    csvHeader = "Tanggal,Jenis,Kategori,Dompet,Ke Dompet,Deskripsi,Jumlah\n"
    transactionNumber = { "Transaksi #${it}" }
    addTransactionPlus = "Tambah Transaksi"
    saveAmount = { "Simpan $it" }
    completeAllTransactions = "Lengkapi jumlah, kategori, dan dompet di semua transaksi ya."
    editTransaction = "Edit Transaksi"
    transactionNotFound = "Transaksi tidak ditemukan"
    maybeDeleted = "Mungkin sudah dihapus."
    deleteTransaction = "Hapus Transaksi"
    deleteTransactionConfirm = "Hapus transaksi ini?"
    saveChanges = "Simpan Perubahan"
    completeTransaction = "Lengkapi jumlah, kategori, dan dompet ya."
    expenseAmount = "Jumlah Pengeluaran"
    incomeAmount = "Jumlah Pemasukan"
    amount = "Jumlah"
    calculator = "Kalkulator"
    searchCategory = "Cari kategori"
    noMatchingCategory = "Tidak ada kategori yang cocok."
    newCategoryPlus = "Kategori Baru"
    newCategoryShort = "Baru"
    recurringMonthly = "Transaksi berulang setiap bulan"
    recurringMonthlyHint = "Otomatis tercatat lagi bulan depan. Bisa diubah di Profil."
    newIncomeCategory = "Kategori Pemasukan Baru"
    newExpenseCategory = "Kategori Pengeluaran Baru"
    categoryName = "Nama kategori"
    categoryNameEmpty = "Nama kategori tidak boleh kosong."
    calculatorExample = "Contoh: 25000+15000×2"
    invalidCalculation = "Hitungan tidak valid."
    use = "Pakai"
    editTransfer = "Edit Pindah Saldo"
    needTwoWallets = "Butuh minimal 2 dompet"
    addAnotherWalletHint = "Tambahkan dompet lain dulu di halaman Home ya."
    fromWallet = "Dari dompet"
    toWallet = "Ke dompet"
    transferNote = "Pindah saldo tidak mengubah total saldo dan tidak dihitung pemasukan/pengeluaran."
    deleteTransferConfirm = "Hapus pindah saldo ini?"
    saveTransfer = "Simpan Pindah Saldo"
    fillAmountFirst = "Isi jumlahnya dulu ya."
    chooseWallets = "Pilih dompet asal dan tujuan."
    walletsMustDiffer = "Dompet asal dan tujuan tidak boleh sama."
    transferTo = { "ke $it" }
    profileTitle = "Profil"
    dataStoredLocally = "Data tersimpan lokal di HP ini"
    walletsLabel = "Dompet"
    recurringLabel = "Berulang"
    reportMenuSubtitle = "Arus kas, saving rate, dan pengeluaran terbesar."
    manageCategories = "Kelola Kategori"
    categoriesSummary = { total, hidden -> "$total kategori · $hidden tersembunyi" }
    userNameSection = "Nama Pengguna"
    nameLabel = "Nama"
    nameSaved = "Nama tersimpan."
    recurringTransactions = "Transaksi Berulang"
    recurringSectionHint = "Transaksi yang otomatis tercatat setiap bulan. Ketuk untuk mengubah atau menghentikannya."
    noRecurring = "Belum ada transaksi berulang"
    noRecurringHint = "Ketuk \"Tambah Transaksi Berulang\" untuk gaji, langganan, dan lainnya."
    displayGroup = "Tampilan"
    walletGroup = "Dompet"
    helpGroup = "Bantuan"
    privacySecurity = "Privasi & Keamanan"
    hideBalanceSetting = "Sembunyikan saldo"
    hideBalanceSettingHint = "Saldo tetap disembunyikan sampai kamu tampilkan lagi."
    pinLock = "Kunci PIN"
    pinLockHint = "Minta PIN 4 digit saat aplikasi dibuka."
    pinActive = "PIN aktif."
    changePin = "Ubah PIN"
    backupData = "Backup Data"
    backupSubtitle = "Ekspor atau impor file JSON"
    backupDescription = "Simpan salinan data sebagai file JSON, atau pulihkan dari file backup UangKu. " +
        "Backup mencakup dompet, transaksi, budget, dan transaksi berulang. " +
        "Memulihkan backup akan mengganti semua data saat ini; file yang rusak " +
        "akan ditolak tanpa mengubah data kamu."
    export = "Ekspor"
    import = "Impor"
    aboutUangKu = "Tentang UangKu"
    aboutDescription = "Pencatat keuangan pribadi tanpa login. Semua data tersimpan lokal " +
        "di HP kamu, internet hanya dipakai untuk mengecek update dan kurs."
    deleteAllData = "Hapus Semua Data"
    backupSaved = "Backup tersimpan."
    backupSaveFailed = "Backup gagal disimpan."
    emptyFile = "File kosong"
    backupRestored = "Backup berhasil dipulihkan."
    backupRestoreFailed = { "Gagal memulihkan backup: $it" }
    dataUnchanged = "Data kamu saat ini tidak berubah."
    pinLockDisabled = "Kunci PIN dimatikan."
    pinChanged = "PIN berhasil diubah."
    pinLockEnabled = "Kunci PIN aktif."
    deleteAllDataConfirmTitle = "Hapus semua data?"
    deleteAllDataConfirmBody = "Semua dompet, transaksi, budget, dan pengaturan akan dihapus permanen dari HP ini. " +
        "Ekspor backup dulu kalau masih dibutuhkan."
    yesDeleteAll = "Ya, hapus semua"
    hiddenCategoryNote = "Kategori tersembunyi tidak muncul saat mencatat transaksi."
    expenseCategoryPlus = "Kategori Pengeluaran"
    incomeCategoryPlus = "Kategori Pemasukan"
    recurringRowSubtitle = { day, wallet -> "Setiap tanggal $day · $wallet" }
    everyDayOfMonth = { day -> "Setiap tanggal $day" }
    perMonth = "per bulan"
    addRecurring = "Tambah Transaksi Berulang"
    recurringAddNote = "Transaksi bulan ini langsung tercatat pada tanggal yang dipilih, lalu otomatis tercatat lagi setiap bulan."
    recurringAdded = "Transaksi berulang ditambahkan."
    editRecurring = "Edit Transaksi Berulang"
    amountPerMonth = "Jumlah per bulan"
    dayOfMonthLabel = "Tanggal setiap bulan"
    recurringEditNote = "Perubahan berlaku untuk bulan berikutnya. Transaksi yang sudah tercatat tidak berubah."
    stopRecurring = "Hentikan transaksi berulang ini"
    stopRecurringConfirm = "Hentikan? Transaksi yang sudah tercatat tetap tersimpan, " +
        "tapi tidak akan tercatat lagi bulan depan."
    recurringStopped = "Transaksi berulang dihentikan."
    yesStop = "Ya, hentikan"
    chooseCategoryFirst = "Pilih kategorinya dulu ya."
    chooseWalletFirst = "Pilih dompetnya dulu ya."
    dayRangeError = "Tanggal harus antara 1 sampai 31."
    recurringUpdated = "Transaksi berulang diperbarui."
    disablePinLock = "Matikan Kunci PIN"
    createPin = "Buat PIN"
    currentPin = "PIN saat ini"
    newPin = "PIN baru (4 digit)"
    repeatNewPin = "Ulangi PIN baru"
    currentPinWrong = "PIN saat ini salah."
    pinMustBe4 = "PIN baru harus 4 digit."
    pinMismatch = "Ulangi PIN tidak sama."
    languageSetting = "Bahasa"
    languageSettingHint = "Bahasa tampilan aplikasi"
    appearanceSetting = "Tampilan"
    appearanceSettingHint = "Mode terang atau gelap"
    themeLight = "Terang"
    themeDark = "Gelap"
    themeSystem = "Sistem"
    themeLightHint = "Selalu terang, cerah di siang hari"
    themeDarkHint = "Selalu gelap, nyaman di malam hari"
    themeSystemHint = "Ikuti pengaturan HP"
    balanceCardTheme = "Tema Kartu"
    balanceCardThemeHint = "Gradien kartu saldo di Home dan widget"
    glassEffect = "Efek Gradient"
    glassEffectHint = "Kartu jadi gradien transparan liquid glass"
    balanceThemeIndigo = "Indigo"
    balanceThemeOcean = "Samudra"
    balanceThemeEmerald = "Zamrud"
    balanceThemeSunset = "Senja"
    balanceThemeRose = "Mawar"
    balanceThemeMidnight = "Tengah Malam"
    balanceThemeForest = "Hutan"
    balanceThemeBeach = "Pantai"
    balanceThemeSakura = "Sakura"
    balanceThemeNinja = "Ninja"
    balanceThemeCar = "Mobil"
    balanceThemeRobot = "Future Robot"
    balanceThemeCustom = "Custom Wallpaper"
    customWallpaperPick = "Pilih foto dari galeri"
    customWallpaperChange = "Ganti foto"
    customWallpaperRemove = "Hapus wallpaper"
    customWallpaperHint = "Foto tersimpan di HP ini saja, tidak ikut backup JSON. Widget tetap memakai tema gradien."
    cropWallpaperTitle = "Atur Wallpaper"
    cropWallpaperHint = "Geser foto dan cubit atau pakai slider untuk zoom. Bagian di dalam bingkai adalah yang tampil di kartu."
    cropWallpaperZoom = "Zoom"
    cropWallpaperFailed = "Foto tidak bisa dibuka, coba foto lain ya."
    reportTitle = "Laporan"
    totalAssets = "Total Aset"
    assetComposition = "Komposisi Aset"
    assetSubtitle = "Semua saldo dompet saat ini"
    assetExcludedForeign = "Dompet asing tanpa kurs manual tidak masuk total"
    walletCount = { "$it dompet" }
    walletsWord = { "dompet" }
    exportCsv = "Ekspor CSV"
    billsTitle = "Pengingat Tagihan"
    billsHint = "Tagihan bulananmu diingatkan H-1 dan hari jatuh tempo. Bayar sekali tap, langsung tercatat sebagai pengeluaran."
    billsProfileSubtitle = { if (it == 0) "Belum ada tagihan" else "$it tagihan bulanan" }
    addBill = "Tambah Tagihan"
    editBill = "Edit Tagihan"
    billName = "Nama tagihan"
    billAmount = "Nominal tagihan"
    billDueDay = "Tanggal jatuh tempo"
    billDueToday = "Hari ini"
    billDueTomorrow = "Besok"
    billDueInDays = { "$it hari lagi" }
    billOverdueDays = { "Terlambat $it hari" }
    billPaidThisMonth = "Sudah dibayar"
    billPayAndRecord = "Bayar & Catat"
    billRemindLater = "Ingatkan Nanti"
    billSnoozed = "Diingatkan lagi besok ya."
    billPaidMessage = { "Tagihan $it tercatat sebagai pengeluaran." }
    billSaved = "Tagihan tersimpan."
    billDeleted = "Tagihan dihapus."
    billNameEmpty = "Isi nama tagihannya dulu ya."
    deleteBill = "Hapus tagihan ini"
    deleteBillConfirm = "Hapus pengingat tagihan ini? Transaksi yang sudah tercatat tetap tersimpan."
    noBills = "Belum ada tagihan"
    noBillsHint = "Tambahkan listrik, internet, atau langgananmu biar tidak kelewat jatuh tempo."
    billNearest = "Tagihan terdekat"
    exportPdf = "Ekspor PDF"
    sharePdf = "Bagikan PDF"
    savePdf = "Simpan PDF"
    exportReportTitle = "Ekspor Laporan"
    exportSheetSubtitle = { "$it \u00b7 PDF A4, siap dibagikan" }
    sharePdfDesc = "Kirim lewat WhatsApp, email, dll"
    savePdfDesc = "Simpan ke folder pilihanmu"
    exportCsvDesc = "Data mentah buat spreadsheet"
    pdfReportTitle = "Laporan Keuangan UangKu"
    pdfGenerated = { "Dibuat $it" }
    pdfBalanceCol = "Saldo"
    pdfShareCol = "Porsi"
    pdfTxList = "Daftar Transaksi"
    pdfDateCol = "Tanggal"
    pdfDescCol = "Keterangan"
    pdfAmountCol = "Nominal"
    pdfFooter = "UangKu · Money tracker tanpa login · Data tersimpan lokal di HP kamu"
    pdfNoTransactions = "Tidak ada transaksi di periode ini."
    pdfPage = { "Halaman $it" }
    exportFailed = "Ekspor gagal, coba lagi ya."
    previousPeriod = "Periode sebelumnya"
    nextPeriod = "Periode berikutnya"
    periodMonth = "Bulan"
    periodQuarter = "Kuartal"
    periodYear = "Tahun"
    quarterLabel = { q, y -> "Kuartal $q $y" }
    lastMonth = "bulan lalu"
    lastQuarter = "kuartal lalu"
    lastYear = "tahun lalu"
    newThisPeriod = "Baru di periode ini"
    noDataYet = "Belum ada data"
    changeUp = { pct, prev -> "↑ $pct% dari $prev" }
    changeDown = { pct, prev -> "↓ $pct% dari $prev" }
    changeSame = { "Sama seperti $it" }
    monthShort = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    difference = "Selisih"
    cashflowPositive = "Arus kas positif"
    cashflowNegative = "Arus kas negatif"
    cashflowBalanced = "Arus kas seimbang"
    savingRate = "Saving Rate"
    ofIncome = "dari pemasukan"
    noIncomeYet = "belum ada pemasukan"
    cashflow6Months = "Arus Kas 6 Bulan"
    topSpending = "Pengeluaran Terbesar"
    showLess = "Tampilkan sedikit"
    noSpending = "Belum ada pengeluaran"
    noSpendingHint = "Pengeluaran di periode ini akan dirangkum di sini."
    insightTitle = "Insight UangKu"
    insightEmpty = "Belum ada transaksi di periode ini. Catat pemasukan dan pengeluaranmu, " +
        "nanti insight-nya muncul di sini."
    insightOverIncome = { "Pengeluaranmu $it lebih besar dari pemasukan periode ini, hati-hati ya." }
    insightSavingGood = { "Saving rate kamu $it%, di atas target sehat 20%. Pertahankan ya." }
    insightSavingLow = { "Saving rate kamu $it%, masih di bawah target sehat 20%. Sedikit lagi, kamu bisa." }
    insightSavingNegative = { "Saving rate kamu $it% periode ini. Yuk sisihkan sedikit dari pemasukan berikutnya." }
    insightNoIncome = "Belum ada pemasukan tercatat di periode ini, jadi saving rate belum bisa dihitung."
    insightTopCategory = { name, amt, pct -> "Pengeluaran terbesar kamu $name sebesar $amt ($pct%)." }
    insightTopUp = { name, pct, change, prev -> "Pengeluaran terbesar kamu $name ($pct%), naik $change% dari $prev." }
    insightTopDown = { name, pct, change, prev -> "Pengeluaran terbesar kamu $name ($pct%), turun $change% dari $prev. Bagus." }
    insightTopSame = { name, pct, prev -> "Pengeluaran terbesar kamu $name ($pct%), sama seperti $prev." }
    insightExpenseUp = { change, prev -> "Total pengeluaran naik $change% dibanding $prev." }
    insightExpenseDown = { change, prev -> "Total pengeluaran turun $change% dibanding $prev." }
    csvReportTitle = "Laporan UangKu\n"
    csvPeriod = "Periode,"
    csvIncome = "Pemasukan,"
    csvExpense = "Pengeluaran,"
    csvDifference = "Selisih,"
    csvSavingRate = "Saving Rate (%),"
    csvCategoryHeader = "Kategori Pengeluaran,Jumlah,Persen\n"
    welcomeTitle = "Selamat datang di UangKu"
    welcomeSubtitle = "Catat keuanganmu dengan tenang dan rapi, langsung dari HP ini."
    fullOffline = "Data lokal"
    noLogin = "Tanpa login"
    dataOnThisPhone = "Data di HP ini"
    getToKnow = "Kenalan dulu yuk"
    getToKnowSubtitle = "Nama dan dompet pertamamu, setelah itu langsung bisa mencatat."
    yourName = "Nama kamu"
    firstWalletName = "Nama dompet pertama"
    walletIcon = "Ikon dompet"
    initialBalanceOptional = "Saldo awal (opsional, tidak dihitung pemasukan)"
    startNow = "Mulai Sekarang"
    fillNameFirst = "Isi nama kamu dulu ya."
    dataStoredOnlyHere = "Semua data tersimpan di HP ini saja. Internet hanya untuk cek update dan kurs."
    defaultWalletName = "Dompet Utama"
    helloName = { "Halo, $it" }
    uangkuLocked = "UangKu terkunci"
    enterPin = "Masukkan PIN 4 digit untuk membuka UangKu."
    wrongPin = "PIN salah, coba lagi ya."
    editName = "Edit Nama"
    editProfile = "Edit Profil"
    chooseAvatar = "Pilih Avatar"
    avatarInitial = "Inisial"
    avatarPhoto = "Foto"
    cropAvatarTitle = "Atur Avatar"
    cropAvatarHint = "Geser foto dan cubit atau pakai slider untuk zoom. Bagian di dalam lingkaran adalah avatar kamu."
    chooseWallet = "Pilih Dompet"
    goalsTitle = "Target Tabungan"
    goalsSubtitle = "Sisihkan uang buat impianmu"
    addGoal = "Target Baru"
    editGoal = "Edit Target"
    goalName = "Nama target"
    targetAmount = "Nominal target"
    deadlineOptional = "Tenggat (opsional)"
    pickDate = "Pilih Tanggal"
    noDeadline = "Tanpa tenggat"
    savedOf = { a, b -> "$a dari $b" }
    remainingToGoal = { "Kurang $it lagi" }
    goalReached = "Target tercapai!"
    deposit = "Setor"
    withdraw = "Tarik"
    depositAmount = "Nominal"
    noGoals = "Belum ada target tabungan"
    noGoalsHint = "Bikin target pertamamu, misalnya dana darurat atau liburan."
    createFirstGoal = "Buat Target"
    etaReached = "Sudah tercapai"
    etaMonths = { "Perkiraan tercapai ±$it bulan lagi" }
    deleteGoal = "Hapus Target"
    deleteGoalConfirm = "Target ini dihapus dan semua setorannya dikembalikan ke dompet asal. Lanjut?"
    goalHistory = "Riwayat Setoran"
    goalNameEmpty = "Nama targetnya diisi dulu ya."
    withdrawExceedsSaved = "Nominal tarik melebihi yang sudah terkumpul."
    challengesTitle = "Tantangan Hemat"
    addChallenge = "Tantangan Baru"
    challengeName = "Nama tantangan (opsional)"
    challengeLimit = "Batas pengeluaran"
    weekly = "Mingguan"
    monthly = "Bulanan"
    repeatChallenge = "Ulangi otomatis"
    daysLeft = { "$it hari lagi" }
    challengeOver = "Melewati batas sebesar"
    noChallenges = "Belum ada tantangan"
    noChallengesHint = "Tantang dirimu membatasi pengeluaran kategori tertentu."
    selectCategories = "Pilih kategori"
    stopChallenge = "Hentikan Tantangan"
    scanReceipt = "Scan Struk"
    scanCamera = "Ambil Foto"
    scanGallery = "Pilih dari Galeri"
    scanning = "Membaca struk..."
    scanFailed = "Struknya belum terbaca. Coba foto lebih jelas, atau catat manual ya."
    cameraPermissionDenied = "Izin kamera dibutuhkan buat foto struk. Aktifkan izin kamera UangKu di pengaturan HP ya."
    galleryPermissionDenied = "Izin galeri dibutuhkan buat pilih foto struk. Aktifkan izin foto UangKu di pengaturan HP ya."
    scanHint = "Foto struk belanjamu, nominal totalnya kami bacakan. Kamu tetap bisa mengubahnya sebelum simpan."
    useThisAmount = "Pakai Nominal Ini"
    plusSheetTitle = "Catat Transaksi"
    plusSheetSubtitle = "Mau catat dengan cara apa?"
    plusManualTitle = "Tambah Manual"
    plusManualSubtitle = "Isi nominal, kategori, dan dompet sendiri"
    plusScanSubtitle = "Foto struk, nominalnya dibacakan otomatis"
    plusScanBadge = "CEPAT"
    plusTransferSubtitle = "Geser saldo antar dompet"
    reminderTitle = "Pengingat Harian"
    reminderSubtitle = "Ingatkan catat transaksi tiap hari"
    reminderTime = "Jam pengingat"
    reminderPermissionNeeded = "Izin notifikasi dibutuhkan buat pengingat."
    supportTitle = "Kontak Support"
    supportSubtitle = "Gabung channel Telegram kami"
    githubLabel = "GitHub"
    websiteLabel = "Website"
    checkUpdate = "Cek Update"
    checkingUpdate = "Mengecek update..."
    upToDate = "Sudah versi terbaru"
    updateAvailable = { "Update tersedia: $it" }
    downloadVersion = { "Download $it" }
    updateCheckFailed = "Gagal mengecek update. Periksa koneksi internetmu ya."
    includeCanary = "Ikut versi Canary (pre-release)"
    includeCanaryHint = "Kalau aktif, cek update ikut melihat versi Canary terbaru."
    currencyRatesTitle = "Kurs Mata Uang"
    ratesLastUpdated = { "Terakhir diperbarui $it" }
    ratesNeverUpdated = "Belum pernah diperbarui online"
    updateRatesOnline = "Perbarui Kurs Online"
    updatingRates = "Memperbarui kurs..."
    ratesUpdateFailed = "Gagal memperbarui kurs. Periksa koneksi internetmu ya."
    ratesUpdated = "Kurs berhasil diperbarui."
    rateSource = { "Sumber: $it" }
    ratesPrivacyNote = "Kurs tersimpan lokal, Total Aset tetap terhitung offline. " +
        "Yang dikirim hanya kode mata uang, bukan saldo kamu."
    fetchingRate = "Mengambil kurs online..."
    rateFetchFailed = "Kurs online gagal diambil, isi manual saja ya."
    manageWallets = "Kelola Dompet"
    manageWalletsSubtitle = "Edit dompet & mata uang"
    reviewTransactions = "Review Transaksi"
    reviewSubtitle = "Auto-detect bank & e-wallet"
    waitingReview = { "$it menunggu review" }
    importStatement = "Import Mutasi"
    imageWord = "Gambar"
    noneYet = "Belum ada"
    activeMonthly = { "$it aktif \u00b7 bulanan" }
    biometricUnlock = "Buka dengan biometrik"
    biometricNone = "Belum ada biometrik terdaftar di perangkat ini"
    biometricHint = "Sidik jari atau wajah, PIN tetap jadi cadangan"
    biometricEnrollFirst = "Daftarkan sidik jari/wajah di pengaturan sistem dulu"
    exportImport = "Ekspor / Impor"
    currencyLabel = "Mata uang"
    rateLabel = { "Kurs (Rp per 1 $it)" }
    rateAutoFilledHint = "Terisi dari kurs online; ubah kalau mau pakai kurs sendiri."
    unlockUangKu = "Buka UangKu"
    biometricPromptSubtitle = "Pakai sidik jari atau wajah"
    usePin = "Pakai PIN"
    billChannelName = "Pengingat tagihan"
    billChannelDesc = "Pengingat sebelum tagihan bulanan jatuh tempo"
    billDueTodayNotif = "jatuh tempo hari ini"
    billDueTomorrowNotif = "jatuh tempo besok"
    billNotifTitle = { a, b -> "Tagihan $a $b" }
    reminderNotifTitle = "Catat transaksi hari ini"
    reminderNotifBody = "Jangan lupa catat pemasukan dan pengeluaranmu di UangKu."
    reminderChannelName = "Pengingat harian"
    reminderChannelDesc = "Pengingat harian untuk mencatat transaksi"
    thisMonth = "bulan ini"
    detectedNotSaved = { "$it terdeteksi \u00b7 belum tersimpan" }
    autoDetectTitle = "Auto-detect transaksi"
    autoDetectHint = "Notifikasi bank & e-wallet dibaca lokal. Tidak ada yang tersimpan otomatis."
    notifAccessNotGranted = "Akses notifikasi belum diberikan."
    openNotifAccess = "Buka akses notifikasi"
    notifAccessOff = "Akses notifikasi mati \u00b7 auto-detect berhenti"
    listenerConnectedLastSeen = { a, b -> "Listener terhubung \u00b7 terakhir $a, $b" }
    listenerConnectedNone = "Listener terhubung \u00b7 belum ada notifikasi terlihat"
    listenerNotConnected = "Listener tidak terhubung \u00b7 cek akses/autostart"
    listenerDetailHint = "Kalau notifikasi sudah masuk, akses notifikasi atau autostart aplikasi ini mungkin mati."
    rescanNotifications = "Pindai ulang notifikasi"
    noReviewTx = "Belum ada yang perlu direview"
    noReviewHint = "Transaksi bank/e-wallet yang terdeteksi akan muncul di sini dulu."
    saveToWallet = "Simpan ke dompet"
    createWalletFirst = "Buat dompet dulu ya"
    savedMsg = "Tersimpan"
    ignore = "Abaikan"
    saveAll = "Simpan Semua"
    allSavedMsg = "Semua tersimpan"
    noTxInFile = "Tidak ada transaksi ditemukan di file itu"
    linesRead = { "$it baris terbaca" }
    importStatementHint = "Pilih file mutasi bank. Preview dulu, duplikat ditandai, tidak ada yang terimport sebelum kamu konfirmasi."
    readingFile = "Membaca file..."
    pickStatementFile = "Pilih File Mutasi"
    importToWalletFound = { "Import ke dompet \u00b7 $it ditemukan" }
    duplicateWord = "Duplikat"
    importCountTx = { "Import $it Transaksi" }
    currencyNameUsd = "Dolar AS"
    currencyNameSgd = "Dolar Singapura"
    currencyNameMyr = "Ringgit Malaysia"
    currencyNameJpy = "Yen Jepang"
    currencyNameAud = "Dolar Australia"
    currencyNameGbp = "Pound Inggris"
    rateWord = "kurs"
    rateNotSet = "kurs belum diisi"
    totalAcrossWallets = "Total semua dompet"
    foreignConvertHint = "mata uang asing dikonversi dengan kurs"
}

val EnStrings = AppStrings().apply {
    language = AppLanguage.EN
    locale = Locale.US
    cancel = "Cancel"
    save = "Save"
    delete = "Delete"
    close = "Close"
    back = "Back"
    yesDelete = "Yes, delete"
    income = "Income"
    expense = "Expenses"
    transfer = "Transfer"
    budget = "Budget"
    profile = "Profile"
    home = "Home"
    transactions = "Transactions"
    category = "Category"
    wallet = "Wallet"
    descriptionOptional = "Description (optional)"
    others = "Others"
    today = "Today"
    yesterday = "Yesterday"
    addTransaction = "Add Transaction"
    select = "Select"
    show = "Show"
    hide = "Hide"
    edit = "Edit"
    add = "Add"
    greetingMorning = "Good morning"
    greetingAfternoon = "Good afternoon"
    greetingEvening = "Good evening"
    greetingNight = "Good night"
    totalBalance = "Total Balance"
    showBalance = "Show balance"
    hideBalanceCd = "Hide balance"
    cashflowHidden = "This month's cash flow is hidden"
    netThisMonth = { "$it this month" }
    netNegativeThisMonth = { "$it this month" }
    myWallets = "My Wallets"
    addPlus = "Add"
    noWallets = "No wallets yet"
    addFirstWallet = "Add your first wallet."
    addWalletPlus = "Add Wallet"
    balance = "Balance"
    spendingOf = { "Spending in $it" }
    noSpendingThisMonth = "No spending this month yet"
    firstNoteHere = "Your first record will show up here."
    recordExpense = "Record Expense"
    totalOut = "Total Spent"
    reportCardTitle = "Financial Report"
    reportCardSubtitle = "Cash flow, saving rate, and insights this month."
    latestTransactions = "Latest Transactions"
    seeAll = "See All"
    noTransactions = "No transactions yet"
    startRecording = "Start tracking your money."
    recordTransactionPlus = "Record Transaction"
    addWallet = "Add Wallet"
    editWallet = "Edit Wallet"
    walletName = "Wallet name"
    initialBalanceNotIncome = "Initial balance (not counted as income)"
    deleteWallet = "Delete wallet"
    deleteWalletConfirm = "Delete this wallet? A wallet that already has transactions cannot be deleted, " +
        "and its recurring transactions will be deleted too."
    walletHasTransactions = "This wallet already has transactions, so it cannot be deleted."
    walletNameEmpty = "Wallet name cannot be empty."
    budgetLimitOf = { "Spending limit for $it" }
    monthlyBudget = "Monthly Budget"
    setPlus = "Set"
    change = "Change"
    noMonthlyBudget = "No monthly budget yet"
    setMonthlyBudgetHint = "Set this month's spending limit to stay in control."
    setBudget = "Set Budget"
    used = "used"
    usedLabel = "Spent"
    budgetLimit = "Budget limit"
    overBudget = "Over budget"
    remainingBudget = "Remaining budget"
    budgetByCategory = "Budget by Category"
    noCategoryBudget = "No category budgets yet"
    categoryBudgetExample = "For example, cap Food & Dining per month."
    addCategoryBudgetPlus = "Add Category Budget"
    spentOfLimit = { spent, limit -> "$spent of $limit" }
    overBudgetBy = { "Over budget by $it" }
    almostOutRemaining = { "Almost out, $it left" }
    remainingThisMonth = { "$it left this month" }
    chooseCategory = "Choose Category"
    allCategoriesHaveBudget = "All expense categories already have a budget."
    budgetForCategory = { "$it Budget" }
    limitPerMonth = "Limit per month"
    clearBudgetHint = "Clear it or enter 0 and save to remove this budget."
    overBudgetWarning = { "Already over budget by $it." }
    almostBudgetWarning = { "Almost at the budget, $it left." }
    safeBudgetInfo = { "Still safe, $it left for this month." }
    transactionsShown = { "$it transactions shown" }
    searchTransactions = "Search transactions"
    filterType = "Type"
    filterDate = "Date"
    all = "All"
    newest = "Newest"
    oldest = "Oldest"
    allMonths = "All Months"
    allCategories = "All Categories"
    noTransactionsFound = "No transactions"
    adjustFilterHint = "Try changing the filters, or record a new transaction with the + button."
    csvHeader = "Date,Type,Category,Wallet,To Wallet,Description,Amount\n"
    transactionNumber = { "Transaction #${it}" }
    addTransactionPlus = "Add Transaction"
    saveAmount = { "Save $it" }
    completeAllTransactions = "Please complete the amount, category, and wallet for every transaction."
    editTransaction = "Edit Transaction"
    transactionNotFound = "Transaction not found"
    maybeDeleted = "It may have been deleted."
    deleteTransaction = "Delete Transaction"
    deleteTransactionConfirm = "Delete this transaction?"
    saveChanges = "Save Changes"
    completeTransaction = "Please complete the amount, category, and wallet."
    expenseAmount = "Expense Amount"
    incomeAmount = "Income Amount"
    amount = "Amount"
    calculator = "Calculator"
    searchCategory = "Search categories"
    noMatchingCategory = "No matching category."
    newCategoryPlus = "New Category"
    newCategoryShort = "New"
    recurringMonthly = "Repeats every month"
    recurringMonthlyHint = "Recorded automatically next month. Manage it in Profile."
    newIncomeCategory = "New Income Category"
    newExpenseCategory = "New Expense Category"
    categoryName = "Category name"
    categoryNameEmpty = "Category name cannot be empty."
    calculatorExample = "Example: 25000+15000×2"
    invalidCalculation = "Invalid calculation."
    use = "Use"
    editTransfer = "Edit Transfer"
    needTwoWallets = "You need at least 2 wallets"
    addAnotherWalletHint = "Add another wallet on the Home page first."
    fromWallet = "From wallet"
    toWallet = "To wallet"
    transferNote = "A transfer does not change your total balance and is not counted as income or expense."
    deleteTransferConfirm = "Delete this transfer?"
    saveTransfer = "Save Transfer"
    fillAmountFirst = "Please enter the amount first."
    chooseWallets = "Choose the source and destination wallets."
    walletsMustDiffer = "Source and destination wallets must be different."
    transferTo = { "to $it" }
    profileTitle = "Profile"
    dataStoredLocally = "Data is stored locally on this phone"
    walletsLabel = "Wallets"
    recurringLabel = "Recurring"
    reportMenuSubtitle = "Cash flow, saving rate, and top spending."
    manageCategories = "Manage Categories"
    categoriesSummary = { total, hidden -> "$total categories · $hidden hidden" }
    userNameSection = "User Name"
    nameLabel = "Name"
    nameSaved = "Name saved."
    recurringTransactions = "Recurring Transactions"
    recurringSectionHint = "Transactions recorded automatically every month. Tap to edit or stop them."
    noRecurring = "No recurring transactions yet"
    noRecurringHint = "Tap \"Add Recurring Transaction\" for salary, subscriptions, and more."
    displayGroup = "Display"
    walletGroup = "Wallet"
    helpGroup = "Help"
    privacySecurity = "Privacy & Security"
    hideBalanceSetting = "Hide balance"
    hideBalanceSettingHint = "Balance stays hidden until you show it again."
    pinLock = "PIN Lock"
    pinLockHint = "Ask for a 4-digit PIN when the app opens."
    pinActive = "PIN is active."
    changePin = "Change PIN"
    backupData = "Data Backup"
    backupSubtitle = "Export or import a JSON file"
    backupDescription = "Save a copy of your data as a JSON file, or restore from a UangKu backup file. " +
        "The backup includes wallets, transactions, budgets, and recurring transactions. " +
        "Restoring a backup replaces all current data; a damaged file " +
        "is rejected without changing your data."
    export = "Export"
    import = "Import"
    aboutUangKu = "About UangKu"
    aboutDescription = "A personal finance tracker with no login. All your data stays " +
        "local on this phone; the internet is only used to check for updates and exchange rates."
    deleteAllData = "Delete All Data"
    backupSaved = "Backup saved."
    backupSaveFailed = "Failed to save backup."
    emptyFile = "Empty file"
    backupRestored = "Backup restored successfully."
    backupRestoreFailed = { "Failed to restore backup: $it" }
    dataUnchanged = "Your current data is unchanged."
    pinLockDisabled = "PIN lock turned off."
    pinChanged = "PIN changed successfully."
    pinLockEnabled = "PIN lock is active."
    deleteAllDataConfirmTitle = "Delete all data?"
    deleteAllDataConfirmBody = "All wallets, transactions, budgets, and settings will be permanently deleted from this phone. " +
        "Export a backup first if you still need it."
    yesDeleteAll = "Yes, delete all"
    hiddenCategoryNote = "Hidden categories do not appear when recording a transaction."
    expenseCategoryPlus = "Expense Category"
    incomeCategoryPlus = "Income Category"
    recurringRowSubtitle = { day, wallet -> "Every day $day · $wallet" }
    everyDayOfMonth = { day -> "Day $day of every month" }
    perMonth = "per month"
    addRecurring = "Add Recurring Transaction"
    recurringAddNote = "This month's transaction is recorded right away on the chosen day, then recorded automatically every month."
    recurringAdded = "Recurring transaction added."
    editRecurring = "Edit Recurring Transaction"
    amountPerMonth = "Amount per month"
    dayOfMonthLabel = "Day of month"
    recurringEditNote = "Changes apply from next month. Already recorded transactions do not change."
    stopRecurring = "Stop this recurring transaction"
    stopRecurringConfirm = "Stop it? Already recorded transactions stay saved, " +
        "but it will not be recorded again next month."
    recurringStopped = "Recurring transaction stopped."
    yesStop = "Yes, stop it"
    chooseCategoryFirst = "Please choose a category first."
    chooseWalletFirst = "Please choose a wallet first."
    dayRangeError = "Day must be between 1 and 31."
    recurringUpdated = "Recurring transaction updated."
    disablePinLock = "Turn Off PIN Lock"
    createPin = "Create PIN"
    currentPin = "Current PIN"
    newPin = "New PIN (4 digits)"
    repeatNewPin = "Repeat new PIN"
    currentPinWrong = "Current PIN is wrong."
    pinMustBe4 = "New PIN must be 4 digits."
    pinMismatch = "Repeated PIN does not match."
    languageSetting = "Language"
    languageSettingHint = "App display language"
    appearanceSetting = "Appearance"
    appearanceSettingHint = "Light or dark mode"
    themeLight = "Light"
    themeDark = "Dark"
    themeSystem = "System"
    themeLightHint = "Always light, bright in daytime"
    themeDarkHint = "Always dark, easy at night"
    themeSystemHint = "Follow your phone setting"
    balanceCardTheme = "Card Theme"
    balanceCardThemeHint = "Gradient of the balance card on Home and the widget"
    glassEffect = "Gradient Effect"
    glassEffectHint = "Cards become translucent liquid-glass gradients"
    balanceThemeIndigo = "Indigo"
    balanceThemeOcean = "Ocean"
    balanceThemeEmerald = "Emerald"
    balanceThemeSunset = "Sunset"
    balanceThemeRose = "Rose"
    balanceThemeMidnight = "Midnight"
    balanceThemeForest = "Forest"
    balanceThemeBeach = "Beach"
    balanceThemeSakura = "Sakura"
    balanceThemeNinja = "Ninja"
    balanceThemeCar = "Car"
    balanceThemeRobot = "Future Robot"
    balanceThemeCustom = "Custom Wallpaper"
    customWallpaperPick = "Pick a photo from gallery"
    customWallpaperChange = "Change photo"
    customWallpaperRemove = "Remove wallpaper"
    customWallpaperHint = "The photo stays on this phone only and is not included in the JSON backup. The widget keeps the gradient theme."
    cropWallpaperTitle = "Adjust Wallpaper"
    cropWallpaperHint = "Drag the photo and pinch or use the slider to zoom. What is inside the frame is what shows on the card."
    cropWallpaperZoom = "Zoom"
    cropWallpaperFailed = "That photo could not be opened, try another one."
    reportTitle = "Report"
    totalAssets = "Total Assets"
    assetComposition = "Asset Composition"
    assetSubtitle = "All wallet balances right now"
    assetExcludedForeign = "Foreign wallets without a manual rate are excluded from the total"
    walletCount = { if (it == 1) "1 wallet" else "$it wallets" }
    walletsWord = { if (it == 1) "wallet" else "wallets" }
    exportCsv = "Export CSV"
    billsTitle = "Bill Reminders"
    billsHint = "Monthly bills are reminded the day before and on the due date. Pay in one tap and it is recorded as an expense."
    billsProfileSubtitle = { if (it == 0) "No bills yet" else if (it == 1) "1 monthly bill" else "$it monthly bills" }
    addBill = "Add Bill"
    editBill = "Edit Bill"
    billName = "Bill name"
    billAmount = "Bill amount"
    billDueDay = "Due day"
    billDueToday = "Today"
    billDueTomorrow = "Tomorrow"
    billDueInDays = { "In $it days" }
    billOverdueDays = { "$it days overdue" }
    billPaidThisMonth = "Paid"
    billPayAndRecord = "Pay & Record"
    billRemindLater = "Remind Later"
    billSnoozed = "We'll remind you again tomorrow."
    billPaidMessage = { "Bill $it recorded as an expense." }
    billSaved = "Bill saved."
    billDeleted = "Bill deleted."
    billNameEmpty = "Please fill in the bill name first."
    deleteBill = "Delete this bill"
    deleteBillConfirm = "Delete this bill reminder? Already recorded transactions stay saved."
    noBills = "No bills yet"
    noBillsHint = "Add electricity, internet, or subscriptions so you never miss a due date."
    billNearest = "Nearest bill"
    exportPdf = "Export PDF"
    sharePdf = "Share PDF"
    savePdf = "Save PDF"
    exportReportTitle = "Export Report"
    exportSheetSubtitle = { "$it \u00b7 A4 PDF, ready to share" }
    sharePdfDesc = "Send via WhatsApp, email, and more"
    savePdfDesc = "Save to a folder you choose"
    exportCsvDesc = "Raw data for spreadsheets"
    pdfReportTitle = "UangKu Financial Report"
    pdfGenerated = { "Generated $it" }
    pdfBalanceCol = "Balance"
    pdfShareCol = "Share"
    pdfTxList = "Transactions"
    pdfDateCol = "Date"
    pdfDescCol = "Description"
    pdfAmountCol = "Amount"
    pdfFooter = "UangKu · Money tracker, no login · Data stays on your phone"
    pdfNoTransactions = "No transactions in this period."
    pdfPage = { "Page $it" }
    exportFailed = "Export failed, please try again."
    previousPeriod = "Previous period"
    nextPeriod = "Next period"
    periodMonth = "Month"
    periodQuarter = "Quarter"
    periodYear = "Year"
    quarterLabel = { q, y -> "Quarter $q $y" }
    lastMonth = "last month"
    lastQuarter = "last quarter"
    lastYear = "last year"
    newThisPeriod = "New this period"
    noDataYet = "No data yet"
    changeUp = { pct, prev -> "↑ $pct% vs $prev" }
    changeDown = { pct, prev -> "↓ $pct% vs $prev" }
    changeSame = { "Same as $it" }
    monthShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    difference = "Difference"
    cashflowPositive = "Positive cash flow"
    cashflowNegative = "Negative cash flow"
    cashflowBalanced = "Balanced cash flow"
    savingRate = "Saving Rate"
    ofIncome = "of income"
    noIncomeYet = "no income yet"
    cashflow6Months = "6-Month Cash Flow"
    topSpending = "Top Spending"
    showLess = "Show less"
    noSpending = "No spending yet"
    noSpendingHint = "Spending in this period will be summarized here."
    insightTitle = "UangKu Insight"
    insightEmpty = "No transactions in this period yet. Record your income and expenses, " +
        "and insights will appear here."
    insightOverIncome = { "Your spending is $it more than your income this period, be careful." }
    insightSavingGood = { "Your saving rate is $it%, above the healthy 20% target. Keep it up." }
    insightSavingLow = { "Your saving rate is $it%, still below the healthy 20% target. Almost there, you can do it." }
    insightSavingNegative = { "Your saving rate is $it% this period. Set a little aside from your next income." }
    insightNoIncome = "No income recorded this period, so the saving rate cannot be calculated yet."
    insightTopCategory = { name, amt, pct -> "Your biggest spending is $name at $amt ($pct%)." }
    insightTopUp = { name, pct, change, prev -> "Your biggest spending is $name ($pct%), up $change% vs $prev." }
    insightTopDown = { name, pct, change, prev -> "Your biggest spending is $name ($pct%), down $change% vs $prev. Nice." }
    insightTopSame = { name, pct, prev -> "Your biggest spending is $name ($pct%), same as $prev." }
    insightExpenseUp = { change, prev -> "Total spending is up $change% vs $prev." }
    insightExpenseDown = { change, prev -> "Total spending is down $change% vs $prev." }
    csvReportTitle = "UangKu Report\n"
    csvPeriod = "Period,"
    csvIncome = "Income,"
    csvExpense = "Expenses,"
    csvDifference = "Difference,"
    csvSavingRate = "Saving Rate (%),"
    csvCategoryHeader = "Expense Category,Amount,Percent\n"
    welcomeTitle = "Welcome to UangKu"
    welcomeSubtitle = "Track your money calmly and neatly, right from this phone."
    fullOffline = "Local data"
    noLogin = "No login"
    dataOnThisPhone = "Data on this phone"
    getToKnow = "Let's get to know you"
    getToKnowSubtitle = "Your name and first wallet, then you can start recording."
    yourName = "Your name"
    firstWalletName = "First wallet name"
    walletIcon = "Wallet icon"
    initialBalanceOptional = "Initial balance (optional, not counted as income)"
    startNow = "Get Started"
    fillNameFirst = "Please enter your name first."
    dataStoredOnlyHere = "All data stays on this phone. The internet is only for update and rate checks."
    defaultWalletName = "Main Wallet"
    helloName = { "Hello, $it" }
    uangkuLocked = "UangKu is locked"
    enterPin = "Enter your 4-digit PIN to open UangKu."
    wrongPin = "Wrong PIN, please try again."
    editName = "Edit Name"
    editProfile = "Edit Profile"
    chooseAvatar = "Choose Avatar"
    avatarInitial = "Initial"
    avatarPhoto = "Photo"
    cropAvatarTitle = "Adjust Avatar"
    cropAvatarHint = "Drag the photo and pinch or use the slider to zoom. What is inside the circle is your avatar."
    chooseWallet = "Choose Wallet"
    goalsTitle = "Savings Goals"
    goalsSubtitle = "Set money aside for your dreams"
    addGoal = "New Goal"
    editGoal = "Edit Goal"
    goalName = "Goal name"
    targetAmount = "Target amount"
    deadlineOptional = "Deadline (optional)"
    pickDate = "Pick a Date"
    noDeadline = "No deadline"
    savedOf = { a, b -> "$a of $b" }
    remainingToGoal = { "$it to go" }
    goalReached = "Goal reached!"
    deposit = "Deposit"
    withdraw = "Withdraw"
    depositAmount = "Amount"
    noGoals = "No savings goals yet"
    noGoalsHint = "Create your first goal, like an emergency fund or a trip."
    createFirstGoal = "Create Goal"
    etaReached = "Already reached"
    etaMonths = { "Estimated ±$it months to go" }
    deleteGoal = "Delete Goal"
    deleteGoalConfirm = "This goal will be deleted and all deposits returned to their wallets. Continue?"
    goalHistory = "Deposit History"
    goalNameEmpty = "Please fill in the goal name first."
    withdrawExceedsSaved = "Withdrawal exceeds the amount saved."
    challengesTitle = "Spending Challenges"
    addChallenge = "New Challenge"
    challengeName = "Challenge name (optional)"
    challengeLimit = "Spending limit"
    weekly = "Weekly"
    monthly = "Monthly"
    repeatChallenge = "Repeat automatically"
    daysLeft = { "$it days left" }
    challengeOver = "Over the limit by"
    noChallenges = "No challenges yet"
    noChallengesHint = "Challenge yourself to limit spending in certain categories."
    selectCategories = "Select categories"
    stopChallenge = "Stop Challenge"
    scanReceipt = "Scan Receipt"
    scanCamera = "Take Photo"
    scanGallery = "Choose from Gallery"
    scanning = "Reading receipt..."
    scanFailed = "Couldn't read that receipt. Try a clearer photo, or record it manually."
    cameraPermissionDenied = "Camera permission is needed to photograph a receipt. Please allow camera access for UangKu in your phone settings."
    galleryPermissionDenied = "Gallery permission is needed to pick a receipt photo. Please allow photo access for UangKu in your phone settings."
    scanHint = "Snap your receipt and we'll read the total. You can still edit it before saving."
    useThisAmount = "Use This Amount"
    plusSheetTitle = "Record Transaction"
    plusSheetSubtitle = "How would you like to record it?"
    plusManualTitle = "Add Manually"
    plusManualSubtitle = "Enter the amount, category, and wallet yourself"
    plusScanSubtitle = "Snap a receipt, the amount is read automatically"
    plusScanBadge = "FAST"
    plusTransferSubtitle = "Move balance between wallets"
    reminderTitle = "Daily Reminder"
    reminderSubtitle = "Remind me to record transactions daily"
    reminderTime = "Reminder time"
    reminderPermissionNeeded = "Notification permission is needed for reminders."
    supportTitle = "Contact Support"
    supportSubtitle = "Join our Telegram channel"
    githubLabel = "GitHub"
    websiteLabel = "Website"
    checkUpdate = "Check for Updates"
    checkingUpdate = "Checking for updates..."
    upToDate = "You're up to date"
    updateAvailable = { "Update available: $it" }
    downloadVersion = { "Download $it" }
    updateCheckFailed = "Couldn't check for updates. Please check your internet connection."
    includeCanary = "Include Canary versions (pre-release)"
    includeCanaryHint = "When on, update checks also look at the newest Canary release."
    currencyRatesTitle = "Exchange Rates"
    ratesLastUpdated = { "Last updated $it" }
    ratesNeverUpdated = "Never updated online yet"
    updateRatesOnline = "Update Rates Online"
    updatingRates = "Updating rates..."
    ratesUpdateFailed = "Couldn't update rates. Please check your internet connection."
    ratesUpdated = "Rates updated."
    rateSource = { "Source: $it" }
    ratesPrivacyNote = "Rates are stored locally, so Total Assets still works offline. " +
        "Only currency codes are sent, never your balances."
    fetchingRate = "Fetching the online rate..."
    rateFetchFailed = "Couldn't fetch the online rate; you can enter it manually."
    manageWallets = "Manage Wallets"
    manageWalletsSubtitle = "Edit wallet & currency"
    reviewTransactions = "Review Transactions"
    reviewSubtitle = "Auto-detect bank & e-wallet"
    waitingReview = { "$it waiting for review" }
    importStatement = "Import Statement"
    imageWord = "Image"
    noneYet = "None yet"
    activeMonthly = { "$it active \u00b7 monthly" }
    biometricUnlock = "Biometric unlock"
    biometricNone = "No biometric enrolled on this device"
    biometricHint = "Fingerprint or face, PIN stays as fallback"
    biometricEnrollFirst = "Enroll fingerprint/face in system settings first"
    exportImport = "Export / Import"
    currencyLabel = "Currency"
    rateLabel = { "Rate (IDR per 1 $it)" }
    rateAutoFilledHint = "Filled from the online rate; edit it to use your own."
    unlockUangKu = "Unlock UangKu"
    biometricPromptSubtitle = "Use fingerprint or face"
    usePin = "Use PIN"
    billChannelName = "Bill reminders"
    billChannelDesc = "Reminders before monthly bills are due"
    billDueTodayNotif = "due today"
    billDueTomorrowNotif = "due tomorrow"
    billNotifTitle = { a, b -> "Bill $a $b" }
    reminderNotifTitle = "Record today's transactions"
    reminderNotifBody = "Don't forget to record your income and expenses in UangKu."
    reminderChannelName = "Daily reminder"
    reminderChannelDesc = "Daily reminder to record transactions"
    thisMonth = "this month"
    detectedNotSaved = { "$it detected \u00b7 not saved yet" }
    autoDetectTitle = "Auto-detect transactions"
    autoDetectHint = "Bank & e-wallet notifications, parsed on-device. Nothing auto-saves."
    notifAccessNotGranted = "Notification access is not granted yet."
    openNotifAccess = "Open notification access"
    notifAccessOff = "Notification access off \u00b7 auto-detect paused"
    listenerConnectedLastSeen = { a, b -> "Listener connected \u00b7 last seen $a, $b" }
    listenerConnectedNone = "Listener connected \u00b7 no notification seen yet"
    listenerNotConnected = "Listener not connected \u00b7 check access/autostart"
    listenerDetailHint = "If a notification already arrived, notification access or autostart may be off for this app."
    rescanNotifications = "Rescan notifications"
    noReviewTx = "No transactions to review"
    noReviewHint = "Detected bank/e-wallet transactions will appear here first."
    saveToWallet = "Save to wallet"
    createWalletFirst = "Create a wallet first"
    savedMsg = "Saved"
    ignore = "Ignore"
    saveAll = "Save All"
    allSavedMsg = "All saved"
    noTxInFile = "No transactions found in that file"
    linesRead = { "$it lines read" }
    importStatementHint = "Pick a bank statement file. Preview first, duplicates are flagged, nothing imports until you confirm."
    readingFile = "Reading file..."
    pickStatementFile = "Pick Statement File"
    importToWalletFound = { "Import to wallet \u00b7 $it found" }
    duplicateWord = "Duplicate"
    importCountTx = { "Import $it Transactions" }
    currencyNameUsd = "US Dollar"
    currencyNameSgd = "Singapore Dollar"
    currencyNameMyr = "Malaysian Ringgit"
    currencyNameJpy = "Japanese Yen"
    currencyNameAud = "Australian Dollar"
    currencyNameGbp = "British Pound"
    rateWord = "rate"
    rateNotSet = "rate not set"
    totalAcrossWallets = "Total across wallets"
    foreignConvertHint = "foreign currency converted at its rate"
}

val LocalStrings = compositionLocalOf { IdStrings }

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ID -> IdStrings
    AppLanguage.EN -> EnStrings
    AppLanguage.JA -> JaStrings
    AppLanguage.ZH -> ZhStrings
    AppLanguage.AR -> ArStrings
    AppLanguage.PT -> PtStrings
    AppLanguage.ES -> EsStrings
    AppLanguage.JV -> JvStrings
}
