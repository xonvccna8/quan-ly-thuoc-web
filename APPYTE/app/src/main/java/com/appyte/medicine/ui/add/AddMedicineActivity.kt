package com.appyte.medicine.ui.add

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import coil.load
import coil.transform.RoundedCornersTransformation
import com.appyte.medicine.R
import com.appyte.medicine.data.Medicine
import com.appyte.medicine.data.MedicineRepository
import com.appyte.medicine.util.DateUtils
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.io.File
import java.util.*

class AddMedicineActivity : AppCompatActivity() {

    private var selectedExpiryDate: Long = 0L
    private var editMedicineId: Long = -1L
    private lateinit var repository: MedicineRepository

    private var imageUri: String = ""
    private var cameraUri: Uri? = null
    private lateinit var ivMedicineImage: ImageView

    // Camera launcher
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraUri != null) {
            imageUri = cameraUri.toString()
            ivMedicineImage.load(cameraUri) {
                transformations(RoundedCornersTransformation(24f))
            }
        }
    }

    // Gallery launcher
    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            // Copy to app storage for persistence
            val destFile = createImageFile()
            contentResolver.openInputStream(it)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            val destUri = Uri.fromFile(destFile)
            imageUri = destUri.toString()
            ivMedicineImage.load(destUri) {
                transformations(RoundedCornersTransformation(24f))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_medicine)

        repository = MedicineRepository(application)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        val etName = findViewById<TextInputEditText>(R.id.etName)
        val etActiveIngredient = findViewById<TextInputEditText>(R.id.etActiveIngredient)
        val etDosage = findViewById<TextInputEditText>(R.id.etDosage)
        val spinnerDosageForm = findViewById<AutoCompleteTextView>(R.id.spinnerDosageForm)
        val etDescription = findViewById<TextInputEditText>(R.id.etDescription)
        val etQuantity = findViewById<TextInputEditText>(R.id.etQuantity)
        val spinnerUnit = findViewById<AutoCompleteTextView>(R.id.spinnerUnit)
        val etExpiryDate = findViewById<TextInputEditText>(R.id.etExpiryDate)
        val etBatchNumber = findViewById<TextInputEditText>(R.id.etBatchNumber)
        val spinnerCategory = findViewById<AutoCompleteTextView>(R.id.spinnerCategory)
        val spinnerGroup = findViewById<AutoCompleteTextView>(R.id.spinnerGroup)
        val spinnerSource = findViewById<AutoCompleteTextView>(R.id.spinnerSource)
        val etSourceDetail = findViewById<TextInputEditText>(R.id.etSourceDetail)
        val spinnerEssentialLevel = findViewById<AutoCompleteTextView>(R.id.spinnerEssentialLevel)
        val etMinStock = findViewById<TextInputEditText>(R.id.etMinStock)
        val etNote = findViewById<TextInputEditText>(R.id.etNote)
        val btnSave = findViewById<MaterialButton>(R.id.btnSave)
        ivMedicineImage = findViewById(R.id.ivMedicineImage)
        val btnCamera = findViewById<MaterialButton>(R.id.btnCamera)
        val btnGallery = findViewById<MaterialButton>(R.id.btnGallery)

        // Setup toolbar
        toolbar.setNavigationOnClickListener { finish() }

        // Camera button
        btnCamera.setOnClickListener {
            val photoFile = createImageFile()
            cameraUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", photoFile)
            takePictureLauncher.launch(cameraUri)
        }

        // Gallery button
        btnGallery.setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        // Setup spinners
        val categoryAdapter = ArrayAdapter(this, R.layout.item_dropdown, Medicine.ALL_CATEGORIES)
        spinnerCategory.setAdapter(categoryAdapter)
        spinnerCategory.setText(Medicine.CATEGORY_TABLET, false)

        val groupAdapter = ArrayAdapter(this, R.layout.item_dropdown, Medicine.ALL_GROUPS)
        spinnerGroup.setAdapter(groupAdapter)
        spinnerGroup.setText(Medicine.GROUP_OTHER, false)

        val unitAdapter = ArrayAdapter(this, R.layout.item_dropdown, Medicine.ALL_UNITS)
        spinnerUnit.setAdapter(unitAdapter)
        spinnerUnit.setText(Medicine.UNIT_VIEN, false)

        val dosageFormAdapter = ArrayAdapter(this, R.layout.item_dropdown, Medicine.ALL_FORMS)
        spinnerDosageForm.setAdapter(dosageFormAdapter)
        spinnerDosageForm.setText(Medicine.FORM_TABLET, false)

        val sourceAdapter = ArrayAdapter(this, R.layout.item_dropdown, Medicine.ALL_SOURCES)
        spinnerSource.setAdapter(sourceAdapter)
        spinnerSource.setText(Medicine.SOURCE_ALLOCATED, false)

        val essentialLabels = listOf("Thiết yếu", "Thường", "Bổ sung")
        val essentialAdapter = ArrayAdapter(this, R.layout.item_dropdown, essentialLabels)
        spinnerEssentialLevel.setAdapter(essentialAdapter)
        spinnerEssentialLevel.setText(essentialLabels[1], false) // Default: Thường

        // Date picker
        etExpiryDate.setOnClickListener { showDatePicker(etExpiryDate) }
        etExpiryDate.isFocusable = false

        // Check if editing existing medicine
        editMedicineId = intent.getLongExtra("medicine_id", -1L)
        if (editMedicineId != -1L) {
            toolbar.title = "Sửa thuốc"
            loadMedicine(editMedicineId, etName, etActiveIngredient, etDosage, spinnerDosageForm,
                etDescription, etQuantity, spinnerUnit, etExpiryDate, etBatchNumber,
                spinnerCategory, spinnerGroup, spinnerSource, etSourceDetail,
                spinnerEssentialLevel, etMinStock, etNote, essentialLabels)
        }

        // Save button
        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val activeIngredient = etActiveIngredient.text.toString().trim()
            val dosage = etDosage.text.toString().trim()
            val dosageForm = spinnerDosageForm.text.toString().trim()
            val description = etDescription.text.toString().trim()
            val quantityStr = etQuantity.text.toString().trim()
            val unit = spinnerUnit.text.toString().trim()
            val batchNumber = etBatchNumber.text.toString().trim()
            val category = spinnerCategory.text.toString().trim()
            val group = spinnerGroup.text.toString().trim()
            val source = spinnerSource.text.toString().trim()
            val sourceDetail = etSourceDetail.text.toString().trim()
            val essentialText = spinnerEssentialLevel.text.toString().trim()
            val minStockStr = etMinStock.text.toString().trim()
            val note = etNote.text.toString().trim()

            // Validation
            if (name.isEmpty()) {
                etName.error = "Vui lòng nhập tên thuốc"
                return@setOnClickListener
            }
            if (selectedExpiryDate == 0L) {
                etExpiryDate.error = "Vui lòng chọn ngày hết hạn"
                return@setOnClickListener
            }

            val quantity = quantityStr.toIntOrNull() ?: 0
            val minStock = minStockStr.toIntOrNull() ?: 10

            val essentialLevel = when (essentialText) {
                "Thiết yếu" -> Medicine.ESSENTIAL_CRITICAL
                "Bổ sung" -> Medicine.ESSENTIAL_SUPPLEMENT
                else -> Medicine.ESSENTIAL_NORMAL
            }

            val medicine = Medicine(
                id = if (editMedicineId != -1L) editMedicineId else 0,
                name = name,
                activeIngredient = activeIngredient,
                dosage = dosage,
                dosageForm = dosageForm.ifEmpty { Medicine.FORM_TABLET },
                description = description,
                quantity = quantity,
                unit = unit.ifEmpty { Medicine.UNIT_VIEN },
                expiryDate = selectedExpiryDate,
                batchNumber = batchNumber,
                category = category.ifEmpty { Medicine.CATEGORY_OTHER },
                group = group.ifEmpty { Medicine.GROUP_OTHER },
                source = source.ifEmpty { Medicine.SOURCE_ALLOCATED },
                sourceDetail = sourceDetail,
                essentialLevel = essentialLevel,
                minStock = minStock,
                note = note,
                imageUri = imageUri
            )

            lifecycleScope.launch {
                if (editMedicineId != -1L) {
                    repository.updateMedicine(medicine)
                    Toast.makeText(this@AddMedicineActivity, "✅ Đã cập nhật thuốc", Toast.LENGTH_SHORT).show()
                } else {
                    repository.insertMedicine(medicine)
                    Toast.makeText(this@AddMedicineActivity, "✅ Đã thêm thuốc mới", Toast.LENGTH_SHORT).show()
                }
                finish()
            }
        }
    }

    private fun createImageFile(): File {
        val storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile("medicine_", ".jpg", storageDir)
    }

    private fun showDatePicker(etExpiryDate: TextInputEditText) {
        val calendar = Calendar.getInstance()
        if (selectedExpiryDate > 0) {
            calendar.timeInMillis = selectedExpiryDate
        }

        val datePickerDialog = DatePickerDialog(
            this,
            R.style.DatePickerTheme,
            { _, year, month, dayOfMonth ->
                val selected = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth, 23, 59, 59)
                    set(Calendar.MILLISECOND, 999)
                }
                selectedExpiryDate = selected.timeInMillis
                etExpiryDate.setText(DateUtils.formatDate(selectedExpiryDate))
                etExpiryDate.error = null
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    private fun loadMedicine(
        id: Long,
        etName: TextInputEditText,
        etActiveIngredient: TextInputEditText,
        etDosage: TextInputEditText,
        spinnerDosageForm: AutoCompleteTextView,
        etDescription: TextInputEditText,
        etQuantity: TextInputEditText,
        spinnerUnit: AutoCompleteTextView,
        etExpiryDate: TextInputEditText,
        etBatchNumber: TextInputEditText,
        spinnerCategory: AutoCompleteTextView,
        spinnerGroup: AutoCompleteTextView,
        spinnerSource: AutoCompleteTextView,
        etSourceDetail: TextInputEditText,
        spinnerEssentialLevel: AutoCompleteTextView,
        etMinStock: TextInputEditText,
        etNote: TextInputEditText,
        essentialLabels: List<String>
    ) {
        lifecycleScope.launch {
            val medicine = repository.getMedicineById(id)
            medicine?.let {
                etName.setText(it.name)
                etActiveIngredient.setText(it.activeIngredient)
                etDosage.setText(it.dosage)
                spinnerDosageForm.setText(it.dosageForm, false)
                etDescription.setText(it.description)
                etQuantity.setText(it.quantity.toString())
                spinnerUnit.setText(it.unit, false)
                selectedExpiryDate = it.expiryDate
                etExpiryDate.setText(DateUtils.formatDate(it.expiryDate))
                etBatchNumber.setText(it.batchNumber)
                spinnerCategory.setText(it.category, false)
                spinnerGroup.setText(it.group, false)
                spinnerSource.setText(it.source, false)
                etSourceDetail.setText(it.sourceDetail)
                val essentialIdx = when (it.essentialLevel) {
                    Medicine.ESSENTIAL_CRITICAL -> 0
                    Medicine.ESSENTIAL_SUPPLEMENT -> 2
                    else -> 1
                }
                spinnerEssentialLevel.setText(essentialLabels[essentialIdx], false)
                etMinStock.setText(it.minStock.toString())
                etNote.setText(it.note)

                // Load image
                if (!it.imageUri.isNullOrEmpty()) {
                    imageUri = it.imageUri
                    ivMedicineImage.load(Uri.parse(it.imageUri)) {
                        transformations(RoundedCornersTransformation(24f))
                    }
                }
            }
        }
    }
}
