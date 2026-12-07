package com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks



interface AppOpenOnLoadCallBack {
    fun onResponse(successfullyLoaded: Boolean, errorMessage: String? = null)
}