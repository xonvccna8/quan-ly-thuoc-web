package com.appyte.medicine.ui.report

import android.app.AlertDialog
import android.content.ContentValues
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.ui.auth.AuthService
import com.appyte.medicine.util.DateUtils
import com.appyte.medicine.util.ExcelHelper
import com.appyte.medicine.util.SeedDataHelper
import com.appyte.medicine.util.UiNotifier
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.PercentFormatter
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.database.Cursor
import android.provider.OpenableColumns
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.text.InputType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.mlkit.vision.text.Text
import android.widget.EditText
import android.widget.LinearLayout
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

class ReportFragment : Fragment() {

    private lateinit var repository: MedicineRepository
    private var currentReport = ""
    private val prefName = "season_forecast_prefs"
    private val keyRainFactor = "rain_factor"
    private val keyColdFactor = "cold_factor"
    private val keyMountainPresetEnabled = "mountain_preset_enabled"
    private val keySeasonDefaultsInitialized = "season_defaults_initialized"

    // Launcher để chọn file CSV để import
    private val pickCsvLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { importCsvFromUri(it) }
    }

    // Launcher để chọn file XLS/XLSX để import
    private val pickXlsLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { importXlsFromUri(it) }
    }

    // Launcher để chọn ảnh để import
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { importFromImage(it) }
    }

    // Launcher để nhập cấu hình mùa từ Excel .xls
    private val pickSeasonXlsLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { importSeasonConfigFromXls(it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_report, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        repository = MedicineRepository(requireActivity().application)
        ensureSeasonDefaultsInitialized()

        val tvPreview  = view.findViewById<TextView>(R.id.tvReportPreview)
        val btnShare   = view.findViewById<MaterialButton>(R.id.btnShareReport)
        val pieChart   = view.findViewById<PieChart>(R.id.pieChart)
        val barChart   = view.findViewById<BarChart>(R.id.barChart)
        val cardExportCsv = view.findViewById<MaterialCardView>(R.id.cardExportCsv)
        val cardImportCsv = view.findViewById<MaterialCardView>(R.id.cardImportCsv)
        val cardSeedData = view.findViewById<MaterialCardView>(R.id.cardSeedData)
        val cardExportXls = view.findViewById<MaterialCardView>(R.id.cardExportXls)
        val cardImportXls = view.findViewById<MaterialCardView>(R.id.cardImportXls)
        val cardImportImages = view.findViewById<MaterialCardView>(R.id.cardImportImages)
        val cardResetData = view.findViewById<MaterialCardView>(R.id.cardResetData)

        applyRoleRestrictions(
            root = view,
            cardExportCsv = cardExportCsv,
            cardImportCsv = cardImportCsv,
            cardSeedData = cardSeedData,
            cardExportXls = cardExportXls,
            cardImportXls = cardImportXls,
            cardImportImages = cardImportImages,
            cardResetData = cardResetData
        )

        // ── Báo cáo tồn kho ──────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardStockReport).setOnClickListener {
            lifecycleScope.launch {
                currentReport = repository.generateStockReport()
                tvPreview.text = currentReport
                btnShare.visibility = View.VISIBLE
            }
        }

        // ── Báo cáo hết hạn ──────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardExpiredReport).setOnClickListener {
            lifecycleScope.launch {
                val expired = withContext(Dispatchers.IO) { repository.getExpiredMedicinesList() }
                val sb = StringBuilder()
                sb.appendLine("══════════════════════════════")
                sb.appendLine("  BÁO CÁO THUỐC HẾT HẠN")
                sb.appendLine("  ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}")
                sb.appendLine("══════════════════════════════")
                if (expired.isEmpty()) {
                    sb.appendLine("\n✅ Không có thuốc hết hạn!")
                } else {
                    expired.forEach { m ->
                        sb.appendLine("\n🔴 ${m.name}")
                        sb.appendLine("   HSD: ${DateUtils.formatDate(m.expiryDate)}  |  SL: ${m.quantity} ${m.unit}")
                    }
                }
                currentReport = sb.toString()
                tvPreview.text = currentReport
                btnShare.visibility = View.VISIBLE
            }
        }

        // ── Báo cáo viện trợ ─────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardAidReport).setOnClickListener {
            lifecycleScope.launch {
                currentReport = repository.generateAidReport()
                tvPreview.text = currentReport
                btnShare.visibility = View.VISIBLE
            }
        }

        // ── Dự báo nhu cầu theo mùa ────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardSeasonForecast).setOnClickListener {
            val actions = arrayOf(
                "Xem dự báo (1-3 tháng)",
                "Xem danh sách đề xuất nhập (rủi ro cao)",
                "Xem ưu tiên mua nhanh (thiết yếu + rủi ro cao)",
                "Xuất Excel đề xuất nhập (.xls)",
                "Nhập cấu hình mùa từ Excel (.xls)",
                "Cấu hình hệ số mùa mưa/lạnh",
                "Preset theo tháng miền núi (Bật/Tắt)",
                "Khôi phục mặc định miền núi"
            )
            AlertDialog.Builder(requireContext())
                .setTitle("🌦️ Dự báo nhu cầu theo mùa")
                .setItems(actions) { _, actionIdx ->
                    when (actionIdx) {
                        0 -> showSeasonMonthPicker(
                            title = "Chọn kỳ dự báo",
                            onPick = { months, rain, cold ->
                                lifecycleScope.launch {
                                    try {
                                        currentReport = withContext(Dispatchers.IO) {
                                            repository.generateSeasonalForecastReport(months, rain, cold)
                                        }
                                        tvPreview.text = currentReport
                                        btnShare.visibility = View.VISIBLE
                                        notify("✅ Đã tạo dự báo $months tháng")
                                    } catch (e: Exception) {
                                        notify("❌ Lỗi dự báo: ${e.message}")
                                    }
                                }
                            }
                        )
                        1 -> showSeasonMonthPicker(
                            title = "Chọn kỳ danh sách đề xuất",
                            onPick = { months, rain, cold ->
                                lifecycleScope.launch {
                                    try {
                                        currentReport = withContext(Dispatchers.IO) {
                                            repository.generateHighRiskForecastReport(months, rain, cold)
                                        }
                                        tvPreview.text = currentReport
                                        btnShare.visibility = View.VISIBLE
                                        notify("✅ Đã tạo danh sách đề xuất nhập")
                                    } catch (e: Exception) {
                                        notify("❌ Lỗi tạo danh sách: ${e.message}")
                                    }
                                }
                            }
                        )
                        2 -> showSeasonMonthPicker(
                            title = "Chọn kỳ ưu tiên mua nhanh",
                            onPick = { months, rain, cold ->
                                lifecycleScope.launch {
                                    try {
                                        currentReport = withContext(Dispatchers.IO) {
                                            repository.generateEssentialHighRiskForecastReport(months, rain, cold)
                                        }
                                        tvPreview.text = currentReport
                                        btnShare.visibility = View.VISIBLE
                                        notify("✅ Đã tạo danh sách ưu tiên mua nhanh")
                                    } catch (e: Exception) {
                                        notify("❌ Lỗi tạo danh sách: ${e.message}")
                                    }
                                }
                            }
                        )
                        3 -> showSeasonMonthPicker(
                            title = "Xuất Excel đề xuất nhập",
                            onPick = { months, rain, cold ->
                                lifecycleScope.launch {
                                    try {
                                        val xls = withContext(Dispatchers.IO) {
                                            repository.generateSeasonalForecastXls(months, rain, cold)
                                        }
                                        val fileName = "de_xuat_nhap_mua_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.xls"
                                        val uri = withContext(Dispatchers.IO) { saveXlsToDownloads(fileName, xls) }
                                        if (uri == null) {
                                            notify("❌ Không thể lưu file Excel")
                                            return@launch
                                        }
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "application/vnd.ms-excel"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        startActivity(Intent.createChooser(shareIntent, "Chia sẻ Excel đề xuất"))
                                        notify("✅ Đã xuất Excel đề xuất nhập")
                                    } catch (e: Exception) {
                                        notify("❌ Lỗi xuất Excel: ${e.message}")
                                    }
                                }
                            }
                        )
                        4 -> {
                            AlertDialog.Builder(requireContext())
                                .setTitle("📥 Nhập cấu hình mùa từ Excel (.xls)")
                                .setMessage("Chọn file .xls đã xuất từ mục Dự báo theo mùa để nạp lại hệ số mưa/lạnh.")
                                .setPositiveButton("Chọn file .xls") { _, _ ->
                                    pickSeasonXlsLauncher.launch(arrayOf("application/vnd.ms-excel", "*/*"))
                                }
                                .setNegativeButton("Huỷ", null)
                                .show()
                        }
                        5 -> showSeasonFactorConfigDialog()
                        6 -> showMountainPresetDialog()
                        else -> confirmRestoreMountainDefaults()
                    }
                }
                .setNegativeButton("Huỷ", null)
                .show()
        }

        // ── Chia sẻ ──────────────────────────────────────────────────────────
        btnShare.setOnClickListener {
            if (currentReport.isNotEmpty()) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, currentReport)
                    putExtra(Intent.EXTRA_SUBJECT, "Báo cáo thuốc - Trạm Y Tế")
                }
                startActivity(Intent.createChooser(intent, "Chia sẻ báo cáo"))
            }
        }

        // ── Xuất CSV ─────────────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardExportCsv).setOnClickListener {
            lifecycleScope.launch {
                try {
                    val csvContent = repository.exportToCsv()
                    val fileName   = "thuoc_${SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())}.csv"
                    val dir  = requireContext().getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                    val file = File(dir, fileName)
                    withContext(Dispatchers.IO) { file.writeText(csvContent, Charsets.UTF_8) }

                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_TEXT, csvContent)
                        putExtra(Intent.EXTRA_SUBJECT, "Sao lưu kho thuốc - $fileName")
                    }
                    startActivity(Intent.createChooser(shareIntent, "Xuất CSV"))
                    notify("✅ Đã xuất: $fileName")
                } catch (e: Exception) {
                    notify("❌ Lỗi xuất CSV: ${e.message}")
                }
            }
        }

        // ── Nhập CSV ─────────────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardImportCsv).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("📤 Nhập dữ liệu CSV")
                .setMessage("Chọn file CSV đã xuất trước đó để khôi phục dữ liệu.\n\n⚠️ Dữ liệu trùng tên sẽ bị bỏ qua.")
                .setPositiveButton("Chọn file") { _, _ ->
                    pickCsvLauncher.launch(arrayOf(
                        "text/*",
                        "application/csv",
                        "application/vnd.ms-excel",
                        "*/*"
                    ))
                }
                .setNegativeButton("Huỷ", null)
                .show()
        }

        // ── Nạp dữ liệu thực tế ──────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardSeedData).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("🌱 Nạp dữ liệu thực tế")
                .setMessage("Thêm 15 thuốc từ kho dược của trạm vào hệ thống?\n\nThuốc đã tồn tại (cùng tên) sẽ không bị ghi đè.")
                .setPositiveButton("Nạp ngay") { _, _ ->
                    seedRealData()
                }
                .setNegativeButton("Huỷ", null)
                .show()
        }

        // ── Xuất Excel (.xls) ─────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardExportXls).setOnClickListener {
            lifecycleScope.launch {
                try {
                    val allMedicines = withContext(Dispatchers.IO) { repository.getAllMedicinesList() }
                    if (allMedicines.isEmpty()) {
                        notify("⚠️ Chưa có thuốc nào để xuất!")
                        return@launch
                    }

                    val timestamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                    val fileName = "kho_thuoc_$timestamp.xls"
                    
                    // Lưu file vào thư mục Download công khai
                    val result = withContext(Dispatchers.IO) {
                        saveFileToDownloads(fileName, allMedicines, timestamp)
                    }

                    if (result == null) {
                        notify("❌ Không thể lưu file vào thư mục Download")
                        return@launch
                    }

                    val (fileUri, imageCount) = result

                    // Chia sẻ file
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/vnd.ms-excel"
                        putExtra(Intent.EXTRA_STREAM, fileUri)
                        putExtra(Intent.EXTRA_SUBJECT, "Kho thuốc - $fileName")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(shareIntent, "Gửi file Excel"))
                    
                    val message = if (imageCount > 0) {
                        "✅ Đã lưu file vào Download: $fileName\n(${allMedicines.size} thuốc, $imageCount ảnh)"
                    } else {
                        "✅ Đã lưu file vào Download: $fileName\n(${allMedicines.size} thuốc)"
                    }
                    notify(message)
                } catch (e: Exception) {
                    notify("❌ Lỗi xuất Excel: ${e.message}")
                }
            }
        }

        // ── Nhập Excel (.xls / .xlsx) ─────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardImportXls).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("📊 Nhập từ Excel (.xls, .xlsx)")
                .setMessage("Hỗ trợ các định dạng:\n" +
                        "• File xuất từ app (.xls)\n" +
                        "• File Excel 97-2003 (.xls)\n" +
                        "• File Excel 2007+ (.xlsx)\n" +
                        "• File từ hệ thống Website yte.nghean\n\n" +
                        "⚠️ Lưu ý: Chỉ chọn file Excel, không chọn ảnh!")
                .setPositiveButton("Chọn file Excel") { _, _ ->
                    // Chỉ cho phép chọn file Excel (.xls, .xlsx)
                    pickXlsLauncher.launch(arrayOf(
                        "application/vnd.ms-excel",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel.sheet.macroEnabled.12"
                    ))
                }
                .setNegativeButton("Huỷ", null)
                .show()
        }

        // ── Nhập từ file ảnh ─────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardImportImages).setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("🖼️ Nhập từ file ảnh")
                .setMessage("Chọn ảnh chứa bảng dữ liệu thuốc:\n\n" +
                        "• Hỗ trợ: JPG, PNG\n" +
                        "• Ảnh phải chứa bảng dữ liệu rõ ràng\n" +
                        "• Hệ thống sẽ tự động đọc và nhập dữ liệu")
                .setPositiveButton("Chọn ảnh") { _, _ ->
                    pickImageLauncher.launch("image/*")
                }
                .setNegativeButton("Huỷ", null)
                .show()
        }

        // ── Reset dữ liệu ─────────────────────────────────────────────────────
        view.findViewById<MaterialCardView>(R.id.cardResetData).setOnClickListener {
            lifecycleScope.launch {
                val totalMedicines = withContext(Dispatchers.IO) { repository.getAllMedicinesList().size }
                val totalTransactions = withContext(Dispatchers.IO) { repository.getAllTransactionsList().size }
                
                if (totalMedicines == 0 && totalTransactions == 0) {
                    notify("ℹ️ Không có dữ liệu để xóa")
                    return@launch
                }

                AlertDialog.Builder(requireContext())
                    .setTitle("⚠️ XÁC NHẬN RESET DỮ LIỆU")
                    .setMessage(
                        "Bạn có chắc chắn muốn XÓA TẤT CẢ dữ liệu?\n\n" +
                        "📊 Sẽ xóa:\n" +
                        "   • $totalMedicines thuốc\n" +
                        "   • $totalTransactions giao dịch\n\n" +
                        "⚠️ CẢNH BÁO: Hành động này KHÔNG THỂ hoàn tác!\n" +
                        "Tất cả dữ liệu sẽ bị mất vĩnh viễn."
                    )
                    .setPositiveButton("XÓA TẤT CẢ") { _, _ ->
                        resetAllData()
                    }
                    .setNegativeButton("Huỷ", null)
                    .setIcon(android.R.drawable.ic_dialog_alert)
                    .show()
            }
        }

        // ── Setup charts ─────────────────────────────────────────────────────
        setupCharts(pieChart, barChart)
    }

    private fun notify(message: String) {
        val root = view ?: return
        when {
            message.startsWith("✅") -> UiNotifier.success(root, message)
            message.startsWith("❌") || message.startsWith("⚠️") -> UiNotifier.error(root, message)
            else -> UiNotifier.info(root, message)
        }
    }

    private fun applyRoleRestrictions(
        root: View,
        cardExportCsv: MaterialCardView,
        cardImportCsv: MaterialCardView,
        cardSeedData: MaterialCardView,
        cardExportXls: MaterialCardView,
        cardImportXls: MaterialCardView,
        cardImportImages: MaterialCardView,
        cardResetData: MaterialCardView
    ) {
        val uid = AuthService.currentUserId() ?: return
        AuthService.resolveRole(uid) { result ->
            activity?.runOnUiThread {
                val role = result.getOrNull() ?: AuthService.ROLE_PHARMACIST
                if (role == AuthService.ROLE_DOCTOR) {
                    cardExportCsv.visibility = View.GONE
                    cardImportCsv.visibility = View.GONE
                    cardSeedData.visibility = View.GONE
                    cardExportXls.visibility = View.GONE
                    cardImportXls.visibility = View.GONE
                    cardImportImages.visibility = View.GONE
                    cardResetData.visibility = View.GONE
                    UiNotifier.info(root, "Chế độ Bác sỹ: ẩn chức năng nhập/xuất/reset dữ liệu kho.")
                }
            }
        }
    }

    // =========================================================================
    // Reset tất cả dữ liệu
    // =========================================================================
    private fun resetAllData() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.resetAllData()
                }
                
                notify("✅ Đã xóa tất cả dữ liệu!\nBạn có thể nhập lại dữ liệu mới.")
                
                // Cập nhật charts sau khi reset
                setupCharts(
                    requireView().findViewById(R.id.pieChart),
                    requireView().findViewById(R.id.barChart)
                )
                
                // Xóa preview báo cáo
                requireView().findViewById<TextView>(R.id.tvReportPreview).text = ""
                requireView().findViewById<MaterialButton>(R.id.btnShareReport).visibility = View.GONE
            } catch (e: Exception) {
                notify("❌ Lỗi reset dữ liệu: ${e.message}")
            }
        }
    }

    // =========================================================================
    // Seed 15 thuốc thực tế
    // =========================================================================
    private fun seedRealData() {
        lifecycleScope.launch {
            try {
                val existing = withContext(Dispatchers.IO) { repository.getAllMedicinesList() }
                val existingNames = existing.map { it.name.trim().lowercase() }.toSet()

                val toInsert = SeedDataHelper.getRealMedicines()
                    .filter { it.name.trim().lowercase() !in existingNames }

                withContext(Dispatchers.IO) {
                    toInsert.forEach { repository.insertMedicine(it) }
                }

                val msg = if (toInsert.isEmpty())
                    "ℹ️ Tất cả thuốc đã có trong hệ thống rồi."
                else
                    "✅ Đã thêm ${toInsert.size} thuốc vào kho!"

                notify(msg)

                // Cập nhật charts sau khi seed
                setupCharts(
                    requireView().findViewById(R.id.pieChart),
                    requireView().findViewById(R.id.barChart)
                )
            } catch (e: Exception) {
                notify("❌ Lỗi: ${e.message}")
            }
        }
    }

    // =========================================================================
    // Import CSV
    // =========================================================================
    private fun importCsvFromUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                val lines = withContext(Dispatchers.IO) {
                    requireContext().contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)
                        ?.readLines()
                        ?: emptyList()
                }

                if (lines.size < 2) {
                    notify("⚠️ File CSV rỗng hoặc không hợp lệ")
                    return@launch
                }

                val existing = withContext(Dispatchers.IO) { repository.getAllMedicinesList() }
                val existingNames = existing.map { it.name.trim().lowercase() }.toSet()

                var inserted = 0
                var skipped  = 0

                // CSV header: Tên,Hoạt chất,Hàm lượng,Dạng,Danh mục,Nhóm,Nguồn,Chi tiết nguồn,
                //             Số lượng,Đơn vị,Tồn kho tối thiểu,HSD,Số lô,Mức thiết yếu,Mô tả,Ghi chú
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

                withContext(Dispatchers.IO) {
                    lines.drop(1).forEach { line ->
                        try {
                            val cols = parseCsvLine(line)
                            if (cols.size < 16) return@forEach

                            val name = cols[0].trim()
                            if (name.isEmpty() || name.lowercase() in existingNames) {
                                skipped++
                                return@forEach
                            }

                            val expiryDate = try { sdf.parse(cols[11])?.time ?: 0L } catch (e: Exception) { 0L }
                            val medicine = Medicine(
                                name           = name,
                                activeIngredient = cols[1],
                                dosage         = cols[2],
                                dosageForm     = cols[3].ifEmpty { Medicine.FORM_TABLET },
                                category       = cols[4].ifEmpty { "Khác" },
                                group          = cols[5].ifEmpty { Medicine.GROUP_OTHER },
                                source         = cols[6].ifEmpty { Medicine.SOURCE_ALLOCATED },
                                sourceDetail   = cols[7],
                                quantity       = cols[8].toIntOrNull() ?: 0,
                                unit           = cols[9].ifEmpty { "viên" },
                                minStock       = cols[10].toIntOrNull() ?: 10,
                                expiryDate     = expiryDate,
                                batchNumber    = cols[12],
                                essentialLevel = cols[13].toIntOrNull() ?: Medicine.ESSENTIAL_NORMAL,
                                description    = cols[14],
                                note           = cols[15]
                            )
                            repository.insertMedicine(medicine)
                            inserted++
                        } catch (e: Exception) {
                            skipped++
                        }
                    }
                }

                notify("✅ Nhập xong: $inserted thuốc | Bỏ qua: $skipped")

                setupCharts(
                    requireView().findViewById(R.id.pieChart),
                    requireView().findViewById(R.id.barChart)
                )
            } catch (e: Exception) {
                notify("❌ Lỗi nhập CSV: ${e.message}")
            }
        }
    }

    /** Parse one CSV line, handling quoted fields that may contain commas */
    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> { result.add(current.toString()); current = StringBuilder() }
                else -> current.append(ch)
            }
        }
        result.add(current.toString())
        return result
    }

    // =========================================================================
    // Import XLS
    // =========================================================================
    private fun importXlsFromUri(uri: Uri) {
        lifecycleScope.launch {
            try {
                // Kiểm tra file extension trước
                val fileName = getFileNameFromUri(uri)?.lowercase() ?: ""
                if (fileName.isNotEmpty() && !fileName.endsWith(".xls") && !fileName.endsWith(".xlsx")) {
                    notify("❌ File không hợp lệ!\nVui lòng chọn file Excel (.xls hoặc .xlsx)")
                    return@launch
                }

                val result = withContext(Dispatchers.IO) {
                    val inputStream = requireContext().contentResolver.openInputStream(uri)
                        ?: return@withContext ExcelHelper.ImportResult(emptyList(), 0, "Không mở được file")
                    
                    // Đọc magic bytes để kiểm tra định dạng
                    val bytes = inputStream.readBytes()
                    inputStream.close()
                    
                    // Kiểm tra nếu là ảnh trước (để thông báo rõ ràng)
                    if (bytes.size >= 4) {
                        val isImage = when {
                            // JPEG: FF D8
                            bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() -> true
                            // PNG: 89 50 4E 47
                            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && 
                            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte() -> true
                            // GIF: 47 49 46 38
                            bytes[0] == 0x47.toByte() && bytes[1] == 0x49.toByte() && 
                            bytes[2] == 0x46.toByte() && bytes[3] == 0x38.toByte() -> true
                            // WebP: RIFF...WEBP
                            bytes.size >= 12 && String(bytes.take(4).toByteArray()) == "RIFF" &&
                            String(bytes.slice(8..11).toByteArray()) == "WEBP" -> true
                            else -> false
                        }
                        
                        if (isImage) {
                            return@withContext ExcelHelper.ImportResult(
                                emptyList(), 
                                0, 
                                "❌ File bạn chọn là ảnh, không phải file Excel!\n\nVui lòng chọn file .xls hoặc .xlsx"
                            )
                        }
                    }
                    
                    // Kiểm tra magic bytes của file Excel
                    val isExcelFile = when {
                        // XLSX (ZIP format: PK 03 04 hoặc PK 05 06)
                        bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte() -> true
                        // SpreadsheetML XML (do app xuất ra)
                        bytes.size > 5 && String(bytes.take(200).toByteArray(), Charsets.UTF_8)
                            .contains("Workbook", ignoreCase = true) -> true
                        // Binary XLS (OLE2/BIFF: D0 CF 11 E0)
                        bytes.size > 4 && bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
                        bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte() -> true
                        else -> false
                    }
                    
                    if (!isExcelFile) {
                        return@withContext ExcelHelper.ImportResult(
                            emptyList(),
                            0,
                            "❌ File không phải định dạng Excel!\n\nVui lòng chọn file:\n• .xls (Excel 97-2003)\n• .xlsx (Excel 2007+)\n• File XML do app xuất ra"
                        )
                    }
                    
                    // Đọc lại file để import
                    val newInputStream = requireContext().contentResolver.openInputStream(uri)
                        ?: return@withContext ExcelHelper.ImportResult(emptyList(), 0, "Không mở được file")
                    newInputStream.use { ExcelHelper.importFromXls(it) }
                }

                if (result.errorMessage.isNotEmpty()) {
                    notify("❌ ${result.errorMessage}")
                    return@launch
                }

                if (result.medicines.isEmpty()) {
                    notify("⚠️ Không tìm thấy dữ liệu hợp lệ trong file")
                    return@launch
                }

                // Deduplicate by name
                val existingNames = withContext(Dispatchers.IO) {
                    repository.getAllMedicinesList().map { it.name.trim().lowercase() }.toSet()
                }

                val toInsert = result.medicines.filter {
                    it.name.trim().lowercase() !in existingNames
                }
                val skipped = result.medicines.size - toInsert.size + result.skippedRows

                withContext(Dispatchers.IO) {
                    toInsert.forEach { repository.insertMedicine(it) }
                }

                notify("✅ Nhập Excel: ${toInsert.size} thuốc | Bỏ qua: $skipped")

                setupCharts(
                    requireView().findViewById(R.id.pieChart),
                    requireView().findViewById(R.id.barChart)
                )
            } catch (e: Exception) {
                notify("❌ Lỗi đọc Excel: ${e.message}")
            }
        }
    }

    // =========================================================================
    // Save file to Downloads folder (public) and copy images
    // =========================================================================
    private suspend fun saveFileToDownloads(fileName: String, medicines: List<Medicine>, timestamp: String): Pair<Uri, Int>? {
        return withContext(Dispatchers.IO) {
            try {
                val excelUri: Uri
                val downloadsDir: File
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Android 10+ (API 29+): Sử dụng MediaStore
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/vnd.ms-excel")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    
                    excelUri = requireContext().contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        contentValues
                    ) ?: return@withContext null
                    
                    requireContext().contentResolver.openOutputStream(excelUri)?.use { outputStream ->
                        ExcelHelper.exportToXls(medicines, outputStream)
                    }
                    
                    // Lấy thư mục Download thực tế
                    downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                } else {
                    // Android 9 trở xuống: Lưu trực tiếp vào thư mục Download
                    downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!downloadsDir.exists()) {
                        downloadsDir.mkdirs()
                    }
                    
                    val file = File(downloadsDir, fileName)
                    file.outputStream().use { outputStream ->
                        ExcelHelper.exportToXls(medicines, outputStream)
                    }
                    
                    // Thông báo MediaStore về file mới
                    try {
                        val contentValues = ContentValues().apply {
                            put(MediaStore.Files.FileColumns.DATA, file.absolutePath)
                            put(MediaStore.Files.FileColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.Files.FileColumns.MIME_TYPE, "application/vnd.ms-excel")
                            put(MediaStore.Files.FileColumns.SIZE, file.length())
                            put(MediaStore.Files.FileColumns.MEDIA_TYPE, MediaStore.Files.FileColumns.MEDIA_TYPE_NONE)
                        }
                        requireContext().contentResolver.insert(
                            MediaStore.Files.getContentUri("external"),
                            contentValues
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    
                    excelUri = FileProvider.getUriForFile(
                        requireContext(),
                        "${requireContext().packageName}.fileprovider",
                        file
                    )
                }
                
                // Copy ảnh vào thư mục images
                val imageCount = copyMedicineImages(medicines, downloadsDir, timestamp)
                
                Pair(excelUri, imageCount)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }
    
    // =========================================================================
    // Copy ảnh thuốc vào thư mục images
    // =========================================================================
    private suspend fun copyMedicineImages(medicines: List<Medicine>, downloadsDir: File, timestamp: String): Int {
        return withContext(Dispatchers.IO) {
            try {
                // Tạo thư mục images
                val imagesDir = File(downloadsDir, "kho_thuoc_${timestamp}_images")
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }
                
                var copiedCount = 0
                
                medicines.forEach { medicine ->
                    if (!medicine.imageUri.isNullOrEmpty()) {
                        try {
                            val sourceUri = Uri.parse(medicine.imageUri)
                            
                            // Tạo tên file ảnh theo mẫu: Mã VT hoặc Tên thuốc
                            val imageFileName = if (medicine.itemCode.isNotEmpty()) {
                                // Ưu tiên dùng Mã VT (ví dụ: 10377.jpg)
                                "${medicine.itemCode.trim()}.jpg"
                            } else {
                                // Nếu không có Mã VT, dùng tên thuốc (rút gọn, loại bỏ ký tự đặc biệt)
                                val safeName = medicine.name
                                    .replace(Regex("[^a-zA-Z0-9\\s]"), "")
                                    .replace(Regex("\\s+"), "_")
                                    .take(50)
                                "${safeName}.jpg"
                            }
                            
                            // Đọc ảnh từ URI (hỗ trợ cả file:// và content://)
                            val inputStream: InputStream? = try {
                                // Thử đọc từ content resolver trước
                                requireContext().contentResolver.openInputStream(sourceUri)
                            } catch (e: Exception) {
                                // Nếu không được, thử đọc từ file path
                                try {
                                    val sourceFile = File(sourceUri.path ?: "")
                                    if (sourceFile.exists()) {
                                        sourceFile.inputStream()
                                    } else {
                                        null
                                    }
                                } catch (e2: Exception) {
                                    null
                                }
                            }
                            
                            inputStream?.use { input ->
                                // Đọc toàn bộ dữ liệu vào byte array để có thể dùng nhiều lần
                                val imageBytes = input.readBytes()
                                
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    // Android 10+: Sử dụng MediaStore.Downloads (không phải Images)
                                    try {
                                        val contentValues = ContentValues().apply {
                                            put(MediaStore.Downloads.DISPLAY_NAME, imageFileName)
                                            put(MediaStore.Downloads.MIME_TYPE, "image/jpeg")
                                            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/kho_thuoc_${timestamp}_images")
                                        }
                                        
                                        val imageUri = requireContext().contentResolver.insert(
                                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                            contentValues
                                        )
                                        
                                        imageUri?.let { uri ->
                                            requireContext().contentResolver.openOutputStream(uri)?.use { output ->
                                                output.write(imageBytes)
                                            }
                                            copiedCount++
                                        } ?: run {
                                            // Fallback: copy trực tiếp vào file
                                            try {
                                                val destFile = File(imagesDir, imageFileName)
                                                destFile.outputStream().use { output ->
                                                    output.write(imageBytes)
                                                }
                                                copiedCount++
                                            } catch (e3: Exception) {
                                                e3.printStackTrace()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        // Fallback: copy trực tiếp vào file
                                        try {
                                            val destFile = File(imagesDir, imageFileName)
                                            destFile.outputStream().use { output ->
                                                output.write(imageBytes)
                                            }
                                            copiedCount++
                                        } catch (e2: Exception) {
                                            e2.printStackTrace()
                                        }
                                    }
                                } else {
                                    // Android 9 trở xuống: Copy trực tiếp vào file
                                    val destFile = File(imagesDir, imageFileName)
                                    destFile.outputStream().use { output ->
                                        output.write(imageBytes)
                                    }
                                    copiedCount++
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                
                copiedCount
            } catch (e: Exception) {
                e.printStackTrace()
                0
            }
        }
    }

    // =========================================================================
    // Export all medicine images to Downloads folder
    // =========================================================================
    private suspend fun exportAllImages(medicines: List<Medicine>, downloadsDir: File, timestamp: String): Int {
        return withContext(Dispatchers.IO) {
            try {
                // Tạo thư mục ảnh
                val imagesDir = File(downloadsDir, "anh_thuoc_$timestamp")
                if (!imagesDir.exists()) {
                    imagesDir.mkdirs()
                }
                
                var copiedCount = 0
                
                medicines.forEach { medicine ->
                    if (!medicine.imageUri.isNullOrEmpty()) {
                        try {
                            val sourceUri = Uri.parse(medicine.imageUri)
                            
                            // Tạo tên file ảnh theo mẫu: Mã VT hoặc Tên thuốc
                            val imageFileName = if (medicine.itemCode.isNotEmpty()) {
                                // Ưu tiên dùng Mã VT (ví dụ: 10377.jpg)
                                "${medicine.itemCode.trim()}.jpg"
                            } else {
                                // Nếu không có Mã VT, dùng tên thuốc (rút gọn, loại bỏ ký tự đặc biệt)
                                val safeName = medicine.name
                                    .replace(Regex("[^a-zA-Z0-9\\s]"), "")
                                    .replace(Regex("\\s+"), "_")
                                    .take(50)
                                "${safeName}.jpg"
                            }
                            
                            // Đọc ảnh từ URI
                            val inputStream: InputStream? = try {
                                requireContext().contentResolver.openInputStream(sourceUri)
                            } catch (e: Exception) {
                                try {
                                    val sourceFile = File(sourceUri.path ?: "")
                                    if (sourceFile.exists()) {
                                        sourceFile.inputStream()
                                    } else {
                                        null
                                    }
                                } catch (e2: Exception) {
                                    null
                                }
                            }
                            
                            inputStream?.use { input ->
                                val imageBytes = input.readBytes()
                                
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    // Android 10+: Sử dụng MediaStore.Downloads (không phải Images)
                                    try {
                                        val contentValues = ContentValues().apply {
                                            put(MediaStore.Downloads.DISPLAY_NAME, imageFileName)
                                            put(MediaStore.Downloads.MIME_TYPE, "image/jpeg")
                                            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/anh_thuoc_$timestamp")
                                        }
                                        
                                        val imageUri = requireContext().contentResolver.insert(
                                            MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                            contentValues
                                        )
                                        
                                        imageUri?.let { uri ->
                                            requireContext().contentResolver.openOutputStream(uri)?.use { output ->
                                                output.write(imageBytes)
                                            }
                                            copiedCount++
                                        } ?: run {
                                            // Fallback: copy trực tiếp vào file
                                            try {
                                                val destFile = File(imagesDir, imageFileName)
                                                destFile.outputStream().use { output ->
                                                    output.write(imageBytes)
                                                }
                                                copiedCount++
                                            } catch (e3: Exception) {
                                                e3.printStackTrace()
                                            }
                                        }
                                    } catch (e: Exception) {
                                        // Fallback: copy trực tiếp vào file
                                        try {
                                            val destFile = File(imagesDir, imageFileName)
                                            destFile.outputStream().use { output ->
                                                output.write(imageBytes)
                                            }
                                            copiedCount++
                                        } catch (e2: Exception) {
                                            e2.printStackTrace()
                                        }
                                    }
                                } else {
                                    // Android 9 trở xuống: Copy trực tiếp vào file
                                    val destFile = File(imagesDir, imageFileName)
                                    destFile.outputStream().use { output ->
                                        output.write(imageBytes)
                                    }
                                    copiedCount++
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
                
                copiedCount
            } catch (e: Exception) {
                e.printStackTrace()
                0
            }
        }
    }

    // =========================================================================
    // Import from image using OCR
    // =========================================================================
    private fun importFromImage(uri: Uri) {
        lifecycleScope.launch {
            try {
                notify("ℹ️ Đang đọc dữ liệu từ ảnh...")
                
                val bitmap = withContext(Dispatchers.IO) {
                    try {
                        requireContext().contentResolver.openInputStream(uri)?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                    } catch (e: Exception) {
                        null
                    }
                }
                
                if (bitmap == null) {
                    notify("❌ Không thể đọc ảnh")
                    return@launch
                }
                
                // Sử dụng ML Kit để nhận dạng text
                val image = InputImage.fromBitmap(bitmap, 0)
                val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                
                recognizer.process(image)
                    .addOnSuccessListener { visionText ->
                        lifecycleScope.launch {
                            try {
                                val text = visionText.text
                                if (text.isEmpty()) {
                                    notify("❌ Không tìm thấy text trong ảnh")
                                    return@launch
                                }
                                
                                // Hiển thị text đọc được để debug (chỉ 200 ký tự đầu)
                                val previewText = if (text.length > 200) text.take(200) + "..." else text
                                android.util.Log.d("OCR", "Text đọc được (preview): $previewText")
                                
                                // Parse text thành danh sách thuốc - sử dụng cấu trúc block/line từ ML Kit
                                val medicines = withContext(Dispatchers.IO) {
                                    parseTextToMedicinesFromBlocks(visionText)
                                }
                                
                                if (medicines.isEmpty()) {
                                    // Hiển thị dialog với text đọc được để người dùng kiểm tra
                                    AlertDialog.Builder(requireContext())
                                        .setTitle("⚠️ Không tìm thấy dữ liệu")
                                        .setMessage(
                                            "Không tìm thấy dữ liệu thuốc hợp lệ trong ảnh.\n\n" +
                                            "Text đọc được (100 ký tự đầu):\n" +
                                            text.take(100) + if (text.length > 100) "..." else "" +
                                            "\n\nVui lòng đảm bảo ảnh có bảng dữ liệu rõ ràng."
                                        )
                                        .setPositiveButton("OK", null)
                                        .show()
                                    return@launch
                                }
                                
                                // Deduplicate by name
                                val existingNames = withContext(Dispatchers.IO) {
                                    repository.getAllMedicinesList().map { it.name.trim().lowercase() }.toSet()
                                }
                                
                                val toInsert = medicines.filter {
                                    it.name.trim().lowercase() !in existingNames
                                }
                                val skipped = medicines.size - toInsert.size
                                
                                withContext(Dispatchers.IO) {
                                    toInsert.forEach { repository.insertMedicine(it) }
                                }
                                
                                notify("✅ Nhập từ ảnh: ${toInsert.size} thuốc | Bỏ qua: $skipped")
                                
                                setupCharts(
                                    requireView().findViewById(R.id.pieChart),
                                    requireView().findViewById(R.id.barChart)
                                )
                            } catch (e: Exception) {
                                notify("❌ Lỗi xử lý dữ liệu: ${e.message}")
                                e.printStackTrace()
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        lifecycleScope.launch {
                            notify("❌ Lỗi đọc text từ ảnh: ${e.message}")
                            e.printStackTrace()
                        }
                    }
            } catch (e: Exception) {
                notify("❌ Lỗi: ${e.message}")
                e.printStackTrace()
            }
        }
    }
    
    // =========================================================================
    // Parse text từ OCR thành danh sách thuốc - parser theo hàng/cột
    // =========================================================================
    private suspend fun parseTextToMedicinesFromBlocks(visionText: Text): List<Medicine> = withContext(Dispatchers.IO) {
        val allElements = visionText.textBlocks
            .flatMap { it.lines }
            .flatMap { it.elements }
            .mapNotNull { el ->
                val box = el.boundingBox ?: return@mapNotNull null
                Triple(el.text.trim(), box.left + box.right, box.top + box.bottom)
            }
            .filter { it.first.isNotEmpty() }

        if (allElements.isEmpty()) return@withContext emptyList()

        val rows = buildOcrRows(allElements)
        if (rows.isEmpty()) return@withContext emptyList()

        val headerRow = rows.firstOrNull { row ->
            val n = normalizeOcr(row.joinToString(" ") { it.first })
            n.contains("ma") && (n.contains("vt") || n.contains("vat tu"))
        } ?: return@withContext emptyList()

        val anchors = mutableMapOf<String, Int>()
        headerRow.forEach { (text, cx, _) ->
            val t = normalizeOcr(text)
            when {
                t.contains("ma") -> anchors["code"] = cx
                t.contains("ten") -> anchors["name"] = cx
                t.contains("hoat") -> anchors["active"] = cx
                t.contains("ham") -> anchors["dosage"] = cx
                t == "dvt" || t.contains("dvt") -> anchors["unit"] = cx
                t == "sl" || t.contains("sl") -> anchors["qty"] = cx
                t.contains("don") -> anchors["price"] = cx
                t.contains("lo") -> anchors["batch"] = cx
                t.contains("han") -> anchors["expiry"] = cx
            }
        }
        if (anchors["code"] == null || anchors["name"] == null || anchors["expiry"] == null) {
            return@withContext emptyList()
        }

        val codeRegex = Regex("^\\d{4,6}$")
        val dateRegex = Regex("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})")
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val unitSet = setOf("vien", "chai", "goi", "ong", "hop", "tui", "lo")

        val medicines = mutableListOf<Medicine>()
        val headerY = headerRow.maxOf { it.third }

        rows.filter { row -> row.minOf { it.third } > headerY }
            .forEach { row ->
                val byCol = mutableMapOf<String, MutableList<String>>()
                row.forEach { (txt, cx, _) ->
                    val col = anchors.minByOrNull { (_, ax) -> abs(cx - ax) }?.key ?: return@forEach
                    byCol.getOrPut(col) { mutableListOf() }.add(txt)
                }

                val itemCode = byCol["code"]?.joinToString(" ")?.replace(Regex("[^0-9]"), "") ?: ""
                if (!codeRegex.matches(itemCode)) return@forEach

                val expiryText = (byCol["expiry"]?.joinToString(" ") ?: row.joinToString(" ") { it.first })
                val dm = dateRegex.find(expiryText) ?: return@forEach
                val expiryDate = try {
                    val d = dm.groupValues[1].padStart(2, '0')
                    val m = dm.groupValues[2].padStart(2, '0')
                    val y = dm.groupValues[3]
                    sdf.parse("$d/$m/$y")?.time ?: return@forEach
                } catch (_: Exception) {
                    return@forEach
                }

                val name = byCol["name"]?.joinToString(" ")?.trim().orEmpty().take(120)
                if (name.length < 2) return@forEach

                val activeIngredient = byCol["active"]?.joinToString(" ")?.trim().orEmpty().take(200)
                val dosage = byCol["dosage"]?.joinToString(" ")?.trim().orEmpty().take(80)
                val unitRaw = byCol["unit"]?.joinToString(" ")?.trim().orEmpty()
                val unit = if (normalizeOcr(unitRaw) in unitSet) unitRaw else "viên"
                val batchNumber = byCol["batch"]?.joinToString(" ")?.trim().orEmpty().take(40)
                val quantity = byCol["qty"]?.joinToString("")?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 0
                val unitPrice = byCol["price"]?.joinToString("")?.replace(Regex("[^0-9]"), "")?.toLongOrNull() ?: 0L

                medicines.add(
                    Medicine(
                        itemCode = itemCode,
                        name = name,
                        activeIngredient = activeIngredient,
                        dosage = dosage,
                        dosageForm = Medicine.FORM_TABLET,
                        quantity = quantity,
                        unit = unit,
                        unitPrice = unitPrice,
                        expiryDate = expiryDate,
                        batchNumber = batchNumber,
                        category = "Khác",
                        group = Medicine.GROUP_OTHER,
                        source = Medicine.SOURCE_ALLOCATED,
                        sourceDetail = "",
                        essentialLevel = Medicine.ESSENTIAL_NORMAL,
                        minStock = 10,
                        note = "Nhập từ ảnh"
                    )
                )
            }

        medicines.distinctBy { "${it.itemCode}-${it.name.lowercase()}" }
    }

    private fun buildOcrRows(
        elements: List<Triple<String, Int, Int>>
    ): List<List<Triple<String, Int, Int>>> {
        val sorted = elements.sortedBy { it.third }
        val rows = mutableListOf<MutableList<Triple<String, Int, Int>>>()
        val rowThreshold = 32

        sorted.forEach { el ->
            val y = el.third
            val target = rows.firstOrNull { row ->
                val avgY = row.map { it.third }.average()
                abs(avgY - y) <= rowThreshold
            }
            if (target != null) {
                target.add(el)
            } else {
                rows.add(mutableListOf(el))
            }
        }

        return rows
            .map { row -> row.sortedBy { it.second } }
            .filter { row -> row.isNotEmpty() }
    }

    private fun normalizeOcr(text: String): String {
        val noAccent = Normalizer.normalize(text.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return noAccent.replace('đ', 'd').replace(Regex("\\s+"), " ").trim()
    }
    
    // =========================================================================
    // Parse text từ OCR thành danh sách thuốc (legacy - giữ lại để backup)
    // =========================================================================
    private suspend fun parseTextToMedicines(text: String): List<Medicine> = withContext(Dispatchers.IO) {
        val medicines = mutableListOf<Medicine>()
        val lines = text.lines().filter { it.trim().isNotEmpty() }
        
        if (lines.size < 2) {
            android.util.Log.d("OCR", "Text quá ngắn: ${lines.size} dòng")
            return@withContext medicines
        }
        
        // Debug: In toàn bộ text để kiểm tra
        android.util.Log.d("OCR", "Text từ OCR:\n$text")
        android.util.Log.d("OCR", "Số dòng: ${lines.size}")
        
        // Tìm header row (dòng chứa "Mã VT", "Tên vật tư", etc.) - linh hoạt hơn
        var headerIndex = -1
        for (i in lines.indices) {
            val line = lines[i].lowercase()
            // Tìm header với nhiều từ khóa khác nhau
            val hasHeader = line.contains("mã") && (
                line.contains("vt") || line.contains("vật tư") ||
                line.contains("tên") || line.contains("thuốc") ||
                line.contains("hoạt chất") || line.contains("hàm lượng")
            )
            if (hasHeader) {
                headerIndex = i
                android.util.Log.d("OCR", "Tìm thấy header ở dòng $i: ${lines[i]}")
                break
            }
        }
        
        if (headerIndex == -1) {
            android.util.Log.d("OCR", "Không tìm thấy header row")
            // Thử parse không cần header - giả sử dòng đầu là header
            if (lines.isNotEmpty()) {
                headerIndex = 0
            } else {
                return@withContext medicines
            }
        }
        
        // Parse các dòng dữ liệu sau header
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        var parsedCount = 0
        
        for (i in (headerIndex + 1) until lines.size) {
            try {
                val line = lines[i].trim()
                if (line.isEmpty()) continue
                
                // Bỏ qua dòng tổng kết
                val lineLower = line.lowercase()
                if (lineLower.contains("tổng") || lineLower.contains("loại") || 
                    lineLower.contains("thành tiền") || lineLower.matches(Regex(".*\\d+\\s+loại.*"))) {
                    continue
                }
                
                // Tách các cột - thử nhiều cách
                var parts = line.split(Regex("\\s{3,}|\t")).filter { it.trim().isNotEmpty() }
                
                // Nếu không tách được, thử cách khác
                if (parts.size < 3) {
                    parts = line.split(Regex("\\s{2,}")).filter { it.trim().isNotEmpty() }
                }
                
                // Nếu vẫn không đủ, thử tách bằng khoảng trắng đơn
                if (parts.size < 3) {
                    parts = line.split(Regex("\\s+")).filter { it.trim().isNotEmpty() }
                }
                
                android.util.Log.d("OCR", "Dòng $i: $line -> ${parts.size} phần")
                
                if (parts.size < 3) continue // Ít nhất cần: Mã VT, Tên, và một số thông tin khác
                
                // Parse các cột - linh hoạt hơn
                val itemCode = parts.getOrNull(0)?.trim()?.take(20) ?: ""
                val name = parts.getOrNull(1)?.trim()?.take(100) ?: ""
                
                // Nếu không có tên ở vị trí 1, thử tìm trong các phần khác
                val actualName = if (name.isEmpty() && parts.size > 1) {
                    // Tìm phần có chữ cái nhiều nhất (có thể là tên)
                    parts.drop(1).maxByOrNull { it.count { char -> char.isLetter() } }?.trim()?.take(100) ?: ""
                } else {
                    name
                }
                
                if (actualName.isEmpty() || actualName.length < 2) continue
                
                // Tìm các thông tin khác
                val activeIngredient = parts.getOrNull(2)?.trim()?.take(100) ?: ""
                val dosage = parts.getOrNull(3)?.trim()?.take(50) ?: ""
                
                // Tìm số lượng (số nguyên)
                var quantity = 0
                var unit = "viên"
                var unitPrice = 0L
                var batchNumber = ""
                var expiryDate = System.currentTimeMillis()
                
                for (part in parts) {
                    val cleanPart = part.replace(",", "").replace(".", "").trim()
                    
                    // Tìm số lượng (số lớn, có thể là SL tồn)
                    val qty = cleanPart.toIntOrNull()
                    if (qty != null && qty > 0 && qty < 100000 && quantity == 0) {
                        quantity = qty
                    }
                    
                    // Tìm đơn giá (số lớn hơn, có thể là giá)
                    val price = cleanPart.toLongOrNull()
                    if (price != null && price > 100 && price < 100000000 && unitPrice == 0L) {
                        unitPrice = price
                    }
                    
                    // Tìm đơn vị
                    if (part.lowercase() in listOf("viên", "chai", "hộp", "ống", "gói", "túi", "lọ")) {
                        unit = part.lowercase()
                    }
                    
                    // Tìm số lô (thường là số hoặc chữ số)
                    if (cleanPart.matches(Regex("[A-Z]?\\d{4,}")) && batchNumber.isEmpty()) {
                        batchNumber = part.trim()
                    }
                    
                    // Tìm ngày tháng (dd/MM/yyyy hoặc dd-MM-yyyy)
                    val datePattern = Regex("(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})")
                    val dateMatch = datePattern.find(part)
                    if (dateMatch != null) {
                        try {
                            val dateStr = "${dateMatch.groupValues[1]}/${dateMatch.groupValues[2]}/${dateMatch.groupValues[3]}"
                            expiryDate = sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                }
                
                // Nếu không tìm thấy số lượng, bỏ qua
                if (quantity == 0 && unitPrice == 0L) {
                    android.util.Log.d("OCR", "Bỏ qua dòng $i: không có số lượng hoặc giá")
                    continue
                }
                
                val medicine = Medicine(
                    itemCode = itemCode,
                    name = actualName,
                    activeIngredient = activeIngredient,
                    dosage = dosage,
                    dosageForm = Medicine.FORM_TABLET,
                    quantity = quantity,
                    unit = unit,
                    unitPrice = unitPrice,
                    expiryDate = expiryDate,
                    batchNumber = batchNumber,
                    category = "Khác",
                    group = Medicine.GROUP_OTHER,
                    source = Medicine.SOURCE_ALLOCATED,
                    sourceDetail = "",
                    essentialLevel = Medicine.ESSENTIAL_NORMAL,
                    minStock = 10,
                    note = "Nhập từ ảnh"
                )
                
                medicines.add(medicine)
                parsedCount++
                android.util.Log.d("OCR", "Đã parse thuốc: $actualName (Mã: $itemCode, SL: $quantity)")
            } catch (e: Exception) {
                android.util.Log.e("OCR", "Lỗi parse dòng $i: ${e.message}")
                continue
            }
        }
        
        android.util.Log.d("OCR", "Tổng cộng parse được: $parsedCount thuốc")
        medicines
    }

    // =========================================================================
    // Get file name from URI
    // =========================================================================
    private fun getFileNameFromUri(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor: Cursor? = requireContext().contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0) {
                        result = it.getString(nameIndex)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/')
            if (cut != null && cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }

    // =========================================================================
    // Seasonal forecast helpers
    // =========================================================================
    private fun getSeasonAdjustFactors(): Pair<Float, Float> {
        val (rainBase, coldBase) = getSeasonBaseFactors()
        val prefs = requireContext().getSharedPreferences(prefName, 0)
        val usePreset = prefs.getBoolean(keyMountainPresetEnabled, true)
        if (!usePreset) return rainBase to coldBase

        val month = Calendar.getInstance().get(Calendar.MONTH) + 1
        val (rainPreset, coldPreset) = mountainMonthlyPreset(month)
        return (rainBase * rainPreset).coerceIn(0.7f, 1.8f) to
            (coldBase * coldPreset).coerceIn(0.7f, 1.8f)
    }

    private fun getSeasonBaseFactors(): Pair<Float, Float> {
        val prefs = requireContext().getSharedPreferences(prefName, 0)
        val rainBase = prefs.getFloat(keyRainFactor, 1.10f).coerceIn(0.7f, 1.8f)
        val coldBase = prefs.getFloat(keyColdFactor, 1.15f).coerceIn(0.7f, 1.8f)
        return rainBase to coldBase
    }

    private fun ensureSeasonDefaultsInitialized() {
        val prefs = requireContext().getSharedPreferences(prefName, 0)
        if (prefs.getBoolean(keySeasonDefaultsInitialized, false)) return
        restoreMountainDefaults(prefs)
    }

    private fun restoreMountainDefaults(
        prefs: android.content.SharedPreferences = requireContext().getSharedPreferences(prefName, 0)
    ) {
        prefs.edit()
            // Base factors cho trạm miền núi: mặc định hơi cao hơn trung bình.
            .putFloat(keyRainFactor, 1.10f)
            .putFloat(keyColdFactor, 1.15f)
            // Bật preset theo tháng ngay từ đầu.
            .putBoolean(keyMountainPresetEnabled, true)
            .putBoolean(keySeasonDefaultsInitialized, true)
            .apply()
    }

    private fun confirmRestoreMountainDefaults() {
        AlertDialog.Builder(requireContext())
            .setTitle("↩️ Khôi phục mặc định miền núi")
            .setMessage(
                "Khôi phục cấu hình chuẩn:\n" +
                    "• Hệ số mưa: x1.10\n" +
                    "• Hệ số lạnh: x1.15\n" +
                    "• Preset tháng miền núi: BẬT\n\n" +
                    "Bạn có muốn tiếp tục?"
            )
            .setPositiveButton("Khôi phục") { _, _ ->
                restoreMountainDefaults()
                notify("✅ Đã khôi phục mặc định miền núi")
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun mountainMonthlyPreset(month: Int): Pair<Float, Float> {
        return when (month) {
            1, 2 -> 1.00f to 1.25f   // rét đậm, bệnh hô hấp tăng
            3, 4 -> 1.05f to 1.10f   // giao mùa, hô hấp vẫn còn
            5, 6, 7, 8 -> 1.25f to 1.00f // mùa mưa chính, tiêu hóa/da liễu/điện giải tăng
            9, 10 -> 1.15f to 1.05f  // cuối mưa + đầu lạnh
            11, 12 -> 1.00f to 1.30f // mùa lạnh
            else -> 1.00f to 1.00f
        }
    }

    private fun showSeasonMonthPicker(
        title: String,
        onPick: (months: Int, rain: Float, cold: Float) -> Unit
    ) {
        val options = arrayOf("1 tháng tới", "2 tháng tới", "3 tháng tới (khuyến nghị)")
        AlertDialog.Builder(requireContext())
            .setTitle(title)
            .setItems(options) { _, which ->
                val months = when (which) {
                    0 -> 1
                    1 -> 2
                    else -> 3
                }
                val (rain, cold) = getSeasonAdjustFactors()
                onPick(months, rain, cold)
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun showSeasonFactorConfigDialog() {
        val (rainDefault, coldDefault) = getSeasonBaseFactors()
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            val p = (16 * resources.displayMetrics.density).toInt()
            setPadding(p, p / 2, p, 0)
        }
        val etRain = EditText(requireContext()).apply {
            hint = "Hệ số mùa mưa (0.7 - 1.8)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.getDefault(), "%.2f", rainDefault))
        }
        val etCold = EditText(requireContext()).apply {
            hint = "Hệ số mùa lạnh (0.7 - 1.8)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(String.format(Locale.getDefault(), "%.2f", coldDefault))
        }
        container.addView(etRain)
        container.addView(etCold)

        AlertDialog.Builder(requireContext())
            .setTitle("⚙️ Cấu hình hệ số mùa")
            .setMessage("Tuỳ chỉnh theo thực tế địa bàn miền núi.\nKhuyến nghị: 1.0 - 1.3")
            .setView(container)
            .setPositiveButton("Lưu") { _, _ ->
                val rain = etRain.text.toString().replace(",", ".").toFloatOrNull()
                val cold = etCold.text.toString().replace(",", ".").toFloatOrNull()
                if (rain == null || cold == null) {
                    notify("❌ Giá trị không hợp lệ")
                    return@setPositiveButton
                }
                val r = rain.coerceIn(0.7f, 1.8f)
                val c = cold.coerceIn(0.7f, 1.8f)
                requireContext().getSharedPreferences(prefName, 0)
                    .edit()
                    .putFloat(keyRainFactor, r)
                    .putFloat(keyColdFactor, c)
                    .apply()
                notify("✅ Đã lưu hệ số mùa (mưa x$r, lạnh x$c)")
            }
            .setNegativeButton("Huỷ", null)
            .show()
    }

    private fun showMountainPresetDialog() {
        val prefs = requireContext().getSharedPreferences(prefName, 0)
        val enabled = prefs.getBoolean(keyMountainPresetEnabled, true)
        val month = Calendar.getInstance().get(Calendar.MONTH) + 1
        val (r, c) = mountainMonthlyPreset(month)
        val msg = buildString {
            append("Preset theo tháng dành cho trạm miền núi.\n")
            append("Tháng hiện tại: $month\n")
            append("Preset hiện tại: mưa x${"%.2f".format(Locale.getDefault(), r)}, lạnh x${"%.2f".format(Locale.getDefault(), c)}\n\n")
            append("Mặc định:\n")
            append("• 1-2: lạnh cao\n")
            append("• 3-4: giao mùa\n")
            append("• 5-8: mưa cao\n")
            append("• 9-10: cuối mưa/đầu lạnh\n")
            append("• 11-12: lạnh cao")
        }
        AlertDialog.Builder(requireContext())
            .setTitle(if (enabled) "✅ Preset tháng đang BẬT" else "⛔ Preset tháng đang TẮT")
            .setMessage(msg)
            .setPositiveButton(if (enabled) "Tắt preset" else "Bật preset") { _, _ ->
                prefs.edit().putBoolean(keyMountainPresetEnabled, !enabled).apply()
                notify(if (enabled) "ℹ️ Đã tắt preset tháng miền núi" else "✅ Đã bật preset tháng miền núi")
            }
            .setNegativeButton("Đóng", null)
            .show()
    }

    private suspend fun saveXlsToDownloads(fileName: String, content: String): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                        put(MediaStore.Downloads.MIME_TYPE, "application/vnd.ms-excel")
                        put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    }
                    val uri = requireContext().contentResolver.insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                    ) ?: return@withContext null
                    requireContext().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    }
                    uri
                } else {
                    val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, fileName)
                    file.writeText(content, Charsets.UTF_8)
                    FileProvider.getUriForFile(
                        requireContext(),
                        "${requireContext().packageName}.fileprovider",
                        file
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    private fun importSeasonConfigFromXls(uri: Uri) {
        lifecycleScope.launch {
            try {
                val content = withContext(Dispatchers.IO) {
                    requireContext().contentResolver.openInputStream(uri)?.use { input ->
                        String(input.readBytes(), Charsets.UTF_8)
                    } ?: ""
                }
                if (content.isBlank()) {
                    notify("❌ Không đọc được file .xls")
                    return@launch
                }

                val rainRegex = Regex("HE_SO_MUA_MUA.*?<Data ss:Type=\"(?:Number|String)\">(.*?)</Data>", RegexOption.DOT_MATCHES_ALL)
                val coldRegex = Regex("HE_SO_MUA_LANH.*?<Data ss:Type=\"(?:Number|String)\">(.*?)</Data>", RegexOption.DOT_MATCHES_ALL)
                val rain = rainRegex.find(content)?.groupValues?.getOrNull(1)?.trim()?.replace(",", ".")?.toFloatOrNull()
                val cold = coldRegex.find(content)?.groupValues?.getOrNull(1)?.trim()?.replace(",", ".")?.toFloatOrNull()

                if (rain == null || cold == null) {
                    notify("❌ File không đúng mẫu cấu hình mùa .xls")
                    return@launch
                }

                val r = rain.coerceIn(0.7f, 1.8f)
                val c = cold.coerceIn(0.7f, 1.8f)
                requireContext().getSharedPreferences(prefName, 0)
                    .edit()
                    .putFloat(keyRainFactor, r)
                    .putFloat(keyColdFactor, c)
                    .apply()

                notify("✅ Đã nhập cấu hình mùa từ Excel (.xls): mưa x$r, lạnh x$c")
            } catch (e: Exception) {
                notify("❌ Lỗi nhập cấu hình mùa: ${e.message}")
            }
        }
    }

    // =========================================================================
    // Charts
    // =========================================================================
    private fun setupCharts(pieChart: PieChart, barChart: BarChart) {
        lifecycleScope.launch {
            val all = withContext(Dispatchers.IO) { repository.getAllMedicinesList() }
            if (all.isEmpty()) return@launch

            // ── PieChart: trạng thái HSD ──────────────────────────────────────
            var valid = 0; var soon = 0; var expired = 0
            all.forEach {
                when {
                    DateUtils.isExpired(it.expiryDate)     -> expired++
                    DateUtils.isExpiringSoon(it.expiryDate) -> soon++
                    else -> valid++
                }
            }

            val pieEntries = mutableListOf<PieEntry>()
            val pieColors  = mutableListOf<Int>()
            if (valid   > 0) { pieEntries.add(PieEntry(valid.toFloat(),   "Còn hạn"))    ; pieColors.add(Color.parseColor("#4CAF50")) }
            if (soon    > 0) { pieEntries.add(PieEntry(soon.toFloat(),    "Sắp hết hạn")); pieColors.add(Color.parseColor("#FF9800")) }
            if (expired > 0) { pieEntries.add(PieEntry(expired.toFloat(), "Hết hạn"))    ; pieColors.add(Color.parseColor("#F44336")) }

            val pieDataSet = PieDataSet(pieEntries, "").apply {
                colors = pieColors
                valueTextSize = 13f; valueTextColor = Color.WHITE
                valueFormatter = PercentFormatter(pieChart); sliceSpace = 3f
            }
            pieChart.apply {
                data = PieData(pieDataSet)
                description.isEnabled = false; setUsePercentValues(true)
                setDrawEntryLabels(true); setEntryLabelColor(Color.WHITE); setEntryLabelTextSize(11f)
                legend.textSize = 11f
                isDrawHoleEnabled = true; holeRadius = 40f; setHoleColor(Color.TRANSPARENT)
                centerText = "Trạng thái\n${all.size} thuốc"; setCenterTextSize(11f)
                animateY(800); invalidate()
            }

            // ── BarChart: phân bố theo nhóm ──────────────────────────────────
            val groupMap = all.groupBy { it.group.ifEmpty { "Khác" } }
            val barEntries = mutableListOf<BarEntry>()
            val labels     = mutableListOf<String>()
            groupMap.entries.sortedByDescending { it.value.size }.forEachIndexed { i, (grp, meds) ->
                barEntries.add(BarEntry(i.toFloat(), meds.size.toFloat()))
                // Rút gọn nhóm dài
                labels.add(grp.replace("Thuốc YHCT/Thảo dược", "YHCT").replace("Điện giải/Dịch truyền", "Đ.Giải").replace("Tim mạch/Huyết áp","Tim mạch").replace("Giảm đau/Hạ sốt","Giảm đau"))
            }

            val barDataSet = BarDataSet(barEntries, "Số loại thuốc").apply {
                colors = listOf(0xFF2196F3, 0xFF4CAF50, 0xFFFF9800, 0xFF9C27B0, 0xFF00BCD4, 0xFFE91E63, 0xFF607D8B).map { it.toInt() }
                valueTextSize = 11f; valueTextColor = Color.DKGRAY
            }

            barChart.apply {
                data = BarData(barDataSet).apply { barWidth = 0.6f }
                description.isEnabled = false
                xAxis.apply {
                    valueFormatter = IndexAxisValueFormatter(labels)
                    position = XAxis.XAxisPosition.BOTTOM
                    granularity = 1f; setDrawGridLines(false)
                    textSize = 9f; labelRotationAngle = -30f
                }
                axisLeft.apply { granularity = 1f; axisMinimum = 0f; textSize = 10f }
                axisRight.isEnabled = false; legend.textSize = 10f
                setFitBars(true); animateY(800); invalidate()
            }
        }
    }
}
