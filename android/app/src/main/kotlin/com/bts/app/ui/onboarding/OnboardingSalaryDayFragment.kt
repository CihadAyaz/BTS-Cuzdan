package com.bts.app.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.fragment.app.Fragment
import com.bts.app.R

class OnboardingSalaryDayFragment : Fragment() {
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_onboarding_salary_day, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val numberPicker = view.findViewById<NumberPicker>(R.id.number_picker_salary_day)
        numberPicker.minValue = 1
        numberPicker.maxValue = 31
        
        val prefs = requireContext().getSharedPreferences("bts_data", android.content.Context.MODE_PRIVATE)
        numberPicker.value = prefs.getInt("salary_day", 1)
        
        numberPicker.setOnValueChangedListener { _, _, newVal ->
            prefs.edit().putInt("salary_day", newVal).apply()
        }
    }
}

