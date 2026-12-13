package com.example.uoh_gpa_calculator

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setupMainLayout()
    }

    private fun setupMainLayout() {
        setContentView(R.layout.main_window)
        applyWindowInsets()
        hideRemovedFeatures()

        val courseContainer = findViewById<LinearLayout>(R.id.sa)
        findViewById<Button>(R.id.addClass).setOnClickListener {
            addDynamicCourseRow(courseContainer)
        }
        findViewById<Button>(R.id.calculateGPA).setOnClickListener {
            performGPACalculation()
        }
    }

    /** Hides controls that belonged to the removed plan, drawer, and about features. */
    private fun hideRemovedFeatures() {
        val removedViewIds = listOf(
            R.id.menuButton,
            R.id.about,
            R.id.navigationDrawer,
            R.id.drawerScrim
        )

        removedViewIds.forEach { viewId ->
            findViewById<View>(viewId)?.visibility = View.GONE
        }
    }

    private fun applyWindowInsets() {
        val root = findViewById<View>(R.id.root_layout)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, systemBars.top, 0, systemBars.bottom)
            insets
        }
        ViewCompat.requestApplyInsets(root)
    }

    // -------------------------------------------------------------------------
    // GPA calculator: course entry
    // -------------------------------------------------------------------------

    private fun addDynamicCourseRow(container: LinearLayout) {
        findViewById<TextView>(R.id.emptyCourses).visibility = View.GONE

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            tag = COURSE_ROW_TAG
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, dp(8), 0, dp(8))
        }

        val firstLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val nameInput = EditText(this).apply {
            hint = "اسم المادة"
            inputType = InputType.TYPE_CLASS_TEXT
            isSingleLine = true
            textSize = 14f
            setTextColor(Color.parseColor(COLOR_TEXT))
            setHintTextColor(Color.parseColor(COLOR_HINT))
            background = getDrawable(R.drawable.input_background)
            setPadding(dp(12), 0, dp(12), 0)
            layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        }

        val removeButton = TextView(this).apply {
            text = "×"
            textSize = 23f
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.parseColor(COLOR_REMOVE))
            contentDescription = "حذف المادة"
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(48)).apply {
                marginStart = dp(8)
            }
        }

        firstLine.addView(nameInput)
        firstLine.addView(removeButton)

        val secondLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        }

        val includeCheckBox = CheckBox(this).apply {
            tag = COURSE_INCLUDE_TAG
            text = "احتساب"
            textSize = 12f
            isChecked = true
            setTextColor(Color.parseColor(COLOR_SECONDARY_TEXT))
            buttonTintList = ColorStateList.valueOf(Color.parseColor(COLOR_ACCENT))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(46)
            ).apply {
                marginEnd = dp(8)
            }
        }

        val gradeSpinner = Spinner(this).apply {
            tag = COURSE_GRADE_TAG
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_item,
                resources.getStringArray(R.array.Grades)
            ).also { adapter ->
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            background = getDrawable(R.drawable.input_background)
            layoutParams = LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                marginEnd = dp(8)
            }
        }

        val creditInput = EditText(this).apply {
            tag = COURSE_CREDITS_TAG
            hint = "الساعات"
            inputType = InputType.TYPE_CLASS_NUMBER
            isSingleLine = true
            gravity = android.view.Gravity.CENTER
            textSize = 13f
            setTextColor(Color.parseColor(COLOR_TEXT))
            setHintTextColor(Color.parseColor(COLOR_HINT))
            background = getDrawable(R.drawable.input_background)
            setPadding(dp(4), 0, dp(4), 0)
            layoutParams = LinearLayout.LayoutParams(dp(82), dp(46))
        }

        secondLine.addView(includeCheckBox)
        secondLine.addView(gradeSpinner)
        secondLine.addView(creditInput)
        row.addView(firstLine)
        row.addView(secondLine)

        val divider = View(this).apply {
            setBackgroundColor(Color.parseColor(COLOR_DIVIDER))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
            ).apply {
                topMargin = dp(4)
            }
        }

        removeButton.setOnClickListener {
            container.removeView(row)
            container.removeView(divider)
            updateEmptyCoursesVisibility(container)
        }

        container.addView(row)
        container.addView(divider)
    }

    private fun updateEmptyCoursesVisibility(container: LinearLayout) {
        findViewById<TextView>(R.id.emptyCourses).visibility =
            if (container.childCount == 0) View.VISIBLE else View.GONE
    }

    // -------------------------------------------------------------------------
    // GPA calculation
    // -------------------------------------------------------------------------

    private fun performGPACalculation() {
        val gpaResult = findViewById<TextView>(R.id.newGPA)
        val pointsResult = findViewById<TextView>(R.id.newpoints)
        val previousGpaInput = findViewById<EditText>(R.id.enterdGPA)
        val previousCreditsInput = findViewById<EditText>(R.id.enterdCREDITS)
        val previousGpaMode = findViewById<RadioButton>(R.id.oldGPA)
        val courseContainer = findViewById<LinearLayout>(R.id.sa)

        var totalPoints = 0.0
        var totalCredits = 0

        for (index in 0 until courseContainer.childCount) {
            val row = courseContainer.getChildAt(index) as? LinearLayout ?: continue
            if (row.tag != COURSE_ROW_TAG) continue

            val includeCheckBox = row.findViewWithTag<CheckBox>(COURSE_INCLUDE_TAG)
                ?: continue
            if (!includeCheckBox.isChecked) continue

            val creditsInput = row.findViewWithTag<EditText>(COURSE_CREDITS_TAG)
            val gradeSpinner = row.findViewWithTag<Spinner>(COURSE_GRADE_TAG)
            val credits = creditsInput?.text?.toString()?.trim()?.toIntOrNull()

            if (credits == null || credits <= 0) {
                creditsInput?.error = "أدخل الساعات"
                creditsInput?.requestFocus()
                Toast.makeText(this, "راجع ساعات المواد المحددة", Toast.LENGTH_SHORT).show()
                return
            }

            val grade = gradeSpinner?.selectedItem?.toString().orEmpty()
            totalPoints += gradeToPoints(grade) * credits
            totalCredits += credits
        }

        // Previous GPA/points and previous credit hours must be entered together.
        val previousValueText = previousGpaInput.text.toString().trim()
        val previousCreditsText = previousCreditsInput.text.toString().trim()

        if (previousValueText.isNotEmpty() xor previousCreditsText.isNotEmpty()) {
            Toast.makeText(
                this,
                "أكمل المعدل السابق والساعات السابقة معًا",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (previousValueText.isNotEmpty()) {
            val previousValue = previousValueText.replace(',', '.').toDoubleOrNull()
            val previousCredits = previousCreditsText.toIntOrNull()

            if (previousValue == null || !previousValue.isFinite() || previousValue < 0.0 ||
                previousCredits == null || previousCredits <= 0
            ) {
                Toast.makeText(
                    this,
                    "تحقق من بيانات المعدل السابق والساعات",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }

            // The selected mode determines whether the entered value is a GPA or total points.
            totalPoints += if (previousGpaMode.isChecked) {
                previousValue * previousCredits
            } else {
                previousValue
            }
            totalCredits += previousCredits
        }

        if (totalCredits <= 0) {
            Toast.makeText(
                this,
                "أضف مادة واحدة على الأقل أو أدخل بياناتك السابقة",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val finalGpa = totalPoints / totalCredits
        gpaResult.text = String.format(Locale.getDefault(), "%.2f", finalGpa)
        pointsResult.text = String.format(Locale.getDefault(), "%.2f", totalPoints)
        Toast.makeText(this, "تم حساب المعدل", Toast.LENGTH_SHORT).show()
    }

    private fun gradeToPoints(grade: String): Double = when (grade.trim()) {
        "A+" -> 4.0
        "A" -> 3.75
        "B+" -> 3.5
        "B" -> 3.0
        "C+" -> 2.5
        "C" -> 2.0
        "D+" -> 1.5
        "D" -> 1.0
        else -> 0.0
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val COURSE_ROW_TAG = "course_row"
        const val COURSE_INCLUDE_TAG = "course_include"
        const val COURSE_GRADE_TAG = "course_grade"
        const val COURSE_CREDITS_TAG = "course_credits"

        const val COLOR_TEXT = "#203746"
        const val COLOR_HINT = "#87959B"
        const val COLOR_REMOVE = "#9A6666"
        const val COLOR_SECONDARY_TEXT = "#52636C"
        const val COLOR_ACCENT = "#3C8E88"
        const val COLOR_DIVIDER = "#E5EAEA"
    }
}
