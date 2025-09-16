package com.example.purritify.services

object PlayerBridge {
    var onNext: (() -> Unit)? = null
    var onPrev: (() -> Unit)? = null
}