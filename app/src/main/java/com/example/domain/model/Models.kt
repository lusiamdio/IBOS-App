package com.example.domain.model

enum class SyncStatus {
    CONNECTED,
    OFFLINE,
    SYNCING,
    DONE
}

enum class SyncActionType {
    SALE_CREATE,
    EXPENSE_CREATE,
    INVENTORY_ADD,
    INVENTORY_UPDATE,
    LOAN_CREATE,
    STOKVEL_CONTRIBUTION,
    DEBTORS_UPDATE,
    PROFILE_UPDATE
}

enum class BusinessCategory(val displayName: String, val description: String) {
    SPAZA("Spaza & FMCG", "Neighborhood groceries, airtime & essentials"),
    PRODUCE("Fresh Produce", "Fruits, vegetables & farm-gate stalls"),
    FOOD("Fast Food & Kota", "Township grill, kotas & takeaway"),
    SALON("Salon & Grooming", "Haircuts, braiding & beauty services"),
    WHOLESALE("Wholesale / Other", "Micro-wholesaler, hardware or mixed trade")
}

enum class TownshipRegion(val displayName: String) {
    SOWETO("Soweto"),
    KHAYELITSHA("Khayelitsha"),
    UMLAZI("Umlazi"),
    TEMBISA("Tembisa"),
    MAMELODI("Mamelodi"),
    MDANTSANE("Mdantsane"),
    BOTSHABELO("Botshabelo"),
    OTHER("Other")
}

enum class AssistantLanguage(val code: String, val displayName: String) {
    EN("en", "English"),
    ZU("zu", "isiZulu"),
    XH("xh", "isiXhosa"),
    SW("sw", "Kiswahili"),
    KG("kg", "Kikongo"),
    LN("ln", "Lingala"),
    AF("af", "Afrikaans"),
    IG("ig", "Igbo"),
    YO("yo", "Yorùbá"),
    PT("pt", "Português"),
    FR("fr", "Français"),
    AR("ar", "العربية"),
    ES("es", "Español")
}

enum class AssistantMode(val label: String) {
    GENERAL("General Query"),
    MARKET_INTEL("Market Intel"),
    SUPPLIERS("Suppliers")
}

data class CommodityIntel(
    val name: String,
    val avgWholesaleZar: Double,
    val recommendedRetailZar: Double,
    val trend7d: String,
    val isUp: Boolean
)

data class SupplierInfo(
    val id: String,
    val name: String,
    val area: String,
    val categories: String,
    val phone: String,
    val address: String,
    val rating: String,
    val deliveryNote: String
)

data class ChatMessage(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ScannedReceiptResult(
    val vendor: String,
    val date: String,
    val totalZar: Double,
    val items: List<String>
)

data class StockAuditItem(
    val itemName: String,
    val estimatedCount: Int,
    val status: String
)

data class BusinessGrowthRoadmap(
    val summary: String,
    val risks: List<String>,
    val opportunities: List<String>,
    val financialPlan: List<String>
)

object StaticCatalogData {
    val commodities = listOf(
        CommodityIntel("Tomatoes 1kg", 8.50, 14.00, "+4.2%", true),
        CommodityIntel("White Bread 700g", 12.20, 18.00, "+1.8%", true),
        CommodityIntel("Sunflower Oil 2L", 54.00, 72.00, "-2.1%", false),
        CommodityIntel("Maize Meal 5kg", 48.50, 64.00, "+0.9%", true)
    )

    val suppliers = listOf(
        SupplierInfo(
            id = "sup_1",
            name = "Mama Dlamini Wholesalers",
            area = "Soweto · Orlando East",
            categories = "FMCG, Maize Meal, Cooking Oil, Sugar",
            phone = "+27 11 935 4412",
            address = "14 Klipspruit Valley Rd, Orlando East, Soweto",
            rating = "4.9",
            deliveryNote = "Same-day bakkie drop for orders above R2,500"
        ),
        SupplierInfo(
            id = "sup_2",
            name = "Soweto Cold Storage",
            area = "Soweto · Dobsonville",
            categories = "Poultry, Cold Meats, Dairy, Ice",
            phone = "+27 11 988 2109",
            address = "88 Elias Motsoaledi Rd, Dobsonville",
            rating = "4.8",
            deliveryNote = "Refrigerated morning dispatch 06:00–10:00"
        ),
        SupplierInfo(
            id = "sup_3",
            name = "Crown Mines Cash & Carry",
            area = "Johannesburg South",
            categories = "Bulk Grains, Packaging, Spices, Cleaning",
            phone = "+27 11 837 6640",
            address = "12 Hanover Rd, Crown Mines, Johannesburg",
            rating = "4.7",
            deliveryNote = "Trade card discounts on pallet quantities"
        ),
        SupplierInfo(
            id = "sup_4",
            name = "United Beverages Central",
            area = "City Deep · Johannesburg",
            categories = "Soft Drinks, Water, Energy Drinks, Juices",
            phone = "+27 11 613 8821",
            address = "41 Heidelberg Rd, City Deep, Johannesburg",
            rating = "4.9",
            deliveryNote = "Next-day crate swap & deposit credit"
        )
    )

    val stokvelRoster = listOf(
        "Thabo Mokoena (OP-44102)" to "Paid · Oct",
        "Nomsa Dlamini (OP-38219)" to "Paid · Oct",
        "Sipho Khumalo (OP-51904)" to "Paid · Oct",
        "Lindiwe Zulu (OP-29140)" to "Paid · Oct",
        "Kabelo Molefe (OP-60422)" to "Pending · Oct",
        "Zanele Nkosi (OP-77315)" to "Paid · Oct",
        "Bongani Sithole (OP-19833)" to "Paid · Oct",
        "Precious Mthembu (OP-82410)" to "Paid · Oct",
        "Tshepo Mahlangu (OP-33519)" to "Paid · Oct",
        "Ayanda Cele (OP-61209)" to "Paid · Oct",
        "Sibusiso Ndlovu (OP-45018)" to "Pending · Oct",
        "Mama Joy Trading (OP-55012)" to "Paid · Oct"
    )

    val faqs = listOf(
        "How do instant POS sales work?" to "Tap items in the Terminal tab or add a quick Rand denomination. Press Charge Total to select Cash, Card/Yoco, or Scan to Pay QR. Completed sales automatically deduct inventory and update your SARS tax margin.",
        "How does offline sync work?" to "Every sale, expense, stock change, debtor entry, loan, stokvel contribution, and compliance update is saved immediately on your device in Room SQLite. When signed in with Google and connected, WorkManager automatically syncs your data to your private Firebase Firestore account.",
        "How do I track customer credit (debtors)?" to "From the Overview tab, open the Customer Credit card to view active debtors, add new credit balances, or mark accounts as settled when customers pay.",
        "How is the SARS tax statement calculated?" to "IBOS applies South African Small Business Corporation (SBC) Section 12E progressive brackets to your cumulative net operating margin (Inflows minus Outflows). Open Ledger -> Export Statement to generate a PDF or CSV export."
    )

    val translateDialects = listOf(
        "isiZulu",
        "Kiswahili",
        "Yorùbá",
        "Igbo",
        "Hausa",
        "Amharic",
        "French",
        "Portuguese",
        "Nigerian Pidgin",
        "English"
    )
}
