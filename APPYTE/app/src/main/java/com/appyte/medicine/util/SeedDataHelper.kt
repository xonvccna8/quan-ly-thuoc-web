package com.appyte.medicine.util

import com.appyte.medicine.data.Medicine
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Dữ liệu mẫu thực tế từ kho dược - Trạm xá / Phòng khám
 * Nguồn: Hệ thống chăm sóc sức khỏe yte.nghean.vmnpthis.vn
 */
object SeedDataHelper {

    private val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    private fun parseDate(s: String): Long = try {
        sdf.parse(s)?.time ?: 0L
    } catch (e: Exception) { 0L }

    fun getRealMedicines(): List<Medicine> = listOf(

        Medicine(
            itemCode = "10377",
            name = "Boganic",
            activeIngredient = "Cao khô Actisô EP (Extractum Cynarae)",
            dosage = "Cao khô Actisô",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 15,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 520,
            expiryDate = parseDate("08/08/2028"),
            batchNumber = "T2964",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 50,
            note = "Số thầu: 05C.8.9"
        ),

        Medicine(
            itemCode = "10373",
            name = "Bổ huyết ích não BDF",
            activeIngredient = "Cao khô Đương quy (Đương dương rễ)",
            dosage = "300mg + 40mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 760,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 1450,
            expiryDate = parseDate("27/11/2028"),
            batchNumber = "T2875",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 100,
            note = "Số thầu: 05C.129"
        ),

        Medicine(
            itemCode = "10376",
            name = "Cao lồng bách bộ",
            activeIngredient = "Dịch bổ",
            dosage = "3g/10ml",
            dosageForm = Medicine.FORM_LIQUID,
            quantity = 10,
            unit = Medicine.UNIT_CHAI,
            unitPrice = 20494,
            expiryDate = parseDate("20/01/2027"),
            batchNumber = "T2659",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 10,
            note = "Số thầu: 05C.145"
        ),

        Medicine(
            itemCode = "10374",
            name = "Cardesartan 12",
            activeIngredient = "Candesartan cilexetil",
            dosage = "12mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 1733,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 1491,
            expiryDate = parseDate("16/10/2028"),
            batchNumber = "T2904",
            category = "Tim mạch/Huyết áp",
            group = Medicine.GROUP_CARDIOVASCULAR,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 200,
            note = "Số thầu: 40.495"
        ),

        Medicine(
            itemCode = "10372",
            name = "Cefadroxil 250mg",
            activeIngredient = "Cefadroxil",
            dosage = "250mg",
            dosageForm = Medicine.FORM_POWDER,
            quantity = 620,
            unit = Medicine.UNIT_GOI,
            unitPrice = 3360,
            expiryDate = parseDate("12/08/2027"),
            batchNumber = "T2794",
            category = "Kháng sinh",
            group = Medicine.GROUP_ANTIBIOTIC,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 100,
            note = "Số thầu: 40.162"
        ),

        Medicine(
            itemCode = "10330",
            name = "Cimetidine MKP 200",
            activeIngredient = "Cimetidin",
            dosage = "200mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 830,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 348,
            expiryDate = parseDate("18/08/2027"),
            batchNumber = "T2381",
            category = "Tiêu hóa",
            group = Medicine.GROUP_STOMACH,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 100,
            note = "Số thầu: 40.665"
        ),

        Medicine(
            itemCode = "10380",
            name = "Fabadroxil 500",
            activeIngredient = "Cefadroxil (dưới dạng cefadroxil monohydrate)",
            dosage = "500mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 100,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 2352,
            expiryDate = parseDate("05/07/2028"),
            batchNumber = "2900",
            category = "Kháng sinh",
            group = Medicine.GROUP_ANTIBIOTIC,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 50,
            note = ""
        ),

        Medicine(
            itemCode = "10369",
            name = "Hapacol Caplet 500",
            activeIngredient = "Paracetamol (acetaminophen)",
            dosage = "500mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 10,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 194,
            expiryDate = parseDate("25/10/2027"),
            batchNumber = "T2821",
            category = "Giảm đau/Hạ sốt",
            group = Medicine.GROUP_PAIN,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 200,
            note = ""
        ),

        Medicine(
            itemCode = "10352",
            name = "Hydan 500",
            activeIngredient = "Mô tiên chế, Hy thiêm, Ngũ gia bì",
            dosage = "500mg",
            dosageForm = Medicine.FORM_OTHER,
            quantity = 420,
            unit = Medicine.UNIT_TUI,
            unitPrice = 2499,
            expiryDate = parseDate("08/10/2028"),
            batchNumber = "T2980",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 100,
            note = "Số thầu: 05C.71.1"
        ),

        Medicine(
            itemCode = "10353",
            name = "Metronidazol DWP 375mg",
            activeIngredient = "Metronidazol",
            dosage = "375mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 925,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 483,
            expiryDate = parseDate("28/05/2028"),
            batchNumber = "T2827",
            category = "Kháng sinh",
            group = Medicine.GROUP_ANTIBIOTIC,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 100,
            note = "Số thầu: 40.212"
        ),

        Medicine(
            itemCode = "10354",
            name = "Para Max 160",
            activeIngredient = "Paracetamol",
            dosage = "160mg",
            dosageForm = Medicine.FORM_LIQUID,
            quantity = 920,
            unit = Medicine.UNIT_CHAI,
            unitPrice = 1575,
            expiryDate = parseDate("12/09/2028"),
            batchNumber = "T2733",
            category = "Giảm đau/Hạ sốt",
            group = Medicine.GROUP_PEDIATRIC,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 100,
            note = "Dành cho trẻ em"
        ),

        Medicine(
            itemCode = "10364",
            name = "Phalintop",
            activeIngredient = "Cam thảo, Đảng sâm, Dịch chiết men",
            dosage = "10ml",
            dosageForm = Medicine.FORM_LIQUID,
            quantity = 200,
            unit = Medicine.UNIT_DNG,
            unitPrice = 3500,
            expiryDate = parseDate("28/10/2028"),
            batchNumber = "T2985",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 50,
            note = "Số thầu: 05C.85"
        ),

        Medicine(
            itemCode = "10363",
            name = "SM.Amoxicillin 500",
            activeIngredient = "Amoxicillin",
            dosage = "500mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 5,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 1990,
            expiryDate = parseDate("04/12/2027"),
            batchNumber = "061224",
            category = "Kháng sinh",
            group = Medicine.GROUP_ANTIBIOTIC,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 100,
            note = "Số thầu: 40.154 — ⚠️ Tồn kho thấp!"
        ),

        Medicine(
            itemCode = "10371",
            name = "Theresol",
            activeIngredient = "Natri clorid + natri citrat + kali clorid",
            dosage = "0.7g",
            dosageForm = Medicine.FORM_POWDER,
            quantity = 608,
            unit = Medicine.UNIT_GOI,
            unitPrice = 1785,
            expiryDate = parseDate("12/08/2028"),
            batchNumber = "T2780",
            category = "Điện giải/Dịch truyền",
            group = Medicine.GROUP_ELECTROLYTE,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_CRITICAL,
            minStock = 100,
            note = "Số thầu: 40.730"
        ),

        Medicine(
            itemCode = "10378",
            name = "Độc hoạt tang ký sinh",
            activeIngredient = "Độc hoạt, Quế nhục, Phòng phong, Đỗ trọng...",
            dosage = "225mg, 150mg",
            dosageForm = Medicine.FORM_TABLET,
            quantity = 400,
            unit = Medicine.UNIT_VIEN,
            unitPrice = 530,
            expiryDate = parseDate("07/03/2028"),
            batchNumber = "2935",
            category = "Thuốc YHCT/Thảo dược",
            group = Medicine.GROUP_HERBAL,
            source = Medicine.SOURCE_ALLOCATED,
            essentialLevel = Medicine.ESSENTIAL_NORMAL,
            minStock = 100,
            note = "Số thầu: 05C.58.36"
        )
    )
}
