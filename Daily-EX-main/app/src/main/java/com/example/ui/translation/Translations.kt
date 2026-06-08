package com.example.ui.translation

object Translations {
    private val dictionary = mapOf(
        "app_name" to mapOf(
            "en" to "DET",
            "mr" to "DET",
            "hi" to "DET"
        ),
        "developed_by" to mapOf(
            "en" to "Developed by Kiran Sabale (E Web Studio)",
            "mr" to "किरण साबळे (E Web Studio) द्वारे विकसित",
            "hi" to "किरण साबले (E Web Studio) द्वारा विकसित"
        ),
        "today" to mapOf(
            "en" to "Today",
            "mr" to "आजचा खर्च",
            "hi" to "आज का खर्च"
        ),
        "weekly" to mapOf(
            "en" to "Weekly",
            "mr" to "साप्ताहिक खर्च",
            "hi" to "साप्ताहिक खर्च"
        ),
        "monthly" to mapOf(
            "en" to "Monthly",
            "mr" to "मासिक खर्च",
            "hi" to "मासिक खर्च"
        ),
        "yearly" to mapOf(
            "en" to "Yearly",
            "mr" to "वार्षिक खर्च",
            "hi" to "वार्षिक खर्च"
        ),
        "total" to mapOf(
            "en" to "Total Expense",
            "mr" to "एकूण खर्च",
            "hi" to "कुल खर्च"
        ),
        "records" to mapOf(
            "en" to "Total Records",
            "mr" to "एकूण नोंदी",
            "hi" to "कुल रिकॉर्ड"
        ),
        "budget_status" to mapOf(
            "en" to "Budget Status",
            "mr" to "बजेट स्थिती",
            "hi" to "बजट स्थिति"
        ),
        "last_sync" to mapOf(
            "en" to "Last Sync",
            "mr" to "शेवटचेSync",
            "hi" to "अंतिम सिंक"
        ),
        "add_expense" to mapOf(
            "en" to "Add Expense",
            "mr" to "खर्च जोडा",
            "hi" to "खर्च जोड़ें"
        ),
        "edit_expense" to mapOf(
            "en" to "Edit Expense",
            "mr" to "खर्च संपादित करा",
            "hi" to "खर्च संपादित करें"
        ),
        "amount" to mapOf(
            "en" to "Amount (₹)",
            "mr" to "रक्कम (₹)",
            "hi" to "राशि (₹)"
        ),
        "category" to mapOf(
            "en" to "Category",
            "mr" to "वर्ग",
            "hi" to "श्रेणी"
        ),
        "description" to mapOf(
            "en" to "Description",
            "mr" to "वर्णन",
            "hi" to "विवरण"
        ),
        "paid_to" to mapOf(
            "en" to "Paid To (Person/Shop)",
            "mr" to "कोणाला दिले? (व्यक्ती/दुकान)",
            "hi" to "किसे भुगतान किया? (व्यक्ति/दुकान)"
        ),
        "date" to mapOf(
            "en" to "Date",
            "mr" to "दिनांक",
            "hi" to "दिनांक"
        ),
        "time" to mapOf(
            "en" to "Time",
            "mr" to "वेळ",
            "hi" to "समय"
        ),
        "payment_method" to mapOf(
            "en" to "Payment Method",
            "mr" to "देय पद्धती",
            "hi" to "भुगतान विधि"
        ),
        "notes" to mapOf(
            "en" to "Notes",
            "mr" to "नोंदणी / टीप",
            "hi" to "टिप्पणी / नोट्स"
        ),
        "save" to mapOf(
            "en" to "Save",
            "mr" to "जतन करा",
            "hi" to "सहेजें"
        ),
        "cancel" to mapOf(
            "en" to "Cancel",
            "mr" to "रद्द करा",
            "hi" to "रद्द करें"
        ),
        "settings" to mapOf(
            "en" to "Settings",
            "mr" to "सेटिंग्ज",
            "hi" to "सेटिंग्स"
        ),
        "history" to mapOf(
            "en" to "History",
            "mr" to "इतिहास",
            "hi" to "इतिहास"
        ),
        "analytics" to mapOf(
            "en" to "Analytics",
            "mr" to "विश्लेषण",
            "hi" to "विश्लेषण"
        ),
        "search_placeholder" to mapOf(
            "en" to "Search expenses, paid to...",
            "mr" to "खर्च, व्यक्ती शोधा...",
            "hi" to "खर्च, व्यक्ति खोजें..."
        ),
        "filter" to mapOf(
            "en" to "Filter",
            "mr" to "फिल्टर",
            "hi" to "फिल्टर"
        ),
        "all" to mapOf(
            "en" to "All",
            "mr" to "सर्व",
            "hi" to "सभी"
        ),
        "monthly_budget" to mapOf(
            "en" to "Monthly Budget Settings",
            "mr" to "मासिक बजेट सेट करा",
            "hi" to "मासिक बजट सेट करें"
        ),
        "budget_limit" to mapOf(
            "en" to "Monthly Budget (₹)",
            "mr" to "मासिक बजेट (₹)",
            "hi" to "मासिक बजट (₹)"
        ),
        "language" to mapOf(
            "en" to "Language",
            "mr" to "भाषा",
            "hi" to "भाषा"
        ),
        "theme" to mapOf(
            "en" to "Theme",
            "mr" to "थीम",
            "hi" to "थीम"
        ),
        "backup_now" to mapOf(
            "en" to "Backup Now",
            "mr" to "बॅकअप घ्या",
            "hi" to "बैकअप लें"
        ),
        "sync_now" to mapOf(
            "en" to "Sync Now",
            "mr" to "सिंक करा",
            "hi" to "अभी सिंक करें"
        ),
        "export_pdf" to mapOf(
            "en" to "Export PDF",
            "mr" to "PDF डाउनलोड करा",
            "hi" to "PDF डाउनलोड करें"
        ),
        "export_excel" to mapOf(
            "en" to "Export Excel (CSV)",
            "mr" to "Excel मध्ये एक्सपोर्ट",
            "hi" to "Excel एक्सपोर्ट"
        ),
        "logout" to mapOf(
            "en" to "Logout",
            "mr" to "लॉगआउट करा",
            "hi" to "लॉगआउट करें"
        ),
        "about_app" to mapOf(
            "en" to "About App",
            "mr" to "ॲप बद्दल",
            "hi" to "ऐप के बारे में"
        ),
        "about_text" to mapOf(
            "en" to "Daily Expense Tracker is a secure offline-first application created to help you manage your personal finances with ease. Connects cleanly to your own Google Drive and auto-saves spreadsheets.",
            "mr" to "दैनिक खर्च ट्रॅकर हे आपले बजेट आणि दैनंदिन खर्च सोप्या पद्धतीने व्यवस्थापित करण्यात मदत करणारे एक सुरक्षित ॲप आहे. डेटा थेट आपल्या गुगल शीट मध्ये सेव्ह होतो.",
            "hi" to "दैनिक खर्च ट्रैकर आपके बजट और दैनिक खर्चों को प्रबंधित करने में आपकी सहायता करने के लिए एक सुरक्षित ऐप है।"
        ),
        "secure_pin" to mapOf(
            "en" to "PIN & Biometric Lock",
            "mr" to "पिन आणि बायोमेट्रिक लॉक",
            "hi" to "पिन और बायोमेट्रिक लॉक"
        ),
        "pin_enable" to mapOf(
            "en" to "Enable PIN Lock",
            "mr" to "पिन लॉक चालू करा",
            "hi" to "पिन लॉक दर्ज करें"
        ),
        "set_pin_code" to mapOf(
            "en" to "Set 4-Digit PIN",
            "mr" to "४ अंकी पिन सेट करा",
            "hi" to "४ अंकीय पिन सेट करें"
        ),
        "login_google" to mapOf(
            "en" to "Sign In with Google",
            "mr" to "गुगलने लॉगिन करा",
            "hi" to "गूगल से लॉगिन करें"
        ),
        "guest_mode" to mapOf(
            "en" to "Use Offline Mode",
            "mr" to "ऑफलाईन वापर करा",
            "hi" to "ऑफलाइन उपयोग करें"
        ),
        "google_signed_in" to mapOf(
            "en" to "Logged in as",
            "mr" to "लॉगिन खाते",
            "hi" to "लॉगिन खाता"
        ),
        "reports" to mapOf(
            "en" to "Generate Reports",
            "mr" to "अहवाल तयार करा",
            "hi" to "रिपोर्ट बनाएं"
        ),
        "date_range" to mapOf(
            "en" to "Custom Date Range",
            "mr" to "कालावधी निवडा",
            "hi" to "तिथि सीमा चुनें"
        ),
        "start_date" to mapOf(
            "en" to "Start Date",
            "mr" to "सुरुवात दिनांक",
            "hi" to "प्रारंभ तिथि"
        ),
        "end_date" to mapOf(
            "en" to "End Date",
            "mr" to "शेवट दिनांक",
            "hi" to "अंतिम तिथि"
        ),
        "today_only" to mapOf(
            "en" to "Daily Report",
            "mr" to "दैनिक अहवाल",
            "hi" to "दैनिक रिपोर्ट"
        ),
        "this_month" to mapOf(
            "en" to "Monthly Report",
            "mr" to "मासिक अहवाल",
            "hi" to "मासिक रिपोर्ट"
        ),
        "this_year" to mapOf(
            "en" to "Yearly Report",
            "mr" to "वार्षिक अहवाल",
            "hi" to "वार्षिक रिपोर्ट"
        ),
        "category_wise" to mapOf(
            "en" to "Category Wise Report",
            "mr" to "वर्गनिहाय अहवाल",
            "hi" to "श्रेणीवार रिपोर्ट"
        ),
        "custom_category_add" to mapOf(
            "en" to "Add Category",
            "mr" to "नवीन वर्ग तयार करा",
            "hi" to "नई श्रेणी जोड़ें"
        ),
        "custom_category_field" to mapOf(
            "en" to "Category Name",
            "mr" to "वर्गाचे नाव",
            "hi" to "श्रेणी का नाम"
        ),
        "custom_category_add_btn" to mapOf(
            "en" to "Add",
            "mr" to "जोडा",
            "hi" to "जोड़ें"
        ),
        "no_expenses" to mapOf(
            "en" to "No expenses added yet matching filters.",
            "mr" to "अद्याप कोणताही खर्च जोडलेला नाही.",
            "hi" to "अभी तक कोई खर्च नहीं जोड़ा गया है।"
        ),
        "budget_alert_title" to mapOf(
            "en" to "Budget Alert!",
            "mr" to "बजेट मर्यादा चेतावणी!",
            "hi" to "बजट अलर्ट!"
        ),
        "budget_alert_text" to mapOf(
            "en" to "You have exceeded your set monthly budget!",
            "mr" to "तुम्ही तुमच्या ठरवलेल्या मासिक बजेट मर्यादा ओलांडली आहे!",
            "hi" to "आप अपने निर्धारित मासिक बजट से अधिक खर्च कर चुके हैं!"
        )
    )

    fun translate(key: String, lang: String): String {
        return dictionary[key]?.get(lang) ?: dictionary[key]?.get("en") ?: key
    }
}
