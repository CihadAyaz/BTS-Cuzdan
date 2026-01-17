package com.bts.app.ui.onboarding

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardingPagerAdapter(activity: FragmentActivity) : FragmentStateAdapter(activity) {
    
    override fun getItemCount(): Int = 4
    
    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> OnboardingUserInfoFragment()
            1 -> OnboardingSalaryDayFragment()
            2 -> OnboardingFeaturesFragment()
            3 -> OnboardingCompleteFragment()
            else -> OnboardingUserInfoFragment()
        }
    }
}

