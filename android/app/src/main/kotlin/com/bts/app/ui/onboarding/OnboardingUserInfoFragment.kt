package com.bts.app.ui.onboarding

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.bts.app.R
import com.google.android.material.textfield.TextInputEditText

class OnboardingUserInfoFragment : Fragment() {
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_onboarding_user_info, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val etFirstName = view.findViewById<TextInputEditText>(R.id.et_first_name)
        val etLastName = view.findViewById<TextInputEditText>(R.id.et_last_name)
        val etEmail = view.findViewById<TextInputEditText>(R.id.et_email)
        
        val prefs = requireContext().getSharedPreferences("bts_data", android.content.Context.MODE_PRIVATE)
        etFirstName.setText(prefs.getString("user_first_name", ""))
        etLastName.setText(prefs.getString("user_last_name", ""))
        etEmail.setText(prefs.getString("user_email", ""))
    }
    
    override fun onPause() {
        super.onPause()
        
        val etFirstName = view?.findViewById<TextInputEditText>(R.id.et_first_name)
        val etLastName = view?.findViewById<TextInputEditText>(R.id.et_last_name)
        val etEmail = view?.findViewById<TextInputEditText>(R.id.et_email)
        
        val prefs = requireContext().getSharedPreferences("bts_data", android.content.Context.MODE_PRIVATE)
        prefs.edit()
            .putString("user_first_name", etFirstName?.text.toString())
            .putString("user_last_name", etLastName?.text.toString())
            .putString("user_email", etEmail?.text.toString())
            .apply()
    }
}

